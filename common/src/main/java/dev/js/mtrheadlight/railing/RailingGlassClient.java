
package dev.js.mtrheadlight.railing;

import net.fabricmc.api.ClientModInitializer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import net.minecraft.client.render.RenderLayer;

public final class RailingGlassClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            for (final RailingWallBlock block : RailingGlassBlocks.blocks()) {
                RenderTypeRegistry.register(RenderLayer.getTranslucent(), block);
            }
        } catch (Throwable ignored) {

        }
    }
}
