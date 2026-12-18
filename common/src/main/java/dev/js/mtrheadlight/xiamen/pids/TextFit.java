
package dev.js.mtrheadlight.xiamen.pids;

public final class TextFit {

    private TextFit() {
    }

    public static final float MIN_SCALE = 0.62F;

    public static final String ELLIPSIS = "\u2026";

    private static final int STEPS = 14;

    public interface Metrics {

        float width(String text, float size);
    }

    public record Fitted(float size, String text, boolean shrunk, boolean truncated) {

        public boolean untouched() {
            return !this.shrunk && !this.truncated;
        }
    }

    public static float fitFontSize(final String text, final Metrics font,
                                    final float nominalSize, final float maxWidth,
                                    final float minScale) {
        if (font == null || text == null || text.isEmpty() || nominalSize <= 0.0F) {
            return nominalSize;
        }

        if (!(maxWidth > 0.0F) || Float.isInfinite(maxWidth)) {
            return nominalSize;
        }

        if (font.width(text, nominalSize) <= maxWidth) {
            return nominalSize;
        }
        final float floorScale = Math.max(0.01F, Math.min(1.0F, minScale <= 0.0F ? MIN_SCALE : minScale));
        final float low = nominalSize * floorScale;

        if (font.width(text, low) > maxWidth) {
            return low;
        }

        float lo = low;
        float hi = nominalSize;
        for (int i = 0; i < STEPS; i++) {
            final float mid = (lo + hi) * 0.5F;
            if (mid <= lo || mid >= hi) {
                break;
            }
            if (font.width(text, mid) <= maxWidth) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    public static String ellipsize(final String text, final Metrics font,
                                   final float size, final float maxWidth) {
        if (font == null || text == null || text.isEmpty() || !(maxWidth > 0.0F)) {
            return text;
        }
        if (font.width(text, size) <= maxWidth) {
            return text;
        }
        final int codePoints = text.codePointCount(0, text.length());

        for (int keep = codePoints - 1; keep >= 1; keep--) {
            final String cut = text.substring(0, text.offsetByCodePoints(0, keep)) + ELLIPSIS;
            if (font.width(cut, size) <= maxWidth) {
                return cut;
            }
        }
        return font.width(ELLIPSIS, size) <= maxWidth ? ELLIPSIS : "";
    }

    public static Fitted fit(final String text, final Metrics font,
                             final float nominalSize, final float maxWidth, final float minScale) {
        final float size = fitFontSize(text, font, nominalSize, maxWidth, minScale);
        if (text == null || text.isEmpty() || font == null) {
            return new Fitted(size, text, false, false);
        }
        final String fitted = ellipsize(text, font, size, maxWidth);
        final boolean shrunk = size < nominalSize - 0.01F;
        final boolean truncated = !fitted.equals(text);
        return new Fitted(size, fitted, shrunk, truncated);
    }
}
