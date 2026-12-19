
package dev.js.mtrheadlight.xiamen.dep;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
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
            RenderTypeRegistry.register(RenderLayer.getCutout(), DepOnWallObjects.block());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the dep on wall block", t);
        }

        try {
            RenderTypeRegistry.register(RenderLayer.getCutout(), DepOnRoofObjects.block());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the dep on roof block", t);
        }
    }
}
