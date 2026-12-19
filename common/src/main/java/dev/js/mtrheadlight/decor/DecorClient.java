
package dev.js.mtrheadlight.decor;

import net.fabricmc.api.ClientModInitializer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;

public final class DecorClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            putCutout(DecorBlocks.marblePlatform());
            putCutout(DecorBlocks.marbleFloor());
        } catch (Throwable ignored) {

        }

        try {
            for (final Block block : RccPlatforms.all()) {
                putCutout(block);
            }
        } catch (Throwable ignored) {

        }
    }

    private static void putCutout(final Block block) {
        if (block != null) {
            RenderTypeRegistry.register(RenderLayer.getCutout(), block);
        }
    }
}
