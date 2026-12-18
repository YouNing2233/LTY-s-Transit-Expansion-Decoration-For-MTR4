
package dev.js.mtrheadlight.xiamen.fangsu;

import java.util.List;
import java.util.Map;

import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

final class FangsuPsdDraw {

    private FangsuPsdDraw() {
    }

    static boolean isUpperHalf(final BlockState state) {
        return state != null && state.contains(Properties.DOUBLE_BLOCK_HALF)
                && state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
    }

    static Direction facingOf(final BlockState state) {
        return state != null && state.contains(Properties.HORIZONTAL_FACING)
                ? state.get(Properties.HORIZONTAL_FACING) : Direction.NORTH;
    }

    static void draw(final FangsuPsdDef def, final float progress, final Direction facing,
                     final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                     final int light, final int overlay) {
        final Map<String, List<RawMesh>> meshes = FangsuPsdBlocks.meshes(def);
        if (meshes == null || meshes.isEmpty()) {
            return;
        }
        matrices.push();
        try {
            if (facing != Direction.NORTH) {
                matrices.translate(0.5F, 0.0F, 0.5F);
                matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(degreesOf(facing)));
                matrices.translate(-0.5F, 0.0F, -0.5F);
            }

            if (def.staticGroup() != null) {
                drawGroup(matrices, vertexConsumers, meshes.get(def.staticGroup()), light, overlay);
            }

            for (final FangsuPsdDef.Motion motion : def.motions()) {
                matrices.push();
                try {
                    if (motion.rotating()) {
                        final float[] pivot = motion.pivot();
                        matrices.translate(pivot[0] / 16.0F, pivot[1] / 16.0F, pivot[2] / 16.0F);
                        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(motion.angle() * progress));
                        matrices.translate(-pivot[0] / 16.0F, -pivot[1] / 16.0F, -pivot[2] / 16.0F);
                    } else if (motion.step() != 0.0F) {
                        matrices.translate(motion.step() * progress, 0.0F, 0.0F);
                    }
                    drawGroup(matrices, vertexConsumers, meshes.get(motion.group()), light, overlay);
                } finally {
                    matrices.pop();
                }
            }
        } finally {
            matrices.pop();
        }
    }

    static void drawGroup(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                          final List<RawMesh> meshes, final int light, final int overlay) {
        if (meshes == null) {
            return;
        }
        for (final RawMesh mesh : meshes) {
            final RenderLayer layer = RawModelRenderer.cutoutLayer(mesh);
            final VertexConsumer consumer = vertexConsumers.getBuffer(layer);
            RawModelRenderer.render(matrices, consumer, mesh, light, overlay);
        }
    }

    private static float degreesOf(final Direction facing) {
        return switch (facing) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
    }
}
