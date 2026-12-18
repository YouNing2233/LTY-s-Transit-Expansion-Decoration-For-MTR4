
package dev.js.mtrheadlight.decor;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class RccPlatforms {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier TAB_ID = new Identifier(NAMESPACE, "rcc_platform");

    public static final Identifier PLATFORM_ID = new Identifier(NAMESPACE, "platform");

    public static final Identifier INDENTED_ID = new Identifier(NAMESPACE, "platform_indented");

    public static final Identifier QUARTZ_ID = new Identifier(NAMESPACE, "platform_type_quartz");

    private static RccPlatformBlock platform;
    private static RccPlatformBlock indented;
    private static RccPlatformBlock quartz;
    private static Item platformItem;
    private static Item indentedItem;
    private static Item quartzItem;
    private static boolean registered;

    private RccPlatforms() {
    }

    public static RccPlatformBlock platform() {
        return platform;
    }

    public static RccPlatformBlock indented() {
        return indented;
    }

    public static RccPlatformBlock quartz() {
        return quartz;
    }

    public static Block[] all() {
        if (platform == null || indented == null || quartz == null) {
            return new Block[0];
        }
        return new Block[]{platform, indented, quartz};
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        platform = registerBlock(PLATFORM_ID, false, MapColor.STONE_GRAY);
        indented = registerBlock(INDENTED_ID, true, MapColor.STONE_GRAY);
        quartz = registerBlock(QUARTZ_ID, false, MapColor.OFF_WHITE);

        platformItem = registerItem(PLATFORM_ID, platform);
        indentedItem = registerItem(INDENTED_ID, indented);
        quartzItem = registerItem(QUARTZ_ID, quartz);

        Registry.register(Registries.ITEM_GROUP, TAB_ID,
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.mtrlte.rcc_platform"))
                        .icon(() -> new ItemStack(platformItem))
                        .build());

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, TAB_ID))
                .register(entries -> {
                    entries.add(platformItem);
                    entries.add(indentedItem);
                    entries.add(quartzItem);
                });

        LteLog.LOGGER.info("[lte] rcc platforms: {} / {} / {} (tab {})",
                PLATFORM_ID, INDENTED_ID, QUARTZ_ID, TAB_ID);
    }

    private static RccPlatformBlock registerBlock(final Identifier id, final boolean isIndented,
                                                  final MapColor mapColor) {
        final RccPlatformBlock block = Registry.register(Registries.BLOCK, id,
                new RccPlatformBlock(AbstractBlock.Settings.create()
                        .mapColor(mapColor)
                        .requiresTool()
                        .strength(2.0F, 6.0F)
                        .sounds(BlockSoundGroup.STONE), isIndented));
        return block;
    }

    private static Item registerItem(final Identifier id, final Block block) {
        return Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
    }

    public static ItemGroup tab() {
        return Registries.ITEM_GROUP.get(TAB_ID);
    }
}
