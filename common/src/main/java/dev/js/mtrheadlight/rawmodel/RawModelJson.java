
package dev.js.mtrheadlight.rawmodel;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

public final class RawModelJson {

    public static final String DIRECTORY = "rawmodels/";

    private static final float UV_TO_UNIT = 1.0F / 16.0F;

    private static final Map<Identifier, RawMesh> CACHE = new ConcurrentHashMap<>();

    private static final Set<Identifier> FAILED = ConcurrentHashMap.newKeySet();

    private RawModelJson() {
    }

    public static Identifier id(final String name) {
        return new Identifier("mtrlte", DIRECTORY + name);
    }

    public static RawMesh get(final Identifier id) {
        final RawMesh cached = CACHE.get(id);
        if (cached != null) {
            return cached;
        }
        if (FAILED.contains(id)) {
            return null;
        }
        final String path = "/assets/" + id.getNamespace() + "/" + id.getPath() + ".json";
        try (InputStream in = RawModelJson.class.getResourceAsStream(path)) {
            if (in == null) {
                FAILED.add(id);
                LteLog.LOGGER.warn("[lte] rawmodel: {} is missing from the classpath", path);
                return null;
            }
            final RawMesh mesh = parse(id, new String(in.readAllBytes(), StandardCharsets.UTF_8));
            CACHE.put(id, mesh);
            LteLog.LOGGER.info("[lte] rawmodel: loaded {} ({} quads, texture {})",
                    id, mesh.quadCount(), mesh.texture());
            return mesh;
        } catch (Throwable t) {
            FAILED.add(id);
            LteLog.LOGGER.warn("[lte] rawmodel: could not load {} ({})", path, t.toString());
            return null;
        }
    }

    public static float[] bounds(final Identifier id) {
        final RawMesh mesh = get(id);
        if (mesh == null || mesh.quadCount() == 0) {
            return null;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        for (final RawMesh.Quad quad : mesh.quads()) {
            for (final float[] p : quad.pos()) {
                minX = Math.min(minX, p[0]);
                minY = Math.min(minY, p[1]);
                minZ = Math.min(minZ, p[2]);
                maxX = Math.max(maxX, p[0]);
                maxY = Math.max(maxY, p[1]);
                maxZ = Math.max(maxZ, p[2]);
            }
        }
        return new float[] {minX, minY, minZ, maxX, maxY, maxZ};
    }

    public static RawMesh parse(final Identifier id, final String json) {
        final JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        final JsonObject textures = root.has("textures") ? root.getAsJsonObject("textures") : new JsonObject();

        final Identifier texture = resolveTexture(id.getNamespace(), firstTextureName(textures));

        final List<RawMesh.Quad> quads = new ArrayList<>();
        final JsonArray array = root.has("elements") ? root.getAsJsonArray("elements") : new JsonArray();
        for (final JsonElement raw : array) {
            parseElement(raw.getAsJsonObject(), quads);
        }
        return new RawMesh(texture, quads.toArray(new RawMesh.Quad[0]));
    }

    private static String firstTextureName(final JsonObject textures) {
        String fallback = null;
        for (final Map.Entry<String, JsonElement> entry : textures.entrySet()) {
            final String name = entry.getValue().getAsString();
            if (!"particle".equals(entry.getKey())) {
                return name;
            }
            fallback = name;
        }
        return fallback;
    }

    private static Identifier resolveTexture(final String namespace, final String name) {
        if (name == null) {
            return new Identifier(namespace, "textures/block/missing.png");
        }
        String ns = namespace;
        String path = name;
        final int colon = name.indexOf(':');
        if (colon >= 0) {
            ns = name.substring(0, colon);
            path = name.substring(colon + 1);
        }
        if (!path.startsWith("textures/")) {
            path = "textures/block/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return new Identifier(ns, path);
    }

    private static void parseElement(final JsonObject raw, final List<RawMesh.Quad> out) {
        if (!raw.has("from") || !raw.has("to") || !raw.has("faces")) {
            return;
        }
        final float[] from = readTriple(raw.getAsJsonArray("from"));
        final float[] to = readTriple(raw.getAsJsonArray("to"));

        final float x1 = Math.min(from[0], to[0]);
        final float y1 = Math.min(from[1], to[1]);
        final float z1 = Math.min(from[2], to[2]);
        final float x2 = Math.max(from[0], to[0]);
        final float y2 = Math.max(from[1], to[1]);
        final float z2 = Math.max(from[2], to[2]);

        final float[] origin = new float[3];
        final float[] angles = new float[3];
        readRotation(raw.getAsJsonObject("rotation"), origin, angles);
        final boolean rotated = angles[0] != 0.0F || angles[1] != 0.0F || angles[2] != 0.0F;

        final boolean fullBright = raw.has("shade") && !raw.get("shade").getAsBoolean();

        final JsonObject faces = raw.getAsJsonObject("faces");
        for (final Direction face : Direction.values()) {
            final String key = face.getName();
            if (!faces.has(key)) {
                continue;
            }
            final JsonObject faceJson = faces.getAsJsonObject(key);
            final float[] uv = readQuad(faceJson.getAsJsonArray("uv"));

            final int faceRotation = readFaceRotation(faceJson);
            final RawMesh.Quad quad = buildQuad(face, x1, y1, z1, x2, y2, z2, uv, faceRotation,
                    origin, angles, rotated, fullBright);
            if (quad != null) {
                out.add(quad);
            }
        }
    }

    private static int readFaceRotation(final JsonObject faceJson) {
        if (!faceJson.has("rotation")) {
            return 0;
        }
        final float degrees = faceJson.get("rotation").getAsFloat();
        return ((Math.round(degrees / 90.0F) % 4) + 4) % 4;
    }

    private static void readRotation(final JsonObject rotation, final float[] origin, final float[] angles) {
        if (rotation == null) {
            return;
        }
        if (rotation.has("origin")) {
            final float[] o = readTriple(rotation.getAsJsonArray("origin"));
            origin[0] = o[0];
            origin[1] = o[1];
            origin[2] = o[2];
        }
        if (rotation.has("axis")) {

            final String axis = rotation.get("axis").getAsString();
            final float angle = rotation.has("angle") ? rotation.get("angle").getAsFloat() : 0.0F;
            switch (axis) {
                case "x" -> angles[0] = angle;
                case "y" -> angles[1] = angle;
                case "z" -> angles[2] = angle;
                default -> {
                }
            }
        } else {

            angles[0] = rotation.has("x") ? rotation.get("x").getAsFloat() : 0.0F;
            angles[1] = rotation.has("y") ? rotation.get("y").getAsFloat() : 0.0F;
            angles[2] = rotation.has("z") ? rotation.get("z").getAsFloat() : 0.0F;
        }
    }

    private static RawMesh.Quad buildQuad(final Direction face, final float x1, final float y1, final float z1,
                                          final float x2, final float y2, final float z2, final float[] uv,
                                          final int faceRotation, final float[] origin, final float[] angles,
                                          final boolean rotated, final boolean fullBright) {
        final float[] r = faceRight(face);
        final float[] d = faceDown(face);

        final float[] center = faceCenter(face, x1, y1, z1, x2, y2, z2);
        final float halfW = faceWidth(face, x1, y1, z1, x2, y2, z2) * 0.5F;
        final float halfH = faceHeight(face, x1, y1, z1, x2, y2, z2) * 0.5F;

        final float[][] pos = new float[4][3];
        final float[][] uvOut = new float[4][2];
        final float[][] corners = {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}};
        final float[] uus = {uv[0], uv[0], uv[2], uv[2]};
        final float[] vvs = {uv[1], uv[3], uv[3], uv[1]};

        final int quarter = faceRotation & 3;
        final float[] ru = new float[4];
        final float[] rv = new float[4];
        for (int i = 0; i < 4; i++) {
            ru[i] = uus[(i + quarter) & 3];
            rv[i] = vvs[(i + quarter) & 3];
        }

        for (int i = 0; i < 4; i++) {
            final float sx = corners[i][0];
            final float sy = corners[i][1];
            pos[i][0] = center[0] + sx * halfW * r[0] + sy * halfH * d[0];
            pos[i][1] = center[1] + sx * halfW * r[1] + sy * halfH * d[1];
            pos[i][2] = center[2] + sx * halfW * r[2] + sy * halfH * d[2];

            if (rotated) {
                rotate(pos[i], origin, angles);
            }

            uvOut[i][0] = ru[i] * UV_TO_UNIT;
            uvOut[i][1] = rv[i] * UV_TO_UNIT;
        }

        final float[] normal = {face.getOffsetX(), face.getOffsetY(), face.getOffsetZ()};
        if (rotated) {
            rotate(normal, new float[3], angles);
        }

        final float[] e1 = {pos[1][0] - pos[0][0], pos[1][1] - pos[0][1], pos[1][2] - pos[0][2]};
        final float[] e2 = {pos[2][0] - pos[0][0], pos[2][1] - pos[0][1], pos[2][2] - pos[0][2]};
        final double area = Math.sqrt(Math.pow(e1[1] * e2[2] - e1[2] * e2[1], 2)
                + Math.pow(e1[2] * e2[0] - e1[0] * e2[2], 2)
                + Math.pow(e1[0] * e2[1] - e1[1] * e2[0], 2));
        if (area < 1.0E-6D) {
            return null;
        }
        return new RawMesh.Quad(pos, uvOut, normal, shadeOf(face), fullBright);
    }

    public static float shadeOf(final Direction face) {
        return switch (face) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    static void rotate(final float[] p, final float[] origin, final float[] angles) {
        float x = p[0] - origin[0];
        float y = p[1] - origin[1];
        float z = p[2] - origin[2];

        if (angles[0] != 0.0F) {
            final double a = Math.toRadians(angles[0]);
            final float c = (float) Math.cos(a);
            final float s = (float) Math.sin(a);
            final float ny = y * c - z * s;
            final float nz = y * s + z * c;
            y = ny;
            z = nz;
        }
        if (angles[1] != 0.0F) {
            final double a = Math.toRadians(angles[1]);
            final float c = (float) Math.cos(a);
            final float s = (float) Math.sin(a);
            final float nx = x * c + z * s;
            final float nz = -x * s + z * c;
            x = nx;
            z = nz;
        }
        if (angles[2] != 0.0F) {
            final double a = Math.toRadians(angles[2]);
            final float c = (float) Math.cos(a);
            final float s = (float) Math.sin(a);
            final float nx = x * c - y * s;
            final float ny = x * s + y * c;
            x = nx;
            y = ny;
        }

        p[0] = x + origin[0];
        p[1] = y + origin[1];
        p[2] = z + origin[2];
    }

    private static float[] faceRight(final Direction face) {
        return switch (face) {
            case NORTH -> new float[] {-1, 0, 0};
            case SOUTH -> new float[] {1, 0, 0};
            case EAST -> new float[] {0, 0, -1};
            case WEST -> new float[] {0, 0, 1};
            case UP -> new float[] {1, 0, 0};
            case DOWN -> new float[] {1, 0, 0};
        };
    }

    private static float[] faceDown(final Direction face) {
        return switch (face) {
            case NORTH, SOUTH, EAST, WEST -> new float[] {0, -1, 0};
            case UP -> new float[] {0, 0, 1};
            case DOWN -> new float[] {0, 0, -1};
        };
    }

    private static float[] faceCenter(final Direction face, final float x1, final float y1, final float z1,
                                      final float x2, final float y2, final float z2) {
        final float mx = (x1 + x2) * 0.5F;
        final float my = (y1 + y2) * 0.5F;
        final float mz = (z1 + z2) * 0.5F;
        return switch (face) {
            case NORTH -> new float[] {mx, my, z1};
            case SOUTH -> new float[] {mx, my, z2};
            case EAST -> new float[] {x2, my, mz};
            case WEST -> new float[] {x1, my, mz};
            case UP -> new float[] {mx, y2, mz};
            case DOWN -> new float[] {mx, y1, mz};
        };
    }

    private static float faceWidth(final Direction face, final float x1, final float y1, final float z1,
                                   final float x2, final float y2, final float z2) {
        return switch (face) {
            case NORTH, SOUTH, UP, DOWN -> x2 - x1;
            case EAST, WEST -> z2 - z1;
        };
    }

    private static float faceHeight(final Direction face, final float x1, final float y1, final float z1,
                                    final float x2, final float y2, final float z2) {
        return switch (face) {
            case NORTH, SOUTH, EAST, WEST -> y2 - y1;
            case UP, DOWN -> z2 - z1;
        };
    }

    private static float[] readTriple(final JsonArray array) {
        return new float[] {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    private static float[] readQuad(final JsonArray array) {
        return new float[] {
                array.get(0).getAsFloat(), array.get(1).getAsFloat(),
                array.get(2).getAsFloat(), array.get(3).getAsFloat()};
    }
}
