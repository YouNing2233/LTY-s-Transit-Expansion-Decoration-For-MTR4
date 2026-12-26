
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
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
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

public class DepOnWallRenderer implements BlockEntityRenderer<DepOnWallBlockEntity> {

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final DepOnWallBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    public static final Identifier TEXTURE =
            new Identifier(DepOnWallObjects.NAMESPACE, "textures/block/dep_on_wall.png");

    public static final Identifier LED_TEXTURE =
            new Identifier(DepOnWallObjects.NAMESPACE, "textures/block/dep_on_wall_led.png");

    private static boolean warned;

    private static final Identifier MODEL = RawModelJson.id("dep_on_wall");

    public DepOnWallRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final DepOnWallBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        try {
            renderSafe(entity, matrices, vertexConsumers, light, overlay);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                LteLog.LOGGER.error("[lte] dep on wall render failed", t);
            }
        }
    }

    private void renderSafe(final DepOnWallBlockEntity entity, final MatrixStack matrices,
                            final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final World world = MtrBlockEntities.world(entity);
        if (world == null) {
            return;
        }
        final BlockPos pos = MtrBlockEntities.pos(entity);
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof DepOnWallBlock)) {
            return;
        }
        final Direction facing = state.getOrEmpty(HorizontalFacingBlock.FACING).orElse(Direction.NORTH);

        drawModel(matrices, vertexConsumers, facing, light, overlay);

        final DepCountdown.Display display = DepCountdown.display(entity, pos);

        matrices.push();
        try {
            applyScreenTransform(matrices, facing);

            if (display != null) {
                matrices.push();
                try {
                    matrices.translate(0.0F, 0.0F, DepOnWallLayout.TEXT_LAYER_Z);
                    DepOnWallRenderer.applyOrient(matrices);
                    drawDigits(matrices, vertexConsumers, display);
                } finally {
                    matrices.pop();
                }
            }
        } finally {
            matrices.pop();
        }
    }

    static void applyOrient(final MatrixStack matrices) {
        matrices.scale(-1.0F, 1.0F, 1.0F);
    }

    private static void drawModel(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                                  final Direction facing, final int light, final int overlay) {
        final RawMesh mesh = RawModelJson.get(MODEL);
        if (mesh == null) {
            return;
        }
        final VertexConsumer consumer = vertexConsumers.getBuffer(RawModelRenderer.cutoutLayer(mesh));
        matrices.push();
        try {

            matrices.translate(0.5D, 0.0D, 0.5D);
            matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(DepOnWallBlock.blockRotation(facing)));
            matrices.translate(-0.5D, 0.0D, -0.5D);

            RawModelRenderer.render(matrices, consumer, mesh, light, overlay);
        } finally {
            matrices.pop();
        }
    }

    private static void applyScreenTransform(final MatrixStack matrices, final Direction facing) {
        matrices.translate(0.5F, 0.5F, 0.5F);

        matrices.multiply(RotationAxis.NEGATIVE_Y.rotationDegrees(DepOnWallBlock.blockRotation(facing)));

        matrices.translate(0.0F, 0.0F, DepOnWallLayout.SCREEN_CENTER_Z - 0.5F);

        final Matrix4f basis = screenBasis();
        final MatrixStack.Entry entry = matrices.peek();
        entry.getPositionMatrix().mul(basis);
        entry.getNormalMatrix().mul(new Matrix3f(basis));

        final float scale = 1.0F / DepOnWallLayout.SCREEN_SCALE_DIVISOR;
        matrices.scale(scale, scale, scale);
    }

    private static final Vec3d MODEL_SCREEN_NORMAL = new Vec3d(0.0D, 0.0D, -1.0D);

    private static Matrix4f screenBasis() {
        final Vec3d up = new Vec3d(0.0D, 1.0D, 0.0D);

        final Vec3d out = MODEL_SCREEN_NORMAL.multiply(-1.0D);
        final Vec3d right = up.crossProduct(out);
        final Vec3d down = up.multiply(-1.0D);
        final Vec3d into = out.multiply(-1.0D);

        return new Matrix4f(
                (float) right.x, (float) right.y, (float) right.z, 0.0F,
                (float) down.x, (float) down.y, (float) down.z, 0.0F,
                (float) into.x, (float) into.y, (float) into.z, 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F);
    }

    private static void drawScreen(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers) {
        final VertexConsumer buffer = vertexConsumers.getBuffer(
                RenderLayer.getEntityTranslucentEmissive(TEXTURE));
        final MatrixStack.Entry entry = matrices.peek();
        final Matrix4f position = entry.getPositionMatrix();
        final Matrix3f normal = entry.getNormalMatrix();
        final float halfWidth = DepOnWallLayout.SCREEN_WIDTH * 0.5F;
        final float halfHeight = DepOnWallLayout.SCREEN_HEIGHT * 0.5F;

        vertex(buffer, position, normal, -halfWidth, -halfHeight,
                DepOnWallLayout.UV_LEFT, DepOnWallLayout.UV_TOP);
        vertex(buffer, position, normal, -halfWidth, halfHeight,
                DepOnWallLayout.UV_LEFT, DepOnWallLayout.UV_BOTTOM);
        vertex(buffer, position, normal, halfWidth, halfHeight,
                DepOnWallLayout.UV_RIGHT, DepOnWallLayout.UV_BOTTOM);
        vertex(buffer, position, normal, halfWidth, -halfHeight,
                DepOnWallLayout.UV_RIGHT, DepOnWallLayout.UV_TOP);
    }

    private static void vertex(final VertexConsumer buffer, final Matrix4f position, final Matrix3f normal,
                               final float x, final float y, final float u, final float v) {
        buffer.vertex(position, x, y, 0.0F)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(DepOnWallLayout.FULL_LIGHT)
                .normal(normal, 0.0F, 0.0F, -1.0F)
                .next();
    }

    static void drawDigits(final MatrixStack matrices,
                           final VertexConsumerProvider vertexConsumers,
                           final DepCountdown.Display display) {
        final float unitWidth = DepOnWallDigits.width(display.text(), 1.0F);
        if (unitWidth <= 0.0F) {
            return;
        }
        final float height = Math.min(
                DepOnWallLayout.LED_MAX_HEIGHT,
                DepOnWallLayout.TEXT_MAX_WIDTH / unitWidth);
        final float width = unitWidth * height;

        final float left = -width * 0.5F;
        final float top = -height * 0.5F;

        final VertexConsumer buffer = vertexConsumers.getBuffer(
                RenderLayer.getEntityTranslucentEmissive(LED_TEXTURE));
        final MatrixStack.Entry entry = matrices.peek();
        DepOnWallDigits.draw(buffer, entry.getPositionMatrix(), entry.getNormalMatrix(),
                display.text(), left, top, height,
                display.overdue() ? DepOnWallLayout.COLOR_OVERDUE : DepOnWallLayout.COLOR_COUNTDOWN);
    }

    @Override
    public boolean rendersOutsideBoundingBox(final DepOnWallBlockEntity entity) {
        return true;
    }
}
