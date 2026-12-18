
package dev.js.mtrheadlight.xiamen.drinks;

import dev.js.mtrheadlight.client.RenderDistance;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

public class DrinksMachineRenderer implements BlockEntityRenderer<DrinksMachineBlockEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final DrinksMachineBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final DrinksMachineBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public static final float MODEL_X_SCALE = 1.0F;

    public DrinksMachineRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final DrinksMachineBlockEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        final World world = entity.getWorld();
        final BlockState state = world != null ? world.getBlockState(entity.getPos()) : entity.getCachedState();
        if (!(state.getBlock() instanceof DrinksMachineBlock block)) {
            return;
        }

        final RawMesh mesh = RawModelJson.get(RawModelJson.id(DrinksMachineBlock.rawModel(state)));
        if (mesh == null) {
            return;
        }

        final VertexConsumer consumer = vertexConsumers.getBuffer(RawModelRenderer.cutoutLayer(mesh));

        matrices.push();
        matrices.translate(0.5D, 0.0D, 0.5D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(HorizontalFacingBlock.FACING).asRotation()));
        matrices.translate(-0.5D, 0.0D, -0.5D);

        final float dx = block.modelDx();
        if (dx != 0.0F) {
            matrices.translate(dx / 16.0D, 0.0D, 0.0D);
        }
        if (MODEL_X_SCALE != 1.0F) {

            matrices.translate(0.5D, 0.0D, 0.0D);
            matrices.scale(MODEL_X_SCALE, 1.0F, 1.0F);
            matrices.translate(-0.5D, 0.0D, 0.0D);
        }
        RawModelRenderer.render(matrices, consumer, mesh, light, overlay);
        matrices.pop();
    }
}
