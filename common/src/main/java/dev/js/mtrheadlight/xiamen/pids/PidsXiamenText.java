
package dev.js.mtrheadlight.xiamen.pids;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PidsXiamenText {

    private PidsXiamenText() {
    }

    static final Identifier HEITI = new Identifier("mtrlte", "heiti");

    static final Style FONT = Style.EMPTY.withFont(HEITI);

    static Style font() {
        return FONT;
    }

    static Text styled(final String text) {
        return styled(text, HEITI);
    }

    static Text styled(final String text, final Identifier font) {
        return Text.literal(text == null ? "" : text)
                .setStyle(Style.EMPTY.withFont(font == null ? HEITI : font));
    }

    static Text styled(final Text text) {
        if (text == null) {
            return Text.empty().setStyle(FONT);
        }
        return text.copy().styled(style -> style.withFont(HEITI));
    }

    public record Segment(String text, float size, int color) {
    }

    public static void drawRun(final MatrixStack matrices, final TextRenderer textRenderer,
                        final VertexConsumerProvider immediate, final Segment[] segments,
                        final float x, final float boxTop, final float boxHeight,
                        final PidsXiamenLayout.HAlign align, final float maxWidth,
                        final float clipLeft, final float clipRight) {
        drawRun(matrices, textRenderer, immediate, segments, x, boxTop, boxHeight, align, maxWidth,
                clipLeft, clipRight, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
    }

    public static void drawRun(final MatrixStack matrices, final TextRenderer textRenderer,
                        final VertexConsumerProvider immediate, final Segment[] segments,
                        final float x, final float boxTop, final float boxHeight,
                        final PidsXiamenLayout.HAlign align, final float maxWidth,
                        final float clipLeft, final float clipRight,
                        final float clipTop, final float clipBottom) {
        drawRun(matrices, textRenderer, immediate, segments, x, boxTop, boxHeight, align, maxWidth,
                clipLeft, clipRight, clipTop, clipBottom, HEITI);
    }

    public static void drawRun(final MatrixStack matrices, final TextRenderer textRenderer,
                        final VertexConsumerProvider immediate, final Segment[] segments,
                        final float x, final float boxTop, final float boxHeight,
                        final PidsXiamenLayout.HAlign align, final float maxWidth,
                        final float clipLeft, final float clipRight,
                        final float clipTop, final float clipBottom, final Identifier font) {
        if (segments == null || segments.length == 0) {
            return;
        }

        float total = 0.0F;
        for (final Segment segment : segments) {
            total += width(textRenderer, segment.text(), segment.size(), font);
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

        final boolean clip = !Float.isInfinite(clipLeft) || !Float.isInfinite(clipRight)
                || !Float.isInfinite(clipTop) || !Float.isInfinite(clipBottom);
        final Matrix4f world = clip ? new Matrix4f(matrices.peek().getPositionMatrix()) : null;
        final VertexConsumerProvider provider = clip
                ? new ClippingProvider(immediate, clipLeft, clipRight, clipTop, clipBottom, world)
                : immediate;
        for (final Segment segment : segments) {
            if (segment.text() == null || segment.text().isEmpty()) {
                continue;
            }
            final float size = Math.max(1.0F, segment.size() * shrink);
            final float scale = size / PidsXiamenLayout.FONT_UNIT_PX;
            blit(textRenderer, provider, segment.text(), cursor, bottom - size, scale,
                    segment.color(), clip ? new MatrixStack() : matrices, font);
            cursor += textRenderer.getWidth(styled(segment.text(), font)) * scale;
        }
    }

    public static void drawRunWithPlane(final MatrixStack matrices, final TextRenderer textRenderer,
                                       final VertexConsumerProvider immediate,
                                       final Segment[] segments, final float x, final float boxTop,
                                       final float boxHeight, final PidsXiamenLayout.HAlign align,
                                       final float maxWidth, final Identifier font,
                                       final float clipLeft, final float clipRight,
                                       final float nx, final float ny, final float threshold) {
        if (segments == null || segments.length == 0) {
            return;
        }
        float total = 0.0F;
        for (final Segment segment : segments) {
            total += width(textRenderer, segment.text(), segment.size(), font);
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
        final Matrix4f world = new Matrix4f(matrices.peek().getPositionMatrix());
        final VertexConsumerProvider provider =
                new PlaneClippingProvider(immediate, clipLeft, clipRight, nx, ny, threshold, world);
        for (final Segment segment : segments) {
            if (segment.text() == null || segment.text().isEmpty()) {
                continue;
            }
            final float size = Math.max(1.0F, segment.size() * shrink);
            final float scale = size / PidsXiamenLayout.FONT_UNIT_PX;
            blit(textRenderer, provider, segment.text(), cursor, bottom - size, scale,
                    segment.color(), new MatrixStack(), font);
            cursor += textRenderer.getWidth(styled(segment.text(), font)) * scale;
        }
    }

    public static float width(final TextRenderer textRenderer, final String text, final float size) {
        return width(textRenderer, text, size, HEITI);
    }

    public static float width(final TextRenderer textRenderer, final String text, final float size,
                              final Identifier font) {
        if (text == null || text.isEmpty()) {
            return 0.0F;
        }
        return textRenderer.getWidth(styled(text, font)) * (size / PidsXiamenLayout.FONT_UNIT_PX);
    }

    private static void blit(final TextRenderer textRenderer, final VertexConsumerProvider provider,
                             final String text, final float x, final float yTop, final float scale,
                             final int color, final MatrixStack stack, final Identifier font) {
        stack.push();
        try {
            stack.translate(x, yTop, 0.0F);
            stack.scale(scale, scale, 1.0F);
            textRenderer.draw(styled(text, font), 0.0F, 0.0F, color, false,
                    stack.peek().getPositionMatrix(), provider,
                    TextRenderer.TextLayerType.NORMAL, 0,
                    PidsXiamenLayout.FULL_LIGHT);
        } finally {
            stack.pop();
        }
    }

    private static final class PlaneClippingProvider implements VertexConsumerProvider {

        private final VertexConsumerProvider delegate;
        private final float clipLeft;
        private final float clipRight;
        private final Matrix4f world;
        private final PlaneClippingConsumer consumer;

        PlaneClippingProvider(final VertexConsumerProvider delegate, final float clipLeft, final float clipRight,
                              final float nx, final float ny, final float threshold, final Matrix4f world) {
            this.delegate = delegate;
            this.clipLeft = clipLeft;
            this.clipRight = clipRight;
            this.world = world;
            this.consumer = new PlaneClippingConsumer(clipLeft, clipRight, nx, ny, threshold, world);
        }

        @Override
        public VertexConsumer getBuffer(final RenderLayer layer) {
            this.consumer.bind(this.delegate.getBuffer(layer));
            return this.consumer;
        }
    }

    private static final class PlaneClippingConsumer implements VertexConsumer {

        private VertexConsumer delegate;
        private final float clipLeft;
        private final float clipRight;
        private final float nx;
        private final float ny;
        private final float threshold;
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
        private float normalX;
        private float normalY = 1.0F;
        private float normalZ;

        private final Vector4f vector = new Vector4f();

        PlaneClippingConsumer(final float clipLeft, final float clipRight,
                              final float nx, final float ny, final float threshold,
                              final Matrix4f world) {
            this.clipLeft = clipLeft;
            this.clipRight = clipRight;
            this.nx = nx;
            this.ny = ny;
            this.threshold = threshold;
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
            this.normalX = x;
            this.normalY = y;
            this.normalZ = z;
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

            final float[] px = new float[12];
            final float[] py = new float[12];
            final float[] pz = new float[12];
            final float[] pu = new float[12];
            final float[] pv = new float[12];
            final float[] qx = new float[12];
            final float[] qy = new float[12];
            final float[] qz = new float[12];
            final float[] qu = new float[12];
            final float[] qv = new float[12];
            int m = n;
            for (int i = 0; i < n; i++) {
                px[i] = this.xs[i];
                py[i] = this.ys[i];
                pz[i] = this.zs[i];
                pu[i] = this.us[i];
                pv[i] = this.vs[i];
            }
            if (this.clipLeft > Float.NEGATIVE_INFINITY) {
                m = clipPlane(px, py, pz, pu, pv, m, 1.0F, 0.0F, this.clipLeft, qx, qy, qz, qu, qv);
                m = copy(qx, qy, qz, qu, qv, m, px, py, pz, pu, pv);
            }
            if (this.clipRight < Float.POSITIVE_INFINITY) {
                m = clipPlane(px, py, pz, pu, pv, m, -1.0F, 0.0F, -this.clipRight, qx, qy, qz, qu, qv);
                m = copy(qx, qy, qz, qu, qv, m, px, py, pz, pu, pv);
            }
            m = clipPlane(px, py, pz, pu, pv, m, this.nx, this.ny, this.threshold, qx, qy, qz, qu, qv);
            m = copy(qx, qy, qz, qu, qv, m, px, py, pz, pu, pv);
            if (m < 3) {
                return;
            }

            for (int i = 1; i < m - 1; i++) {
                this.emit(px[0], py[0], pz[0], pu[0], pv[0]);
                this.emit(px[i], py[i], pz[i], pu[i], pv[i]);
                this.emit(px[i + 1], py[i + 1], pz[i + 1], pu[i + 1], pv[i + 1]);
                this.emit(px[i + 1], py[i + 1], pz[i + 1], pu[i + 1], pv[i + 1]);
            }
        }

        private static int clipPlane(final float[] sx, final float[] sy, final float[] sz,
                                     final float[] su, final float[] sv, final int count,
                                     final float a, final float b, final float c,
                                     final float[] ox, final float[] oy, final float[] oz,
                                     final float[] ou, final float[] ov) {
            int m = 0;
            for (int i = 0; i < count; i++) {
                final int prev = (i + count - 1) % count;
                final float fPrev = a * sx[prev] + b * sy[prev] - c;
                final float fCur = a * sx[i] + b * sy[i] - c;
                final boolean inPrev = fPrev >= 0.0F;
                final boolean inCur = fCur >= 0.0F;
                if (inPrev != inCur) {
                    final float t = fPrev / (fPrev - fCur);
                    ox[m] = sx[prev] + (sx[i] - sx[prev]) * t;
                    oy[m] = sy[prev] + (sy[i] - sy[prev]) * t;
                    oz[m] = sz[prev] + (sz[i] - sz[prev]) * t;
                    ou[m] = su[prev] + (su[i] - su[prev]) * t;
                    ov[m] = sv[prev] + (sv[i] - sv[prev]) * t;
                    m++;
                }
                if (inCur) {
                    ox[m] = sx[i];
                    oy[m] = sy[i];
                    oz[m] = sz[i];
                    ou[m] = su[i];
                    ov[m] = sv[i];
                    m++;
                }
            }
            return m;
        }

        private static int copy(final float[] sx, final float[] sy, final float[] sz,
                                final float[] su, final float[] sv, final int count,
                                final float[] ox, final float[] oy, final float[] oz,
                                final float[] ou, final float[] ov) {
            for (int i = 0; i < count; i++) {
                ox[i] = sx[i];
                oy[i] = sy[i];
                oz[i] = sz[i];
                ou[i] = su[i];
                ov[i] = sv[i];
            }
            return count;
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
                this.delegate.normal(this.normalX, this.normalY, this.normalZ);
            }
            this.delegate.next();
        }
    }

    private static final class ClippingProvider implements VertexConsumerProvider {

        private final VertexConsumerProvider delegate;
        private final float left;
        private final float right;
        private final float top;
        private final float bottom;

        private final Matrix4f world;

        private final ClippingConsumer consumer;

        ClippingProvider(final VertexConsumerProvider delegate, final float left, final float right,
                         final float top, final float bottom, final Matrix4f world) {
            this.delegate = delegate;
            this.left = left;
            this.right = right;
            this.top = top;
            this.bottom = bottom;
            this.world = world;
            this.consumer = new ClippingConsumer(left, right, top, bottom, world);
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
        private final float top;
        private final float bottom;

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

        ClippingConsumer(final float left, final float right, final float top, final float bottom,
                         final Matrix4f world) {
            this.left = left;
            this.right = right;
            this.top = top;
            this.bottom = bottom;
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
            float y0 = this.ys[0];
            float y1 = this.ys[0];
            int j0 = 0;
            int j1 = 0;
            for (int i = 1; i < 4; i++) {
                if (this.xs[i] < x0) {
                    x0 = this.xs[i];
                    i0 = i;
                }
                if (this.xs[i] > x1) {
                    x1 = this.xs[i];
                    i1 = i;
                }
                if (this.ys[i] < y0) {
                    y0 = this.ys[i];
                    j0 = i;
                }
                if (this.ys[i] > y1) {
                    y1 = this.ys[i];
                    j1 = i;
                }
            }

            if (x1 <= this.left || x0 >= this.right || y1 <= this.top || y0 >= this.bottom) {
                return;
            }

            final float dx = x1 - x0;
            final float uAtLeft = this.us[i0];
            final float du = this.us[i1] - uAtLeft;
            final float dy = y1 - y0;
            final float vAtTop = this.vs[j0];
            final float dv = this.vs[j1] - vAtTop;
            final boolean clipY = !Float.isInfinite(this.top) || !Float.isInfinite(this.bottom);
            for (int i = 0; i < 4; i++) {
                final float clampedX = Math.max(this.left, Math.min(this.right, this.xs[i]));
                final float clampedY = clipY
                        ? Math.max(this.top, Math.min(this.bottom, this.ys[i])) : this.ys[i];
                final float u;
                if (Math.abs(dx) < 1.0E-4F || Math.abs(du) < 1.0E-6F) {

                    u = this.us[i];
                } else {
                    u = uAtLeft + (clampedX - x0) / dx * du;
                }
                final float v;
                if (!clipY || Math.abs(dy) < 1.0E-4F || Math.abs(dv) < 1.0E-6F) {
                    v = this.vs[i];
                } else {
                    v = vAtTop + (clampedY - y0) / dy * dv;
                }
                this.emit(clampedX, clampedY, this.zs[i], u, v);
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
