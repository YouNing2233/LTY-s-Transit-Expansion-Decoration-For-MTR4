
package dev.js.mtrheadlight.xiamen.fangsu;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.client.RenderDistance;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.World;

public class FangsuPsdEndDoorRenderer implements BlockEntityRenderer<FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public FangsuPsdEndDoorRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final FangsuPsdEndDoorBlock.FangsuPsdEndDoorEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        final World world = MtrBlockEntities.world(entity);
        final BlockState state = world != null ? world.getBlockState(MtrBlockEntities.pos(entity)) : MtrBlockEntities.state(entity);
        if (!(state.getBlock() instanceof FangsuPsdEndDoorBlock block)) {
            return;
        }
        if (FangsuPsdDraw.isUpperHalf(state)) {
            return;
        }
        final float progress = entity.progress(state, world == null ? 0L : world.getTime(), tickDelta);
        FangsuPsdDraw.draw(block.def(), progress, FangsuPsdDraw.facingOf(state),
                matrices, vertexConsumers, light, overlay);
    }
}
