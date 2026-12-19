
package dev.js.mtrheadlight.xiamen.eyecandy;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;

public final class EyecandyClient {

    private EyecandyClient() {
    }

    public static void register() {
        try {
            BlockEntityRendererRegistry.register(EyecandyBlocks.entityType(), EyecandyRenderer::new);
            LteLog.LOGGER.info("[lte] eyecandy renderer registered: {} ({} blocks, obj)",
                    EyecandyRenderer.class.getSimpleName(), EyecandyBlocks.blocks().size());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the eyecandy renderer", t);
        }
    }
}
