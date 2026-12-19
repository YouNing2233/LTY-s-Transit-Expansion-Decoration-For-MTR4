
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

public final class HkMosaicTiles {

    public static final String NAMESPACE = "mtrlte";
    public static final Identifier ID = new Identifier(NAMESPACE, "hk_mosaic_tile");

    private static boolean registered;

    private static MosaicTileBlock block;
    private static BlockEntityType<MosaicTileBlockEntity> entityType;

    private HkMosaicTiles() {
    }

    public static MosaicTileBlock block() {
        return block;
    }

    public static BlockEntityType<MosaicTileBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        block = RegistryCompat.register(Registries.BLOCK, ID, new MosaicTileBlock(settings()));
        final Item item = RegistryCompat.register(Registries.ITEM, ID, new BlockItem(block, new Item.Settings()));
        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, ID,
                BlockEntityType.Builder.create(MosaicTileBlockEntity::new, block).build(null));

        try {
            CreativeTabs.modify(RegionalTabs.MTR_HK_TAB_ID, entries -> entries.add(item));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic tile could not be added to the MTR HK tab", t);
        }

        MosaicNet.register();
        LteLog.LOGGER.info("[lte] hk mosaic tile: {} (384 tintable tiles)", ID);
    }

    private static AbstractBlock.Settings settings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.LIGHT_GRAY)
                .strength(1.5F, 6.0F)
                .sounds(BlockSoundGroup.STONE);
    }
}
