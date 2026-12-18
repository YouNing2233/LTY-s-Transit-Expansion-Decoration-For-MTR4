
package dev.js.mtrheadlight.region.hk;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class HkDestinationLightRenderer implements BlockEntityRenderer<HkDestinationLightBlockEntity> {

    private static final float OUTSET_PX = 0.02F;

    private static final float FADE_IN_SECONDS = 0.45F;

    private static final float FADE_OUT_SECONDS = 0.8F;

    private static final int LIMIT = 2048;

    private static final class Fade {
        private float alpha;
        private int rgb;
        private long lastMs;
    }

    private static final Map<Long, Fade> FADES = new ConcurrentHashMap<>();

    private static final Map<Identifier, RenderLayer> TRANSLUCENT = new ConcurrentHashMap<>();

    @Override
    public void render(final HkDestinationLightBlockEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        if (entity.getWorld() == null) {
            return;
        }
        final long key = entity.getPos().asLong();
        final int target = DestinationColors.colorAt(entity.getWorld(), entity.getPos());
        final float alpha = advance(key, target);

        final boolean full = entity.getCachedState().getBlock() instanceof HkDestinationLightFullBlock;
        final RawMesh mesh = RawModelJson.get(RawModelJson.id(full
                ? "hk_destination_light_full" : "hk_destination_light"));
        if (mesh == null) {
            return;
        }

        matrices.push();

        matrices.translate(0.5D, 0.0D, 0.5D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw(entity.getCachedState())));
        matrices.translate(-0.5D, 0.0D, -0.5D);

        final VertexConsumer consumer = vertexConsumers.getBuffer(
                TRANSLUCENT.computeIfAbsent(mesh.texture(), RenderLayer::getEntityCutout));
        final int rgb = FADES.get(key) == null ? target : FADES.get(key).rgb;

        final float t = alpha;
        final float r = (1.0F - t) + ((rgb >> 16) & 0xFF) / 255.0F * t;
        final float g = (1.0F - t) + ((rgb >> 8) & 0xFF) / 255.0F * t;
        final float b = (1.0F - t) + (rgb & 0xFF) / 255.0F * t;
        RawModelRenderer.render(matrices, consumer, mesh, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, true, r, g, b, 1.0F, 0.0F);
        matrices.pop();
    }

    private static float advance(final long key, final int target) {
        final long now = System.currentTimeMillis();
        final Fade fade = FADES.computeIfAbsent(key, k -> {
            final Fade created = new Fade();
            created.lastMs = now;
            return created;
        });
        final float dt = Math.min(0.25F, Math.max(0.0F, (now - fade.lastMs) / 1000.0F));
        fade.lastMs = now;

        if (target != 0) {
            fade.rgb = target;
            fade.alpha = Math.min(1.0F, fade.alpha + dt / FADE_IN_SECONDS);
        } else {
            fade.alpha = Math.max(0.0F, fade.alpha - dt / FADE_OUT_SECONDS);
        }
        if (FADES.size() > LIMIT) {
            FADES.clear();
        }
        return fade.alpha;
    }

    public static void clear() {
        FADES.clear();
    }

    private static float yaw(final BlockState state) {

        if (!state.contains(HkDestinationLightBlock.FACING)) {
            return 0.0F;
        }
        final Direction facing = state.get(HkDestinationLightBlock.FACING);
        return switch (facing) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
    }

    @Override
    public int getRenderDistance() {
        return 128;
    }

    @Override
    public boolean isInRenderDistance(final HkDestinationLightBlockEntity entity,
                                      final net.minecraft.util.math.Vec3d cameraPos) {
        return entity.getPos().isWithinDistance(cameraPos, 128.0D);
    }
}
