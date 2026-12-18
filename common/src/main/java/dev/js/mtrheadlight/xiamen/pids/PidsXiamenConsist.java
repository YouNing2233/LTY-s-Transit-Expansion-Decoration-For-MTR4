
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class PidsXiamenConsist {

    public static final int SCALE = 4;

    public static final int STRIP_X0 = 179;
    public static final int STRIP_Y0 = 0;
    public static final int STRIP_W = 333;
    public static final int STRIP_H = 33;

    public static final int BAND_INK_X0_DEFAULT = 16;

    public static final float BAND_PAD = 3.0F;

    public static final int ROW_INSET = 31;

    public static final int BAND_CAP_DEFAULT = 2;

    public static float rowAvail() {
        return STRIP_W - ROW_INSET - tailPad();
    }

    public static float tailPad() {
        return Math.max(BAND_PAD + Math.max(1, GEOM_CAP), ROW_INSET - bandInkInset());
    }

    public static final int CARD_SRC_X = 210;
    public static final int CARD_SRC_Y = 3;
    public static final int CARD_SRC_W = 41;
    public static final int CARD_SRC_H = 20;

    public static final int FLAKE_SRC_X = 228;
    public static final int FLAKE_SRC_Y = 23;
    public static final int FLAKE_SRC_W = 7;
    public static final int FLAKE_SRC_H = 7;

    public static final float CARD_W = CARD_SRC_W;
    public static final float CARD_H = CARD_SRC_H;

    public static final float CARD_TOP = CARD_SRC_Y;

    public static final float GAP = 5.6F;

    public static final float MIN_CARD_W = 18.0F;

    public static final float GAP_MIN = 2.0F;

    public static final float GAP_HARD_MIN = 1.0F;

    public static final float FLAKE_TOP = FLAKE_SRC_Y;

    public static final float FLAKE_W = FLAKE_SRC_W;
    public static final float FLAKE_GAP = 2.0F;
    public static final float FLAKE_PAD = 1.0F;

    public static final float CAR_TEXT_TOP = 24.0F;
    public static final float CAR_TEXT_INK_H = 6.0F;

    public static final float CAR_TEXT_GAP = 1.0F;

    public static final float FLAKE_MIN_W = 4.0F;

    public static final float CAR_TEXT_MIN_W = 5.0F;

    public static final int MAX_CARS = 16;

    public static int opaqueBelowStrip(final BufferedImage overlay) {
        if (overlay == null) {
            return 0;
        }
        final int from = Math.min(overlay.getHeight(), STRIP_H * SCALE);
        int count = 0;
        for (int y = from; y < overlay.getHeight(); y++) {
            for (int x = 0; x < overlay.getWidth(); x++) {
                if (((overlay.getRGB(x, y) >>> 24) & 0xFF) != 0) {
                    count++;
                }
            }
        }
        return count;
    }

    public static final int CONTENT_VERSION = 8;

    private static final int KEY_FULL = 96;

    private static int GEOM_LEFT = 35;
    private static int GEOM_CAP = BAND_CAP_DEFAULT;
    private static int GEOM_BODY = 313;

    private static int GEOM_INK_X0 = BAND_INK_X0_DEFAULT;
    private static BufferedImage GEOM_FOR;

    private PidsXiamenConsist() {
    }

    public static float[] strip() {
        return new float[]{STRIP_X0, STRIP_Y0, STRIP_W, STRIP_H};
    }

    public static int overlayWidth() {
        return STRIP_W * SCALE;
    }

    public static int overlayHeight() {
        return STRIP_H * SCALE;
    }

    public static float[] stripNormalized() {
        return new float[]{STRIP_X0 / 512.0F, STRIP_Y0 / 235.0F,
                STRIP_W / 512.0F, STRIP_H / 235.0F};
    }

    public static int[] bandSegments(final BufferedImage band) {
        if (band == null) {
            return new int[]{GEOM_LEFT, Math.max(1, GEOM_BODY - GEOM_LEFT - GEOM_CAP), GEOM_CAP};
        }
        segments(band);
        final int bodyW = GEOM_BODY;
        final int left = Math.min(bodyW - 2, GEOM_LEFT);
        final int cap = Math.max(1, Math.min(bodyW - left - 1, GEOM_CAP));
        return new int[]{left, Math.max(1, bodyW - left - cap), cap};
    }

    public static int bandBodyWidth(final BufferedImage band) {
        if (band != null) {
            segments(band);
        }
        return GEOM_BODY;
    }

    public static float contentWidth(final int cars) {
        final Card[] cards = layout(cars);
        if (cards.length == 0) {
            return 0.0F;
        }
        return contentWidthOf(cards.length, cards[0].w(),
                cards.length > 1 ? cards[1].x0() - cards[0].x1() : 0.0F);
    }

    private static float contentWidthOf(final int n, final float cw, final float gap) {
        if (n <= 0) {
            return 0.0F;
        }
        final float span = n * cw + (n - 1) * gap;
        final float tail = tailPad();
        final float natural = ROW_INSET + span + tail;
        final float minimal = ROW_INSET + CARD_W + tail;
        return Math.min(STRIP_W, Math.max(minimal, natural));
    }

    public static int bandInkInset() {
        return Math.max(0, Math.min(Math.max(0, GEOM_BODY - 2), GEOM_INK_X0));
    }

    public static float bandX0(final int cars) {
        return bandX0Of(contentWidth(cars));
    }

    private static float bandX0Of(final float contentW) {
        return STRIP_X0 + (STRIP_W - bandInkInset() - contentW) * 0.5F;
    }

    public static float[] bandMargins(final int cars) {
        final float x0 = bandX0(cars);
        final float inkLeft = x0 + bandInkInset();
        final float inkRight = x0 + contentWidth(cars);
        return new float[]{inkLeft - STRIP_X0, (STRIP_X0 + STRIP_W) - inkRight};
    }

    public static float bandRight(final int cars) {
        return bandX0(cars) + contentWidth(cars);
    }

    public record Card(int index, float x0, float slotW, int flakes, float flakeW,
                       float flakeX0, float snowW, float textRight, float textW) {

        public float w() {
            return this.slotW;
        }

        public float x1() {
            return this.x0 + this.slotW;
        }
    }

    public static Card[] layout(final int cars) {
        if (cars <= 0) {
            return new Card[0];
        }
        final int n = Math.min(MAX_CARS, cars);
        final float avail = rowAvail();

        float gap = GAP;
        float cw = widthFor(n, gap);
        if (cw < CARD_W) {

            if (cw < MIN_CARD_W) {
                gap = Math.max(GAP_MIN, gapFor(n, MIN_CARD_W));
                cw = widthFor(n, gap);
            }

            if (cw < MIN_CARD_W) {
                gap = Math.max(GAP_HARD_MIN, gapFor(n, MIN_CARD_W));
                cw = widthFor(n, gap);
            }
        }
        cw = Math.min(CARD_W, cw);

        if (n > 1 && n * cw + (n - 1) * gap > avail) {
            cw = Math.max(1.0F, (avail - (n - 1) * gap) / n);
        }

        final float step = cw + gap;

        final float contentW = contentWidthOf(n, cw, gap);
        final float x0 = bandX0Of(contentW) + ROW_INSET;

        final Card[] out = new Card[n];
        for (int i = 0; i < n; i++) {
            final float cx = x0 + i * step;
            final float slotW = cw;

            final int flakes = (i == 0 || i == n - 1) ? 1 : 2;
            final float flakeW = flakeSizeFor(slotW, flakes);
            final float snowW = flakes * flakeW + (flakes - 1) * FLAKE_GAP;

            final float flakeX0 = Math.max(cx + 0.5F, cx + slotW - FLAKE_PAD - snowW);
            final float textRight = flakeX0 - CAR_TEXT_GAP;
            final float textW = Math.max(2.0F, textRight - cx - 0.5F);
            out[i] = new Card(i, cx, slotW, flakes, flakeW, flakeX0, snowW, textRight, textW);
        }
        return out;
    }

    public static float flakeSizeFor(final float slotW, final int flakes) {
        final float budget = slotW - FLAKE_PAD - CAR_TEXT_GAP - CAR_TEXT_MIN_W;
        for (float fs = FLAKE_W; fs >= FLAKE_MIN_W; fs -= 1.0F) {
            if (flakes * fs + (flakes - 1) * FLAKE_GAP <= budget + 1.0e-4F) {
                return fs;
            }
        }
        return FLAKE_MIN_W;
    }

    private static float widthFor(final int n, final float gap) {
        return n <= 0 ? CARD_W : (rowAvail() - (n - 1) * gap) / n;
    }

    private static float gapFor(final int n, final float w) {
        return n <= 1 ? GAP : (rowAvail() - n * w) / (n - 1);
    }

    public static boolean insideBand(final Card card) {
        final boolean cardOk = CARD_TOP >= 2.0F && CARD_TOP + CARD_H <= 31.0F
                && card.x0() >= STRIP_X0 && card.x1() <= STRIP_X0 + STRIP_W;

        final float flakeTop = FLAKE_TOP + (FLAKE_SRC_H - card.flakeW());
        final boolean flakeOk = flakeTop >= 2.0F && flakeTop + card.flakeW() <= 31.0F
                && card.flakeX0() >= card.x0()
                && card.flakeX0() + card.snowW() <= card.x1()
                && card.flakeX0() >= STRIP_X0 && card.flakeX0() + card.snowW() <= STRIP_X0 + STRIP_W;
        final boolean textOk = CAR_TEXT_TOP >= FLAKE_TOP
                && CAR_TEXT_TOP + CAR_TEXT_INK_H <= 31.0F
                && card.textRight() <= STRIP_X0 + STRIP_W

                && card.textRight() <= card.flakeX0() - CAR_TEXT_GAP + 1.0e-4F;
        return cardOk && flakeOk && textOk;
    }

    public static long hash(final int cars, final BufferedImage... assets) {
        long h = CONTENT_VERSION * 1_000_003L + cars;
        for (final BufferedImage asset : assets) {
            h = h * 31L + System.identityHashCode(asset);
        }
        return h;
    }

    public static BufferedImage paint(final BufferedImage band, final BufferedImage card,
                                      final BufferedImage flake, final int cars) {
        final int n = Math.min(MAX_CARS, Math.max(0, cars));
        if (n > 0 && (band == null || band.getWidth() < 8 || band.getHeight() < 4
                || card == null || card.getWidth() < 2 || card.getHeight() < 2
                || flake == null || flake.getWidth() < 2 || flake.getHeight() < 2)) {
            return null;
        }
        try {
            return paintUnsafe(band, card, flake, n);
        } catch (final Throwable t) {
            return null;
        }
    }

    private static BufferedImage paintUnsafe(final BufferedImage band, final BufferedImage card,
                                             final BufferedImage flake, final int cars) {
        final int w = overlayWidth();
        final int h = overlayHeight();
        final int[] pixels = new int[w * h];

        java.util.Arrays.fill(pixels, 0);

        if (cars > 0) {

            paintBand(pixels, band, dev(bandX0(cars) - STRIP_X0),
                    Math.round(contentWidth(cars) * SCALE));

            final BufferedImage cardKeyed = keyed(card, true);
            final BufferedImage flakeKeyed = keyed(flake, false);
            for (final Card c : layout(cars)) {

                blitSqueezed(pixels, w, h, cardKeyed,
                        dev(c.x0() - STRIP_X0), dev(CARD_TOP - STRIP_Y0),
                        Math.max(1, Math.round(c.w() * SCALE)),
                        Math.max(1, Math.round(CARD_H * SCALE)));

                final int flakeDev = Math.max(1, Math.round(c.flakeW() * SCALE));
                final int flakeTop = dev(FLAKE_TOP + (FLAKE_SRC_H - c.flakeW()) - STRIP_Y0);
                for (int k = 0; k < c.flakes(); k++) {
                    final float fx = c.flakeX0() + k * (c.flakeW() + FLAKE_GAP);
                    blitSqueezed(pixels, w, h, flakeKeyed,
                            dev(fx - STRIP_X0), flakeTop, flakeDev, flakeDev);
                }
            }
        }

        final BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, pixels, 0, w);
        return out;
    }

    private static int dev(final float panelPx) {
        return Math.round(panelPx * SCALE);
    }

    private static void blitSqueezed(final int[] dst, final int dstWidth, final int dstHeight,
                                     final BufferedImage src, final int x0, final int y0,
                                     final int targetW, final int targetH) {
        if (targetW <= 0 || targetH <= 0) {
            return;
        }
        final int sw = src.getWidth();
        final int sh = src.getHeight();
        for (int dx = 0; dx < targetW; dx++) {
            final int px = x0 + dx;
            if (px < 0 || px >= dstWidth) {
                continue;
            }
            final int sx = Math.min(sw - 1, (int) ((long) dx * sw / targetW));
            for (int dy = 0; dy < targetH; dy++) {
                final int py = y0 + dy;
                if (py < 0 || py >= dstHeight) {
                    continue;
                }
                final int argb = src.getRGB(sx, Math.min(sh - 1, (int) ((long) dy * sh / targetH)));
                final int a = (argb >>> 24) & 0xFF;
                if (a == 0) {
                    continue;
                }
                final int i = py * dstWidth + px;
                dst[i] = a >= 255 ? argb : over(dst[i], argb, a);
            }
        }
    }

    private static int over(final int dstArgb, final int srcArgb, final int a) {
        final int inv = 255 - a;
        final int r = (((srcArgb >> 16) & 0xFF) * a + ((dstArgb >> 16) & 0xFF) * inv) / 255;
        final int g = (((srcArgb >> 8) & 0xFF) * a + ((dstArgb >> 8) & 0xFF) * inv) / 255;
        final int b = ((srcArgb & 0xFF) * a + (dstArgb & 0xFF) * inv) / 255;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void segments(final BufferedImage band) {
        if (GEOM_FOR == band && GEOM_LEFT > 0) {
            return;
        }
        final int left = leftSegment(band);
        final int bodyRightCol = Math.max(left + 1, bodyRight(band));
        final int span = Math.max(2, bodyRightCol + 1 - left);
        GEOM_LEFT = left;
        GEOM_BODY = bodyRightCol + 1;

        GEOM_CAP = Math.max(1, Math.min(Math.min(8, span - 1), edgeRun(band, bodyRightCol) + 1));

        GEOM_INK_X0 = Math.max(0, Math.min(GEOM_LEFT - 1, inkX0(band)));
        GEOM_FOR = band;
    }

    private static int inkX0(final BufferedImage band) {
        int first = band.getWidth();
        for (int y = 0; y < band.getHeight() && first > 0; y++) {
            for (int x = 0; x < first; x++) {
                if (!isCyan(band.getRGB(x, y))) {
                    first = x;
                    break;
                }
            }
        }
        return first >= band.getWidth() ? 0 : first;
    }

    private static void paintBand(final int[] pixels, final BufferedImage band,
                                  final int dstX0, final int dstBandW) {
        final int dstW = overlayWidth();
        final int dstH = overlayHeight();
        final int target = Math.min(dstW - dstX0, dstBandW);
        if (target <= 0 || dstX0 >= dstW) {
            return;
        }
        final int srcH = band.getHeight();
        final float scale = dstH / (float) srcH;

        segments(band);
        final int leftW = GEOM_LEFT;
        final int capW = GEOM_CAP;
        final int bodyW = GEOM_BODY;
        final int midSrc = Math.max(1, bodyW - leftW - capW);
        final int capSrcX0 = bodyW - capW;

        final int dstLeft = Math.min(target, Math.round(leftW * scale));
        final int dstCap = Math.min(target - dstLeft, Math.round(capW * scale));
        final int dstMid = Math.max(1, target - dstLeft - dstCap);

        for (int y = 0; y < dstH; y++) {
            final int sy = Math.min(srcH - 1, (int) (y / scale));
            final int row = y * dstW;
            for (int x = 0; x < target; x++) {
                final int sx;
                if (x < dstLeft) {

                    sx = Math.min(leftW - 1, (int) (x / scale));
                } else if (x >= target - dstCap) {

                    sx = capSrcX0 + Math.min(capW - 1, (int) ((x - (target - dstCap)) / scale));
                } else {

                    sx = leftW + Math.min(midSrc - 1,
                            (int) ((x - dstLeft) * (float) midSrc / dstMid));
                }
                final int argb = band.getRGB(sx, sy);
                if (isCyan(argb)) {

                    continue;
                }
                final int px = dstX0 + x;
                if (px < 0 || px >= dstW) {
                    continue;
                }
                pixels[row + px] = argb | 0xFF000000;
            }
        }
    }

    private static int leftSegment(final BufferedImage band) {
        int maxFirst = 0;
        for (int y = 2; y < band.getHeight() - 2; y++) {
            for (int x = 0; x < band.getWidth(); x++) {
                if (!isCyan(band.getRGB(x, y))) {
                    maxFirst = Math.max(maxFirst, x);
                    break;
                }
            }
        }
        return Math.min(band.getWidth() - 2, maxFirst + 3);
    }

    static int bodyRight(final BufferedImage band) {
        int right = -1;
        for (int y = 3; y < band.getHeight() - 2; y++) {
            for (int x = band.getWidth() - 1; x >= 0; x--) {
                if (isNavy(band.getRGB(x, y))) {
                    right = Math.max(right, x);
                    break;
                }
            }
        }
        return right < 0 ? band.getWidth() - 1 : right;
    }

    private static int edgeRun(final BufferedImage band, final int bodyRight) {
        final int y = band.getHeight() / 2;
        final int interior = band.getRGB(Math.max(0, bodyRight - 20), y) & 0xFF;
        int run = 1;
        for (int x = bodyRight - 1; x >= 0 && run < 8; x--) {
            if (Math.abs((band.getRGB(x, y) & 0xFF) - interior) <= 3) {
                break;
            }
            run++;
        }
        return run;
    }

    private static boolean isCyan(final int argb) {
        final int r = (argb >> 16) & 0xFF;
        final int gg = (argb >> 8) & 0xFF;
        final int b = argb & 0xFF;
        return r < 110 && gg > 150 && b > 150;
    }

    private static boolean isNavy(final int argb) {
        final int r = (argb >> 16) & 0xFF;
        final int gg = (argb >> 8) & 0xFF;
        final int b = argb & 0xFF;
        return b > 150 && r < 60 && gg < 60;
    }

    private static BufferedImage keyed(final BufferedImage src, final boolean card) {
        final BufferedImage cached = card ? CACHED_CARD_KEYED : CACHED_FLAKE_KEYED;
        if (cached != null) {
            final BufferedImage cachedFor = card ? CACHED_CARD_SRC : CACHED_FLAKE_SRC;
            if (cachedFor == src) {
                return cached;
            }
        }
        final int w = src.getWidth();
        final int h = src.getHeight();
        final BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                final int argb = src.getRGB(x, y);
                final int r = (argb >> 16) & 0xFF;
                final int g = (argb >> 8) & 0xFF;
                final int a = Math.min(255, Math.max(r, g) * 255 / KEY_FULL);
                out.setRGB(x, y, (a << 24) | (argb & 0x00FFFFFF));
            }
        }
        if (card) {
            CACHED_CARD_KEYED = out;
            CACHED_CARD_SRC = src;
        } else {
            CACHED_FLAKE_KEYED = out;
            CACHED_FLAKE_SRC = src;
        }
        return out;
    }

    private static BufferedImage CACHED_CARD_KEYED;
    private static BufferedImage CACHED_CARD_SRC;
    private static BufferedImage CACHED_FLAKE_KEYED;
    private static BufferedImage CACHED_FLAKE_SRC;
}
