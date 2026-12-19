
package dev.js.mtrheadlight.region.hk;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.region.RegionalTabs;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class HkDestinationLights {

    public static final String NAMESPACE = "mtrlte";
    public static final Identifier ID = new Identifier(NAMESPACE, "hk_destination_light");
    public static final Identifier FULL_ID = new Identifier(NAMESPACE, "hk_destination_light_full");

    private static boolean registered;

    private static HkDestinationLightBlock block;
    private static HkDestinationLightFullBlock fullBlock;
    private static Item item;
    private static BlockEntityType<HkDestinationLightBlockEntity> entityType;

    private HkDestinationLights() {
    }

    public static HkDestinationLightBlock block() {
        return block;
    }

    public static BlockEntityType<HkDestinationLightBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        block = RegistryCompat.register(Registries.BLOCK, ID, new HkDestinationLightBlock(settings()));
        item = RegistryCompat.register(Registries.ITEM, ID, new BlockItem(block, new Item.Settings()));
        fullBlock = RegistryCompat.register(Registries.BLOCK, FULL_ID,
                new HkDestinationLightFullBlock(settings()));
        final Item fullItem = RegistryCompat.register(Registries.ITEM, FULL_ID,
                new BlockItem(fullBlock, new Item.Settings()));

        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, ID,
                BlockEntityType.Builder.create(HkDestinationLightBlockEntity::new, block, fullBlock)
                        .build(null));

        try {
            CreativeTabs.modify(RegionalTabs.MTR_HK_TAB_ID, entries -> entries.add(item));
            CreativeTabs.modify(RegionalTabs.MTR_HK_TAB_ID, entries -> entries.add(fullItem));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] destination light could not be added to the MTR HK tab", t);
        }

        LteLog.LOGGER.info("[lte] hk destination light: {} + {} (strip / full block)", ID, FULL_ID);
    }

    private static AbstractBlock.Settings settings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.BLACK)
                .strength(1.0F, 3.0F)
                .nonOpaque()

                .luminance(state -> 9)
                .sounds(BlockSoundGroup.METAL);
    }
}
