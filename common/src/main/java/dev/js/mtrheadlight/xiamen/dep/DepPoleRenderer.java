
package dev.js.mtrheadlight.xiamen.dep;

import dev.js.mtrheadlight.client.RenderDistance;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

public class DepPoleRenderer implements BlockEntityRenderer<DepPoleBlockEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final DepPoleBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final DepPoleBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public DepPoleRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final DepPoleBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final World world = entity.getWorld();
        final BlockState state = world != null ? world.getBlockState(entity.getPos()) : entity.getCachedState();
        if (!(state.getBlock() instanceof DepPoleBlock)) {
            return;
        }
        final RawMesh mesh = RawModelJson.get(RawModelJson.id(DepPoleObjects.MODEL));
        if (mesh == null) {
            return;
        }
        final RenderLayer layer = RawModelRenderer.cutoutLayer(mesh);
        final VertexConsumer consumer = vertexConsumers.getBuffer(layer);
        final Direction facing = state.contains(DepPoleBlock.FACING)
                ? state.get(DepPoleBlock.FACING) : Direction.NORTH;
        final int degrees = DepPoleBlock.blockRotation(facing);
        final Direction depFacing = findDepBelow(world, entity.getPos());
        matrices.push();
        try {
            if (depFacing != null) {

                final double pivotX = DepOnRoofBlock.MODEL_PIVOT_X / 16.0D;
                final double pivotZ = DepOnRoofBlock.MODEL_PIVOT_Z / 16.0D;
                matrices.translate(0.5D, 0.0D, 0.5D);
                matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(DepOnRoofBlock.blockRotation(depFacing)));
                matrices.translate(-0.5D, 0.0D, -0.5D);
                matrices.translate(pivotX, 0.0D, pivotZ);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(DepOnRoofRenderer.MODEL_YAW_FIX_DEGREES));
                matrices.translate(-pivotX, 0.0D, -pivotZ);
            } else if (degrees != 0) {
                matrices.translate(0.5F, 0.0F, 0.5F);
                matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(degrees));
                matrices.translate(-0.5F, 0.0F, -0.5F);
            }
            RawModelRenderer.render(matrices, consumer, mesh, light, overlay);
        } finally {
            matrices.pop();
        }
    }

    private static Direction findDepBelow(final World world, final BlockPos pos) {
        BlockPos below = pos.down();
        for (int i = 0; i < 32; i++) {
            final BlockState belowState = world.getBlockState(below);
            if (belowState.getBlock() instanceof DepOnRoofBlock) {
                return belowState.getOrEmpty(HorizontalFacingBlock.FACING).orElse(Direction.NORTH);
            }
            if (belowState.getBlock() instanceof DepPoleBlock) {
                below = below.down();
                continue;
            }
            break;
        }
        return null;
    }
}
