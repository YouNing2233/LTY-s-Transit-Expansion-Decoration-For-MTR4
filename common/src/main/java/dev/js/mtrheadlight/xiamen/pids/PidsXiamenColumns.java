
package dev.js.mtrheadlight.xiamen.pids;

import java.util.List;

public final class PidsXiamenColumns {

    private PidsXiamenColumns() {
    }

    public static final float LABEL_GAP_RATIO = 0.60F;

    public static final float MIN_GAP_PX = 1.0F;

    public record Label(String text, float size) {
    }

    public record Columns(float labelX, float labelW, float gap, float nameX, float nameRight) {

        public float nameW() {
            return Math.max(0.0F, this.nameRight - this.nameX);
        }

        public float labelRight() {
            return this.labelX + this.labelW;
        }
    }

    public static float labelWidth(final TextFit.Metrics metrics, final List<Label> labels) {
        if (metrics == null) {
            return 0.0F;
        }
        return labelWidth(labels, defaultMetrics(metrics, labels));
    }

    public static float labelWidth(final List<Label> labels, final List<TextFit.Metrics> metricsPerLabel) {
        if (labels == null || labels.isEmpty() || metricsPerLabel == null) {
            return 0.0F;
        }
        float widest = 0.0F;
        for (int i = 0; i < labels.size() && i < metricsPerLabel.size(); i++) {
            final Label label = labels.get(i);
            final TextFit.Metrics metrics = metricsPerLabel.get(i);
            if (metrics == null || label == null || label.text() == null || label.text().isEmpty()) {
                continue;
            }
            final float w = metrics.width(label.text(), label.size());
            if (w > widest) {
                widest = w;
            }
        }
        return widest;
    }

    private static List<TextFit.Metrics> defaultMetrics(final TextFit.Metrics metrics, final List<Label> labels) {
        final List<TextFit.Metrics> out = new java.util.ArrayList<>(labels == null ? 0 : labels.size());
        if (labels != null) {
            for (int i = 0; i < labels.size(); i++) {
                out.add(metrics);
            }
        }
        return out;
    }

    public static float gap(final float rowGlyphSize) {
        return Math.max(MIN_GAP_PX, rowGlyphSize * LABEL_GAP_RATIO);
    }

    public static Columns of(final float labelX, final float labelW, final float rowGlyphSize,
                             final float nameRight) {
        final float gap = gap(rowGlyphSize);
        return new Columns(labelX, labelW, gap, labelX + labelW + gap, nameRight);
    }

    public static Columns of(final TextFit.Metrics metrics, final List<Label> labels,
                             final float labelX, final float rowGlyphSize, final float nameRight) {
        return of(labelX, labelWidth(metrics, labels), rowGlyphSize, nameRight);
    }
}
