
package dev.js.mtrheadlight.xiamen.eyecandy;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawObjParser;
import dev.js.mtrheadlight.server.RegistrySelfCheck;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.shape.VoxelShape;

public final class EyecandyBlocks {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier ENTITY_ID = new Identifier(NAMESPACE, "eyecandy");

    private static final Set<String> CORNER_KEYS =
            new LinkedHashSet<>(List.of("msd_corner_railing", "msd_corner_railing_mirror",
                    "msd_corner_railing_2", "msd_corner_railing_2_mirror",
                    "xiamen_brt_railing_corner"));

    private static final Set<String> NO_COLLISION_KEYS = new LinkedHashSet<>(List.of("bridge_pier_20"));

    private static final Set<String> GENERIC_KEYS = new LinkedHashSet<>(List.of(
            "msd_corner_railing", "msd_corner_railing_mirror",
            "msd_corner_railing_2", "msd_corner_railing_2_mirror",
            "shared_bike", "shared_bike_luotianyi", "shared_bike_lezhengling",
            "shared_bike_lezhenglongya", "shared_bike_yanhe", "shared_bike_zhiyumoke",
            "shared_bike_moqingxian", "shared_bike_hatsunemiku",
            "bridge_pier_20", "stone_bollard",
            "xiamen_brt_fire_cabinet"));

    private static boolean isGeneric(final EyecandyEntry entry) {
        return GENERIC_KEYS.contains(entry.key());
    }

    private static final double NUDGE_UNITS = 2.5D;

    private static final double MIN_SIZE_UNITS = 1.0D;

    private static final int GAP_UNITS = 2;

    private static final int CLOSE_PASSES = 3;

    private static final List<EyecandyEntry> ENTRIES = new ArrayList<>();

    private static final Map<String, EyecandyBlock> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    private static final Set<String> WARNING_LIGHT_KEYS =
            new LinkedHashSet<>(List.of("xiamen_brt_psd_left", "xiamen_brt_psd_right"));

    private static final Map<String, RawMesh[]> LIGHT_MESHES = new ConcurrentHashMap<>();

    private static final Map<String, String> MODEL_TEXTS = new LinkedHashMap<>();

    private static BlockEntityType<EyecandyBlockEntity> entityType;
    private static boolean registered;

    private EyecandyBlocks() {
    }

    public static List<EyecandyEntry> entries() {
        return ENTRIES;
    }

    public static List<EyecandyBlock> blocks() {
        return new ArrayList<>(BLOCKS.values());
    }

    public static EyecandyBlock block(final String key) {
        return BLOCKS.get(key);
    }

    public static Item item(final String key) {
        return ITEMS.get(key);
    }

    public static BlockEntityType<EyecandyBlockEntity> entityType() {
        return entityType;
    }

    public static boolean isCorner(final String key) {
        return CORNER_KEYS.contains(key);
    }

    public static boolean hasNoCollision(final String key) {
        return NO_COLLISION_KEYS.contains(key);
    }

    public static double[] boxOf(final EyecandyEntry entry) {
        final String text = modelText(entry);
        if (text == null) {
            return new double[] {0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D};
        }
        final double[] units = RawObjParser.bounds(text, entry.scale(), entry.rotation(),
                entry.translation(), entry.mirror());
        final double[] box = new double[6];
        for (int axis = 0; axis < 3; axis++) {
            double min = units[axis] / 16.0D;
            double max = units[axis + 3] / 16.0D;

            if (min < 0.0D && min > -NUDGE_UNITS / 16.0D) {
                min = 0.0D;
            }
            if (max - min < MIN_SIZE_UNITS / 16.0D) {
                max = min + MIN_SIZE_UNITS / 16.0D;
            }
            box[axis] = min;
            box[axis + 3] = max;
        }
        return box;
    }

    public static List<double[]> boxesOf(final EyecandyEntry entry) {
        final List<double[]> out = new ArrayList<>();
        if (hasNoCollision(entry.key())) {

            out.add(new double[] {0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D});
            return out;
        }
        if (isCorner(entry.key())) {
            final String text = modelText(entry);
            if (text != null) {
                final int[] grid = RawObjParser.footprint(text, entry.scale(), entry.rotation(),
                        entry.translation(), entry.mirror());
                final double[] box = boxOf(entry);
                final List<double[]> corner = cornerBoxes(grid, Math.max(0.0D, box[1] * 16.0D),
                        Math.max(1.0D, box[4] * 16.0D));
                if (!corner.isEmpty()) {
                    out.addAll(corner);
                    return out;
                }
            }
            LteLog.LOGGER.warn("[lte] eyecandy {}: corner footprint is empty, falling back to an AABB",
                    entry.key());
        }
        final double[] box = boxOf(entry);
        out.add(new double[] {box[0] * 16.0D, box[1] * 16.0D, box[2] * 16.0D,
                box[3] * 16.0D, box[4] * 16.0D, box[5] * 16.0D});
        return out;
    }

    public static VoxelShape shapeOf(final EyecandyEntry entry) {
        final EyecandyBlock block = BLOCKS.get(entry.key());
        if (block != null) {
            return block.shape();
        }
        return EyecandyBlock.shapeOf(boxesOf(entry));
    }

    public static RawMesh mesh(final EyecandyEntry entry) {
        return RawObjParser.get(entry.modelId(), entry.texture(), entry.flipV(),
                entry.scale(), entry.rotation(), entry.translation(), entry.mirror());
    }

    public static boolean isWarningLight(final String key) {
        return WARNING_LIGHT_KEYS.contains(key);
    }

    public static RawMesh baseMesh(final EyecandyEntry entry) {
        if (!isWarningLight(entry.key())) {
            return mesh(entry);
        }
        return lightParts(entry)[0];
    }

    public static RawMesh lightMesh(final EyecandyEntry entry, final boolean lit) {
        if (!isWarningLight(entry.key())) {
            return null;
        }
        final RawMesh[] parts = lightParts(entry);
        return lit ? parts[2] : parts[1];
    }

    private static RawMesh[] lightParts(final EyecandyEntry entry) {
        final RawMesh[] cached = LIGHT_MESHES.get(entry.key());
        if (cached != null) {
            return cached;
        }
        final RawMesh full = mesh(entry);
        final RawMesh[] parts = splitLight(entry.key(), full);
        if (full != null) {
            LIGHT_MESHES.put(entry.key(), parts);
        }
        return parts;
    }

    static RawMesh[] splitLight(final String key, final RawMesh full) {
        if (full == null) {
            return new RawMesh[] {null, null, null};
        }
        final List<RawObjParser.GroupRun> lightRuns = new ArrayList<>();
        for (final RawObjParser.GroupRun run : RawObjParser.groupRuns(full)) {
            if (isLightGroup(run.name())) {
                lightRuns.add(run);
            }
        }
        final RawMesh base = RawObjParser.select(full, name -> !isLightGroup(name));
        final RawMesh empty = new RawMesh(full.texture(), new RawMesh.Quad[0]);
        if (lightRuns.isEmpty()) {
            LteLog.LOGGER.warn("[lte] eyecandy {}: the obj has no light group (o light / light2), "
                    + "the warning light is drawn as a static part of the body", key);
            return new RawMesh[] {base, empty, empty};
        }
        RawMesh off = null;
        RawMesh on = null;
        for (final RawObjParser.GroupRun run : lightRuns) {
            final RawMesh piece = new RawMesh(full.texture(), run.quads());
            if (isLitName(run.name())) {
                if (on == null) {
                    on = piece;
                }
            } else if (off == null) {
                off = piece;
            } else if (on == null) {

                on = piece;
            }
        }
        if (off == null) {

            off = empty;
        }
        if (on == null) {

            on = off;
            LteLog.LOGGER.warn("[lte] eyecandy {}: only one light group and no name hint "
                    + "(light2 / light_on), the warning light cannot blink", key);
        }
        LteLog.LOGGER.info("[lte] eyecandy {}: warning light split into base {} + off {} + on {} quad(s)",
                key, base.quadCount(), off.quadCount(), on.quadCount());
        return new RawMesh[] {base, off, on};
    }

    private static boolean isLightGroup(final String name) {
        return name != null && name.toLowerCase(java.util.Locale.ROOT).startsWith("light");
    }

    private static boolean isLitName(final String name) {
        if (name == null) {
            return false;
        }
        final String lower = name.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith("2") || lower.endsWith("on") || lower.contains("lit")
                || lower.contains("bright");
    }

    static List<double[]> cornerBoxes(final int[] grid, final double yMin, final double yMax) {
        final int size = RawObjParser.FOOTPRINT_SIZE;
        int[] filled = grid.clone();
        for (int pass = 0; pass < CLOSE_PASSES; pass++) {
            final int[] next = filled.clone();
            for (int z = 0; z < size; z++) {
                for (int x = 0; x < size; x++) {
                    if (filled[z * size + x] != 0) {
                        continue;
                    }
                    final boolean horizontal = at(filled, x - 1, z) && at(filled, x + 1, z);
                    final boolean vertical = at(filled, x, z - 1) && at(filled, x, z + 1);
                    if (horizontal || vertical) {
                        next[z * size + x] = 1;
                    }
                }
            }
            filled = next;
        }

        final List<List<int[]>> rows = new ArrayList<>(size);
        for (int z = 0; z < size; z++) {
            final List<int[]> runs = new ArrayList<>();
            int x = 0;
            while (x < size) {
                if (filled[z * size + x] == 0) {
                    x++;
                    continue;
                }
                int end = x;
                int scan = x;
                while (scan < size) {
                    if (filled[z * size + scan] != 0) {
                        end = scan;
                        scan++;
                        continue;
                    }
                    int look = scan;
                    while (look < size && look - scan < GAP_UNITS && filled[z * size + look] == 0) {
                        look++;
                    }
                    if (look < size && filled[z * size + look] != 0) {
                        scan = look;
                        continue;
                    }
                    break;
                }
                runs.add(new int[] {x, end + 1});
                x = end + 1;
            }
            rows.add(runs);
        }

        final List<double[]> out = new ArrayList<>();
        int z0 = 0;
        while (z0 < size) {
            if (rows.get(z0).isEmpty()) {
                z0++;
                continue;
            }
            int z1 = z0;
            while (z1 + 1 < size && sameRuns(rows.get(z1 + 1), rows.get(z0))) {
                z1++;
            }
            for (final int[] run : rows.get(z0)) {
                out.add(new double[] {run[0], yMin, z0, run[1], yMax, z1 + 1});
            }
            z0 = z1 + 1;
        }
        return out;
    }

    private static boolean at(final int[] grid, final int x, final int z) {
        final int size = RawObjParser.FOOTPRINT_SIZE;
        return x >= 0 && z >= 0 && x < size && z < size && grid[z * size + x] != 0;
    }

    private static boolean sameRuns(final List<int[]> a, final List<int[]> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i)[0] != b.get(i)[0] || a.get(i)[1] != b.get(i)[1]) {
                return false;
            }
        }
        return true;
    }

    private static String modelText(final EyecandyEntry entry) {
        final String cached = MODEL_TEXTS.get(entry.key());
        if (cached != null) {
            return cached.isEmpty() ? null : cached;
        }
        final String path = "/assets/" + entry.modelId().getNamespace() + "/" + entry.modelId().getPath();
        try (InputStream in = EyecandyBlocks.class.getResourceAsStream(path)) {
            if (in == null) {
                MODEL_TEXTS.put(entry.key(), "");
                LteLog.LOGGER.warn("[lte] eyecandy {}: {} is missing (collision box falls back to a full block)",
                        entry.key(), path);
                return null;
            }
            final String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            MODEL_TEXTS.put(entry.key(), text);
            return text;
        } catch (Throwable t) {
            MODEL_TEXTS.put(entry.key(), "");
            LteLog.LOGGER.warn("[lte] eyecandy {}: could not read {} ({})", entry.key(), path, t.toString());
            return null;
        }
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        for (final EyecandyEntry.Pack pack : EyecandyEntry.Pack.values()) {
            final List<EyecandyEntry> loaded = EyecandyEntry.loadAll(pack);
            if (loaded.isEmpty()) {
                LteLog.LOGGER.warn("[lte] eyecandy: {} is missing or empty, no {} decorations registered",
                        pack.descriptor(), pack.name().toLowerCase(java.util.Locale.ROOT));
                continue;
            }
            ENTRIES.addAll(loaded);
        }
        if (ENTRIES.isEmpty()) {
            return;
        }

        final List<Block> blocks = new ArrayList<>(ENTRIES.size());
        for (final EyecandyEntry entry : ENTRIES) {

            try {
                final List<double[]> boxes = boxesOf(entry);
                final EyecandyBlock block = new EyecandyBlock(AbstractBlock.Settings.create()
                        .mapColor(MapColor.GRAY)
                        .strength(0.8F)
                        .sounds(BlockSoundGroup.STONE)
                        .nonOpaque(), entry, boxes, !hasNoCollision(entry.key()));
                Registry.register(Registries.BLOCK, entry.blockId(), block);

                final Item item = Registry.register(Registries.ITEM, entry.blockId(),
                        new BlockItem(block, new Item.Settings()));
                blocks.add(block);
                BLOCKS.put(entry.key(), block);
                ITEMS.put(entry.key(), item);
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] eyecandy {} failed to register - skipping it", entry.blockId(), t);
                RegistrySelfCheck.purgePending("eyecandy " + entry.key());
            }
        }

        entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, ENTITY_ID,
                FabricBlockEntityTypeBuilder.create(EyecandyBlockEntity::new, blocks.toArray(new Block[0])).build());

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                        XiamenObjects.GENERIC_DECOR_TAB_ID))
                .register(entries -> addAllWhere(entries, EyecandyEntry.Pack.XIAMEN, true));

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                .register(entries -> {
                    addAllWhere(entries, EyecandyEntry.Pack.XIAMEN, false);
                    addAll(entries, EyecandyEntry.Pack.NANPUTUO);
                });

        for (final EyecandyEntry entry : ENTRIES) {
            final List<double[]> boxes = boxesOf(entry);
            final double[] box = boxOf(entry);
            LteLog.LOGGER.info("[lte] eyecandy {} ({}) {} box(es), aabb {}x{}x{} at [{}, {}, {}]{}",
                    entry.blockId(), entry.displayName(), boxes.size(),
                    round(box[3] - box[0]), round(box[4] - box[1]), round(box[5] - box[2]),
                    round(box[0]), round(box[1]), round(box[2]),
                    hasNoCollision(entry.key()) ? " (outline only)" : isCorner(entry.key()) ? " (corner)" : "");
        }
        LteLog.LOGGER.info("[lte] eyecandy: {} decorations registered ({} xiamen + {} nanputuo into {}, {} into {})",
                ENTRIES.size(),
                countWhere(EyecandyEntry.Pack.XIAMEN, false), countWhere(EyecandyEntry.Pack.NANPUTUO, false),
                XiamenObjects.CORE_TAB_ID,
                countWhere(EyecandyEntry.Pack.XIAMEN, true), XiamenObjects.GENERIC_DECOR_TAB_ID);
    }

    public static ItemGroup tab(final Identifier id) {
        return Registries.ITEM_GROUP.get(id);
    }

    private static void addAll(final ItemGroup.Entries entries, final EyecandyEntry.Pack pack) {
        for (final EyecandyEntry entry : ENTRIES) {
            if (entry.pack() != pack) {
                continue;
            }
            final Item item = ITEMS.get(entry.key());
            if (item != null) {
                entries.add(item);
            }
        }
    }

    private static void addAllWhere(final ItemGroup.Entries entries, final EyecandyEntry.Pack pack,
                                    final boolean generic) {
        for (final EyecandyEntry entry : ENTRIES) {
            if (entry.pack() != pack || isGeneric(entry) != generic) {
                continue;
            }
            final Item item = ITEMS.get(entry.key());
            if (item != null) {
                entries.add(item);
            }
        }
    }

    private static int countWhere(final EyecandyEntry.Pack pack, final boolean generic) {
        int count = 0;
        for (final EyecandyEntry entry : ENTRIES) {
            if (entry.pack() == pack && isGeneric(entry) == generic) {
                count++;
            }
        }
        return count;
    }

    private static double round(final double value) {
        return Math.round(value * 1000.0D) / 1000.0D;
    }
}
