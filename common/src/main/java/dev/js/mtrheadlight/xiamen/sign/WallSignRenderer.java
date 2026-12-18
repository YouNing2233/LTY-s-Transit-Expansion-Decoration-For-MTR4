
package dev.js.mtrheadlight.xiamen.sign;

import dev.js.mtrheadlight.LteLog;

import mtr.render.RenderStationNameTiled;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;

public class WallSignRenderer extends RenderStationNameTiled<WallSignBlockEntity> {

    public WallSignRenderer(final BlockEntityRenderDispatcher dispatcher) {

        super(dispatcher, true);
    }

    @Override
    public void render(final WallSignBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        WallSignLogos.push(brandOf(entity));
        try {
            super.render(entity, tickDelta, matrices, vertexConsumers, light, overlay);
        } finally {
            WallSignLogos.pop();
        }
    }

    private static final java.util.Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static String brandOf(final WallSignBlockEntity entity) {
        if (entity == null) {
            return null;
        }
        try {
            final BlockState state = entity.getCachedState();
            if (state == null || !(state.getBlock() instanceof WallSignBlock sign)) {
                return null;
            }
            final String key = state.getBlock().toString();
            if (SEEN.add(key)) {
                LteLog.LOGGER.info("[lte] wall sign: {} -> logo={}", key, sign.logo());
            }
            return sign.logo();
        } catch (Throwable t) {
            return null;
        }
    }
}
