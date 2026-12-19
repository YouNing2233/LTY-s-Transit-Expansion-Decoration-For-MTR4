
package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;

public final class RegionalLogosClient {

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
            RenderTypeRegistry.register(RenderLayer.getCutout(), block);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the {} block", what, t);
        }
    }
}
