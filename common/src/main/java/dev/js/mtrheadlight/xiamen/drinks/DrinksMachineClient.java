
package dev.js.mtrheadlight.xiamen.drinks;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;

public final class DrinksMachineClient {

    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(DrinksMachineObjects.blockEntityType(), DrinksMachineRenderer::new);
            LteLog.LOGGER.info("[lte] drinks machine renderer registered: {} (rawmodels)",
                    DrinksMachineRenderer.class.getSimpleName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the drinks machine renderer", t);
        }
    }
}
