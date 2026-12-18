
package dev.js.mtrheadlight.rawmodel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public final class RawModelRenderer {

    private static final Map<Identifier, RenderLayer> CUTOUT_LAYERS = new ConcurrentHashMap<>();
    private static final Map<Identifier, RenderLayer> SOLID_LAYERS = new ConcurrentHashMap<>();

    private RawModelRenderer() {
    }

    public static RenderLayer cutoutLayer(final RawMesh mesh) {
        return CUTOUT_LAYERS.computeIfAbsent(mesh.texture(), RenderLayer::getEntityCutout);
    }

    public static RenderLayer solidLayer(final RawMesh mesh) {
        return SOLID_LAYERS.computeIfAbsent(mesh.texture(), RenderLayer::getEntitySolid);
    }

    public static void render(final MatrixStack matrices, final VertexConsumer consumer,
                              final RawMesh mesh, final int light, final int overlay) {
        render(matrices, consumer, mesh, light, overlay, false);
    }

    public static void render(final MatrixStack matrices, final VertexConsumer consumer,
                              final RawMesh mesh, final int light, final int overlay,
                              final boolean emissive) {
        render(matrices, consumer, mesh, light, overlay, emissive, 1.0F, 1.0F, 1.0F);
    }

    public static void render(final MatrixStack matrices, final VertexConsumer consumer,
                              final RawMesh mesh, final int light, final int overlay,
                              final boolean emissive,
                              final float red, final float green, final float blue) {
        render(matrices, consumer, mesh, light, overlay, emissive, red, green, blue, 1.0F);
    }

    public static void render(final MatrixStack matrices, final VertexConsumer consumer,
                              final RawMesh mesh, final int light, final int overlay,
                              final boolean emissive,
                              final float red, final float green, final float blue,
                              final float alpha) {
        render(matrices, consumer, mesh, light, overlay, emissive, red, green, blue, alpha, 0.0F);
    }

    public static void render(final MatrixStack matrices, final VertexConsumer consumer,
                              final RawMesh mesh, final int light, final int overlay,
                              final boolean emissive,
                              final float red, final float green, final float blue,
                              final float alpha, final float inflate) {
        if (mesh == null || consumer == null) {
            return;
        }
        final MatrixStack.Entry entry = matrices.peek();
        for (final RawMesh.Quad quad : mesh.quads()) {
            final boolean bright = emissive || quad.fullBright();
            final int quadLight = bright ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
            final float shade = bright ? 1.0F : quad.shade();
            final float[][] pos = quad.pos();
            final float[][] uv = quad.uv();
            final float[] n = quad.normal();
            for (int i = 0; i < 4; i++) {
                consumer.vertex(entry.getPositionMatrix(),
                                (pos[i][0] + n[0] * inflate) / 16.0F,
                                (pos[i][1] + n[1] * inflate) / 16.0F,
                                (pos[i][2] + n[2] * inflate) / 16.0F)
                        .color(shade * red, shade * green, shade * blue, alpha)
                        .texture(uv[i][0], uv[i][1])
                        .overlay(overlay)
                        .light(quadLight)
                        .normal(entry.getNormalMatrix(), n[0], n[1], n[2])
                        .next();
            }
        }
    }
}
