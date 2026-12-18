
package dev.js.mtrheadlight.xiamen.fangsu;

import dev.js.mtrheadlight.client.RenderDistance;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.World;

public class FangsuPsdRenderer implements BlockEntityRenderer<FangsuPsdDoorBlock.FangsuPsdDoorEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final FangsuPsdDoorBlock.FangsuPsdDoorEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final FangsuPsdDoorBlock.FangsuPsdDoorEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public FangsuPsdRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final FangsuPsdDoorBlock.FangsuPsdDoorEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        final World world = entity.getWorld();
        final BlockState state = world != null ? world.getBlockState(entity.getPos()) : entity.getCachedState();
        if (!(state.getBlock() instanceof FangsuPsdDoorBlock block)) {
            return;
        }
        if (FangsuPsdDraw.isUpperHalf(state)) {
            return;
        }

        FangsuPsdSoundsClient.play(entity.getPos(),
                entity.tickDoorSound(world, entity.getPos(),
                        dev.js.mtrheadlight.decor.DecorConfig.get().fangsuDoorSound));
        final float progress = entity.progress(world == null ? 0L : world.getTime(), tickDelta);
        FangsuPsdDraw.draw(block.def(), progress, FangsuPsdDraw.facingOf(state),
                matrices, vertexConsumers, light, overlay);
    }
}
