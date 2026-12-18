
package dev.js.mtrheadlight.railing;

import java.util.ArrayList;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.server.RegistrySelfCheck;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class RailingWallBlocks {

    private static final Identifier GENERIC_DECOR_TAB_ID = new Identifier("mtrlte", "generic_decor");

    private record Variant(String id, String model, double[][] boxes) {
    }

    private static final List<Variant> VARIANTS = List.of(

            new Variant("railing_wall_flat", "railing_stair_flat_on_wall", boxes(
                    box(0, 18, 0, 3, 22, 16))),

            new Variant("railing_wall_start", "railing_stair_start_on_wall", boxes(
                    box(0, 18, -0.5, 3, 31, 16.5))),
            new Variant("railing_wall_start_mirror", "railing_stair_start_mirror_on_wall", boxes(
                    box(0, 18, -0.5, 3, 31, 16.5))),

            new Variant("railing_wall_stair", "railing_stair_on_wall", boxes(
                    box(0, 14, -0.5, 3, 31, 16.5))),
            new Variant("railing_wall_stair_mirror", "railing_stair_mirror_on_wall", boxes(
                    box(0, 14, -0.5, 3, 31, 16.5))),

            new Variant("railing_wall_end", "railing_stair_end_on_wall", boxes(
                    box(0, 14, -0.5, 3, 22, 16.5))),
            new Variant("railing_wall_end_mirror", "railing_stair_end_mirror_on_wall", boxes(
                    box(0, 14, -0.5, 3, 22, 16.5))),

            new Variant("railing_wall_corner", "railing_stair_corner_on_wall", boxes(
                    box(0, 19, 13, 3, 22, 16))),
            new Variant("railing_wall_corner_mirror", "railing_stair_corner_mirror_on_wall", boxes(
                    box(0, 19, 0, 3, 22, 3))),

            new Variant("railing_wall_corner_2", "railing_stair_corner_2_on_wall", boxes(
                    box(0, 18, 0, 3, 22, 16),
                    box(1, 18, 1, 16, 22, 3),
                    box(15, 18, 0, 16, 19, 3))),
            new Variant("railing_wall_corner_2_mirror", "railing_stair_corner_2_mirror_on_wall", boxes(
                    box(0, 18, 0, 3, 22, 16),
                    box(1, 18, 13, 16, 22, 16))));

    private static final List<Item> ITEMS = new ArrayList<>();
    private static boolean registered;

    private RailingWallBlocks() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        for (final Variant variant : VARIANTS) {

            try {
                final Identifier id = new Identifier("mtrlte", variant.id());
                final RailingWallBlock block = Registry.register(Registries.BLOCK, id,
                        new RailingWallBlock(settings(), variant.boxes()));
                ITEMS.add(Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings())));
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] railing wall variant {} failed to register - skipping it", variant.id(), t);
                RegistrySelfCheck.purgePending("railing wall " + variant.id());
            }
        }

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, GENERIC_DECOR_TAB_ID))
                .register(entries -> ITEMS.forEach(entries::add));

        LteLog.LOGGER.info("[lte] railing wall: {} variants ({} .. {})",
                VARIANTS.size(), VARIANTS.get(0).id(), VARIANTS.get(VARIANTS.size() - 1).id());
    }

    private static AbstractBlock.Settings settings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(1.5F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque();
    }

    private static double[] box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new double[]{x1, y1, z1, x2, y2, z2};
    }

    private static double[][] boxes(double[]... boxes) {
        return boxes;
    }
}
