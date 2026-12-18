
package dev.js.mtrheadlight.xiamen.eyecandy;

import dev.js.mtrheadlight.client.RenderDistance;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

public class EyecandyRenderer implements BlockEntityRenderer<EyecandyBlockEntity> {

    @Override
    public boolean rendersOutsideBoundingBox(final EyecandyBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final EyecandyBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public EyecandyRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final EyecandyBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final World world = entity.getWorld();
        final BlockState state = world != null ? world.getBlockState(entity.getPos()) : entity.getCachedState();
        if (!(state.getBlock() instanceof EyecandyBlock block)) {
            return;
        }
        final EyecandyEntry entry = block.entry();

        if (entry.bakedModel() != null) {
            return;
        }

        final boolean warningLight = block.hasWarningLight();
        final RawMesh base = warningLight ? EyecandyBlocks.baseMesh(entry) : EyecandyBlocks.mesh(entry);
        if (base == null) {
            return;
        }
        final boolean lit = warningLight && entity.isLit();
        final RawMesh lightPart = warningLight ? EyecandyBlocks.lightMesh(entry, lit) : null;
        final RenderLayer layer = RawModelRenderer.cutoutLayer(base);
        final VertexConsumer consumer = vertexConsumers.getBuffer(layer);

        final Direction facing = state.contains(EyecandyBlock.FACING)
                ? state.get(EyecandyBlock.FACING) : Direction.NORTH;
        final int degrees = EyecandyBlock.blockRotation(facing);
        if (degrees != 0) {
            matrices.push();
            matrices.translate(0.5F, 0.0F, 0.5F);
            matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(degrees));
            matrices.translate(-0.5F, 0.0F, -0.5F);
        }
        try {
            RawModelRenderer.render(matrices, consumer, base, light, overlay);
            if (lightPart != null) {

                RawModelRenderer.render(matrices, consumer, lightPart, light, overlay, lit);
            }
        } finally {
            if (degrees != 0) {
                matrices.pop();
            }
        }
    }
}
