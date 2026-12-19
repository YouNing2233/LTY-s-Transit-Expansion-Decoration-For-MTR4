
package dev.js.mtrheadlight.xiamen.pids;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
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
            RenderTypeRegistry.register(RenderLayer.getCutout(), PsdLcdObjects.block());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the psd lcd block", t);
        }
    }
}
