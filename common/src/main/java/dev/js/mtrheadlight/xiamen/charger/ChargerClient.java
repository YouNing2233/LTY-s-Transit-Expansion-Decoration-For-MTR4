
package dev.js.mtrheadlight.xiamen.charger;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;

public final class ChargerClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(ChargerObjects.blockEntityType(), ChargerRenderer::new);
            LteLog.LOGGER.info("[lte] charger renderer registered: {} (rawmodels)",
                    ChargerRenderer.class.getSimpleName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the charger renderer", t);
        }

        try {
            EntityRendererRegistry.register(ChargerObjects.projectileType(), FlyingItemEntityRenderer::new);
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the power bank projectile renderer", t);
        }
    }
}
