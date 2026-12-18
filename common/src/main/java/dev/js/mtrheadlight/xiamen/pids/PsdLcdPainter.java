
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;

public final class PsdLcdPainter {

    private PsdLcdPainter() {
    }

    public static final float DESIGN_W = 6.910F;

    public static final float MIN_CONTENT_ASPECT = 3.900F;

    private static final float CARD_X0 = 0.0020F;
    private static final float CARD_X1 = 0.0995F;
    private static final float CARD_Y0 = 0.0193F;
    private static final float CARD_Y1 = 0.9756F;
    private static final float CARD_R = 0.0480F;
    private static final float CARD_SW = 0.0090F;

    private static final float CARD_TEXT_CX = 0.0477F;

    private static final float LOGO_CX = 0.0499F;
    private static final float LOGO_TOP = 0.0405F;
    private static final float LOGO_H = 0.2980F;

    private static final float DATE_TOP = 0.4223F;
    private static final float DATE_INK = 0.0436F;
    private static final float WDZH_TOP = 0.5558F;
    private static final float WDZH_INK = 0.0834F;
    private static final float WDEN_TOP = 0.6919F;
    private static final float WDEN_INK = 0.0680F;
    private static final float CLOCK_TOP = 0.8395F;
    private static final float CLOCK_INK = 0.0680F;

    private static final float ROW1_CY = 0.3723F;
    private static final float ROW_DY = 0.2950F;

    private static final float LBL_X = 0.1100F;
    private static final float LBLZH_TOP = -0.0539F;
    private static final float LBLZH_INK = 0.0591F;
    private static final float LBLEN_TOP = 0.0398F;
    private static final float LBLEN_INK = 0.0411F;

    public static final float LABEL_GAP_RATIO = PidsXiamenColumns.LABEL_GAP_RATIO;

    public static final float MIN_LABEL_GAP_PX = 4.0F;

    private static final float DEST_CX = 0.2212F;
    private static final float DEST_TOP = -0.0976F;
    private static final float DEST_INK = 0.1014F;
    private static final float DESTEN_TOP = 0.0462F;
    private static final float DESTEN_INK = 0.0513F;

    private static final float NUM_RIGHT = 0.3400F;
    private static final float NUM_TOP = -0.1066F;
    private static final float NUM_INK = 0.1772F;

    private static final float UNIT_X = 0.3660F;
    private static final float UNITZH_TOP = -0.0077F;
    private static final float UNITZH_INK = 0.0430F;
    private static final float UNITEN_TOP = 0.0397F;
    private static final float UNITEN_INK = 0.0373F;

    private static final float BADGE_X0 = 0.4392F;
    private static final float BADGE_X1 = 0.5367F;
    private static final float BADGE_Y0 = 0.0565F;
    private static final float BADGE_Y1 = 0.3273F;
    private static final float BADGE_R = 0.0300F;
    private static final float BADGE_CX = 0.4880F;
    private static final float LINE_ZH_TOP = 0.0988F;
    private static final float LINE_ZH_INK = 0.1142F;
    private static final float LINE_EN_TOP = 0.2388F;
    private static final float LINE_EN_INK = 0.0757F;

    private static final float STA_CX = 0.6075F;
    private static final float STA_ZH_TOP = 0.0693F;
    private static final float STA_ZH_INK = 0.1643F;
    private static final float STA_EN_TOP = 0.2593F;
    private static final float STA_EN_INK = 0.0552F;

    private static final float DEST_COL_L = 0.1629F;

    private static final float DEST_COL_R = 0.2981F;

    private static final float STA_COL_L = 0.5437F;

    private static final float STA_COL_R = 0.7127F;

    private static final float NUM_COL_L = 0.3051F;

    private static final float NUM_COL_R = 0.4322F;

    private static final float CAR_ROW_X1 = 0.6894F;

    private static final float CAR_ROW_X0 = 0.3158F;

    private static final float CAR_ROW_GUARD_X = 0.4392F;
    private static final float CAR_Y0 = 0.4492F;
    private static final float CAR_Y1 = 0.6870F;

    private static final float CAR_W = 0.4690F;

    private static final float CAR_GAP_RATIO = 0.1000F;

    private static final float NOSE_H_RATIO = 1.035F;

    private static final float CAR_MIN_SCALE = 0.3200F;

    private static final float CAR_ELLIPSIS_W = 0.5500F;

    private static final int CAR_CAP = 16;

    private static final float CARD_PX_W = 2144.0F;
    private static final float CARD_PX_H = 1024.0F;

    private static final float NOSE_PX_W = 74.0F;
    private static final float NOSE_PX_H = 180.0F;

    private static final float CAR_TEXT_LEFT = 697.0F / CARD_PX_W;
    private static final float CAR_TEXT_INK_H = 205.0F / CARD_PX_H;
    private static final float CAR_TEXT_CY = 786.5F / CARD_PX_H;

    private static final float NOTE_X = 0.3950F;
    private static final float NOTE_TOP = 0.7000F;
    private static final float NOTE_INK = 0.0420F;

    private static final float TICK_X0 = 0.0999F;
    private static final float TICK_X1 = 0.7171F;
    private static final float TICK_Y0 = 0.8280F;
    private static final float TICK_Y1 = 0.9756F;
    private static final float TICK_SW = 0.0075F;

    private static final float TICK_SIZE_RATIO = 0.52F;

    private static final float AD_X0 = 0.7197F;

    public static final int COLOR_BG = 0xFF0206E0;
    public static final int COLOR_WHITE = 0xFFFFFFFF;
    public static final int COLOR_CARD_STROKE = 0xFFF4F6FF;
    public static final int COLOR_TICK_STROKE = 0xFFE6EAFF;

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);

    public enum Align {
        LEFT,
        CENTER,
        RIGHT
    }

    public record Content(String date, String weekdayZh, String weekdayEn, String clock,
                          String boundLabel, String boundSub, String dest1, String dest1En, String count1,
                          String nextLabel, String nextSub, String dest2, String dest2En, String count2,
                          String unitZh, String unitEn,
                          String unitZh2, String unitEn2,
                          String lineZh, String lineEn, int lineColor,
                          String stationZh, String stationEn,
                          List<String> carNumbers, String carNote,
                          String tickerText,
                          String adLabel) {
    }

    public static final class Assets {

        public BufferedImage logo;

        public BufferedImage nose;

        public BufferedImage carEnd;

        public BufferedImage carMiddle;
        public Font cjk;
        public Font latin;
        public Font digits;

        public Assets() {
        }

        public Assets(final BufferedImage logo, final Font cjk, final Font latin, final Font digits) {
            this.logo = logo;
            this.cjk = cjk;
            this.latin = latin;
            this.digits = digits;
        }

        Font cjk() {
            return this.cjk != null ? this.cjk : new Font(Font.SANS_SERIF, Font.BOLD, 100);
        }

        Font latin() {
            return this.latin != null ? this.latin : new Font(Font.SANS_SERIF, Font.PLAIN, 100);
        }

        Font digits() {
            return this.digits != null ? this.digits : latin();
        }
    }

    public static BufferedImage paint(final Content c, final Assets assets, final int width, final int height) {
        return paint(c, assets, null, width, height);
    }

    public static BufferedImage paint(final Content c, final Assets assets, final BufferedImage ad,
                                      final int width, final int height) {
        return paint(c, assets, ad, width, height, null);
    }

    public static BufferedImage paint(final Content c, final Assets assets, final BufferedImage ad,
                                      final int width, final int height, final Float tickerPhase) {
        final BufferedImage image = new BufferedImage(Math.max(1, width), Math.max(1, height),
                BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = image.createGraphics();
        try {

            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            paintInto(g, c, assets, ad, width, height, tickerPhase);
        } finally {
            g.dispose();
        }
        return image;
    }

    public static void paintInto(final Graphics2D g, final Content c, final Assets assets,
                                 final float width, final float height) {
        paintInto(g, c, assets, null, width, height, null);
    }

    public static void paintInto(final Graphics2D g, final Content c, final Assets assets,
                                 final BufferedImage ad, final float width, final float height) {
        paintInto(g, c, assets, ad, width, height, null);
    }

    public static void paintInto(final Graphics2D g, final Content c, final Assets assets,
                                 final BufferedImage ad, final float width, final float height,
                                 final Float tickerPhase) {
        if (g == null || c == null) {
            return;
        }

        final float h = layoutHeight(width, height);
        final float offY = (height - h) * 0.5F;

        g.setColor(argb(COLOR_BG));
        g.fill(new Rectangle2D.Float(0.0F, 0.0F, width, height));

        adBlock(g, c, assets, ad, width, height, h, offY);

        final java.awt.geom.AffineTransform savedTransform = g.getTransform();
        if (offY > 0.01F) {
            g.translate(0.0D, offY);
        }
        try {
            card(g, width, h);
            logo(g, assets, width, h);
            cardTexts(g, c, assets, width, h);

            final ArrivalColumns arrivalCols = arrivalColumns(c.boundLabel(), c.boundSub(),
                    c.nextLabel(), c.nextSub(), assets, width, h);
            row(g, c, assets, width, h, ROW1_CY, arrivalCols, c.boundLabel(), c.boundSub(),
                    c.dest1(), c.dest1En(), c.count1(), c.unitZh(), c.unitEn());
            row(g, c, assets, width, h, ROW1_CY + ROW_DY, arrivalCols, c.nextLabel(), c.nextSub(),
                    c.dest2(), c.dest2En(), c.count2(), c.unitZh2(), c.unitEn2());

            badge(g, c, assets, width, h);
            station(g, c, assets, width, h);
            cars(g, c, assets, width, h);

            paintTicker(g, c, assets, width, height, tickerPhase);
        } finally {
            g.setTransform(savedTransform);
        }
    }

    public static float layoutHeight(final float width, final float height) {
        final float byWidth = width / MIN_CONTENT_ASPECT;
        return Math.min(height, Math.max(1.0F, byWidth));
    }

    public static int segments(final float width) {
        return Math.max(1, Math.round(
                width / (PsdLcdLayout.PX_PER_BLOCK * PsdLcdLayout.BITMAP_SCALE)));
    }

    public static float[] adRegion(final float width, final float height) {
        return new float[]{Math.round(AD_X0 * width), 0.0F,
                Math.round(width), Math.round(height)};
    }

    public static float[] adRect(final float width, final float height) {
        final float[] region = adRegion(width, height);
        return new float[]{region[0], region[1],
                Math.max(0.0F, region[2] - region[0]), Math.max(0.0F, region[3] - region[1])};
    }

    public static float adLeft() {
        return AD_X0;
    }

    public static float[] adSourceUv() {
        return new float[]{clamp01(0.0F), clamp01(0.0F), clamp01(1.0F), clamp01(1.0F)};
    }

    private static void adBlock(final Graphics2D g, final Content c, final Assets assets,
                                final BufferedImage ad, final float width, final float height,
                                final float h, final float offY) {
        final float[] rect = adRect(width, height);
        final float x0 = rect[0];
        final float y0 = rect[1];
        final float x1 = rect[0] + rect[2];
        final float y1 = rect[1] + rect[3];
        if (x1 - x0 < 1.0F || y1 - y0 < 1.0F) {
            return;
        }
        if (ad == null || ad.getWidth() <= 0 || ad.getHeight() <= 0) {

            return;
        }

        final float[] uv = adSourceUv();
        final Shape old = g.getClip();
        g.clip(new Rectangle2D.Float(x0, y0, x1 - x0, y1 - y0));
        try {

            if (uv[0] == 0.0F && uv[1] == 0.0F && uv[2] == 1.0F && uv[3] == 1.0F) {
                drawScaled(g, ad, x0, y0, x1 - x0, y1 - y0);
            } else {
                drawScaled(g, ad, x0, y0, x1 - x0, y1 - y0, uv);
            }
        } finally {
            g.setClip(old);
        }
    }

    private static float clamp01(final float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    private static void card(final Graphics2D g, final float w, final float h) {
        final float x0 = CARD_X0 * w;
        final float x1 = CARD_X1 * w;
        final float y0 = CARD_Y0 * h;
        final float y1 = CARD_Y1 * h;
        final float sw = Math.max(1.0F, CARD_SW * h);
        g.setColor(argb(COLOR_CARD_STROKE));
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Float(x0 + sw * 0.5F, y0 + sw * 0.5F,
                (x1 - x0) - sw, (y1 - y0) - sw, CARD_R * h * 2.0F, CARD_R * h * 2.0F));
        g.setStroke(new BasicStroke(1.0F));
    }

    private static void logo(final Graphics2D g, final Assets assets, final float w, final float h) {
        if (assets == null || assets.logo == null) {
            return;
        }
        final BufferedImage image = assets.logo;

        final int[] box = inkBox(image);
        final float inkW = Math.max(1.0F, box[2] - box[0]);
        final float inkH = Math.max(1.0F, box[3] - box[1]);

        final float cardInk = (CARD_X1 - CARD_X0) * w - 0.0365F * h;
        final float scale = Math.min((LOGO_H * h) / inkH, cardInk / inkW);
        final float drawW = image.getWidth() * scale;
        final float drawH = image.getHeight() * scale;
        final float inkLeftInImage = box[0] * scale;
        final float inkTopInImage = box[1] * scale;
        final float x = LOGO_CX * w - (inkW * scale) * 0.5F - inkLeftInImage;
        final float y = LOGO_TOP * h - inkTopInImage;
        drawScaled(g, image, x, y, drawW, drawH);
    }

    private static int[] inkBox(final BufferedImage image) {
        final int iw = image.getWidth();
        final int ih = image.getHeight();
        int x0 = iw;
        int y0 = ih;
        int x1 = -1;
        int y1 = -1;
        final boolean hasAlpha = image.getColorModel().hasAlpha();
        final int corner = image.getRGB(0, 0);
        for (int y = 0; y < ih; y++) {
            for (int x = 0; x < iw; x++) {
                final int argb = image.getRGB(x, y);
                final boolean ink = hasAlpha ? ((argb >>> 24) > 31) : (argb != corner);
                if (ink) {
                    if (x < x0) {
                        x0 = x;
                    }
                    if (y < y0) {
                        y0 = y;
                    }
                    if (x > x1) {
                        x1 = x;
                    }
                    if (y > y1) {
                        y1 = y;
                    }
                }
            }
        }
        if (x1 < 0 || y1 < 0) {
            return new int[]{0, 0, iw, ih};
        }
        return new int[]{x0, y0, x1 + 1, y1 + 1};
    }

    private static void cardTexts(final Graphics2D g, final Content c, final Assets assets,
                                  final float w, final float h) {
        final Font cjk = assets == null ? null : assets.cjk();
        final Font latin = assets == null ? null : assets.latin();
        final float cx = CARD_TEXT_CX * w;

        final float maxW = (CARD_X1 - CARD_X0) * w * 0.90F;
        final int white = COLOR_WHITE;

        line(g, dashDate(c.date()), latin, "2026-09-23", DATE_TOP * h, DATE_INK * h,
                cx, Align.CENTER, maxW, white);
        line(g, c.weekdayZh(), cjk, "星期三", WDZH_TOP * h, WDZH_INK * h,
                cx, Align.CENTER, maxW, white);
        line(g, c.weekdayEn(), latin, "Wednesday", WDEN_TOP * h, WDEN_INK * h,
                cx, Align.CENTER, maxW, white);
        line(g, c.clock(), latin, "11:10", CLOCK_TOP * h, CLOCK_INK * h,
                cx, Align.CENTER, maxW, white);
    }

    private static String dashDate(final String date) {
        return date == null ? "" : date.replace('-', '\u2013').replace('/', '\u2013');
    }

    public record ArrivalColumns(float labelX, float labelW, float gap, float nameX, float nameRight) {

        public float labelRight() {
            return this.labelX + this.labelW;
        }

        public float nameW() {
            return Math.max(0.0F, this.nameRight - this.nameX);
        }

        public float nameCenter() {
            return this.nameX + this.nameW() * 0.5F;
        }
    }

    public static ArrivalColumns arrivalColumns(final String label1, final String sub1,
                                                final String label2, final String sub2,
                                                final Assets assets, final float width,
                                                final float height) {
        final Assets a = assets == null ? new Assets() : assets;
        final float h = layoutHeight(width, height);
        final Font zh = labelZhFont(a, h);
        final Font en = labelEnFont(a, h);
        final List<PidsXiamenColumns.Label> labels = new java.util.ArrayList<>(4);
        final List<TextFit.Metrics> metrics = new java.util.ArrayList<>(4);
        addLabel(labels, metrics, label1, zh);
        addLabel(labels, metrics, sub1, en);
        addLabel(labels, metrics, label2, zh);
        addLabel(labels, metrics, sub2, en);
        final float labelX = LBL_X * width;
        final float labelW = PidsXiamenColumns.labelWidth(labels, metrics);
        final float gap = Math.max(MIN_LABEL_GAP_PX, PidsXiamenColumns.gap(DEST_INK * h));
        final float nameRight = DEST_COL_R * width;
        return new ArrivalColumns(labelX, labelW, gap,
                Math.min(labelX + labelW + gap, nameRight), nameRight);
    }

    public static ArrivalColumns arrivalColumns(final Assets assets, final float width, final float height) {
        return arrivalColumns("开往", "Bound for", "下一趟开往", "Next train",
                assets, width, height);
    }

    private static void addLabel(final List<PidsXiamenColumns.Label> labels,
                                 final List<TextFit.Metrics> metrics,
                                 final String text, final Font nominal) {
        if (text == null || text.isEmpty() || nominal == null) {
            return;
        }
        labels.add(new PidsXiamenColumns.Label(text, nominal.getSize2D()));
        metrics.add((t, size) -> inkWidth(nominal.deriveFont(Math.max(1.0F, size)), t));
    }

    public static Fitted fitLabel(final String text, final boolean chinese, final Assets assets,
                                  final float width, final float height, final ArrivalColumns cols) {
        final Assets a = assets == null ? new Assets() : assets;
        final float h = layoutHeight(width, height);
        final Font base = chinese ? labelZhFont(a, h) : labelEnFont(a, h);
        final String ref = chinese ? "开往" : "Bound for";
        final float inkH = (chinese ? LBLZH_INK : LBLEN_INK) * h;
        final float maxW = cols == null ? 0.0F : cols.labelW();
        return fitToColumn(text, base, ref, inkH, maxW);
    }

    public static float labelInkRight(final String text, final boolean chinese, final Assets assets,
                                      final float width, final float height, final ArrivalColumns cols) {
        final float labelX = cols == null ? LBL_X * width : cols.labelX();
        final Fitted fitted = fitLabel(text, chinese, assets, width, height, cols);
        return labelX + inkWidth(fitted.font(), fitted.text());
    }

    private static Font labelZhFont(final Assets a, final float h) {
        return fit(a.cjk(), "开往", LBLZH_INK * h);
    }

    private static Font labelEnFont(final Assets a, final float h) {
        return fit(a.latin(), "Bound for", LBLEN_INK * h);
    }

    private static void row(final Graphics2D g, final Content c, final Assets assets,
                            final float w, final float h, final float cyH,
                            final ArrivalColumns cols,
                            final String label, final String labelSub, final String dest,
                            final String destEn, final String count,
                            final String unitZh, final String unitEn) {
        final Font cjk = assets == null ? null : assets.cjk();
        final Font latin = assets == null ? null : assets.latin();
        final Font digits = assets == null ? null : assets.digits();
        final float cy = cyH * h;
        final int white = COLOR_WHITE;

        if ((dest == null || dest.isBlank()) && (destEn == null || destEn.isBlank())
                && (count == null || count.isBlank())) {
            return;
        }

        line(g, label, cjk, "开往", cy + LBLZH_TOP * h, LBLZH_INK * h,
                cols.labelX(), Align.LEFT, cols.labelW(), white);
        line(g, labelSub, latin, "Bound for", cy + LBLEN_TOP * h, LBLEN_INK * h,
                cols.labelX(), Align.LEFT, cols.labelW(), white);

        final float nameW = Math.max(1.0F, cols.nameW());
        line(g, dest, cjk, "华侨大学", cy + DEST_TOP * h, DEST_INK * h,
                cols.nameCenter(), Align.CENTER, nameW, white);
        line(g, destEn, latin, "Huaqiao University", cy + DESTEN_TOP * h, DESTEN_INK * h,
                cols.nameCenter(), Align.CENTER, nameW, white);

        if (count != null && !count.isEmpty()) {
            final boolean state = !count.codePoints().allMatch(Character::isDigit);
            if (state) {
                line(g, count, cjk, "已到站", cy + NUM_TOP * h, NUM_INK * h,
                        columnAnchor(Column.COUNT_STATE, w), Align.LEFT,
                        columnWidth(Column.COUNT_STATE, w), white);
            } else {

                final float numColW = columnWidth(Column.COUNT, w);
                float numInk = NUM_INK * h;
                final float natW = inkWidth(digits.deriveFont(numInk), count);
                if (natW > numColW && natW > 0.0F) {
                    numInk *= Math.max(0.42F, numColW / natW);
                }
                line(g, count, digits, "0", cy + NUM_TOP * h, numInk,
                        NUM_RIGHT * w, Align.RIGHT, numColW, white);
            }

            if (state) {
                return;
            }
            final float unitX = UNIT_X * w;
            line(g, unitZh, cjk, "分钟", cy + UNITZH_TOP * h, UNITZH_INK * h,
                    unitX, Align.LEFT, 0.045F * w, white);
            line(g, unitEn, latin, "min", cy + UNITEN_TOP * h, UNITEN_INK * h,
                    unitX, Align.LEFT, 0.045F * w, white);
        }
    }

    private static void badge(final Graphics2D g, final Content c, final Assets assets,
                              final float w, final float h) {
        final boolean hasLine = (c.lineZh() != null && !c.lineZh().isBlank())
                || (c.lineEn() != null && !c.lineEn().isBlank());
        final int color = c.lineColor();
        if (!hasLine || ((color >>> 24) & 0xFF) == 0) {

            return;
        }
        final float x0 = BADGE_X0 * w;
        final float x1 = BADGE_X1 * w;
        final float y0 = BADGE_Y0 * h;
        final float y1 = BADGE_Y1 * h;
        g.setColor(new Color(color, true));
        g.fill(new RoundRectangle2D.Float(x0, y0, x1 - x0, y1 - y0, BADGE_R * h * 2.0F, BADGE_R * h * 2.0F));

        final Font cjk = assets == null ? null : assets.cjk();
        final Font latin = assets == null ? null : assets.latin();
        final int white = COLOR_WHITE;

        final float cx = BADGE_CX * w;
        final float maxW = (x1 - x0) * 0.90F;
        line(g, c.lineZh(), cjk, "6号线", LINE_ZH_TOP * h, LINE_ZH_INK * h, cx, Align.CENTER, maxW, white);
        line(g, c.lineEn(), latin, "Line 6", LINE_EN_TOP * h, LINE_EN_INK * h, cx, Align.CENTER, maxW, white);
    }

    private static void station(final Graphics2D g, final Content c, final Assets assets,
                                final float w, final float h) {
        final Font cjk = assets == null ? null : assets.cjk();
        final Font latin = assets == null ? null : assets.latin();
        final float cx = STA_CX * w;
        final int white = COLOR_WHITE;

        line(g, c.stationZh(), cjk, "董任", STA_ZH_TOP * h, STA_ZH_INK * h,
                cx, Align.CENTER, columnWidth(Column.STATION_ZH, w), white);
        line(g, c.stationEn(), latin, "Dongren", STA_EN_TOP * h, STA_EN_INK * h,
                cx, Align.CENTER, columnWidth(Column.STATION_EN, w), white);
    }

    public record CarRow(int segments, int declared, int shown, boolean degraded,
                         float boxX0, float boxX1, float boxY0, float boxY1,
                         float cardsX0, float cardW, float cardWNat, float gap, float cardH,
                         float cardY0, float noseX, float noseW, float noseH,
                         float ellipsisW, float avail) {

        public float[] box() {
            return new float[]{boxX0, boxY0, boxX1, boxY1};
        }
    }

    public static float rowLeft(final float width) {
        return Math.max(CAR_ROW_X0, CAR_ROW_GUARD_X) * width;
    }

    public static CarRow carRow(final int cars, final Assets assets, final float width, final float height) {
        final float h = layoutHeight(width, height);
        final float rowBottom = CAR_Y0 * h;
        final float rowTop = CAR_Y1 * h;
        final float rowH = Math.max(1.0F, rowTop - rowBottom);
        final float right = CAR_ROW_X1 * width;
        final float left = rowLeft(width);

        final float ratio = CARD_PX_H / CARD_PX_W;

        final float ch = Math.max(1.0F, Math.min(CAR_W * h * ratio, rowH));
        final float cwNat = ch / ratio;

        final float noseH = ch * NOSE_H_RATIO;
        final boolean hasNose = assets != null && assets.nose != null;
        final float noseAspect = hasNose
                ? assets.nose.getWidth() / (float) assets.nose.getHeight()
                : NOSE_PX_W / NOSE_PX_H;
        final float noseW = hasNose ? noseH * noseAspect : 0.0F;

        final int n = Math.max(1, Math.min(CAR_CAP, cars));
        final float r = CAR_GAP_RATIO;

        final float avail = Math.max(1.0F, right - left - noseW);

        float cw = Math.min(cwNat, avail / (n * (1.0F + r)));
        int shown = n;
        boolean degraded = false;
        if (cw < cwNat * CAR_MIN_SCALE) {

            cw = cwNat * CAR_MIN_SCALE;
            final float slot = cw * (1.0F + r);
            final float ell = cw * CAR_ELLIPSIS_W;
            final int fit = (int) Math.floor((avail - ell - cw * r) / slot);
            shown = Math.max(1, Math.min(n, fit));
            degraded = shown < n;
        }
        final float gap = cw * r;
        final float ellipsisW = degraded ? cw * CAR_ELLIPSIS_W : 0.0F;

        final float cardsW = shown * cw + (shown - 1) * gap
                + (degraded ? gap + ellipsisW : 0.0F);
        final float cardsX0 = right - cardsW;
        final float cardY0 = rowBottom + (rowH - ch) * 0.5F;
        final float noseX = cardsX0 - gap - noseW;

        final float noseY0 = cardY0 + (ch - noseH) * 0.5F;
        final float boxX0 = hasNose ? Math.min(noseX, cardsX0) : cardsX0;
        final float boxY0 = hasNose ? Math.min(cardY0, noseY0) : cardY0;
        final float boxY1 = hasNose ? Math.max(cardY0 + ch, noseY0 + noseH) : cardY0 + ch;
        return new CarRow(segments(width), n, shown, degraded, boxX0, right, boxY0, boxY1,
                cardsX0, cw, cwNat, gap, ch, cardY0, noseX, noseW, noseH, ellipsisW, avail);
    }

    public static float[] carsBox(final int cars, final Assets assets,
                                  final float width, final float height) {
        if (cars <= 0 || assets == null) {
            return new float[0];
        }
        final CarRow row = carRow(cars, assets, width, height);
        final float offY = (height - layoutHeight(width, height)) * 0.5F;
        return new float[]{row.boxX0(), offY + row.boxY0(), row.boxX1(), offY + row.boxY1()};
    }

    private static float[] columnInkBand(final Column column) {
        return switch (column) {
            case DEST_ZH -> new float[]{DEST_TOP, DEST_INK};
            case DEST_EN -> new float[]{DESTEN_TOP, DESTEN_INK};
            case STATION_ZH -> new float[]{STA_ZH_TOP, STA_ZH_INK};
            case STATION_EN -> new float[]{STA_EN_TOP, STA_EN_INK};
            case COUNT, COUNT_STATE -> new float[]{NUM_TOP, NUM_INK};
        };
    }

    public static float[] textBox(final Column column, final int row, final String text,
                                 final Assets assets, final float width, final float height) {
        if (text == null || text.isEmpty()) {
            return new float[0];
        }

        final ArrivalColumns cols = arrivalColumns(assets, width, height);
        final Fitted fitted = fitColumn(column, text, assets, width, height, cols);
        final float h = layoutHeight(width, height);
        final float offY = (height - h) * 0.5F;
        final float inkH = inkHeight(fitted.font(), fitted.text());
        final float[] band = columnInkBand(column);

        final boolean absolute = column == Column.STATION_ZH || column == Column.STATION_EN;
        final float bandTop = absolute
                ? band[0] * h
                : (ROW1_CY + Math.max(0, row) * ROW_DY) * h + band[0] * h;
        final float top = fitted.shrunk() ? bandTop + (band[1] * h - inkH) * 0.5F : bandTop;
        final float x0 = inkLeft(column, fitted, width, cols);
        return new float[]{x0, offY + top, x0 + inkWidth(fitted.font(), fitted.text()),
                offY + top + inkH};
    }

    private static void cars(final Graphics2D g, final Content c, final Assets assets,
                             final float w, final float h) {
        final List<String> numbers = c.carNumbers();
        if (numbers == null || numbers.isEmpty() || assets == null) {
            return;
        }
        final CarRow row = carRow(numbers.size(), assets, w, h);
        if (assets.nose != null && row.noseW() > 0.0F) {
            drawScaled(g, assets.nose, row.noseX(),
                    row.cardY0() + (row.cardH() - row.noseH()) * 0.5F, row.noseW(), row.noseH());
        }
        for (int i = 0; i < row.shown(); i++) {

            final BufferedImage card = (i == 0 || i == row.shown() - 1)
                    ? assets.carEnd : assets.carMiddle;
            final float cx = row.cardsX0() + i * (row.cardW() + row.gap());
            if (card != null) {

                drawScaled(g, card, cx, row.cardY0(), row.cardW(), row.cardH());
            }

            final String number = numbers.get(i);
            if (number != null && !number.isEmpty()) {
                final float inkH = row.cardH() * CAR_TEXT_INK_H;
                final float textRight = Math.max(cx + row.cardW() * 0.02F,
                        cx + row.cardW() * CAR_TEXT_LEFT - row.cardW() * 0.025F);
                final float inkCy = row.cardY0() + row.cardH() * CAR_TEXT_CY;
                line(g, number, assets.cjk(), "1", inkCy - inkH * 0.5F, inkH,
                        textRight, Align.RIGHT, 0.0F, COLOR_WHITE);
            }
        }
        if (row.degraded() && row.ellipsisW() > 0.0F) {

            final float lastRight = row.cardsX0()
                    + (row.shown() - 1) * (row.cardW() + row.gap()) + row.cardW();
            final float ellX0 = lastRight + row.gap();
            final float ellX1 = ellX0 + row.ellipsisW();
            final float d = Math.max(1.5F, Math.min(row.cardH() * 0.13F, row.ellipsisW() * 0.22F));
            final float step = d * 1.9F;
            final float total = d + 2.0F * step;
            final float cy = row.cardY0() + row.cardH() * CAR_TEXT_CY;
            float dx = (ellX0 + ellX1) * 0.5F - total * 0.5F;
            g.setColor(argb(COLOR_WHITE));
            for (int i = 0; i < 3; i++) {
                g.fill(new java.awt.geom.Ellipse2D.Float(dx, cy - d * 0.5F, d, d));
                dx += step;
            }
        }
    }

    private static void note(final Graphics2D g, final Content c, final Assets assets,
                             final float w, final float h) {
        final String text = c.carNote();
        if (text == null || text.isBlank()
                || c.carNumbers() == null || c.carNumbers().isEmpty()) {
            return;
        }
        line(g, text, assets == null ? null : assets.cjk(), "注：编组按线路实际运营车辆", NOTE_TOP * h,
                NOTE_INK * h, NOTE_X * w, Align.LEFT, (CAR_ROW_X1 - NOTE_X) * w, COLOR_WHITE);
    }

    public static float[] tickerBar(final float width, final float height) {
        final float h = layoutHeight(width, height);
        final float offY = (height - h) * 0.5F;
        return new float[]{TICK_X0 * width, offY + TICK_Y0 * h, TICK_X1 * width, offY + TICK_Y1 * h};
    }

    public static float[] tickerInner(final float width, final float height) {
        final float[] bar = tickerBar(width, height);
        final float h = layoutHeight(width, height);
        final float inset = Math.max(1.0F, TICK_SW * h) * 1.5F;
        return new float[]{bar[0] + inset, bar[1] + inset, bar[2] - inset, bar[3] - inset};
    }

    public static float tickerFontPx(final float width, final float height) {
        final float[] bar = tickerBar(width, height);
        return Math.max(1.0F, (bar[3] - bar[1]) * TICK_SIZE_RATIO);
    }

    public static float tickerTextWidth(final Content c, final Assets assets,
                                        final float width, final float height) {
        return tickerTextWidthFor(c == null ? null : c.tickerText(), assets, width, height);
    }

    public static float tickerTextWidthFor(final String text, final Assets assets,
                                           final float width, final float height) {
        if (text == null || text.isBlank()) {
            return 0.0F;
        }
        final float inkH = tickerFontPx(width, height);

        final String fontKey = assets == null ? "logic" : String.valueOf(System.identityHashCode(assets.cjk));
        if (text.equals(widthCacheText) && Math.abs(inkH - widthCacheInk) < 1.0E-4F
                && fontKey.equals(widthCacheFont)) {
            return widthCacheWidth;
        }
        final Font font = fit(assets == null ? null : assets.cjk(), text, inkH);
        final float ink = inkWidth(font, text);
        widthCacheText = text;
        widthCacheInk = inkH;
        widthCacheFont = fontKey;
        widthCacheWidth = ink;
        return ink;
    }

    private static String widthCacheText = "";
    private static String widthCacheFont = "";
    private static float widthCacheInk = -1.0F;
    private static float widthCacheWidth = 0.0F;

    public static int tickerStripWidth(final float width, final float height) {
        final float[] inner = tickerInner(width, height);
        return Math.max(1, Math.round(inner[2] - inner[0]));
    }

    public static int tickerStripHeight(final float width, final float height) {
        final float[] inner = tickerInner(width, height);
        return Math.max(1, Math.round(inner[3] - inner[1]));
    }

    public static float tickerScrollSpanPx(final Content c, final Assets assets,
                                           final float width, final float height) {
        final float[] inner = tickerInner(width, height);
        return (inner[2] - inner[0]) + tickerTextWidth(c, assets, width, height);
    }

    public static BufferedImage paintTickerStrip(final Content c, final Assets assets,
                                                 final float width, final float height,
                                                 final float phase) {
        return paintTickerStrip(c, assets, width, height, phase, false);
    }

    public static BufferedImage paintTickerStrip(final Content c, final Assets assets,
                                                 final float width, final float height,
                                                 final float phase, final boolean pinnedLeft) {
        final int sw = tickerStripWidth(width, height);
        final int sh = tickerStripHeight(width, height);
        final BufferedImage image = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_ARGB);
        final String text = c == null ? null : c.tickerText();
        if (text == null || text.isBlank()) {
            return image;
        }
        final Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            final float inkH = tickerFontPx(width, height);
            final float span = tickerScrollSpanPx(c, assets, width, height);
            final float p = Math.max(0.0F, Math.min(1.0F, phase));

            final float x = pinnedLeft ? sw * 0.5F : sw - p * span;
            final Align align = pinnedLeft ? Align.CENTER : Align.LEFT;
            line(g, text, assets == null ? null : assets.cjk(), text,
                    sh * 0.5F - inkH * 0.5F, inkH, x, align, 0.0F, COLOR_WHITE);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static void paintTicker(final Graphics2D g, final Content c, final Assets assets,
                                    final float width, final float height,
                                    final Float tickerPhase) {
        final String text = c.tickerText();
        if (text == null || text.isBlank()) {

            return;
        }
        final float[] bar = tickerBar(width, height);
        final float h = layoutHeight(width, height);

        final float offY = (height - h) * 0.5F;
        final float tx0 = bar[0];
        final float tx1 = bar[2];
        final float ty0 = bar[1] - offY;
        final float ty1 = bar[3] - offY;
        final float radius = (ty1 - ty0) * 0.5F;
        g.setColor(argb(COLOR_TICK_STROKE));
        g.setStroke(new BasicStroke(Math.max(1.0F, TICK_SW * h), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.draw(new RoundRectangle2D.Float(tx0 + TICK_SW * h * 0.5F, ty0 + TICK_SW * h * 0.5F,
                (tx1 - tx0) - TICK_SW * h, (ty1 - ty0) - TICK_SW * h, radius * 2.0F, radius * 2.0F));
        g.setStroke(new BasicStroke(1.0F));

        final float[] inner = tickerInner(width, height);
        final float textW = tickerTextWidth(c, assets, width, height);
        if (tickerPhase == null || textW <= 0.0F) {

            return;
        }

        final BufferedImage strip = paintTickerStrip(c, assets, width, height, tickerPhase);
        g.drawImage(strip, Math.round(inner[0]), Math.round(inner[1] - offY), null);
    }

    private static void drawScaled(final Graphics2D g, final BufferedImage src,
                                   final float x, final float y, final float w, final float h) {
        if (src == null || w < 1.0F || h < 1.0F) {
            return;
        }

        final int tw = Math.max(1, Math.round(w));
        final int th = Math.max(1, Math.round(h));
        final String key = System.identityHashCode(src) + "|" + tw + "x" + th;
        final BufferedImage hit = SCALED.get(key);
        if (hit != null) {
            g.drawImage(hit, Math.round(x), Math.round(y), null);
            return;
        }
        BufferedImage current = src;
        int cw = src.getWidth();
        int chh = src.getHeight();
        while (cw / 2 >= w * 2.0F && chh / 2 >= h * 2.0F) {
            final BufferedImage half = new BufferedImage(cw / 2, chh / 2, BufferedImage.TYPE_INT_ARGB);
            final Graphics2D hg = half.createGraphics();
            try {
                hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                hg.drawImage(current, 0, 0, cw / 2, chh / 2, null);
            } finally {
                hg.dispose();
            }
            current = half;
            cw /= 2;
            chh /= 2;
        }

        BufferedImage sized = current;
        if (cw != tw || chh != th) {
            sized = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
            final Graphics2D sg = sized.createGraphics();
            try {
                sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                sg.drawImage(current, 0, 0, tw, th, null);
            } finally {
                sg.dispose();
            }
        }
        if (SCALED.size() > 96) {
            SCALED.clear();
        }
        SCALED.put(key, sized);
        g.drawImage(sized, Math.round(x), Math.round(y), null);
    }

    private static final java.util.Map<String, BufferedImage> SCALED = new java.util.HashMap<>();

    private static void drawScaled(final Graphics2D g, final BufferedImage src,
                                   final float x, final float y, final float w, final float h,
                                   final float[] uv) {
        if (src == null || w < 1.0F || h < 1.0F) {
            return;
        }
        if (uv == null || uv.length < 4) {
            drawScaled(g, src, x, y, w, h);
            return;
        }
        final int iw = src.getWidth();
        final int ih = src.getHeight();
        final float u0 = clamp01(Math.min(uv[0], uv[2]));
        final float v0 = clamp01(Math.min(uv[1], uv[3]));
        final float u1 = clamp01(Math.max(uv[0], uv[2]));
        final float v1 = clamp01(Math.max(uv[1], uv[3]));
        final int sx0 = Math.round(u0 * iw);
        final int sy0 = Math.round(v0 * ih);
        final int sx1 = Math.max(sx0 + 1, Math.round(u1 * iw));
        final int sy1 = Math.max(sy0 + 1, Math.round(v1 * ih));
        final int dx0 = Math.round(x);
        final int dy0 = Math.round(y);
        g.drawImage(src, dx0, dy0, dx0 + Math.round(w), dy0 + Math.round(h),
                sx0, sy0, sx1, sy1, null);
    }

    private static void line(final Graphics2D g, final String text, final Font base, final String ref,
                             final float inkTop, final float inkH, final float anchor,
                             final Align align, final float maxW, final int argbColor) {
        if (text == null || text.isEmpty() || inkH <= 0.0F) {
            return;
        }
        final Fitted fitted = fitToColumn(text, base, ref == null ? text : ref, inkH, maxW);
        final Font font = fitted.font();
        final String drawn = fitted.text();
        final float w = inkWidth(font, drawn);
        final float inkX0 = inkX0(font, drawn);
        final float inkY0 = inkY0(font, drawn);

        final float top = fitted.shrunk()
                ? inkTop + (inkH - inkHeight(font, drawn)) * 0.5F : inkTop;
        final float x = switch (align) {
            case CENTER -> anchor - inkX0 - w * 0.5F;
            case RIGHT -> anchor - inkX0 - w;
            default -> anchor - inkX0;
        };
        g.setFont(font);
        g.setColor(new Color(argbColor, true));
        g.drawString(drawn, x, top - inkY0);
    }

    public record Fitted(Font font, String text, float size, boolean shrunk, boolean truncated) {
    }

    public enum Column {

        DEST_ZH,

        DEST_EN,

        STATION_ZH,

        STATION_EN,

        COUNT,

        COUNT_STATE
    }

    public static float columnWidth(final Column column, final float width) {
        return switch (column) {
            case DEST_ZH, DEST_EN ->
                    2.0F * Math.min(DEST_CX - DEST_COL_L, DEST_COL_R - DEST_CX) * width;
            case STATION_ZH, STATION_EN ->
                    2.0F * Math.min(STA_CX - STA_COL_L, STA_COL_R - STA_CX) * width;
            case COUNT -> (NUM_RIGHT - DEST_COL_R) * width;
            case COUNT_STATE -> (NUM_COL_R - NUM_COL_L) * width;
        };
    }

    public static float columnWidth(final Column column, final float width, final ArrivalColumns cols) {
        if (cols != null && (column == Column.DEST_ZH || column == Column.DEST_EN)) {
            return cols.nameW();
        }
        return columnWidth(column, width);
    }

    public static float columnAnchor(final Column column, final float width) {
        return switch (column) {
            case DEST_ZH, DEST_EN -> DEST_CX * width;
            case STATION_ZH, STATION_EN -> STA_CX * width;
            case COUNT -> NUM_RIGHT * width;
            case COUNT_STATE -> NUM_COL_L * width;
        };
    }

    public static float columnAnchor(final Column column, final float width, final ArrivalColumns cols) {
        if (cols != null && (column == Column.DEST_ZH || column == Column.DEST_EN)) {
            return cols.nameCenter();
        }
        return columnAnchor(column, width);
    }

    public static Align columnAlign(final Column column) {
        return switch (column) {
            case DEST_ZH, DEST_EN, STATION_ZH, STATION_EN -> Align.CENTER;
            case COUNT -> Align.RIGHT;
            case COUNT_STATE -> Align.LEFT;
        };
    }

    public static float columnLeft(final Column column, final float width) {
        final float anchor = columnAnchor(column, width);
        return switch (columnAlign(column)) {
            case LEFT -> anchor;
            case RIGHT -> anchor - columnWidth(column, width);
            case CENTER -> anchor - columnWidth(column, width) * 0.5F;
        };
    }

    public static float columnLeft(final Column column, final float width, final ArrivalColumns cols) {
        final float anchor = columnAnchor(column, width, cols);
        return switch (columnAlign(column)) {
            case LEFT -> anchor;
            case RIGHT -> anchor - columnWidth(column, width, cols);
            case CENTER -> anchor - columnWidth(column, width, cols) * 0.5F;
        };
    }

    public static float columnRight(final Column column, final float width) {
        final float anchor = columnAnchor(column, width);
        return switch (columnAlign(column)) {
            case RIGHT -> anchor;
            case LEFT -> anchor + columnWidth(column, width);
            case CENTER -> anchor + columnWidth(column, width) * 0.5F;
        };
    }

    public static float columnRight(final Column column, final float width, final ArrivalColumns cols) {
        final float anchor = columnAnchor(column, width, cols);
        return switch (columnAlign(column)) {
            case RIGHT -> anchor;
            case LEFT -> anchor + columnWidth(column, width, cols);
            case CENTER -> anchor + columnWidth(column, width, cols) * 0.5F;
        };
    }

    public static float inkLeft(final Column column, final Fitted fitted, final float width) {
        final float anchor = columnAnchor(column, width);
        final float w = inkWidth(fitted.font(), fitted.text());
        return switch (columnAlign(column)) {
            case LEFT -> anchor;
            case RIGHT -> anchor - w;
            case CENTER -> anchor - w * 0.5F;
        };
    }

    public static float inkLeft(final Column column, final Fitted fitted, final float width,
                                final ArrivalColumns cols) {
        final float anchor = columnAnchor(column, width, cols);
        final float w = inkWidth(fitted.font(), fitted.text());
        return switch (columnAlign(column)) {
            case LEFT -> anchor;
            case RIGHT -> anchor - w;
            case CENTER -> anchor - w * 0.5F;
        };
    }

    public static float inkRight(final Column column, final Fitted fitted, final float width) {
        return inkLeft(column, fitted, width) + inkWidth(fitted.font(), fitted.text());
    }

    public static float inkRight(final Column column, final Fitted fitted, final float width,
                                 final ArrivalColumns cols) {
        return inkLeft(column, fitted, width, cols) + inkWidth(fitted.font(), fitted.text());
    }

    public static Fitted fitColumn(final Column column, final String text, final Assets assets,
                                   final float width, final float height) {
        return fitColumn(column, text, assets, width, height, arrivalColumns(assets, width, height));
    }

    public static Fitted fitColumn(final Column column, final String text, final Assets assets,
                                   final float width, final float height, final ArrivalColumns cols) {
        final Assets a = assets == null ? new Assets() : assets;
        final float h = layoutHeight(width, height);
        final Font base;
        final String ref;
        final float inkH;
        switch (column) {
            case DEST_ZH -> {
                base = a.cjk();
                ref = "华侨大学";
                inkH = DEST_INK * h;
            }
            case DEST_EN -> {
                base = a.latin();
                ref = "Huaqiao University";
                inkH = DESTEN_INK * h;
            }
            case STATION_ZH -> {
                base = a.cjk();
                ref = "董任";
                inkH = STA_ZH_INK * h;
            }
            case STATION_EN -> {
                base = a.latin();
                ref = "Dongren";
                inkH = STA_EN_INK * h;
            }
            case COUNT -> {
                base = a.digits();
                ref = "0";
                inkH = NUM_INK * h;
            }
            default -> {
                base = a.cjk();
                ref = "已到站";
                inkH = NUM_INK * h;
            }
        }
        final boolean mayTruncate = column != Column.COUNT;
        return fitToColumn(text, base, ref, inkH, columnWidth(column, width, cols), mayTruncate);
    }

    private static Fitted fitToColumn(final String text, final Font base, final String ref,
                                      final float nominalInkH, final float maxW) {
        return fitToColumn(text, base, ref, nominalInkH, maxW, true);
    }

    private static Fitted fitToColumn(final String text, final Font base, final String ref,
                                      final float nominalInkH, final float maxW,
                                      final boolean mayTruncate) {
        final Font nominal = fit(base, ref, nominalInkH);
        final float nominalSize = nominal.getSize2D();
        if (text == null || text.isEmpty() || maxW <= 0.0F) {
            return new Fitted(nominal, text == null ? "" : text, nominalSize, false, false);
        }
        final TextFit.Metrics metrics = metrics(nominal);
        final float size = TextFit.fitFontSize(text, metrics, nominalSize, maxW, TextFit.MIN_SCALE);
        final boolean shrunk = size < nominalSize - 0.01F;
        final String drawn = mayTruncate
                ? TextFit.ellipsize(text, metrics, size, maxW)
                : text;
        return new Fitted(nominal.deriveFont(Math.max(1.0F, size)), drawn, size,
                shrunk, !drawn.equals(text));
    }

    private static TextFit.Metrics metrics(final Font base) {
        return (text, size) -> inkWidth(base.deriveFont(Math.max(1.0F, size)), text);
    }

    private static Font fit(final Font base, final String ref, final float inkH) {
        final Font font = base != null ? base : new Font(Font.SANS_SERIF, Font.PLAIN, 100);
        final Font probe = font.deriveFont(100.0F);
        final float ih = inkHeight(probe, ref);
        if (ih < 0.5F) {
            return probe;
        }
        return font.deriveFont(Math.max(1.0F, 100.0F * inkH / ih));
    }

    private static Shape outline(final Font font, final String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        final GlyphVector gv = font.createGlyphVector(FRC, text);
        return gv.getOutline(0.0F, 0.0F);
    }

    private static float inkWidth(final Font font, final String text) {
        final java.awt.geom.Rectangle2D r = inkBounds(font, text);
        return r == null ? 0.0F : (float) r.getWidth();
    }

    private static float inkHeight(final Font font, final String text) {
        final java.awt.geom.Rectangle2D r = inkBounds(font, text);
        return r == null ? 0.0F : (float) r.getHeight();
    }

    private static float inkX0(final Font font, final String text) {
        final java.awt.geom.Rectangle2D r = inkBounds(font, text);
        return r == null ? 0.0F : (float) r.getX();
    }

    private static float inkY0(final Font font, final String text) {
        final java.awt.geom.Rectangle2D r = inkBounds(font, text);
        return r == null ? 0.0F : (float) r.getY();
    }

    private static final java.util.Map<String, java.awt.geom.Rectangle2D> INK = new java.util.HashMap<>();

    private static java.awt.geom.Rectangle2D inkBounds(final Font font, final String text) {
        if (font == null || text == null || text.isEmpty()) {
            return null;
        }
        final String key = font.getFontName() + '|' + font.getStyle() + '|' + font.getSize2D() + '|' + text;
        final java.awt.geom.Rectangle2D hit = INK.get(key);
        if (hit != null) {
            return hit;
        }
        final Shape s = outline(font, text);
        if (s == null) {
            return null;
        }
        final java.awt.geom.Rectangle2D bounds = s.getBounds2D();
        if (INK.size() > 8192) {
            INK.clear();
        }
        INK.put(key, bounds);
        return bounds;
    }

    private static Color argb(final int c) {
        return new Color(c, true);
    }
}
