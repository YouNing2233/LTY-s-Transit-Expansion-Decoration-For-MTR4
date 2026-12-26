
package dev.js.mtrheadlight.xiamen.sign;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.BlockState;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.render.RenderStationNameTiled;

public class WallSignRenderer extends RenderStationNameTiled<WallSignBlockEntity> {

    public WallSignRenderer(final BlockEntityRenderer.Argument argument) {
        super(argument, true);
    }

    @Override
    public void render(final WallSignBlockEntity entity, final float tickDelta, final GraphicsHolder graphicsHolder,
                       final int light, final int overlay) {
        WallSignLogos.push(brandOf(entity));
        try {
            super.render(entity, tickDelta, graphicsHolder, light, overlay);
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
            final BlockState state = MtrBlockEntities.state(entity);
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
