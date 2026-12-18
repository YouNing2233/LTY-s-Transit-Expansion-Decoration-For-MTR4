
package dev.js.mtrheadlight.xiamen.dep;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;

public final class DepOnWallClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(DepOnWallObjects.entityType(), DepOnWallRenderer::new);
            LteLog.LOGGER.info("[lte] dep on wall renderer registered: {}",
                    DepOnWallRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the dep on wall renderer", t);
        }

        try {
            BlockEntityRendererRegistry.register(DepOnRoofObjects.entityType(), DepOnRoofRenderer::new);
            LteLog.LOGGER.info("[lte] dep on roof renderer registered: {}",
                    DepOnRoofRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the dep on roof renderer", t);
        }

        try {
            BlockEntityRendererRegistry.register(DepPoleObjects.entityType(), DepPoleRenderer::new);
            LteLog.LOGGER.info("[lte] dep pole renderer registered: {}",
                    DepPoleRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the dep pole renderer", t);
        }

        try {
            BlockRenderLayerMap.INSTANCE.putBlock(DepOnWallObjects.block(), RenderLayer.getCutout());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the dep on wall block", t);
        }

        try {
            BlockRenderLayerMap.INSTANCE.putBlock(DepOnRoofObjects.block(), RenderLayer.getCutout());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the dep on roof block", t);
        }
    }
}
