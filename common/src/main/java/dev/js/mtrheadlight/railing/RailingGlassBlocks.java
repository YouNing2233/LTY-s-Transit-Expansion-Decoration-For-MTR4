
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

public final class RailingGlassBlocks {

    private static final Identifier GENERIC_DECOR_TAB_ID = new Identifier("mtrlte", "generic_decor");

    private record Variant(String id, String model, double[][] boxes) {
    }

    private static final List<Variant> VARIANTS = List.of(

            new Variant("railing_glass_flat", "railing_stair_glass_flat", boxes(
                    box(0.75, 0, 0, 2.25, 22, 16))),

            new Variant("railing_glass_start", "railing_stair_glass_start", boxes(
                    box(0.75, 0, 0, 2.25, 31, 16))),
            new Variant("railing_glass_start_mirror", "railing_stair_glass_start_mirror", boxes(
                    box(0.75, 0, 0, 2.25, 31, 16))),

            new Variant("railing_glass_stair", "railing_stair_glass", boxes(
                    box(0.75, 0, 0, 2.25, 31, 17.1))),
            new Variant("railing_glass_stair_mirror", "railing_stair_glass_mirror", boxes(
                    box(0.75, 0, -1.1, 2.25, 31, 16))),

            new Variant("railing_glass_end", "railing_stair_glass_end", boxes(
                    box(0.75, 0, 0, 2.25, 22, 17.1))),
            new Variant("railing_glass_end_mirror", "railing_stair_glass_end_mirror", boxes(
                    box(0.75, 0, -1.1, 2.25, 22, 16))),

            new Variant("railing_glass_corner", "railing_stair_glass_corner", boxes(
                    box(0, 0, 13.75, 2.25, 22, 16))),
            new Variant("railing_glass_corner_mirror", "railing_stair_glass_corner_mirror", boxes(
                    box(0, 0, 0, 2.25, 22, 2.25))),

            new Variant("railing_glass_corner_2", "railing_stair_glass_corner_2", boxes(
                    box(0.75, 0, 0.75, 2.25, 22, 16),
                    box(0.75, 0, 0.75, 16, 22, 2.25))),
            new Variant("railing_glass_corner_2_mirror", "railing_stair_glass_corner_2_mirror", boxes(
                    box(0.75, 0, 0, 2.25, 22, 15.25),
                    box(0.75, 0, 13.75, 16, 22, 15.25))));

    private static final List<Item> ITEMS = new ArrayList<>();
    private static final List<RailingWallBlock> BLOCKS = new ArrayList<>();
    private static boolean registered;

    private RailingGlassBlocks() {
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
                BLOCKS.add(block);
                ITEMS.add(Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings())));
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] railing glass variant {} failed to register - skipping it", variant.id(), t);
                RegistrySelfCheck.purgePending("railing glass " + variant.id());
            }
        }

        ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, GENERIC_DECOR_TAB_ID))
                .register(entries -> ITEMS.forEach(entries::add));

        LteLog.LOGGER.info("[lte] railing glass: {} variants ({} .. {})",
                VARIANTS.size(), VARIANTS.get(0).id(), VARIANTS.get(VARIANTS.size() - 1).id());
    }

    static List<RailingWallBlock> blocks() {
        return List.copyOf(BLOCKS);
    }

    private static AbstractBlock.Settings settings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.CLEAR)
                .strength(0.6F)
                .sounds(BlockSoundGroup.GLASS)
                .nonOpaque()
                .allowsSpawning((state, world, pos, type) -> false)
                .solidBlock((state, world, pos) -> false)
                .suffocates((state, world, pos) -> false)
                .blockVision((state, world, pos) -> false);
    }

    private static double[] box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new double[]{x1, y1, z1, x2, y2, z2};
    }

    private static double[][] boxes(double[]... boxes) {
        return boxes;
    }
}
