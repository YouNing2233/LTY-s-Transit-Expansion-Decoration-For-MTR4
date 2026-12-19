
package dev.js.mtrheadlight.pole;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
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

public final class PoleBlocks {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier BOTTOM_ID = new Identifier(NAMESPACE, "amtr_pole_bottom");

    public static final Identifier MIDDLE_ID = new Identifier(NAMESPACE, "amtr_pole_middle");

    private static AmtrPoleBottomBlock bottom;
    private static Block middle;
    private static Item bottomItem;
    private static Item middleItem;
    private static BlockEntityType<AmtrPoleBottomBlockEntity> bottomEntityType;
    private static boolean registered;

    private PoleBlocks() {
    }

    public static AmtrPoleBottomBlock bottom() {
        return bottom;
    }

    public static Block middle() {
        return middle;
    }

    public static Item bottomItem() {
        return bottomItem;
    }

    public static Item middleItem() {
        return middleItem;
    }

    public static BlockEntityType<AmtrPoleBottomBlockEntity> bottomEntityType() {
        return bottomEntityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        bottom = RegistryCompat.register(Registries.BLOCK, BOTTOM_ID,
                new AmtrPoleBottomBlock(poleSettings()));
        middle = RegistryCompat.register(Registries.BLOCK, MIDDLE_ID, new Block(poleSettings()));

        bottomItem = RegistryCompat.register(Registries.ITEM, BOTTOM_ID,
                new AmtrPoleBottomItem(bottom, new Item.Settings()));
        middleItem = RegistryCompat.register(Registries.ITEM, MIDDLE_ID,
                new BlockItem(middle, new Item.Settings()));

        bottomEntityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, BOTTOM_ID,
                BlockEntityType.Builder.create(AmtrPoleBottomBlockEntity::new, bottom).build(null));

        PoleNet.register();

        try {
            CreativeTabs.modify(XiamenObjects.CORE_TAB_ID, entries -> {
                        entries.add(bottomItem);
                        entries.add(middleItem);
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] pole blocks could not be added to the generic decor tab", t);
        }

        LteLog.LOGGER.info("[lte] pole: {} / {}", BOTTOM_ID, MIDDLE_ID);
    }

    private static AbstractBlock.Settings poleSettings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.WHITE)
                .requiresTool()
                .strength(1.5F, 6.0F)
                .sounds(BlockSoundGroup.STONE);
    }
}
