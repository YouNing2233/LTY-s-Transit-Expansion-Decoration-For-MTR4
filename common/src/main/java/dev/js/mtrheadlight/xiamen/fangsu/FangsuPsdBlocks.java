
package dev.js.mtrheadlight.xiamen.fangsu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawObjParser;
import dev.js.mtrheadlight.server.RegistrySelfCheck;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class FangsuPsdBlocks {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier ENTITY_ID = new Identifier(NAMESPACE, "fangsu_psd_door");

    public static final Identifier END_DOOR_ENTITY_ID = new Identifier(NAMESPACE, "fangsu_psd_end_door");

    public static final Identifier GLASS_ENTITY_ID = new Identifier(NAMESPACE, "fangsu_psd_glass");

    private static final List<FangsuPsdDef> DEFS = new ArrayList<>();

    private static final List<FangsuPsdGlassDef> GLASS_DEFS = new ArrayList<>();

    private static final Map<Identifier, Block> BLOCKS = new LinkedHashMap<>();

    private static final Map<Identifier, FangsuPsdGlassBlock> GLASS_BLOCKS = new LinkedHashMap<>();

    private static final Map<Identifier, Item> ITEMS = new LinkedHashMap<>();

    private static final Map<String, Map<String, List<RawMesh>>> MESHES = new ConcurrentHashMap<>();

    private static BlockEntityType<FangsuPsdDoorBlock.FangsuPsdDoorEntity> entityType;

    private static BlockEntityType<FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity> endDoorEntityType;

    private static BlockEntityType<FangsuPsdGlassBlock.FangsuPsdGlassEntity> glassEntityType;

    private static boolean registered;

    private FangsuPsdBlocks() {
    }

    public static BlockEntityType<FangsuPsdDoorBlock.FangsuPsdDoorEntity> entityType() {
        return entityType;
    }

    public static BlockEntityType<FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity> endDoorEntityType() {
        return endDoorEntityType;
    }

    public static BlockEntityType<FangsuPsdGlassBlock.FangsuPsdGlassEntity> glassEntityType() {
        return glassEntityType;
    }

    public static List<FangsuPsdDef> defs() {
        return DEFS;
    }

    public static List<FangsuPsdGlassDef> glassDefs() {
        return GLASS_DEFS;
    }

    public static Item item(final FangsuPsdDef def) {
        return ITEMS.get(new Identifier(NAMESPACE, def.id()));
    }

    public static Item glassItem(final FangsuPsdGlassDef def) {
        return ITEMS.get(new Identifier(NAMESPACE, def.id()));
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        try {
            FangsuPsdSounds.register();
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the fangsu psd door sound - doors stay silent", t);
        }

        DEFS.clear();
        DEFS.addAll(FangsuPsdDef.load());

        final List<Block> autoBlocks = new ArrayList<>(4);
        final List<Block> manualBlocks = new ArrayList<>(10);
        for (final FangsuPsdDef def : DEFS) {

            try {
                final Identifier id = new Identifier(NAMESPACE, def.id());
                final Block block;
                final Item item;

                if (def.kind() == FangsuPsdDef.Kind.END_DOOR) {
                    final FangsuPsdEndDoorBlock endDoor = new FangsuPsdEndDoorBlock(def);
                    Registry.register(Registries.BLOCK, id, endDoor);
                    item = registerItem(id, endDoor);
                    endDoor.setItem(item);
                    manualBlocks.add(endDoor);
                    block = endDoor;
                } else {
                    final FangsuPsdDoorBlock autoDoor = new FangsuPsdDoorBlock(def);
                    Registry.register(Registries.BLOCK, id, autoDoor);
                    item = registerItem(id, autoDoor);
                    autoDoor.setItem(item);
                    autoBlocks.add(autoDoor);
                    block = autoDoor;
                }
                BLOCKS.put(id, block);
                ITEMS.put(id, item);
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] fangsu psd door {} failed to register - skipping it", def.id(), t);
                RegistrySelfCheck.purgePending("fangsu psd " + def.id());
            }
        }

        GLASS_DEFS.clear();
        GLASS_DEFS.addAll(FangsuPsdGlassDef.load());
        final List<Block> glassBlocks = new ArrayList<>(GLASS_DEFS.size());
        for (final FangsuPsdGlassDef def : GLASS_DEFS) {
            try {
                final Identifier id = new Identifier(NAMESPACE, def.id());
                final FangsuPsdGlassBlock block = new FangsuPsdGlassBlock(def);
                Registry.register(Registries.BLOCK, id, block);
                final Item item = registerItem(id, block);
                block.setItem(item);
                GLASS_BLOCKS.put(id, block);
                ITEMS.put(id, item);
                glassBlocks.add(block);
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] fangsu psd glass {} failed to register - skipping it", def.id(), t);
                RegistrySelfCheck.purgePending("fangsu psd glass " + def.id());
            }
        }

        if (autoBlocks.isEmpty() && manualBlocks.isEmpty()) {

            LteLog.LOGGER.warn("[lte] fangsu psd doors: no variant could be loaded, nothing registered");
            return;
        }

        if (!autoBlocks.isEmpty()) {
            entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, ENTITY_ID,
                    FabricBlockEntityTypeBuilder.create(FangsuPsdDoorBlock.FangsuPsdDoorEntity::new,
                            autoBlocks.toArray(new Block[0])).build());
        }
        if (!manualBlocks.isEmpty()) {
            endDoorEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, END_DOOR_ENTITY_ID,
                    FabricBlockEntityTypeBuilder.create(FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity::new,
                            manualBlocks.toArray(new Block[0])).build());
        }
        if (!glassBlocks.isEmpty()) {
            glassEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, GLASS_ENTITY_ID,
                    FabricBlockEntityTypeBuilder.create(FangsuPsdGlassBlock.FangsuPsdGlassEntity::new,
                            glassBlocks.toArray(new Block[0])).build());
        }

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                        XiamenObjects.GENERIC_DECOR_TAB_ID))
                .register(entries -> addDoorItems(entries, true));

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                .register(entries -> addDoorItems(entries, false));

        LteLog.LOGGER.info("[lte] fangsu psd doors: {} auto + {} manual doors + {} glass panels registered ({} / {} / {})",
                autoBlocks.size(), manualBlocks.size(), GLASS_DEFS.size(),
                ENTITY_ID, END_DOOR_ENTITY_ID, GLASS_ENTITY_ID);
    }

    private static Item registerItem(final Identifier id, final Block block) {
        return Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
    }

    private static boolean isGenericDoor(final FangsuPsdDef def) {
        return def.kind() == FangsuPsdDef.Kind.END_DOOR && !def.id().contains("brtduanmen");
    }

    private static void addDoorItems(final FabricItemGroupEntries entries,
                                     final boolean generic) {
        final List<Item> mine = new ArrayList<>(9);
        for (final FangsuPsdDef def : DEFS) {
            if (isGenericDoor(def) != generic) {
                continue;
            }
            final Item item = item(def);
            if (item != null) {
                mine.add(item);
            }
        }
        if (generic) {
            for (final Item item : mine) {
                entries.add(item);
            }
            return;
        }
        for (final FangsuPsdGlassDef def : GLASS_DEFS) {
            final Item item = glassItem(def);
            if (item != null) {
                mine.add(item);
            }
        }

        final List<ItemStack> stacks = entries.getDisplayStacks();
        int insertAt = stacks.size();
        for (int i = 0; i < stacks.size(); i++) {
            if (isNanputuo(stacks.get(i))) {
                insertAt = i;
                break;
            }
        }
        for (final Item item : mine) {
            stacks.add(insertAt++, new ItemStack(item));
        }
    }

    private static boolean isNanputuo(final ItemStack stack) {
        final Identifier id = Registries.ITEM.getId(stack.getItem());
        return XiamenObjects.NAMESPACE.equals(id.getNamespace())
                && id.getPath().startsWith("eyecandy_nanputuo_");
    }

    public static Map<String, List<RawMesh>> meshes(final FangsuPsdDef def) {
        return meshes(def.model(), def.flipV(), def.id());
    }

    public static Map<String, List<RawMesh>> meshes(final FangsuPsdGlassDef def) {
        return meshes(def.model(), def.flipV(), def.id());
    }

    private static Map<String, List<RawMesh>> meshes(final Identifier model, final boolean flipV,
                                                     final String cacheKey) {
        return MESHES.computeIfAbsent(cacheKey, id -> {
            final Map<String, Map<Identifier, List<RawMesh.Quad>>> byGroup = new LinkedHashMap<>();
            for (final RawMesh mesh : RawObjParser.materials(model, flipV,
                    null, null, null, null).values()) {
                final boolean bright = mesh.texture().getPath().endsWith("ltg.png");
                for (final RawMesh.Quad quad : mesh.quads()) {
                    final RawMesh.Quad stored = bright && !quad.fullBright()
                            ? new RawMesh.Quad(quad.pos(), quad.uv(), quad.normal(), quad.shade(), true,
                                    quad.group())
                            : quad;
                    byGroup.computeIfAbsent(quad.group() == null ? "" : quad.group(),
                                    key -> new LinkedHashMap<>())
                            .computeIfAbsent(mesh.texture(), key -> new ArrayList<>())
                            .add(stored);
                }
            }
            final Map<String, List<RawMesh>> out = new LinkedHashMap<>();
            byGroup.forEach((group, byTexture) -> {
                final List<RawMesh> list = new ArrayList<>(byTexture.size());
                byTexture.forEach((texture, quads) ->
                        list.add(new RawMesh(texture, quads.toArray(new RawMesh.Quad[0]))));
                out.put(group, list);
            });
            return out;
        });
    }
}
