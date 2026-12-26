
package dev.js.mtrheadlight.xiamen.dep;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.client.RenderDistance;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import dev.js.mtrheadlight.LteLog;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class DepOnRoofRenderer implements BlockEntityRenderer<DepOnRoofBlockEntity> {

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final DepOnRoofBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    private static final double PLATE_X = 8.0D;
    private static final double PLATE_Y = 5.0D;
    private static final double PLATE_Z = 9.34D;

    static final float SCREEN_CENTER_X;
    static final float SCREEN_CENTER_Y;
    static final float SCREEN_CENTER_Z;

    static final Vec3d SCREEN_NORMAL;

    static {
        final double rad = Math.toRadians(DepOnRoofBlock.MODEL_YAW_DEGREES);
        final double cos = Math.cos(rad);
        final double sin = Math.sin(rad);
        final double dx = PLATE_X - DepOnRoofBlock.MODEL_PIVOT_X;
        final double dz = PLATE_Z - DepOnRoofBlock.MODEL_PIVOT_Z;
        SCREEN_CENTER_X = (float) ((DepOnRoofBlock.MODEL_PIVOT_X + dx * cos - dz * sin) / 16.0D);
        SCREEN_CENTER_Y = (float) (PLATE_Y / 16.0D);
        SCREEN_CENTER_Z = (float) ((DepOnRoofBlock.MODEL_PIVOT_Z + dx * sin + dz * cos) / 16.0D);

        SCREEN_NORMAL = new Vec3d(-sin, 0.0D, cos);
    }

    private static boolean warned;

    private static final Identifier MODEL = RawModelJson.id("dep_on_roof");

    static final float MODEL_YAW_FIX_DEGREES = 90.0F;

    public DepOnRoofRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final DepOnRoofBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        try {
            renderSafe(entity, matrices, vertexConsumers, light, overlay);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                LteLog.LOGGER.error("[lte] dep on roof render failed", t);
            }
        }
    }

    private void renderSafe(final DepOnRoofBlockEntity entity, final MatrixStack matrices,
                            final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final World world = MtrBlockEntities.world(entity);
        if (world == null) {
            return;
        }
        final BlockPos pos = MtrBlockEntities.pos(entity);
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof DepOnRoofBlock)) {
            return;
        }
        final Direction facing = state.getOrEmpty(HorizontalFacingBlock.FACING).orElse(Direction.NORTH);

        drawModel(matrices, vertexConsumers, facing, light, overlay);

        final DepCountdown.Display display = DepCountdown.display(entity, pos);
        if (display == null) {
            return;
        }

        matrices.push();
        try {
            applyScreenTransform(matrices, facing);

            matrices.push();
            try {
                matrices.translate(0.0F, 0.0F, DepOnWallLayout.TEXT_LAYER_Z);
                DepOnWallRenderer.drawDigits(matrices, vertexConsumers, display);
            } finally {
                matrices.pop();
            }
        } finally {
            matrices.pop();
        }
    }

    private static void drawModel(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                                  final Direction facing, final int light, final int overlay) {
        final RawMesh mesh = RawModelJson.get(MODEL);
        if (mesh == null) {
            return;
        }
        final VertexConsumer consumer = vertexConsumers.getBuffer(RawModelRenderer.cutoutLayer(mesh));

        final double pivotX = DepOnRoofBlock.MODEL_PIVOT_X / 16.0D;
        final double pivotZ = DepOnRoofBlock.MODEL_PIVOT_Z / 16.0D;
        matrices.push();
        try {
            matrices.translate(0.5D, 0.0D, 0.5D);
            matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(DepOnRoofBlock.blockRotation(facing)));
            matrices.translate(-0.5D, 0.0D, -0.5D);
            matrices.translate(pivotX, 0.0D, pivotZ);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MODEL_YAW_FIX_DEGREES));
            matrices.translate(-pivotX, 0.0D, -pivotZ);

            RawModelRenderer.render(matrices, consumer, mesh, light, overlay);
        } finally {
            matrices.pop();
        }
    }

    private static void applyScreenTransform(final MatrixStack matrices, final Direction facing) {
        matrices.translate(0.5F, 0.5F, 0.5F);

        matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(DepOnRoofBlock.blockRotation(facing)));

        matrices.translate(SCREEN_CENTER_X - 0.5F, SCREEN_CENTER_Y - 0.5F, SCREEN_CENTER_Z - 0.5F);

        final Matrix4f basis = screenBasis();
        final MatrixStack.Entry entry = matrices.peek();
        entry.getPositionMatrix().mul(basis);
        entry.getNormalMatrix().mul(new Matrix3f(basis));
        final float scale = 1.0F / DepOnWallLayout.SCREEN_SCALE_DIVISOR;
        matrices.scale(scale, scale, scale);
    }

    private static Matrix4f screenBasis() {
        final Vec3d up = new Vec3d(0.0D, 1.0D, 0.0D);
        final Vec3d out = SCREEN_NORMAL;
        final Vec3d right = up.crossProduct(out);
        final Vec3d down = up.multiply(-1.0D);
        final Vec3d into = out.multiply(-1.0D);

        return new Matrix4f(
                (float) right.x, (float) right.y, (float) right.z, 0.0F,
                (float) down.x, (float) down.y, (float) down.z, 0.0F,
                (float) into.x, (float) into.y, (float) into.z, 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F);
    }

    @Override
    public boolean rendersOutsideBoundingBox(final DepOnRoofBlockEntity entity) {
        return true;
    }
}
