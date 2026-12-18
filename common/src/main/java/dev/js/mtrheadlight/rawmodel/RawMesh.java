
package dev.js.mtrheadlight.rawmodel;

import net.minecraft.util.Identifier;

public final class RawMesh {

    public record Quad(float[][] pos, float[][] uv, float[] normal, float shade, boolean fullBright,
                       String group, int paragraph) {

        public Quad(final float[][] pos, final float[][] uv, final float[] normal, final float shade,
                    final boolean fullBright) {
            this(pos, uv, normal, shade, fullBright, "", 0);
        }

        public Quad(final float[][] pos, final float[][] uv, final float[] normal, final float shade,
                    final boolean fullBright, final String group) {
            this(pos, uv, normal, shade, fullBright, group, 0);
        }
    }

    private final Identifier texture;
    private final Quad[] quads;

    public RawMesh(final Identifier texture, final Quad[] quads) {
        this.texture = texture;
        this.quads = quads;
    }

    public Identifier texture() {
        return this.texture;
    }

    public Quad[] quads() {
        return this.quads;
    }

    public int quadCount() {
        return this.quads.length;
    }

    public double[] bounds() {
        final double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE,
                -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (final Quad quad : this.quads) {
            for (final float[] p : quad.pos()) {
                for (int axis = 0; axis < 3; axis++) {
                    if (p[axis] < box[axis]) {
                        box[axis] = p[axis];
                    }
                    if (p[axis] > box[axis + 3]) {
                        box[axis + 3] = p[axis];
                    }
                }
            }
        }
        if (box[0] > box[3]) {
            return new double[6];
        }
        return box;
    }
}
