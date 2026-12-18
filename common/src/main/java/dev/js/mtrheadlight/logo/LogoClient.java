
package dev.js.mtrheadlight.logo;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;

public final class LogoClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        put(LogoObjects.lteLogo(), "lte logo");
        put(LogoObjects.jiaomeiLogo(), "jiaomei logo");
    }

    private static void put(final Block block, final String what) {
        if (block == null) {
            return;
        }
        try {
            BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the {} block", what, t);
        }
    }
}
