
package dev.js.mtrheadlight.xiamen.pids;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

final class PidsXiamenText {

    private PidsXiamenText() {
    }

    record Segment(String text, float size, int color) {
    }

    static void drawRun(final MatrixStack matrices, final TextRenderer textRenderer,
                        final VertexConsumerProvider.Immediate immediate, final Segment[] segments,
                        final float x, final float boxTop, final float boxHeight,
                        final PidsXiamenLayout.HAlign align, final float maxWidth,
                        final float clipLeft, final float clipRight) {
        if (segments == null || segments.length == 0) {
            return;
        }

        float total = 0.0F;
        for (final Segment segment : segments) {
            total += width(textRenderer, segment.text(), segment.size());
        }
        float shrink = 1.0F;
        if (maxWidth > 0.0F && total > maxWidth) {
            shrink = maxWidth / total;
            total = maxWidth;
        }

        final float startX = x + switch (align) {
            case LEFT -> 0.0F;
            case CENTER -> -total * 0.5F;
            case RIGHT -> -total;
        };

        final float bottom = boxTop + boxHeight;
        float cursor = startX;

        final boolean clip = !Float.isInfinite(clipLeft) || !Float.isInfinite(clipRight);
        final Matrix4f world = clip ? new Matrix4f(matrices.peek().getPositionMatrix()) : null;
        final VertexConsumerProvider provider = clip
                ? new ClippingProvider(immediate, clipLeft, clipRight, world)
                : immediate;
        for (final Segment segment : segments) {
            if (segment.text() == null || segment.text().isEmpty()) {
                continue;
            }
            final float size = Math.max(1.0F, segment.size() * shrink);
            final float scale = size / PidsXiamenLayout.FONT_UNIT_PX;
            blit(textRenderer, provider, segment.text(), cursor, bottom - size, scale,
                    segment.color(), clip ? new MatrixStack() : matrices);
            cursor += textRenderer.getWidth(segment.text()) * scale;
        }
    }

    static float width(final TextRenderer textRenderer, final String text, final float size) {
        if (text == null || text.isEmpty()) {
            return 0.0F;
        }
        return textRenderer.getWidth(text) * (size / PidsXiamenLayout.FONT_UNIT_PX);
    }

    private static void blit(final TextRenderer textRenderer, final VertexConsumerProvider provider,
                             final String text, final float x, final float yTop, final float scale,
                             final int color, final MatrixStack stack) {
        stack.push();
        try {
            stack.translate(x, yTop, 0.0F);
            stack.scale(scale, scale, 1.0F);
            textRenderer.draw(text, 0.0F, 0.0F, color, false,
                    stack.peek().getPositionMatrix(), provider,
                    TextRenderer.TextLayerType.NORMAL, 0,
                    PidsXiamenLayout.FULL_LIGHT);
        } finally {
            stack.pop();
        }
    }

    private static final class ClippingProvider implements VertexConsumerProvider {

        private final VertexConsumerProvider delegate;
        private final float left;
        private final float right;

        private final Matrix4f world;

        private final ClippingConsumer consumer;

        ClippingProvider(final VertexConsumerProvider delegate, final float left, final float right,
                         final Matrix4f world) {
            this.delegate = delegate;
            this.left = left;
            this.right = right;
            this.world = world;
            this.consumer = new ClippingConsumer(left, right, world);
        }

        @Override
        public VertexConsumer getBuffer(final RenderLayer layer) {

            this.consumer.bind(this.delegate.getBuffer(layer));
            return this.consumer;
        }
    }

    private static final class ClippingConsumer implements VertexConsumer {

        private VertexConsumer delegate;
        private final float left;
        private final float right;

        private final Matrix4f world;

        private final float[] xs = new float[4];
        private final float[] ys = new float[4];
        private final float[] zs = new float[4];
        private final float[] us = new float[4];
        private final float[] vs = new float[4];

        private int count;
        private int done;

        private int red = 255;
        private int green = 255;
        private int blue = 255;
        private int alpha = 255;
        private int lightU = -1;
        private int lightV = -1;
        private int overlayU;
        private int overlayV;
        private boolean hasOverlay;
        private boolean hasNormal;
        private float nx;
        private float ny = 1.0F;
        private float nz;

        private final Vector4f vector = new Vector4f();

        ClippingConsumer(final float left, final float right, final Matrix4f world) {
            this.left = left;
            this.right = right;
            this.world = world;
        }

        void bind(final VertexConsumer delegate) {
            this.delegate = delegate;
        }

        @Override
        public VertexConsumer vertex(final double x, final double y, final double z) {
            this.raw((float) x, (float) y, (float) z);
            return this;
        }

        @Override
        public VertexConsumer vertex(final Matrix4f matrix, final float x, final float y, final float z) {
            this.vector.set(x, y, z, 1.0F);
            matrix.transform(this.vector);
            this.raw(this.vector.x(), this.vector.y(), this.vector.z());
            return this;
        }

        private void raw(final float x, final float y, final float z) {
            if (this.count >= 4) {

                this.flush();
            }
            this.xs[this.count] = x;
            this.ys[this.count] = y;
            this.zs[this.count] = z;
            this.count++;
        }

        @Override
        public VertexConsumer color(final int r, final int g, final int b, final int a) {
            this.red = r;
            this.green = g;
            this.blue = b;
            this.alpha = a;
            return this;
        }

        @Override
        public VertexConsumer texture(final float u, final float v) {
            if (this.count > 0) {
                this.us[this.count - 1] = u;
                this.vs[this.count - 1] = v;
            }
            return this;
        }

        @Override
        public VertexConsumer overlay(final int u, final int v) {
            this.overlayU = u;
            this.overlayV = v;
            this.hasOverlay = true;
            return this;
        }

        @Override
        public VertexConsumer light(final int u, final int v) {
            this.lightU = u;
            this.lightV = v;
            return this;
        }

        @Override
        public VertexConsumer normal(final float x, final float y, final float z) {
            this.nx = x;
            this.ny = y;
            this.nz = z;
            this.hasNormal = true;
            return this;
        }

        @Override
        public void fixedColor(final int r, final int g, final int b, final int a) {
            if (this.delegate != null) {
                this.delegate.fixedColor(r, g, b, a);
            }
        }

        @Override
        public void unfixColor() {
            if (this.delegate != null) {
                this.delegate.unfixColor();
            }
        }

        @Override
        public void next() {

            this.done++;
            if (this.done >= 4) {
                this.flush();
            }
        }

        private void flush() {
            final int n = this.count;
            this.count = 0;
            this.done = 0;
            if (n <= 0) {
                return;
            }
            if (n < 4) {

                for (int i = 0; i < n; i++) {
                    this.emit(this.xs[i], this.ys[i], this.zs[i], this.us[i], this.vs[i]);
                }
                return;
            }

            float x0 = this.xs[0];
            float x1 = this.xs[0];
            int i0 = 0;
            int i1 = 0;
            for (int i = 1; i < 4; i++) {
                if (this.xs[i] < x0) {
                    x0 = this.xs[i];
                    i0 = i;
                }
                if (this.xs[i] > x1) {
                    x1 = this.xs[i];
                    i1 = i;
                }
            }

            if (x1 <= this.left || x0 >= this.right) {
                return;
            }

            final float dx = x1 - x0;
            final float uAtLeft = this.us[i0];
            final float du = this.us[i1] - uAtLeft;
            for (int i = 0; i < 4; i++) {
                final float clamped = Math.max(this.left, Math.min(this.right, this.xs[i]));
                final float u;
                if (Math.abs(dx) < 1.0E-4F || Math.abs(du) < 1.0E-6F) {

                    u = this.us[i];
                } else {
                    u = uAtLeft + (clamped - x0) / dx * du;
                }
                this.emit(clamped, this.ys[i], this.zs[i], u, this.vs[i]);
            }
        }

        private void emit(final float x, final float y, final float z, final float u, final float v) {
            if (this.delegate == null) {

                return;
            }

            this.delegate.vertex(this.world, x, y, z)
                    .color(this.red, this.green, this.blue, this.alpha)
                    .texture(u, v);
            if (this.hasOverlay) {
                this.delegate.overlay(this.overlayU, this.overlayV);
            }
            if (this.lightU >= 0) {
                this.delegate.light(this.lightU, this.lightV);
            }
            if (this.hasNormal) {
                this.delegate.normal(this.nx, this.ny, this.nz);
            }
            this.delegate.next();
        }
    }
}
