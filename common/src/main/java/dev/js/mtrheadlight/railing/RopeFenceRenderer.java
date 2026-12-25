package dev.js.mtrheadlight.railing;

import java.util.List;

import dev.js.mtrheadlight.client.RenderDistance;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class RopeFenceRenderer implements BlockEntityRenderer<RopeFenceBlockEntity> {

    private static final Identifier ROPE_FLAT_WHITE = new Identifier("mtrlte", "textures/block/flat_white.png");

    private static final double HALF_HEIGHT = 0.6D / 16.0D;

    private static final int MAX_ICONS = 512;

    private static RenderLayer layer;

    public RopeFenceRenderer(final BlockEntityRendererFactory.Context context) {
    }

    @Override
    public boolean rendersOutsideBoundingBox(final RopeFenceBlockEntity entity) {

        return true;
    }

    @Override
    public int getRenderDistance() {
        return RenderDistance.blocks();
    }

    @Override
    public boolean isInRenderDistance(final RopeFenceBlockEntity entity, final Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    @Override
    public void render(final RopeFenceBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        final BlockPos self = entity.getPos();
        final BlockState selfState = world.getBlockState(self);
        if (!(selfState.getBlock() instanceof RopeFenceBlock)) {
            return;
        }
        final int selfRotation = RopeFenceBlock.rotationOf(selfState);
        if ((selfRotation & 1) == 1) {
            renderColumn(selfState, selfRotation, matrices, vertexConsumers, light, overlay);
        }
        final List<RopeFenceBlockEntity.Link> links = entity.linkEntries();
        if (links.isEmpty()) {
            return;
        }
        final long nowMs = System.currentTimeMillis();
        for (final RopeFenceBlockEntity.Link link : links) {
            final BlockPos peer = link.pos();
            if (peer == null || peer.equals(self) || self.asLong() >= peer.asLong()) {

                continue;
            }
            final BlockState peerState = world.getBlockState(peer);
            if (!(peerState.getBlock() instanceof RopeFenceBlock)) {
                continue;
            }
            if (world.getBlockEntity(peer) instanceof RopeFenceBlockEntity back && !back.hasLink(self)) {

                continue;
            }

            final RopeConfig cfg = link.config();
            final int tint = cfg.color & 0xFFFFFF;
            final float tintR = ((tint >> 16) & 0xFF) / 255.0F;
            final float tintG = ((tint >> 8) & 0xFF) / 255.0F;
            final float tintB = (tint & 0xFF) / 255.0F;
            final VertexConsumer consumer = vertexConsumers.getBuffer(layer());
            final int peerRotation = RopeFenceBlock.rotationOf(peerState);
            final int[] pair = RopeFenceBlock.shortestPair(self, selfRotation, peer, peerRotation);

            final Vec3d from = RopeFenceBlock.connectorPoint(self, selfRotation, pair[0])
                    .subtract(self.getX(), self.getY(), self.getZ());
            final Vec3d to = RopeFenceBlock.connectorPoint(peer, peerRotation, pair[1])
                    .subtract(self.getX(), self.getY(), self.getZ());
            final double straight = from.distanceTo(to);
            if (straight < 1.0E-4D) {
                continue;
            }
            final double sagBlocks = cfg.sag <= 0.0D ? 0.0D : cfg.sag * Math.min(1.0D, straight / 4.0D);
            final Curve curve = new Curve(from, to, sagBlocks, straight);
            drawRibbon(matrices, consumer, curve, light, overlay, tintR, tintG, tintB);
            if (!RopeIconCache.sourceOf(cfg).isEmpty()) {
                drawIcons(curve, cfg, matrices, vertexConsumers, light, overlay, nowMs);
            }
        }
    }

    private static void renderColumn(final BlockState state, final int rotation, final MatrixStack matrices,
                                     final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        final BlockState fullModelState = state.with(RopeFenceBlock.ROTATION, 0);
        matrices.push();
        matrices.translate(0.5D, 0.0D, 0.5D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-rotation * 45.0F));
        matrices.translate(-0.5D, 0.0D, -0.5D);
        MinecraftClient.getInstance().getBlockRenderManager()
                .renderBlockAsEntity(fullModelState, matrices, vertexConsumers, light, overlay);
        matrices.pop();
    }

    private static RenderLayer layer() {
        if (layer == null) {
            layer = RenderLayer.getEntitySolid(ROPE_FLAT_WHITE);
        }
        return layer;
    }

    private static final class Curve {
        final Vec3d from;
        final Vec3d to;
        final double sag;
        final double length;
        final Vec3d horizontalNormal;

        Curve(final Vec3d from, final Vec3d to, final double sag, final double length) {
            this.from = from;
            this.to = to;
            this.sag = sag;
            this.length = length;
            Vec3d h = new Vec3d(to.x - from.x, 0.0D, to.z - from.z);
            if (h.lengthSquared() < 1.0E-8D) {
                h = new Vec3d(1.0D, 0.0D, 0.0D);
            }
            h = h.normalize();
            Vec3d n = h.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D));
            if (n.lengthSquared() < 1.0E-8D) {
                n = new Vec3d(1.0D, 0.0D, 0.0D);
            }
            this.horizontalNormal = n.normalize();
        }

        Vec3d point(final double t) {
            final double c = Math.max(0.0D, Math.min(1.0D, t));
            Vec3d p = this.from.add(this.to.subtract(this.from).multiply(c));
            if (this.sag > 0.0D) {
                p = p.add(0.0D, -this.sag * 4.0D * c * (1.0D - c), 0.0D);
            }
            return p;
        }

        Vec3d tangent(final double t) {
            final double e = 0.0005D;
            final double a = Math.max(0.0D, t - e);
            final double b = Math.min(1.0D, t + e);
            Vec3d d = point(b).subtract(point(a));
            final double l = d.length();
            if (l < 1.0E-8D) {
                d = this.to.subtract(this.from);
                final double l2 = d.length();
                return l2 < 1.0E-8D ? new Vec3d(1.0D, 0.0D, 0.0D) : d.multiply(1.0D / l2);
            }
            return d.multiply(1.0D / l);
        }

        Vec3d bandUp(final double t) {
            Vec3d up = this.horizontalNormal.crossProduct(tangent(t));
            if (up.lengthSquared() < 1.0E-8D) {
                up = new Vec3d(0.0D, 1.0D, 0.0D);
            }
            up = up.normalize();
            if (up.y < 0.0D) {
                up = up.multiply(-1.0D);
            }
            return up;
        }
    }

    private static void drawRibbon(final MatrixStack matrices, final VertexConsumer consumer,
                                   final Curve curve, final int light, final int overlay,
                                   final float r, final float g, final float b) {
        final double length = curve.length;
        final int segments = Math.max(4, Math.min(96, (int) Math.ceil(length * 6.0D)));
        final MatrixStack.Entry entry = matrices.peek();
        for (int i = 0; i < segments; i++) {
            final double t0 = (double) i / (double) segments;
            final double t1 = (double) (i + 1) / (double) segments;

            final Vec3d up0 = curve.bandUp(t0);
            final Vec3d up1 = curve.bandUp(t1);
            final Vec3d a = curve.point(t0).subtract(curve.tangent(t0).multiply(i == 0 ? 0.0D : 0.002D));
            final Vec3d bb = curve.point(t1).add(curve.tangent(t1).multiply(i == segments - 1 ? 0.0D : 0.002D));
            final Vec3d p0 = a.add(up0.multiply(HALF_HEIGHT));
            final Vec3d p1 = a.subtract(up0.multiply(HALF_HEIGHT));
            final Vec3d p2 = bb.subtract(up1.multiply(HALF_HEIGHT));
            final Vec3d p3 = bb.add(up1.multiply(HALF_HEIGHT));
            Vec3d faceNormal = p1.subtract(p0).crossProduct(p2.subtract(p0));
            if (faceNormal.lengthSquared() < 1.0E-8D) {
                faceNormal = new Vec3d(0.0D, 1.0D, 0.0D);
            }
            faceNormal = faceNormal.normalize();
            final float nx = (float) faceNormal.x;
            final float ny = (float) faceNormal.y;
            final float nz = (float) faceNormal.z;

            vertex(consumer, entry, p0, 0.0F, 0.0F, light, overlay, nx, ny, nz, r, g, b);
            vertex(consumer, entry, p1, 0.0F, 1.0F, light, overlay, nx, ny, nz, r, g, b);
            vertex(consumer, entry, p2, 1.0F, 1.0F, light, overlay, nx, ny, nz, r, g, b);
            vertex(consumer, entry, p3, 1.0F, 0.0F, light, overlay, nx, ny, nz, r, g, b);

            vertex(consumer, entry, p3, 1.0F, 0.0F, light, overlay, -nx, -ny, -nz, r, g, b);
            vertex(consumer, entry, p2, 1.0F, 1.0F, light, overlay, -nx, -ny, -nz, r, g, b);
            vertex(consumer, entry, p1, 0.0F, 1.0F, light, overlay, -nx, -ny, -nz, r, g, b);
            vertex(consumer, entry, p0, 0.0F, 0.0F, light, overlay, -nx, -ny, -nz, r, g, b);
        }
    }

    private static void drawIcons(final Curve curve, final RopeConfig cfg, final MatrixStack matrices,
                                  final VertexConsumerProvider vertexConsumers, final int light,
                                  final int overlay, final long nowMs) {

        final String source = RopeIconCache.sourceOf(cfg);
        if (source.isEmpty()) {
            return;
        }
        final Identifier frameId = RopeIconCache.frameOf(source, nowMs);
        if (frameId == null) {
            return;
        }
        final RenderLayer iconLayer = RopeIconCache.layer(frameId);
        if (iconLayer == null) {
            return;
        }
        final double width = Math.max(RopeConfig.MIN_SIZE, cfg.iconWidth);
        final double height = Math.max(RopeConfig.MIN_SIZE, cfg.iconHeight);
        final double gap = Math.max(0.0D, cfg.spacing);
        double pitch = width + gap;
        if (pitch < 0.05D) {
            pitch = 0.05D;
        }
        final double length = curve.length;
        final VertexConsumer consumer = vertexConsumers.getBuffer(iconLayer);
        final MatrixStack.Entry entry = matrices.peek();
        final double halfH = height * 0.5D;
        int count = 0;
        for (double s = 0.0D; s + width <= length + 1.0E-4D && count < MAX_ICONS; s += pitch, count++) {
            final double t0 = Math.max(0.0D, Math.min(1.0D, s / length));
            final double t1 = Math.max(0.0D, Math.min(1.0D, (s + width) / length));
            final Vec3d up0 = curve.bandUp(t0);
            final Vec3d up1 = curve.bandUp(t1);
            final Vec3d c0 = curve.point(t0);
            final Vec3d c1 = curve.point(t1);
            final Vec3d p0 = c0.add(up0.multiply(halfH));
            final Vec3d p1 = c0.subtract(up0.multiply(halfH));
            final Vec3d p2 = c1.subtract(up1.multiply(halfH));
            final Vec3d p3 = c1.add(up1.multiply(halfH));
            Vec3d normal = p1.subtract(p0).crossProduct(p2.subtract(p0));
            if (normal.lengthSquared() < 1.0E-8D) {
                normal = new Vec3d(0.0D, 0.0D, 1.0D);
            }
            normal = normal.normalize();

            final Vec3d offset = normal.multiply(0.004D);
            drawIconQuad(consumer, entry, p0.add(offset), p1.add(offset), p2.add(offset), p3.add(offset),
                    light, overlay, normal, false);

            drawIconQuad(consumer, entry, p0.subtract(offset), p1.subtract(offset), p2.subtract(offset),
                    p3.subtract(offset), light, overlay, normal, true);
        }
    }

    private static void drawIconQuad(final VertexConsumer consumer, final MatrixStack.Entry entry,
                                     final Vec3d p0, final Vec3d p1, final Vec3d p2, final Vec3d p3,
                                     final int light, final int overlay, final Vec3d normal, final boolean mirrorU) {
        final float nx = (float) normal.x;
        final float ny = (float) normal.y;
        final float nz = (float) normal.z;
        final float uLeft = mirrorU ? 1.0F : 0.0F;
        final float uRight = mirrorU ? 0.0F : 1.0F;
        vertex(consumer, entry, p0, uLeft, 0.0F, light, overlay, nx, ny, nz, 1.0F, 1.0F, 1.0F);
        vertex(consumer, entry, p1, uLeft, 1.0F, light, overlay, nx, ny, nz, 1.0F, 1.0F, 1.0F);
        vertex(consumer, entry, p2, uRight, 1.0F, light, overlay, nx, ny, nz, 1.0F, 1.0F, 1.0F);
        vertex(consumer, entry, p3, uRight, 0.0F, light, overlay, nx, ny, nz, 1.0F, 1.0F, 1.0F);
    }

    private static void vertex(final VertexConsumer consumer, final MatrixStack.Entry entry, final Vec3d pos,
                               final float u, final float v, final int light, final int overlay,
                               final float nx, final float ny, final float nz,
                               final float r, final float g, final float b) {
        consumer.vertex(entry.getPositionMatrix(), (float) pos.x, (float) pos.y, (float) pos.z)
                .color(r, g, b, 1.0F)
                .texture(u, v)
                .overlay(overlay)
                .light(light)
                .normal(entry.getNormalMatrix(), nx, ny, nz)
                .next();
    }
}
