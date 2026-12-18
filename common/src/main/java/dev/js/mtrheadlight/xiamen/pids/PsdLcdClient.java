
package dev.js.mtrheadlight.xiamen.pids;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;

public final class PsdLcdClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(PsdLcdObjects.entityType(), PsdLcdRenderer::new);
            LteLog.LOGGER.info("[lte] psd lcd renderer registered: {}", PsdLcdRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the psd lcd renderer", t);
        }

        try {
            BlockRenderLayerMap.INSTANCE.putBlock(PsdLcdObjects.block(), RenderLayer.getCutout());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the psd lcd block", t);
        }
    }
}
