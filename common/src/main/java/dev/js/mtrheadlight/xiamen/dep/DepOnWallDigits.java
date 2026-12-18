
package dev.js.mtrheadlight.xiamen.dep;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;

final class DepOnWallDigits {

    private DepOnWallDigits() {
    }

    private static final int A = 1;
    private static final int B = 1 << 1;
    private static final int C = 1 << 2;
    private static final int D = 1 << 3;
    private static final int E = 1 << 4;
    private static final int F = 1 << 5;
    private static final int G = 1 << 6;

    private static final int[] GLYPHS = {
            A | B | C | D | E | F,
            B | C,
            A | B | G | E | D,
            A | B | G | C | D,
            F | G | B | C,
            A | F | G | C | D,
            A | F | G | E | C | D,
            A | B | C,
            A | B | C | D | E | F | G,
            A | B | C | D | F | G,
    };

    static float width(final String text, final float height) {
        if (text == null || text.isEmpty()) {
            return 0.0F;
        }
        final float digitWidth = height * DepOnWallLayout.LED_DIGIT_ASPECT;
        final float colonWidth = height * DepOnWallLayout.LED_COLON_WIDTH;
        final float gap = height * DepOnWallLayout.LED_DIGIT_GAP;

        float total = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            if (i > 0) {
                total += gap;
            }
            total += c == ':' ? colonWidth : digitWidth;
        }
        return total;
    }

    static void draw(final VertexConsumer buffer, final Matrix4f position, final Matrix3f normal,
                     final String text, final float left, final float top, final float height,
                     final int argb) {
        if (text == null || text.isEmpty() || height <= 0.0F) {
            return;
        }
        final float digitWidth = height * DepOnWallLayout.LED_DIGIT_ASPECT;
        final float colonWidth = height * DepOnWallLayout.LED_COLON_WIDTH;
        final float gap = height * DepOnWallLayout.LED_DIGIT_GAP;
        final float thickness = height * DepOnWallLayout.LED_SEG_THICKNESS;

        float x = left;
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            if (i > 0) {
                x += gap;
            }
            if (c == ':') {
                drawColon(buffer, position, normal, x, top, colonWidth, height, thickness, argb);
                x += colonWidth;
            } else {
                drawDigit(buffer, position, normal, c, x, top, digitWidth, height, thickness, argb);
                x += digitWidth;
            }
        }
    }

    private static void drawDigit(final VertexConsumer buffer, final Matrix4f position,
                                  final Matrix3f normal, final char c, final float left,
                                  final float top, final float width, final float height,
                                  final float thickness, final int argb) {
        final int digit = c - '0';
        if (digit < 0 || digit >= GLYPHS.length) {
            return;
        }
        final int mask = GLYPHS[digit];

        final float half = thickness * 0.5F;
        final float x0 = left + half;
        final float x1 = left + width - half;
        final float y0 = top + half;
        final float y1 = top + height - half;
        final float yMid = top + height * 0.5F;

        if ((mask & A) != 0) {
            horizontal(buffer, position, normal, x0, x1, y0, thickness, argb);
        }
        if ((mask & D) != 0) {
            horizontal(buffer, position, normal, x0, x1, y1, thickness, argb);
        }
        if ((mask & G) != 0) {
            horizontal(buffer, position, normal, x0, x1, yMid, thickness, argb);
        }
        if ((mask & F) != 0) {
            vertical(buffer, position, normal, x0, y0, yMid, thickness, argb);
        }
        if ((mask & B) != 0) {
            vertical(buffer, position, normal, x1, y0, yMid, thickness, argb);
        }
        if ((mask & E) != 0) {
            vertical(buffer, position, normal, x0, yMid, y1, thickness, argb);
        }
        if ((mask & C) != 0) {
            vertical(buffer, position, normal, x1, yMid, y1, thickness, argb);
        }
    }

    private static void drawColon(final VertexConsumer buffer, final Matrix4f position,
                                  final Matrix3f normal, final float left, final float top,
                                  final float width, final float height, final float thickness,
                                  final int argb) {
        final float size = thickness * 1.15F;
        final float cx = left + width * 0.5F;
        final float half = size * 0.5F;
        dot(buffer, position, normal, cx, top + height * 0.30F, half, argb);
        dot(buffer, position, normal, cx, top + height * 0.70F, half, argb);
    }

    private static void horizontal(final VertexConsumer buffer, final Matrix4f position,
                                   final Matrix3f normal, final float x0, final float x1,
                                   final float y, final float thickness, final int argb) {
        final float h = thickness * 0.5F;

        final float px0 = x0;
        final float py0 = y;
        final float px1 = x0 + h;
        final float py1 = y + h;
        final float px2 = x1 - h;
        final float py2 = y + h;
        final float px3 = x1;
        final float py3 = y;
        final float px4 = x1 - h;
        final float py4 = y - h;
        final float px5 = x0 + h;
        final float py5 = y - h;

        hexagon(buffer, position, normal, argb,
                px0, py0, px1, py1, px2, py2, px3, py3, px4, py4, px5, py5);
    }

    private static void vertical(final VertexConsumer buffer, final Matrix4f position,
                                 final Matrix3f normal, final float x, final float y0,
                                 final float y1, final float thickness, final int argb) {
        final float h = thickness * 0.5F;

        hexagon(buffer, position, normal, argb,
                x, y0,
                x - h, y0 + h,
                x - h, y1 - h,
                x, y1,
                x + h, y1 - h,
                x + h, y0 + h);
    }

    private static void dot(final VertexConsumer buffer, final Matrix4f position,
                            final Matrix3f normal, final float cx, final float cy,
                            final float half, final int argb) {
        quad(buffer, position, normal, argb,
                cx - half, cy - half,
                cx - half, cy + half,
                cx + half, cy + half,
                cx + half, cy - half);
    }

    private static void hexagon(final VertexConsumer buffer, final Matrix4f position,
                                final Matrix3f normal, final int argb,
                                final float x0, final float y0,
                                final float x1, final float y1,
                                final float x2, final float y2,
                                final float x3, final float y3,
                                final float x4, final float y4,
                                final float x5, final float y5) {
        final float cx = (x0 + x1 + x2 + x3 + x4 + x5) / 6.0F;
        final float cy = (y0 + y1 + y2 + y3 + y4 + y5) / 6.0F;

        quad(buffer, position, normal, argb, x0, y0, x1, y1, x2, y2, cx, cy);
        quad(buffer, position, normal, argb, x2, y2, x3, y3, x4, y4, cx, cy);
        quad(buffer, position, normal, argb, x4, y4, x5, y5, x0, y0, cx, cy);
    }

    private static void quad(final VertexConsumer buffer, final Matrix4f position,
                             final Matrix3f normal, final int argb,
                             final float x0, final float y0,
                             final float x1, final float y1,
                             final float x2, final float y2,
                             final float x3, final float y3) {
        vertex(buffer, position, normal, x0, y0, argb);
        vertex(buffer, position, normal, x1, y1, argb);
        vertex(buffer, position, normal, x2, y2, argb);
        vertex(buffer, position, normal, x3, y3, argb);
    }

    private static void vertex(final VertexConsumer buffer, final Matrix4f position,
                               final Matrix3f normal, final float x, final float y,
                               final int argb) {
        buffer.vertex(position, x, y, 0.0F)
                .color(argb)
                .texture(0.5F, 0.5F)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(DepOnWallLayout.FULL_LIGHT)
                .normal(normal, 0.0F, 0.0F, -1.0F)
                .next();
    }
}
