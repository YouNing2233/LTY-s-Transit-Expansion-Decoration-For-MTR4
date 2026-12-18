
package dev.js.mtrheadlight.xiamen;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

public final class PsdQuads {

    private PsdQuads() {
    }

    public record Uv(float u0, float u1, float v0, float v1) {
    }

    public record UvSet(Uv front, Uv back, Uv right, Uv left, Uv top, Uv bottom) {

        public static UvSet box(float w, float h, float d) {
            float u1 = d;
            float u2 = d + w;
            float u3 = d + w + d;
            float u4 = d + w + d + w;
            float aw = u4;
            float ah = d + h;
            return new UvSet(
                    new Uv(u3 / aw, u4 / aw, d / ah, (d + h) / ah),
                    new Uv(u1 / aw, u2 / aw, d / ah, (d + h) / ah),
                    new Uv(0.0F, u1 / aw, d / ah, (d + h) / ah),
                    new Uv(u2 / aw, u3 / aw, d / ah, (d + h) / ah),
                    new Uv(u3 / aw, u4 / aw, 0.0F, d / ah),
                    new Uv(u1 / aw, u2 / aw, 0.0F, d / ah));
        }
    }

    private static void vertex(MatrixStack.Entry entry, VertexConsumer vc,
                               float x, float y, float z, float u, float v,
                               float nx, float ny, float nz, int light, int overlay) {
        vc.vertex(entry.getPositionMatrix(), x / 16.0F, y / 16.0F, z / 16.0F)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(overlay)
                .light(light)
                .normal(entry.getNormalMatrix(), nx, ny, nz)
                .next();
    }

    public static void quadZ(MatrixStack matrices, VertexConsumer vc, float x0, float x1,
                             float y0, float y1, float z, Uv uv, boolean positive,
                             int light, int overlay) {
        MatrixStack.Entry entry = matrices.peek();
        float nz = positive ? 1.0F : -1.0F;
        if (positive) {
            vertex(entry, vc, x0, y0, z, uv.u0(), uv.v1(), 0, 0, nz, light, overlay);
            vertex(entry, vc, x1, y0, z, uv.u1(), uv.v1(), 0, 0, nz, light, overlay);
            vertex(entry, vc, x1, y1, z, uv.u1(), uv.v0(), 0, 0, nz, light, overlay);
            vertex(entry, vc, x0, y1, z, uv.u0(), uv.v0(), 0, 0, nz, light, overlay);
        } else {
            vertex(entry, vc, x1, y0, z, uv.u1(), uv.v1(), 0, 0, nz, light, overlay);
            vertex(entry, vc, x0, y0, z, uv.u0(), uv.v1(), 0, 0, nz, light, overlay);
            vertex(entry, vc, x0, y1, z, uv.u0(), uv.v0(), 0, 0, nz, light, overlay);
            vertex(entry, vc, x1, y1, z, uv.u1(), uv.v0(), 0, 0, nz, light, overlay);
        }
    }

    public static void quadX(MatrixStack matrices, VertexConsumer vc, float x, float y0, float y1,
                             float z0, float z1, Uv uv, boolean positive, int light, int overlay) {
        MatrixStack.Entry entry = matrices.peek();
        float nx = positive ? 1.0F : -1.0F;
        if (positive) {
            vertex(entry, vc, x, y0, z0, uv.u0(), uv.v1(), nx, 0, 0, light, overlay);
            vertex(entry, vc, x, y0, z1, uv.u1(), uv.v1(), nx, 0, 0, light, overlay);
            vertex(entry, vc, x, y1, z1, uv.u1(), uv.v0(), nx, 0, 0, light, overlay);
            vertex(entry, vc, x, y1, z0, uv.u0(), uv.v0(), nx, 0, 0, light, overlay);
        } else {
            vertex(entry, vc, x, y0, z1, uv.u1(), uv.v1(), nx, 0, 0, light, overlay);
            vertex(entry, vc, x, y0, z0, uv.u0(), uv.v1(), nx, 0, 0, light, overlay);
            vertex(entry, vc, x, y1, z0, uv.u0(), uv.v0(), nx, 0, 0, light, overlay);
            vertex(entry, vc, x, y1, z1, uv.u1(), uv.v0(), nx, 0, 0, light, overlay);
        }
    }

    public static void quadY(MatrixStack matrices, VertexConsumer vc, float y, float x0, float x1,
                             float z0, float z1, Uv uv, boolean positive, int light, int overlay) {
        MatrixStack.Entry entry = matrices.peek();
        float ny = positive ? 1.0F : -1.0F;
        if (positive) {
            vertex(entry, vc, x0, y, z1, uv.u0(), uv.v1(), 0, ny, 0, light, overlay);
            vertex(entry, vc, x1, y, z1, uv.u1(), uv.v1(), 0, ny, 0, light, overlay);
            vertex(entry, vc, x1, y, z0, uv.u1(), uv.v0(), 0, ny, 0, light, overlay);
            vertex(entry, vc, x0, y, z0, uv.u0(), uv.v0(), 0, ny, 0, light, overlay);
        } else {
            vertex(entry, vc, x0, y, z0, uv.u0(), uv.v1(), 0, ny, 0, light, overlay);
            vertex(entry, vc, x1, y, z0, uv.u1(), uv.v1(), 0, ny, 0, light, overlay);
            vertex(entry, vc, x1, y, z1, uv.u1(), uv.v0(), 0, ny, 0, light, overlay);
            vertex(entry, vc, x0, y, z1, uv.u0(), uv.v0(), 0, ny, 0, light, overlay);
        }
    }

    public static void plate(MatrixStack matrices, VertexConsumer front, VertexConsumer back,
                             float x0, float x1, float y0, float y1, float z0, float z1,
                             UvSet uv, int light, int overlay) {
        quadZ(matrices, front, x0, x1, y0, y1, z1, uv.front(), true, light, overlay);
        quadZ(matrices, back, x0, x1, y0, y1, z0, uv.back(), false, light, overlay);
        quadY(matrices, front, y1, x0, x1, z0, z1, uv.top(), true, light, overlay);
        quadY(matrices, front, y0, x0, x1, z0, z1, uv.bottom(), false, light, overlay);
        quadX(matrices, front, x0, y0, y1, z0, z1, uv.left(), false, light, overlay);
        quadX(matrices, front, x1, y0, y1, z0, z1, uv.right(), true, light, overlay);
    }

    public static void cube(MatrixStack matrices, VertexConsumer vc,
                            float x0, float x1, float y0, float y1, float z0, float z1,
                            float u0, float u1, int light, int overlay) {
        Uv full = new Uv(u0, u1, 0.0F, 1.0F);
        quadZ(matrices, vc, x0, x1, y0, y1, z1, full, true, light, overlay);
        quadZ(matrices, vc, x0, x1, y0, y1, z0, full, false, light, overlay);
        quadX(matrices, vc, x0, y0, y1, z0, z1, full, false, light, overlay);
        quadX(matrices, vc, x1, y0, y1, z0, z1, full, true, light, overlay);
        quadY(matrices, vc, y0, x0, x1, z0, z1, full, false, light, overlay);
        quadY(matrices, vc, y1, x0, x1, z0, z1, full, true, light, overlay);
    }
}
