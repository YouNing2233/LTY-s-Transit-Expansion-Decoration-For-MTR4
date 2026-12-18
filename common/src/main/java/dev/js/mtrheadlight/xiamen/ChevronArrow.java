
package dev.js.mtrheadlight.xiamen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

final class ChevronArrow {

    static final float INV_SQRT2 = 0.70710677f;

    static final float SPAN_RATIO = 1.415f;

    private ChevronArrow() {
    }

    static float notchInset(final float thickness) {
        return thickness * 2f * INV_SQRT2;
    }

    static float width(final float thickness) {
        return thickness * (SPAN_RATIO + INV_SQRT2);
    }

    static void paintRibbon(final Graphics2D g, final Color color, final float tailX, final float tipX,
                            final float cy, final float lineWidth, final float spanRatio,
                            final boolean rightward) {
        paint(g, color, tailX, tipX, cy, lineWidth, lineWidth * spanRatio, rightward);
    }

    static void paintStandalone(final Graphics2D g, final Color color, final float tipX,
                                final float cy, final float height,
                                final float thickRatio, final float lenRatio,
                                final boolean rightward) {
        final float t = height * thickRatio;

        final float span = Math.max(t * 0.4f, (height - t * INV_SQRT2) / 2f);
        final float sign = rightward ? 1f : -1f;
        final float tailX = tipX - sign * height * lenRatio;
        paint(g, color, tailX, tipX, cy, t, span, rightward);
    }

    static void paint(final Graphics2D g, final Color color, final float tailX, final float tipX,
                      final float cy, final float thickness, final float span,
                      final boolean rightward) {
        final float sign = rightward ? 1f : -1f;
        final float vertexX = tipX - sign * thickness * INV_SQRT2;
        final float notchX = vertexX - sign * thickness * INV_SQRT2;
        final float backX = vertexX - sign * span;

        g.setColor(color);
        g.setStroke(new BasicStroke(thickness, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        final Path2D.Float v = new Path2D.Float();
        v.moveTo(backX, cy - span);
        v.lineTo(vertexX, cy);
        v.lineTo(backX, cy + span);
        g.draw(v);

        final float half = thickness / 2f;
        final float shaftEnd = notchX + sign * thickness * 0.15f;
        final float x0 = Math.min(tailX, shaftEnd);
        final float w = Math.abs(shaftEnd - tailX);
        if (w > 0.5f) {
            g.fill(new Rectangle2D.Float(x0, cy - half, w, thickness));
        }
    }
}
