
package dev.js.mtrheadlight.region.fuzhou;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.pole.PoleColors;
import dev.js.mtrheadlight.rawmodel.RawMesh;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import dev.js.mtrheadlight.rawmodel.RawModelRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public final class FuzhouMachineRenderer implements BlockEntityRenderer<FuzhouMachineBlockEntity> {

    private static final String OFF_TEXTURE = "textures/block/fuzhou_ticket_machine_off";

    private static final float SCROLL_SPEED = 0.00024F;
    private static final float SCROLL_GAP = 0.1F;

    private static final Identifier FLAT_WHITE = new Identifier("mtrlte", "textures/block/flat_white.png");

    public FuzhouMachineRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public void render(final FuzhouMachineBlockEntity entity, final float tickDelta,
                       final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                       final int light, final int overlay) {
        final var world = entity.getWorld();
        if (world == null || !(entity.getCachedState().getBlock() instanceof final FuzhouMachineBlock block)) {
            return;
        }
        final FuzhouMachineBlockEntity config = configOf(entity);
        final boolean upper = FuzhouMachineBlock.isUpper(entity.getCachedState());
        try {
            matrices.push();
            matrices.translate(0.5D, 0.0D, 0.5D);
            matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y
                    .rotationDegrees(rotationOf(entity.getCachedState().get(FuzhouMachineBlock.FACING))));
            matrices.translate(-0.5D, 0.0D, -0.5D);

            final boolean off = config.mode() == FuzhouMachineBlockEntity.MODE_OFF;

            final RawMesh body = RawModelJson.get(RawModelJson.id(block.rawModel(entity.getCachedState())));
            if (body != null) {
                final VertexConsumer consumer = vertexConsumers.getBuffer(
                        off ? cutoutLayerOf(OFF_TEXTURE) : RawModelRenderer.cutoutLayer(body));
                RawModelRenderer.render(matrices, consumer, body, light, OverlayTexture.DEFAULT_UV);
            }

            if (!off) {
                final int rgb = resolveColor(config);
                drawFlat(matrices, vertexConsumers,
                        RawModelJson.get(RawModelJson.id(block.colorModel(entity.getCachedState()))),
                        light,
                        ((rgb >> 16) & 0xFF) / 255.0F,
                        ((rgb >> 8) & 0xFF) / 255.0F,
                        (rgb & 0xFF) / 255.0F);
            }

            if (!off && upper) {
                drawLed(matrices, vertexConsumers, config);
            }

            matrices.pop();
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] fuzhou machine render skipped", t);
        }
    }

    private static FuzhouMachineBlockEntity configOf(final FuzhouMachineBlockEntity entity) {
        if (FuzhouMachineBlock.isUpper(entity.getCachedState()) || entity.getWorld() == null) {
            return entity;
        }
        final var up = entity.getWorld().getBlockEntity(entity.getPos().up());
        return up instanceof final FuzhouMachineBlockEntity upper ? upper : entity;
    }

    private static int resolveColor(final FuzhouMachineBlockEntity entity) {
        return switch (entity.colorSource()) {
            case FuzhouMachineBlockEntity.COLOR_CUSTOM -> entity.customColor();
            case FuzhouMachineBlockEntity.COLOR_LINE -> {

                final int chosen = entity.lineColor() & 0xFFFFFF;
                if (chosen != 0) {
                    yield chosen;
                }
                final int rgb = PoleColors.resolveLine(entity.getWorld(), entity.getPos());
                yield rgb == 0 ? 0xFFFFFF : rgb;
            }
            default -> {
                final int rgb = PoleColors.resolve(entity.getWorld(), entity.getPos());
                yield rgb == 0 ? 0xFFFFFF : rgb;
            }
        };
    }

    private static void drawLed(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                                final FuzhouMachineBlockEntity config) {
        final FuzhouLedTextures.Entry led = FuzhouLedTextures.get(config.ledText());
        if (led == null) {
            return;
        }

        final VertexConsumer consumer = vertexConsumers.getBuffer(RenderLayer.getEntityCutout(led.id));
        final MatrixStack.Entry entry = matrices.peek();
        final float x1 = 1.0F / 16.0F;
        final float x2 = 15.0F / 16.0F;
        final float y0 = 13.0F / 16.0F;
        final float y1 = 15.0F / 16.0F;

        final float z = 9.8F / 16.0F + 0.002F;
        final float screenAspect = (x2 - x1) / (y1 - y0);
        final float span = Math.min(1.0F, screenAspect / led.aspect);

        if (!config.ledScroll()) {

            final float u0 = (1.0F - span) * 0.5F;
            ledQuad(entry, consumer, x1, x2, y0, y1, z, u0, u0 + span);
            return;
        }

        final long time = System.currentTimeMillis() % 3_600_000L;
        final float cycle = span + 1.0F + SCROLL_GAP;
        final float travelled = (time * SCROLL_SPEED) % cycle;
        final float left = 1.0F - travelled;
        final float visibleStart = Math.max(0.0F, left);
        final float visibleEnd = Math.min(1.0F, left + span);
        if (visibleEnd <= visibleStart) {
            return;
        }
        final float xa = x1 + (x2 - x1) * visibleStart;
        final float xb = x1 + (x2 - x1) * visibleEnd;
        final float ua = (visibleStart - left) / span;
        final float ub = (visibleEnd - left) / span;
        ledQuad(entry, consumer, xa, xb, y0, y1, z, ua, ub);
    }

    private static void ledQuad(final MatrixStack.Entry entry, final VertexConsumer consumer,
                                final float x1, final float x2, final float y0, final float y1,
                                final float z, final float u0, final float u1) {

        final int light = net.minecraft.client.render.LightmapTextureManager.MAX_LIGHT_COORDINATE;
        consumer.vertex(entry.getPositionMatrix(), x1, y0, z)
                .color(255, 255, 255, 255).texture(u0, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(entry.getNormalMatrix(), 0.0F, 0.0F, 1.0F).next();
        consumer.vertex(entry.getPositionMatrix(), x2, y0, z)
                .color(255, 255, 255, 255).texture(u1, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(entry.getNormalMatrix(), 0.0F, 0.0F, -1.0F).next();
        consumer.vertex(entry.getPositionMatrix(), x2, y1, z)
                .color(255, 255, 255, 255).texture(u1, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(entry.getNormalMatrix(), 0.0F, 0.0F, -1.0F).next();
        consumer.vertex(entry.getPositionMatrix(), x1, y1, z)
                .color(255, 255, 255, 255).texture(u0, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(entry.getNormalMatrix(), 0.0F, 0.0F, -1.0F).next();
    }

    private static void drawFlat(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                                 final RawMesh mesh, final int light,
                                 final float r, final float g, final float b) {
        if (mesh == null) {
            return;
        }
        final VertexConsumer consumer = vertexConsumers.getBuffer(RenderLayer.getEntitySolid(FLAT_WHITE));
        final MatrixStack.Entry entry = matrices.peek();
        for (final RawMesh.Quad quad : mesh.quads()) {
            final float shade = quad.fullBright() ? 1.0F : quad.shade();
            final float[][] pos = quad.pos();
            final float[] n = quad.normal();
            for (int i = 0; i < 4; i++) {
                consumer.vertex(entry.getPositionMatrix(),
                                pos[i][0] / 16.0F, pos[i][1] / 16.0F, pos[i][2] / 16.0F)
                        .color(shade * r, shade * g, shade * b, 1.0F)
                        .texture(0.5F, 0.5F)
                        .overlay(OverlayTexture.DEFAULT_UV)
                        .light(light)
                        .normal(entry.getNormalMatrix(), n[0], n[1], n[2])
                        .next();
            }
        }
    }

    private static float rotationOf(final net.minecraft.util.math.Direction facing) {
        return switch (facing) {
            case NORTH -> 180.0F;
            case EAST -> 90.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
    }

    private static RenderLayer cutoutLayerOf(final String texture) {
        return RenderLayer.getEntityCutoutNoCull(new Identifier("mtrlte", texture + ".png"));
    }
}
