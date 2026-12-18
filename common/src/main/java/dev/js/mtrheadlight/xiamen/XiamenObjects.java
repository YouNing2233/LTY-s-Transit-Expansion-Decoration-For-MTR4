
package dev.js.mtrheadlight.xiamen;

import java.util.EnumMap;
import java.util.Map;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.TabIcons;
import dev.js.mtrheadlight.server.RegistrySelfCheck;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class XiamenObjects {

    public static final String NAMESPACE = "mtrlte";

    private static final String PSD_DOOR = "psd_door_";
    private static final String PSD_GLASS = "psd_glass_";
    private static final String PSD_END = "psd_end_";
    private static final String PSD_TOP = "psd_top_";
    private static final String APG_DOOR = "apg_door_";
    private static final String APG_GLASS = "apg_glass_";
    private static final String APG_END = "apg_end_";

    public static final Identifier LOGO_ID = new Identifier(NAMESPACE, "xiamen_logo");

    public static final Identifier PSD_DOOR_BE_ID = new Identifier(NAMESPACE, PSD_DOOR);
    public static final Identifier PSD_TOP_BE_ID = new Identifier(NAMESPACE, PSD_TOP);
    public static final Identifier APG_DOOR_BE_ID = new Identifier(NAMESPACE, APG_DOOR);
    public static final Identifier APG_GLASS_BE_ID = new Identifier(NAMESPACE, APG_GLASS);

    public static final Identifier CORE_TAB_ID = new Identifier(NAMESPACE, "core");

    public static final Identifier GENERIC_DECOR_TAB_ID = new Identifier(NAMESPACE, "generic_decor");

    public static final Identifier PLAIN_APG_GLASS_ID =
            new Identifier(NAMESPACE, "apg_glass_shenzhen_plain");

    public static final class LineSet {

        public final XiamenLine line;
        public final Identifier doorId;
        public final Identifier glassId;
        public final Identifier endId;
        public final Identifier topId;
        public final Identifier apgDoorId;
        public final Identifier apgGlassId;
        public final Identifier apgEndId;

        public XiamenPsdBlocks.Door door;
        public XiamenPsdBlocks.Glass glass;
        public XiamenPsdBlocks.GlassEnd end;
        public XiamenPsdBlocks.Top top;
        public XiamenPsdBlocks.ApgDoor apgDoor;
        public XiamenPsdBlocks.ApgGlass apgGlass;
        public XiamenPsdBlocks.ApgEnd apgEnd;

        public Item doorItem;
        public Item glassItem;
        public Item endItem;
        public Item apgDoorItem;
        public Item apgGlassItem;
        public Item apgEndItem;

        private LineSet(final XiamenLine line) {
            this.line = line;
            this.doorId = new Identifier(NAMESPACE, line.id(PSD_DOOR));
            this.glassId = new Identifier(NAMESPACE, line.id(PSD_GLASS));
            this.endId = new Identifier(NAMESPACE, line.id(PSD_END));
            this.topId = new Identifier(NAMESPACE, line.id(PSD_TOP));
            this.apgDoorId = new Identifier(NAMESPACE, line.id(APG_DOOR));
            this.apgGlassId = new Identifier(NAMESPACE, line.id(APG_GLASS));
            this.apgEndId = new Identifier(NAMESPACE, line.id(APG_END));
        }

        public Block[] blocks() {
            return new Block[]{
                    this.door, this.glass, this.end, this.top,
                    this.apgDoor, this.apgGlass, this.apgEnd
            };
        }
    }

    private static final Map<XiamenLine, LineSet> SETS = new EnumMap<>(XiamenLine.class);

    static {
        for (final XiamenLine line : XiamenLine.values()) {
            SETS.put(line, new LineSet(line));
        }
    }

    private static XiamenLogoBlock logo;

    private static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenPSDDoor> psdDoorEntityType;
    private static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenPSDTop> psdTopEntityType;
    private static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenAPGDoor> apgDoorEntityType;
    private static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenAPGGlass> apgGlassEntityType;

    private static XiamenPsdBlocks.ApgGlass plainApgGlass;
    private static Item plainApgGlassItem;
    private static boolean registered;

    private XiamenObjects() {
    }

    public static LineSet set(final XiamenLine line) {
        return SETS.get(line == null ? XiamenLine.L1 : line);
    }

    public static XiamenLine lineOf(final Block block) {
        return block instanceof XiamenPsdBlocks.LineAware aware ? aware.line() : XiamenLine.L1;
    }

    public static String textureVariantOf(final Block block) {
        return lineOf(block).textureVariant();
    }

    public static XiamenPsdBlocks.Door psdDoor() {
        return set(XiamenLine.L1).door;
    }

    public static XiamenPsdBlocks.Glass psdGlass() {
        return set(XiamenLine.L1).glass;
    }

    public static XiamenPsdBlocks.GlassEnd psdEnd() {
        return set(XiamenLine.L1).end;
    }

    public static XiamenPsdBlocks.Top psdTop() {
        return set(XiamenLine.L1).top;
    }

    public static XiamenPsdBlocks.ApgDoor apgDoor() {
        return set(XiamenLine.L1).apgDoor;
    }

    public static XiamenPsdBlocks.ApgGlass apgGlass() {
        return set(XiamenLine.L1).apgGlass;
    }

    public static XiamenPsdBlocks.ApgEnd apgEnd() {
        return set(XiamenLine.L1).apgEnd;
    }

    public static Item psdDoorItem() {
        return set(XiamenLine.L1).doorItem;
    }

    public static Item psdGlassItem() {
        return set(XiamenLine.L1).glassItem;
    }

    public static Item psdEndItem() {
        return set(XiamenLine.L1).endItem;
    }

    public static Item apgDoorItem() {
        return set(XiamenLine.L1).apgDoorItem;
    }

    public static Item apgGlassItem() {
        return set(XiamenLine.L1).apgGlassItem;
    }

    public static Item apgEndItem() {
        return set(XiamenLine.L1).apgEndItem;
    }

    public static XiamenLogoBlock logo() {
        return logo;
    }

    public static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenPSDDoor> psdDoorEntityType() {
        return psdDoorEntityType;
    }

    public static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenPSDTop> psdTopEntityType() {
        return psdTopEntityType;
    }

    public static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenAPGDoor> apgDoorEntityType() {
        return apgDoorEntityType;
    }

    public static BlockEntityType<XiamenPsdBlocks.TileEntityXiamenAPGGlass> apgGlassEntityType() {
        return apgGlassEntityType;
    }

    public static XiamenPsdBlocks.ApgGlass plainApgGlass() {
        return plainApgGlass;
    }

    public static Item plainApgGlassItem() {
        return plainApgGlassItem;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        for (final XiamenLine line : XiamenLine.values()) {

            try {
                register(line);
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] xiamen {} psd set failed to register - skipping that line", line, t);
                RegistrySelfCheck.purgePending("xiamen " + line);
            }
        }
        logo = registerLogo(LOGO_ID);
        registerShenzhenPlainGlass();

        psdDoorEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, PSD_DOOR_BE_ID,
                FabricBlockEntityTypeBuilder.create(XiamenPsdBlocks.TileEntityXiamenPSDDoor::new,
                        blocksOf(s -> s.door)).build());
        psdTopEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, PSD_TOP_BE_ID,
                FabricBlockEntityTypeBuilder.create(XiamenPsdBlocks.TileEntityXiamenPSDTop::new,
                        blocksOf(s -> s.top)).build());
        apgDoorEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, APG_DOOR_BE_ID,
                FabricBlockEntityTypeBuilder.create(XiamenPsdBlocks.TileEntityXiamenAPGDoor::new,
                        blocksOf(s -> s.apgDoor)).build());
        apgGlassEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, APG_GLASS_BE_ID,
                FabricBlockEntityTypeBuilder.create(XiamenPsdBlocks.TileEntityXiamenAPGGlass::new,
                        apgGlassBlocks()).build());

        TabIcons.register();

        Registry.register(Registries.ITEM_GROUP, CORE_TAB_ID,
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.mtrlte.core"))
                        .icon(() -> new ItemStack(TabIcons.core()))
                        .build());

        Registry.register(Registries.ITEM_GROUP, GENERIC_DECOR_TAB_ID,
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.mtrlte.generic_decor"))
                        .icon(() -> new ItemStack(Registries.ITEM.get(
                                new Identifier(NAMESPACE, "eyecandy_shared_bike_luotianyi"))))
                        .build());

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, CORE_TAB_ID))
                .register(entries -> {
                    entries.add(logo);
                    for (final XiamenLine line : XiamenLine.values()) {
                        if (!"xiamen".equals(line.brand)) {
                            continue;
                        }
                        addSet(entries, set(line));
                    }
                });

        try {
            ItemGroupEvents.modifyEntriesEvent(net.minecraft.registry.RegistryKey.of(
                            net.minecraft.registry.RegistryKeys.ITEM_GROUP,
                            dev.js.mtrheadlight.region.RegionalTabs.SHENZHEN_TAB_ID))
                    .register(entries -> addSet(entries, set(XiamenLine.SZ)));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] shenzhen psd: could not add to the Shenzhen tab", t);
        }

        for (final XiamenLine line : XiamenLine.values()) {
            final LineSet set = set(line);
            LteLog.LOGGER.info("[lte] xiamen {} psd: {} / {} / {} / {} | apg: {} / {} / {}",
                    line, set.doorId, set.glassId, set.endId, set.topId,
                    set.apgDoorId, set.apgGlassId, set.apgEndId);
        }
    }

    private static void addSet(final net.minecraft.item.ItemGroup.Entries entries,
                               final LineSet set) {
        entries.add(set.door);
        entries.add(set.glass);
        entries.add(set.end);
        entries.add(set.apgDoor);
        entries.add(set.apgGlass);

        if (set.line == XiamenLine.SZ && plainApgGlass != null) {
            entries.add(plainApgGlass);
        }
        entries.add(set.apgEnd);
    }

    private static void registerShenzhenPlainGlass() {
        try {

            plainApgGlass = new XiamenPsdBlocks.ApgGlass(XiamenLine.SZ, true);
            Registry.register(Registries.BLOCK, PLAIN_APG_GLASS_ID, plainApgGlass);
            plainApgGlassItem = Registry.register(Registries.ITEM, PLAIN_APG_GLASS_ID,
                    new PsdAPGItem(plainApgGlass, PsdAPGItem.Kind.APG_GLASS, new Item.Settings()));
            LteLog.LOGGER.info("[lte] shenzhen plain apg glass: {}", PLAIN_APG_GLASS_ID);
        } catch (final Throwable t) {
            plainApgGlass = null;
            plainApgGlassItem = null;
            RegistrySelfCheck.purgePending("shenzhen plain apg glass");
            LteLog.LOGGER.error("[lte] shenzhen plain apg glass failed to register - skipping", t);
        }
    }

    private static Block[] apgGlassBlocks() {
        final Block[] normal = blocksOf(s -> s.apgGlass);
        if (plainApgGlass == null) {
            return normal;
        }
        final Block[] all = java.util.Arrays.copyOf(normal, normal.length + 1);
        all[normal.length] = plainApgGlass;
        return all;
    }

    private static Block[] blocksOf(final java.util.function.Function<LineSet, Block> pick) {
        final XiamenLine[] lines = XiamenLine.values();
        final Block[] blocks = new Block[lines.length];
        for (int i = 0; i < lines.length; i++) {
            blocks[i] = pick.apply(set(lines[i]));
        }
        return blocks;
    }

    private static void register(final XiamenLine line) {
        final LineSet set = set(line);

        set.door = new XiamenPsdBlocks.Door(line);
        Registry.register(Registries.BLOCK, set.doorId, set.door);
        set.doorItem = Registry.register(Registries.ITEM, set.doorId,
                new PsdAPGItem(set.door, PsdAPGItem.Kind.DOOR, new Item.Settings()));

        set.glass = new XiamenPsdBlocks.Glass(line);
        Registry.register(Registries.BLOCK, set.glassId, set.glass);
        set.glassItem = Registry.register(Registries.ITEM, set.glassId,
                new PsdAPGItem(set.glass, PsdAPGItem.Kind.GLASS, new Item.Settings()));

        set.end = new XiamenPsdBlocks.GlassEnd(line);
        Registry.register(Registries.BLOCK, set.endId, set.end);
        set.endItem = Registry.register(Registries.ITEM, set.endId,
                new PsdAPGItem(set.end, PsdAPGItem.Kind.END, new Item.Settings()));

        set.top = new XiamenPsdBlocks.Top(line);
        Registry.register(Registries.BLOCK, set.topId, set.top);

        set.apgDoor = new XiamenPsdBlocks.ApgDoor(line);
        Registry.register(Registries.BLOCK, set.apgDoorId, set.apgDoor);
        set.apgDoorItem = Registry.register(Registries.ITEM, set.apgDoorId,
                new PsdAPGItem(set.apgDoor, PsdAPGItem.Kind.APG_DOOR, new Item.Settings()));

        set.apgGlass = new XiamenPsdBlocks.ApgGlass(line);
        Registry.register(Registries.BLOCK, set.apgGlassId, set.apgGlass);
        set.apgGlassItem = Registry.register(Registries.ITEM, set.apgGlassId,
                new PsdAPGItem(set.apgGlass, PsdAPGItem.Kind.APG_GLASS, new Item.Settings()));

        set.apgEnd = new XiamenPsdBlocks.ApgEnd(line);
        Registry.register(Registries.BLOCK, set.apgEndId, set.apgEnd);
        set.apgEndItem = Registry.register(Registries.ITEM, set.apgEndId,
                new PsdAPGItem(set.apgEnd, PsdAPGItem.Kind.APG_END, new Item.Settings()));
    }

    private static XiamenLogoBlock registerLogo(Identifier id) {
        final XiamenLogoBlock block = new XiamenLogoBlock(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .requiresTool()
                .hardness(2.0F)
                .luminance(state -> 10));
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new net.minecraft.item.BlockItem(block, new Item.Settings()));
        return block;
    }

    public static ItemGroup tab() {
        return Registries.ITEM_GROUP.get(CORE_TAB_ID);
    }
}
