
package dev.js.mtrheadlight.clock;

import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class ClockRenderer implements BlockEntityRenderer<ClockBlockEntity> {

    public static final int RENDER_DISTANCE = 384;

    private static final Identifier SOLID_TEXTURE = new Identifier("mtrlte", "textures/block/white.png");

    private static final RenderLayer LIT_LAYER = RenderLayer.getEntityCutoutNoCull(SOLID_TEXTURE);

    private static final double BACK_PLANE = -0.484D;

    private static final double DISC_DEPTH = BACK_PLANE;

    private static final double TICK_DEPTH = BACK_PLANE + 0.002D;

    private static final double HOUR_DEPTH = BACK_PLANE + 0.008D;
    private static final double MINUTE_DEPTH = BACK_PLANE + 0.011D;
    private static final double SECOND_DEPTH = BACK_PLANE + 0.014D;
    private static final double HUB_DEPTH = BACK_PLANE + 0.020D;

    private static final double TWO_PI = Math.PI * 2.0D;

    private final TextRenderer textRenderer;

    public ClockRenderer(final BlockEntityRendererFactory.Context context) {
        this.textRenderer = context.getTextRenderer();
    }

    @Override
    public boolean rendersOutsideBoundingBox(final ClockBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return RENDER_DISTANCE;
    }

    @Override
    public void render(final ClockBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final World world = entity.getWorld();
        final BlockState state = world != null ? world.getBlockState(entity.getPos()) : entity.getCachedState();
        if (!(state.getBlock() instanceof ClockBlock)) {
            return;
        }

        final ClockConfig cfg = entity.effectiveConfig();
        final Direction facing = state.get(ClockBlock.FACING);

        final double seconds = entity.displaySeconds(tickDelta);

        final double faceRadius = cfg.faceRadius;
        final double tickRadius = cfg.tickRadius;
        final int segments = segmentsFor(Math.max(faceRadius, tickRadius));

        final Frame frame = new Frame(facing);

        final int lightCoord = lightFor(world, entity.getPos(), cfg, light);
        frame.light = lightCoord;
        frame.normals = matrices.peek().getNormalMatrix();

        final int face = opaque(cfg.faceColor);
        final int tick = opaque(cfg.tickColor);
        final int hourHand = opaque(cfg.hourColor);
        final int minuteHand = opaque(cfg.minuteColor);
        final int secondHand = opaque(cfg.secondColor);
        final int hub = opaque(cfg.hubColor);

        final VertexConsumer vc = vertexConsumers.getBuffer(LIT_LAYER);
        final Matrix4f matrix = matrices.peek().getPositionMatrix();

        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        try {

            if (cfg.showFace) {
                frame.depth = DISC_DEPTH;
                this.disc(vc, matrix, frame, faceRadius, face, segments);
            }

            if (cfg.showTicks) {
                frame.depth = TICK_DEPTH;
                this.ticks(vc, matrix, frame, cfg, tick, faceRadius, tickRadius, matrices, vertexConsumers);
            }

            if (cfg.showHour) {
                frame.depth = HOUR_DEPTH;
                this.hand(vc, matrix, frame, ClockTime.hourFraction(seconds),
                        cfg.hourLength, Math.max(0.012D, faceRadius * 0.075D), hourHand);
            }
            if (cfg.showMinute) {
                frame.depth = MINUTE_DEPTH;
                this.hand(vc, matrix, frame, ClockTime.minuteFraction(seconds),
                        cfg.minuteLength, Math.max(0.010D, faceRadius * 0.055D), minuteHand);
            }
            if (cfg.showSecond) {
                frame.depth = SECOND_DEPTH;
                this.hand(vc, matrix, frame, ClockTime.secondFraction(seconds),
                        cfg.secondLength, Math.max(0.006D, faceRadius * 0.028D), secondHand);
            }

            if (cfg.showHub) {
                frame.depth = HUB_DEPTH;
                this.disc(vc, matrix, frame, Math.min(faceRadius, faceRadius * 0.04D + 0.03D), hub,
                        Math.max(16, segments / 3));
            }
        } finally {

            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void disc(final VertexConsumer vc, final Matrix4f matrix, final Frame frame,
                      final double radius, final int color, final int segments) {
        if (radius <= 0.0D) {
            return;
        }
        for (int i = 0; i < segments; i++) {
            final double t0 = TWO_PI * i / segments;
            final double t1 = TWO_PI * (i + 1) / segments;
            final double tm = (t0 + t1) * 0.5D;
            frame.vertex(vc, matrix, 0.0D, 0.0D, color);
            frame.vertex(vc, matrix, Math.sin(t0) * radius, Math.cos(t0) * radius, color);
            frame.vertex(vc, matrix, Math.sin(tm) * radius, Math.cos(tm) * radius, color);
            frame.vertex(vc, matrix, Math.sin(t1) * radius, Math.cos(t1) * radius, color);
        }
    }

    private void hand(final VertexConsumer vc, final Matrix4f matrix, final Frame frame,
                      final double fraction, final double length, final double width, final int color) {
        final double theta = fraction * TWO_PI;
        final double dx = Math.sin(theta);
        final double dy = Math.cos(theta);

        final double px = Math.cos(theta);
        final double py = -Math.sin(theta);
        final double baseHalf = width * 0.5D;
        final double tipHalf = width * 0.16D;
        final double tail = length * 0.10D;

        frame.vertex(vc, matrix, -dx * tail + px * baseHalf, -dy * tail + py * baseHalf, color);
        frame.vertex(vc, matrix, dx * length + px * tipHalf, dy * length + py * tipHalf, color);
        frame.vertex(vc, matrix, dx * length - px * tipHalf, dy * length - py * tipHalf, color);
        frame.vertex(vc, matrix, -dx * tail - px * baseHalf, -dy * tail - py * baseHalf, color);
    }

    private void ticks(final VertexConsumer vc, final Matrix4f matrix, final Frame frame,
                       final ClockConfig cfg, final int color, final double faceRadius,
                       final double tickRadius, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers) {
        if (cfg.tickStyle == ClockConfig.TickStyle.NONE) {
            return;
        }
        final double radius = Math.max(0.05D, faceRadius);
        final double ring = tickRadius;
        for (int i = 0; i < 12; i++) {
            final double theta = TWO_PI * i / 12.0D;
            final double dx = Math.sin(theta);
            final double dy = Math.cos(theta);
            final double px = Math.cos(theta);
            final double py = -Math.sin(theta);

            final double weight = i == 0 ? 1.35D : 1.0D;

            switch (cfg.tickStyle) {
                case BAR -> {
                    final double inner = ring - radius * 0.085D * weight;
                    final double outer = ring + radius * 0.045D * weight;
                    final double half = Math.max(0.004D, radius * 0.014D * weight);
                    frame.vertex(vc, matrix, dx * inner + px * half, dy * inner + py * half, color);
                    frame.vertex(vc, matrix, dx * outer + px * half, dy * outer + py * half, color);
                    frame.vertex(vc, matrix, dx * outer - px * half, dy * outer - py * half, color);
                    frame.vertex(vc, matrix, dx * inner - px * half, dy * inner - py * half, color);
                }
                case DOT -> {

                    final double r = Math.max(0.006D, radius * 0.026D * weight);
                    final double cx = dx * ring;
                    final double cy = dy * ring;
                    frame.vertex(vc, matrix, cx, cy, color);
                    frame.vertex(vc, matrix, cx + px * r, cy + py * r, color);
                    frame.vertex(vc, matrix, cx + dx * r, cy + dy * r, color);
                    frame.vertex(vc, matrix, cx - px * r, cy - py * r, color);
                }
                case SQUARE -> {
                    final double h = Math.max(0.006D, radius * 0.028D * weight);
                    final double cx = dx * ring;
                    final double cy = dy * ring;
                    frame.vertex(vc, matrix, cx + px * h + dx * h, cy + py * h + dy * h, color);
                    frame.vertex(vc, matrix, cx - px * h + dx * h, cy - py * h + dy * h, color);
                    frame.vertex(vc, matrix, cx - px * h - dx * h, cy - py * h - dy * h, color);
                    frame.vertex(vc, matrix, cx + px * h - dx * h, cy + py * h - dy * h, color);
                }
                case TRIANGLE -> {
                    final double apex = ring + radius * 0.05D * weight;
                    final double base = ring - radius * 0.045D * weight;
                    final double half = Math.max(0.006D, radius * 0.026D * weight);

                    frame.vertex(vc, matrix, dx * apex, dy * apex, color);
                    frame.vertex(vc, matrix, dx * base + px * half, dy * base + py * half, color);
                    frame.vertex(vc, matrix, dx * base - px * half, dy * base - py * half, color);
                    frame.vertex(vc, matrix, dx * apex, dy * apex, color);
                }
                case ARABIC, ROMAN -> {
                    final String label = cfg.tickStyle == ClockConfig.TickStyle.ARABIC
                            ? Integer.toString(i == 0 ? 12 : i)
                            : ROMAN[i == 0 ? 11 : i - 1];
                    this.numeral(matrices, vertexConsumers, frame, dx * ring, dy * ring, radius,
                            label, color);
                }
                default -> {
                }
            }
        }
    }

    private static final String[] ROMAN = {
            "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII",
    };

    private void numeral(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                         final Frame frame, final double a, final double b, final double radius,
                         final String label, final int color) {
        final float scale = (float) (radius * 0.0145D);
        if (scale <= 0.0F) {
            return;
        }
        final Vec3d at = frame.point(a, b);
        final Matrix4f rot = new Matrix4f(
                (float) frame.right.x, (float) frame.right.y, (float) frame.right.z, 0.0F,
                (float) -frame.up.x, (float) -frame.up.y, (float) -frame.up.z, 0.0F,
                (float) frame.normal.x, (float) frame.normal.y, (float) frame.normal.z, 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F);
        final Matrix4f local = new Matrix4f()
                .translation((float) at.x, (float) at.y, (float) at.z)
                .mul(rot)
                .scale(scale);
        final Matrix4f finalMatrix = new Matrix4f(matrices.peek().getPositionMatrix()).mul(local);

        final int width = this.textRenderer.getWidth(label);
        this.textRenderer.draw(label, -width / 2.0F, -4.0F, color | 0xFF000000, false, finalMatrix,
                vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0,
                frame.light);
    }

    public static int segmentsFor(final double radius) {
        final double t = MathHelper.clamp((radius - 4.0D) / 12.0D, 0.0D, 1.0D);
        return (int) Math.round(48.0D + 144.0D * t);
    }

    public static int lightFor(final World world, final BlockPos pos, final ClockConfig cfg,
                               final int fallbackLight) {
        if (world == null) {
            return fallbackLight;
        }
        final boolean daylight = isDaylight(world);
        if (cfg.glow == ClockConfig.GlowMode.ALWAYS
                || (cfg.glow == ClockConfig.GlowMode.DAY && daylight)
                || (cfg.glow == ClockConfig.GlowMode.NIGHT && !daylight)) {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }
        return WorldRenderer.getLightmapCoordinates(world, pos);
    }

    public static boolean isDaylight(final World world) {
        if (world == null) {
            return true;
        }
        if (world.getDimension().hasFixedTime()) {
            return true;
        }
        return world.getAmbientDarkness() < 4;
    }

    public static int opaque(final int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    private static final class Frame {

        private final Vec3d normal;

        private final Vec3d right;

        private final Vec3d up;

        private double depth;

        private int light;

        private Matrix3f normals;

        Frame(final Direction facing) {
            this.normal = Vec3d.of(facing.getVector());
            final Vec3d worldUp = facing.getAxis().isHorizontal()
                    ? new Vec3d(0.0D, 1.0D, 0.0D)
                    : new Vec3d(0.0D, 0.0D, 1.0D);
            this.right = worldUp.crossProduct(this.normal).normalize();
            this.up = this.normal.crossProduct(this.right).normalize();
        }

        Vec3d point(final double a, final double b) {
            return new Vec3d(
                    0.5D + this.right.x * a + this.up.x * b + this.normal.x * this.depth,
                    0.5D + this.right.y * a + this.up.y * b + this.normal.y * this.depth,
                    0.5D + this.right.z * a + this.up.z * b + this.normal.z * this.depth);
        }

        void vertex(final VertexConsumer vc, final Matrix4f matrix, final double a, final double b,
                    final int argb) {
            final float x = (float) (0.5D + this.right.x * a + this.up.x * b + this.normal.x * this.depth);
            final float y = (float) (0.5D + this.right.y * a + this.up.y * b + this.normal.y * this.depth);
            final float z = (float) (0.5D + this.right.z * a + this.up.z * b + this.normal.z * this.depth);
            vc.vertex(matrix, x, y, z)
                    .color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)

                    .texture(0.0F, 0.0F)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(this.light)

                    .normal(this.normals,
                            (float) this.normal.x, (float) this.normal.y, (float) this.normal.z)
                    .next();
        }
    }
}
