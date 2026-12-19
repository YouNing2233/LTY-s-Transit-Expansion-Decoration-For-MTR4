
package dev.js.mtrheadlight.xiamen.sign;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;

public final class WallSignClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(WallSignObjects.entityType(),
                    context -> new WallSignRenderer(new org.mtr.mapping.mapper.BlockEntityRenderer.Argument(context)));
            LteLog.LOGGER.info("[lte] wall sign renderer registered: {} (MTR's RenderStationNameTiled)",
                    WallSignRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the wall sign renderer", t);
        }

        for (final WallSignObjects.Entry entry : WallSignObjects.entries()) {
            try {
                RenderTypeRegistry.register(RenderLayer.getCutout(), entry.block());
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] could not set the cutout layer for the wall sign {}", entry.id(), t);
            }
        }
    }
}
