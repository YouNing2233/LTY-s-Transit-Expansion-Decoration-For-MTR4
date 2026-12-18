
package dev.js.mtrheadlight.rawmodel;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.Identifier;

public final class RawObjParser {

    public static final String DIRECTORY = "eyecandies/";

    private static final float UNITS_PER_BLOCK = 16.0F;

    private static final float HALF_BLOCK = 8.0F;

    private static final Map<String, RawMesh> CACHE = new ConcurrentHashMap<>();

    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private static final Map<Identifier, Map<String, RawMesh>> MATERIAL_CACHE = new ConcurrentHashMap<>();

    private RawObjParser() {
    }

    public static Identifier id(final String name) {
        return new Identifier("mtrlte", DIRECTORY + name + ".obj");
    }

    public static RawMesh get(final Identifier id, final Identifier texture, final boolean flipV,
                              final float[] scale, final float[] rotation, final float[] translation,
                              final boolean[] mirror) {
        final String key = cacheKey(id, texture, flipV, scale, rotation, translation, mirror);
        final RawMesh cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        if (FAILED.contains(key)) {
            return null;
        }
        final String path = "/assets/" + id.getNamespace() + "/" + id.getPath();
        try (InputStream in = RawObjParser.class.getResourceAsStream(path)) {
            if (in == null) {
                FAILED.add(key);
                LteLog.LOGGER.warn("[lte] obj model: {} is missing from the classpath", path);
                return null;
            }
            final RawMesh mesh = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8),
                    texture, flipV, scale, rotation, translation, mirror);
            CACHE.put(key, mesh);
            LteLog.LOGGER.info("[lte] obj model: loaded {} ({} quads, texture {})",
                    id, mesh.quadCount(), mesh.texture());
            return mesh;
        } catch (Throwable t) {
            FAILED.add(key);
            LteLog.LOGGER.warn("[lte] obj model: could not load {} ({})", path, t.toString());
            return null;
        }
    }

    private static String cacheKey(final Identifier id, final Identifier texture, final boolean flipV,
                                   final float[] scale, final float[] rotation, final float[] translation,
                                   final boolean[] mirror) {
        return id + "|" + texture + "|" + flipV + "|" + Arrays.toString(scale) + "|"
                + Arrays.toString(rotation) + "|" + Arrays.toString(translation) + "|" + Arrays.toString(mirror);
    }

    public static RawMesh parse(final String text, final Identifier texture, final boolean flipV,
                                final float[] scale, final float[] rotation, final float[] translation,
                                final boolean[] mirror) {
        final Geometry geometry = read(text, true, flipV);
        final float[][] verts = place(geometry.positions, scale, rotation, translation, mirror);
        final List<RawMesh.Quad> quads = new ArrayList<>(geometry.faces.size());
        for (final Face face : geometry.faces) {
            emit(face, verts, geometry.texCoords, quads);
        }
        return new RawMesh(texture, quads.toArray(new RawMesh.Quad[0]));
    }

    public static Map<String, RawMesh> materials(final Identifier objId, final boolean flipV,
                                                 final float[] scale, final float[] rotation,
                                                 final float[] translation, final boolean[] mirror) {
        final Map<String, RawMesh> cached = MATERIAL_CACHE.get(objId);
        if (cached != null) {
            return cached;
        }
        final Map<String, RawMesh> result = new LinkedHashMap<>();
        final String path = "/assets/" + objId.getNamespace() + "/" + objId.getPath();
        try (InputStream in = RawObjParser.class.getResourceAsStream(path)) {
            if (in == null) {
                LteLog.LOGGER.warn("[lte] obj materials: {} is missing from the classpath", path);
                return result;
            }
            final String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            final String dir = directoryOf(objId.getPath());
            final Map<String, String> maps = mtlTextures(text, objId.getNamespace(), dir);
            final Geometry geometry = read(text, true, flipV);
            final float[][] verts = place(geometry.positions, scale, rotation, translation, mirror);
            final Map<String, List<RawMesh.Quad>> byMaterial = new LinkedHashMap<>();
            for (final Face face : geometry.faces) {
                emit(face, verts, geometry.texCoords,
                        byMaterial.computeIfAbsent(face.material() == null ? "" : face.material(),
                                key -> new ArrayList<>()));
            }
            for (final Map.Entry<String, List<RawMesh.Quad>> entry : byMaterial.entrySet()) {
                final String png = maps.get(entry.getKey());
                if (png == null) {
                    LteLog.LOGGER.warn("[lte] obj materials: {}/{} has no map_Kd in the mtl, skipped",
                            objId, entry.getKey());
                    continue;
                }
                result.put(entry.getKey(), new RawMesh(
                        new Identifier(objId.getNamespace(), "textures/" + dir + png),
                        entry.getValue().toArray(new RawMesh.Quad[0])));
            }
            MATERIAL_CACHE.put(objId, result);
            LteLog.LOGGER.info("[lte] obj materials: loaded {} ({} materials, {} quads)", objId,
                    result.size(), result.values().stream().mapToInt(RawMesh::quadCount).sum());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] obj materials: could not load {} ({})", path, t.toString());
        }
        return result;
    }

    public static List<GroupRun> groupRuns(final RawMesh mesh) {
        final List<GroupRun> runs = new ArrayList<>();
        if (mesh == null || mesh.quads().length == 0) {
            return runs;
        }
        String name = null;
        int paragraph = Integer.MIN_VALUE;
        final List<RawMesh.Quad> quads = new ArrayList<>();
        for (final RawMesh.Quad quad : mesh.quads()) {
            final String group = quad.group() == null ? "" : quad.group();
            if (name == null) {
                name = group;
                paragraph = quad.paragraph();
            } else if (!name.equals(group) || paragraph != quad.paragraph()) {
                runs.add(new GroupRun(name, quads.toArray(new RawMesh.Quad[0])));
                quads.clear();
                name = group;
                paragraph = quad.paragraph();
            }
            quads.add(quad);
        }
        runs.add(new GroupRun(name, quads.toArray(new RawMesh.Quad[0])));
        return runs;
    }

    public static RawMesh select(final RawMesh mesh, final Predicate<String> keep) {
        if (mesh == null) {
            return null;
        }
        final List<RawMesh.Quad> kept = new ArrayList<>();
        for (final RawMesh.Quad quad : mesh.quads()) {
            if (keep.test(quad.group() == null ? "" : quad.group())) {
                kept.add(quad);
            }
        }
        return new RawMesh(mesh.texture(), kept.toArray(new RawMesh.Quad[0]));
    }

    public record GroupRun(String name, RawMesh.Quad[] quads) {
    }

    static String directoryOf(final String path) {
        final int slash = path.lastIndexOf('/');
        return slash < 0 ? "" : path.substring(0, slash + 1);
    }

    static Map<String, String> mtlTextures(final String objText, final String namespace, final String dir) {
        final Map<String, String> maps = new LinkedHashMap<>();
        String mtlName = null;
        for (final String rawLine : objText.split("\n")) {
            final String line = rawLine.strip();
            if (line.startsWith("mtllib ")) {
                mtlName = line.substring("mtllib ".length()).strip();
                break;
            }
        }
        if (mtlName == null || mtlName.isEmpty()) {
            return maps;
        }
        final String path = "/assets/" + namespace + "/" + dir + mtlName;
        try (InputStream in = RawObjParser.class.getResourceAsStream(path)) {
            if (in == null) {
                LteLog.LOGGER.warn("[lte] obj materials: mtl {} is missing from the classpath", path);
                return maps;
            }
            String material = null;
            for (final String rawLine : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                final String line = rawLine.strip();
                if (line.startsWith("newmtl ")) {
                    material = line.substring("newmtl ".length()).strip();
                } else if (line.startsWith("map_Kd ") && material != null) {
                    maps.put(material, line.substring("map_Kd ".length()).strip());
                }
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] obj materials: could not read {} ({})", path, t.toString());
        }
        return maps;
    }

    public static double[] bounds(final String text, final float[] scale, final float[] rotation,
                                  final float[] translation, final boolean[] mirror) {
        final Geometry geometry = read(text, false, false);
        final float[][] verts = place(geometry.positions, scale, rotation, translation, mirror);
        if (verts.length == 0) {
            return new double[6];
        }
        final double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
                -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (final float[] v : verts) {
            for (int axis = 0; axis < 3; axis++) {
                box[axis] = Math.min(box[axis], v[axis]);
                box[axis + 3] = Math.max(box[axis + 3], v[axis]);
            }
        }
        return box;
    }

    public static float[][] place(final List<float[]> positions, final float[] scale, final float[] rotation,
                                  final float[] translation, final boolean[] mirror) {
        final float[] s = scale == null ? new float[] {1, 1, 1} : scale;
        final float[] a = rotation == null ? new float[] {0, 0, 0} : rotation;
        final float[] t = translation == null ? new float[] {0, 0, 0} : translation;
        final boolean[] m = mirror == null ? new boolean[] {false, false, false} : mirror;
        final boolean rotated = a[0] != 0.0F || a[1] != 0.0F || a[2] != 0.0F;

        final float[][] out = new float[positions.size()][];
        for (int i = 0; i < out.length; i++) {
            final float[] v = positions.get(i);
            final float[] p = {v[0] * s[0] * (m[0] ? -1.0F : 1.0F),
                    v[1] * s[1] * (m[1] ? -1.0F : 1.0F),
                    v[2] * s[2] * (m[2] ? -1.0F : 1.0F)};
            if (rotated) {
                rotate(p, a);
            }
            p[0] += t[0];
            p[1] += t[1];
            p[2] += t[2];
            out[i] = p;
        }

        for (final float[] p : out) {
            p[0] = p[0] * UNITS_PER_BLOCK + HALF_BLOCK;
            p[1] = p[1] * UNITS_PER_BLOCK;
            p[2] = p[2] * UNITS_PER_BLOCK + HALF_BLOCK;
        }
        return out;
    }

    public static final int FOOTPRINT_SIZE = 16;

    private static final double FOOTPRINT_SAMPLE = 0.4D;

    public static int[] footprint(final String text, final float[] scale, final float[] rotation,
                                  final float[] translation, final boolean[] mirror) {
        final Geometry geometry = read(text, true, false);
        final float[][] verts = place(geometry.positions, scale, rotation, translation, mirror);
        final int[] grid = new int[FOOTPRINT_SIZE * FOOTPRINT_SIZE];
        for (final Face face : geometry.faces) {
            final int n = face.vertex.length;
            for (int i = 1; i + 1 < n; i++) {
                sample(verts[face.vertex[0]], verts[face.vertex[i]], verts[face.vertex[i + 1]], grid);
            }
        }
        return grid;
    }

    private static void sample(final float[] p0, final float[] p1, final float[] p2, final int[] grid) {
        final double edge = Math.max(Math.max(span(p0, p1), span(p1, p2)), span(p0, p2));
        final int steps = (int) Math.max(3.0D, Math.min(48.0D, Math.ceil(edge / FOOTPRINT_SAMPLE)));
        for (int a = 0; a <= steps; a++) {
            for (int b = 0; a + b <= steps; b++) {
                final double wa = (double) a / steps;
                final double wb = (double) b / steps;
                final double wc = 1.0D - wa - wb;
                final double x = p0[0] * wa + p1[0] * wb + p2[0] * wc;
                final double z = p0[2] * wa + p1[2] * wb + p2[2] * wc;
                if (x < 0.0D || z < 0.0D || x >= FOOTPRINT_SIZE || z >= FOOTPRINT_SIZE) {
                    continue;
                }
                grid[((int) z) * FOOTPRINT_SIZE + (int) x] = 1;
            }
        }
    }

    private static double span(final float[] a, final float[] b) {
        final double dx = a[0] - b[0];
        final double dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dz * dz);
    }

    static void rotate(final float[] p, final float[] angles) {
        float x = p[0];
        float y = p[1];
        float z = p[2];
        if (angles[0] != 0.0F) {
            final double r = Math.toRadians(angles[0]);
            final float c = (float) Math.cos(r);
            final float s = (float) Math.sin(r);
            final float ny = y * c - z * s;
            final float nz = y * s + z * c;
            y = ny;
            z = nz;
        }
        if (angles[1] != 0.0F) {
            final double r = Math.toRadians(angles[1]);
            final float c = (float) Math.cos(r);
            final float s = (float) Math.sin(r);
            final float nx = x * c + z * s;
            final float nz = -x * s + z * c;
            x = nx;
            z = nz;
        }
        if (angles[2] != 0.0F) {
            final double r = Math.toRadians(angles[2]);
            final float c = (float) Math.cos(r);
            final float s = (float) Math.sin(r);
            final float nx = x * c - y * s;
            final float ny = x * s + y * c;
            x = nx;
            y = ny;
        }
        p[0] = x;
        p[1] = y;
        p[2] = z;
    }

    private record Face(int[] vertex, int[] texCoord, String group, int paragraph, String material) {
    }

    private static void emit(final Face face, final float[][] positions, final List<float[]> texCoords,
                             final List<RawMesh.Quad> out) {
        final int n = face.vertex.length;
        if (n < 3) {
            return;
        }
        if (n == 4) {
            emitCorners(face, positions, texCoords, out, 0, 1, 2, 3, 3);
            return;
        }

        for (int i = 1; i + 1 < n; i++) {
            emitCorners(face, positions, texCoords, out, 0, i, i + 1, i + 1, i + 1);
        }
    }

    private static void emitCorners(final Face face, final float[][] positions, final List<float[]> texCoords,
                                    final List<RawMesh.Quad> out, final int a, final int b, final int c, final int d,
                                    final int uvD) {
        final float[][] pos = {
                positions[face.vertex[a]], positions[face.vertex[b]],
                positions[face.vertex[c]], positions[face.vertex[d]]};
        final float[][] uv = {
                texCoords.get(face.texCoord[a]), texCoords.get(face.texCoord[b]),
                texCoords.get(face.texCoord[c]), texCoords.get(face.texCoord[uvD])};

        final float[] normal = normalOf(pos[0], pos[1], pos[2]);
        if (normal == null) {
            return;
        }
        out.add(new RawMesh.Quad(pos, uv, normal, shadeOf(normal), false, face.group(), face.paragraph()));
    }

    private static float[] normalOf(final float[] p0, final float[] p1, final float[] p2) {
        final double ux = p1[0] - p0[0];
        final double uy = p1[1] - p0[1];
        final double uz = p1[2] - p0[2];
        final double vx = p2[0] - p0[0];
        final double vy = p2[1] - p0[1];
        final double vz = p2[2] - p0[2];
        final double nx = uy * vz - uz * vy;
        final double ny = uz * vx - ux * vz;
        final double nz = ux * vy - uy * vx;
        final double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0E-9D) {
            return null;
        }
        return new float[] {(float) (nx / len), (float) (ny / len), (float) (nz / len)};
    }

    private static float shadeOf(final float[] normal) {
        final float ax = Math.abs(normal[0]);
        final float ay = Math.abs(normal[1]);
        final float az = Math.abs(normal[2]);
        if (ay >= ax && ay >= az) {
            return normal[1] >= 0.0F ? 1.0F : 0.5F;
        }
        if (ax >= az) {
            return 0.6F;
        }
        return 0.8F;
    }

    private static final class Geometry {
        final List<float[]> positions = new ArrayList<>();
        final List<float[]> texCoords = new ArrayList<>();
        final List<Face> faces = new ArrayList<>();
    }

    private static Geometry read(final String text, final boolean withFaces, final boolean flipV) {
        final Geometry g = new Geometry();

        String group = "";
        int paragraph = 0;
        String material = "";
        for (final String rawLine : text.split("\n")) {
            final String line = rawLine.strip();
            if (line.isEmpty() || line.charAt(0) == '#') {
                continue;
            }
            final int space = indexOfWhitespace(line);
            final String keyword = space < 0 ? line : line.substring(0, space);
            if (space < 0) {
                continue;
            }
            final String rest = line.substring(space + 1).strip();
            switch (keyword) {
                case "v" -> g.positions.add(parseTriple(rest));
                case "vt" -> {
                    final float[] uv = parsePair(rest);
                    g.texCoords.add(new float[] {wrap(uv[0]), wrap(flipV ? 1.0F - uv[1] : uv[1])});
                }
                case "o", "g" -> {
                    group = rest;

                    paragraph++;
                }
                case "usemtl" -> material = rest;
                case "f" -> {
                    if (withFaces) {
                        final Face face = parseFace(rest, g, group, paragraph, material);
                        if (face != null) {
                            g.faces.add(face);
                        }
                    }
                }
                default -> {

                }
            }
        }
        return g;
    }

    private static int indexOfWhitespace(final String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isWhitespace(s.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private static float[] parseTriple(final String rest) {
        final String[] parts = rest.split("\\s+");
        return new float[] {Float.parseFloat(parts[0]), Float.parseFloat(parts[1]),
                parts.length > 2 ? Float.parseFloat(parts[2]) : 0.0F};
    }

    private static float[] parsePair(final String rest) {
        final String[] parts = rest.split("\\s+");
        return new float[] {Float.parseFloat(parts[0]), parts.length > 1 ? Float.parseFloat(parts[1]) : 0.0F};
    }

    private static float wrap(final float value) {
        final float wrapped = value - (float) Math.floor(value);

        return wrapped >= 1.0F ? 0.0F : wrapped;
    }

    private static Face parseFace(final String rest, final Geometry g, final String group,
                                 final int paragraph, final String material) {
        final String[] corners = rest.split("\\s+");
        final List<Integer> vi = new ArrayList<>(corners.length);
        final List<Integer> ti = new ArrayList<>(corners.length);
        for (final String corner : corners) {
            if (corner.isEmpty()) {
                continue;
            }
            final String[] parts = corner.split("/", -1);
            final int vertex = resolve(parts[0], g.positions.size());
            if (vertex < 0 || vertex >= g.positions.size()) {
                return null;
            }
            vi.add(vertex);

            int texCoord = g.texCoords.isEmpty() ? -1 : 0;
            if (parts.length > 1 && !parts[1].isEmpty()) {
                final int resolved = resolve(parts[1], g.texCoords.size());
                if (resolved >= 0 && resolved < g.texCoords.size()) {
                    texCoord = resolved;
                }
            }
            ti.add(texCoord);
        }
        if (vi.size() < 3) {
            return null;
        }
        return new Face(toArray(vi), toArray(ti), group, paragraph, material);
    }

    private static int resolve(final String token, final int count) {
        try {
            final int index = Integer.parseInt(token);
            return index < 0 ? count + index : index - 1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int[] toArray(final List<Integer> values) {
        final int[] out = new int[values.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = values.get(i);
        }
        return out;
    }
}
