
package dev.js.mtrheadlight.xiamen.fangsu;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

public final class FangsuPsdClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        if (FangsuPsdBlocks.entityType() != null) {
            try {
                BlockEntityRendererRegistry.register(FangsuPsdBlocks.entityType(),
                        context -> new FangsuPsdRenderer(context));
                LteLog.LOGGER.info("[lte] fangsu psd door renderer registered: {}",
                        FangsuPsdRenderer.class.getName());
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] could not register the fangsu psd door renderer", t);
            }
        } else {
            LteLog.LOGGER.warn("[lte] fangsu psd sliding doors were not registered, no renderer");
        }

        if (FangsuPsdBlocks.endDoorEntityType() != null) {
            try {
                BlockEntityRendererRegistry.register(FangsuPsdBlocks.endDoorEntityType(),
                        context -> new FangsuPsdEndDoorRenderer(context));
                LteLog.LOGGER.info("[lte] fangsu psd end door renderer registered: {}",
                        FangsuPsdEndDoorRenderer.class.getName());
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] could not register the fangsu psd end door renderer", t);
            }
        } else {
            LteLog.LOGGER.warn("[lte] fangsu psd end doors were not registered, no renderer");
        }

        if (FangsuPsdBlocks.glassEntityType() != null) {
            try {
                BlockEntityRendererRegistry.register(FangsuPsdBlocks.glassEntityType(),
                        context -> new FangsuPsdGlassRenderer(context));
                LteLog.LOGGER.info("[lte] fangsu psd glass renderer registered: {}",
                        FangsuPsdGlassRenderer.class.getName());
            } catch (Throwable t) {
                LteLog.LOGGER.error("[lte] could not register the fangsu psd glass renderer", t);
            }
        } else {
            LteLog.LOGGER.warn("[lte] fangsu psd glass panels were not registered, no renderer");
        }
    }
}
