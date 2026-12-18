
package dev.js.mtrheadlight.decor;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class DecorBlocks {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier MARBLE_FLOOR_ID = new Identifier(NAMESPACE, "marble_floor");

    public static final Identifier MARBLE_PLATFORM_ID = new Identifier(NAMESPACE, "marble_platform");

    private static Block marbleFloor;
    private static Item marbleFloorItem;
    private static MarblePlatformBlock marblePlatform;
    private static Item marblePlatformItem;
    private static boolean registered;

    private DecorBlocks() {
    }

    public static Block marbleFloor() {
        return marbleFloor;
    }

    public static Item marbleFloorItem() {
        return marbleFloorItem;
    }

    public static MarblePlatformBlock marblePlatform() {
        return marblePlatform;
    }

    public static Item marblePlatformItem() {
        return marblePlatformItem;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        marbleFloor = Registry.register(Registries.BLOCK, MARBLE_FLOOR_ID,
                new Block(stoneSettings()));
        marbleFloorItem = Registry.register(Registries.ITEM, MARBLE_FLOOR_ID,
                new BlockItem(marbleFloor, new Item.Settings()));

        marblePlatform = Registry.register(Registries.BLOCK, MARBLE_PLATFORM_ID,
                new MarblePlatformBlock(AbstractBlock.Settings.create()
                        .mapColor(MapColor.STONE_GRAY)
                        .requiresTool()
                        .strength(2.0F, 6.0F)
                        .sounds(BlockSoundGroup.STONE)));
        marblePlatformItem = Registry.register(Registries.ITEM, MARBLE_PLATFORM_ID,
                new BlockItem(marblePlatform, new Item.Settings()));

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                            XiamenObjects.GENERIC_DECOR_TAB_ID))
                    .register(entries -> {
                        entries.add(marbleFloorItem);
                        entries.add(marblePlatformItem);
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] marble blocks could not be added to the generic decor tab", t);
        }

        LteLog.LOGGER.info("[lte] decor: {} / {}", MARBLE_FLOOR_ID, MARBLE_PLATFORM_ID);
    }

    private static AbstractBlock.Settings stoneSettings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.STONE_GRAY)
                .requiresTool()
                .strength(1.5F, 6.0F)
                .sounds(BlockSoundGroup.STONE);
    }
}
