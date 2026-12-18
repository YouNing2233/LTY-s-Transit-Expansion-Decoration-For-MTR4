
package dev.js.mtrheadlight.railing;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

public final class RailingGlassClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            for (final RailingWallBlock block : RailingGlassBlocks.blocks()) {
                BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getTranslucent());
            }
        } catch (Throwable ignored) {

        }
    }
}
