
package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;

public final class RegionalLogosClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        for (final Block block : RegionalLogos.all()) {
            put(block, "regional logo");
        }
    }

    private static void put(final Block block, final String what) {
        if (block == null) {
            return;
        }
        try {
            BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the {} block", what, t);
        }
    }
}
