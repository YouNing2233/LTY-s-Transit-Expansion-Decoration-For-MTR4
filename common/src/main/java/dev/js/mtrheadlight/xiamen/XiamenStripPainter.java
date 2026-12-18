
package dev.js.mtrheadlight.xiamen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class XiamenStripPainter {

    public static final int IMG_HEIGHT = 320;

    public static final int MAX_WIDTH = 4096;

    public static final float BAND_RATIO = 1.00f;

    public static final float CONTENT_RATIO = 0.600f;

    public static final float LINE_RATIO = 0.085f;

    public static final float CIRCLE_RATIO = 0.19f;

    public static final float RING_RATIO = 0.15f;
    public static final float INNER_RATIO = 0.58f;

    public static final float TERM_ARROW_LEN = 1.90f;
    public static final float TERM_ARROW_HALF = 1.15f;

    public static final int TERM_ARROW_TIP_OVERLAP = 2;

    public static final int END_JOINT_OVERLAP = 2;

    public static final float PAD_X_RATIO = 0.03f;
    public static final int PAD_X_MIN = 24;

    public static final float IX_RING_RATIO = 0.260f;

    public static final float IX_RING_THICK = 0.200f;

    public static final float IX_ARC_TOP_FROM = 30f;
    public static final float IX_ARC_TOP_TO = 150f;
    public static final float IX_ARC_BOTTOM_FROM = 210f;
    public static final float IX_ARC_BOTTOM_TO = 330f;

    public static final float IX_HEAD_LEN = 1.05f;
    public static final float IX_HEAD_W = 1.45f;

    public static final float IX_TAIL_W = 0.24f;

    public static final float IX_TAIL_HEAD = 0.24f;

    public static final float IX_PLATE_GAP_RATIO = 0.090f;

    public static final float IX_PLATE_H_RATIO = 0.165f;

    public static final float IX_PLATE_PAD_RATIO = 0.26f;

    public static final float IX_PLATE_TEXT_RATIO = 0.47f;

    public static final float BADGE_PAD_RATIO = 0.30f;

    public static final float BADGE_GAP_RATIO = 0.16f;

    public static final float BADGE_H_RATIO = 0.80f;

    public static final float BADGE_TEXT_RATIO = 0.52f;

    public static final float BADGE_MIN_SCALE = 0.55f;

    public static final float BADGE_AVAIL_RATIO = 0.92f;

    public static final float BADGE_MAX_W_RATIO = 0.22f;

    public static final float NAME_MAX_RATIO = 0.095f;

    public static final float NAME_AREA_TOP_RATIO = 0.035f;

    public static final float NAME_CLEARANCE_MIN = 8.0f;
    public static final float NAME_CLEARANCE_MAX = 12.0f;

    public static final float EN_RATIO = 0.46f;

    public static final float NAME_FLOOR = 7.5f;

    public static final float NAME_MIN_SCALE = 0.45f;

    private static final double DIAG = 1.0 / Math.sqrt(2.0);

    private static final double NAME_ROTATION = -Math.PI / 4;

    public static final float NAME_ROTATION_DEG = 45f;

    private static final float NAME_GAP = 0.92f;

    public static volatile String lastFontName = "?";

    public static volatile int lastBandH;
    public static volatile int lastLineW;
    public static volatile int lastCircle;
    public static volatile int lastCurrent;
    public static volatile int lastNameSize;

    public static volatile int lastInterchangeCount;

    public static volatile int lastSwapHead;
    public static volatile int lastSwapPlate;

    public static volatile int lastSwapPlateH;

    public static volatile int lastBadgeCount;

    public static volatile float lastBadgeScale = 1f;

    public static volatile int lastBadgeDropped;

    public static volatile int lastNameAnchorX;

    public static volatile float lastNameRotationDeg;

    public static volatile int lastNameReserve;

    public static volatile int[] lastStationXs = new int[0];

    public static volatile int lastTerminalRing;
    public static volatile int lastTerminalArrow;

    public static volatile int lastNameShrunk;
    public static volatile int lastNameClipped;

    public static final int NAME_GREY = 0x9E9E9E;

    public static final int TEXT_DARK = 0x1A1A1A;

    public static final int TEXT_EN = 0x3A3A3A;

    public static final int PASSED_GREY = 0xB2B2B2;

    public static final int PASSED_SEGMENT_GREY = 0xA7A8A8;

    public static final int PASSED_NAME_GREY = 0x9E9E9E;

    public static final int CURRENT_FILL = 0xE60012;

    private static volatile Font cjkFont;

    private XiamenStripPainter() {
    }

    public static boolean isLight(final int rgb) {
        final int r = (rgb >> 16) & 0xFF;
        final int g = (rgb >> 8) & 0xFF;
        final int b = rgb & 0xFF;
        return 0.299 * r + 0.587 * g + 0.114 * b > 128.0;
    }

    public static int contrastText(final int rgb) {
        return isLight(rgb) ? 0xFF000000 : 0xFFFFFFFF;
    }

    public static int onWhiteText(final int rgb) {
        return isLight(rgb) ? TEXT_DARK : (0xFF000000 | (rgb & 0xFFFFFF));
    }

    public static int currentNameText(final int rgb) {
        return CURRENT_FILL;
    }

    public static int darken(final int rgb, final double factor) {
        final int r = (int) Math.round(((rgb >> 16) & 0xFF) * factor);
        final int g = (int) Math.round(((rgb >> 8) & 0xFF) * factor);
        final int b = (int) Math.round((rgb & 0xFF) * factor);
        return 0xFF000000
                | (Math.min(255, Math.max(0, r)) << 16)
                | (Math.min(255, Math.max(0, g)) << 8)
                | Math.min(255, Math.max(0, b));
    }

    public static final class Model {

        public String[] names;

        public String[] namesEn;

        public int currentIndex;

        public int lineRgb;

        public String lineNumber;

        public int direction;

        public boolean namesBelow;

        public float aspectRatio;

        public boolean transparent;

        public Interchange[] interchanges;
    }

    public static final class Interchange {

        public int stationIndex;

        public int rgb;

        public String number;

        public String name;

        public String en;

        public Interchange() {
        }

        public Interchange(final int stationIndex, final int rgb, final String number, final String name) {
            this(stationIndex, rgb, number, name, "");
        }

        public Interchange(final int stationIndex, final int rgb, final String number, final String name,
                           final String en) {
            this.stationIndex = stationIndex;
            this.rgb = rgb;
            this.number = number == null ? "" : number;
            this.name = name == null ? "" : name;
            this.en = en == null ? "" : en;
        }

        public static Interchange ofLine(final int stationIndex, final int rgb, final String number,
                                         final String rawName) {
            final String[] parts = splitBilingual(rawName);
            final String num = number == null ? "" : number.trim();
            return new Interchange(stationIndex, rgb, isAllDigits(num) ? num : "", parts[0], parts[1]);
        }
    }

    public static final class BadgeFit {

        public final float scale;

        public final int count;

        public final float[] widths;

        public final float gap;

        public final float total;

        public final boolean overflow;

        BadgeFit(final float scale, final int count, final float[] widths, final float gap, final float total,
                 final boolean overflow) {
            this.scale = scale;
            this.count = count;
            this.widths = widths;
            this.gap = gap;
            this.total = total;
            this.overflow = overflow;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "BadgeFit{count=%d/%d, scale=%.3f, total=%.1f, gap=%.1f%s}",
                    count, widths.length, scale, total, gap, overflow ? ", OVERFLOW" : "");
        }
    }

    public static BadgeFit fitBadgeRow(final float[] textWidths, final float available, final float baseHeight) {
        final int n = textWidths == null ? 0 : textWidths.length;
        if (n <= 0) {
            return new BadgeFit(1f, 0, new float[0], 0f, 0f, false);
        }
        final float h = Math.max(1f, baseHeight);
        final float pad = h * BADGE_PAD_RATIO;
        final float gap = h * BADGE_GAP_RATIO;
        final float avail = Math.max(0f, available);

        final float[] natural = new float[n];
        for (int i = 0; i < n; i++) {
            natural[i] = Math.max(1f, textWidths[i]) + pad * 2f;
        }

        for (int keep = n; keep >= 1; keep--) {
            float raw = 0f;
            for (int i = 0; i < keep; i++) {
                raw += natural[i];
            }
            raw += gap * (keep - 1);
            final float fitScale = raw > 0f ? avail / raw : 1f;
            if (fitScale < BADGE_MIN_SCALE && keep > 1) {
                continue;
            }

            final float scale = Math.max(BADGE_MIN_SCALE, Math.min(1f, fitScale));
            final float[] widths = new float[keep];
            float total = 0f;
            for (int i = 0; i < keep; i++) {
                widths[i] = natural[i] * scale;
                total += widths[i];
            }
            final float scaledGap = gap * scale;
            total += scaledGap * (keep - 1);
            return new BadgeFit(scale, keep, widths, scaledGap, total, total > avail + 0.5f);
        }

        return new BadgeFit(BADGE_MIN_SCALE, 1, new float[]{natural[0] * BADGE_MIN_SCALE},
                gap * BADGE_MIN_SCALE, natural[0] * BADGE_MIN_SCALE, true);
    }

    public static BufferedImage paint(final Model model) {
        if (model == null || model.names == null || model.names.length < 2 || !(model.aspectRatio > 0.05f)) {
            return null;
        }
        int height = IMG_HEIGHT;
        int width = Math.max(height, Math.round(height * model.aspectRatio));
        if (width > MAX_WIDTH) {
            height = Math.max(48, Math.round(height * (float) MAX_WIDTH / width));
            width = MAX_WIDTH;
        }
        if (width < 16 || height < 16) {
            return null;
        }

        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            lastBadgeCount = 0;
            lastBadgeScale = 1f;
            lastBadgeDropped = 0;
            lastNameAnchorX = 0;
            lastNameRotationDeg = 0f;
            lastNameReserve = 0;

            final int count = model.names.length;

            final int arrowDir = model.direction & 0x3;
            final boolean flip = arrowDir != 2;

            final boolean directional = arrowDir == 1 || arrowDir == 2;
            final int current = Math.max(0, Math.min(count - 1, model.currentIndex));
            final int lineRgb = model.lineRgb & 0xFFFFFF;

            final String[] names = new String[count];
            final String[] namesEn = new String[count];

            final Interchange[][] swaps = new Interchange[count][];

            final boolean[] passed = new boolean[count];
            for (int i = 0; i < count; i++) {
                final int d = flip ? count - 1 - i : i;
                names[i] = model.names[d];
                namesEn[i] = model.namesEn != null && d < model.namesEn.length ? model.namesEn[d] : "";
                swaps[i] = dataInterchanges(model, d);

                passed[i] = directional && d < current;
            }
            final int currentIndex = flip ? count - 1 - current : current;

            if (!model.transparent) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, width, height);
            }

            final int bandH = Math.max(8, Math.round(height * CONTENT_RATIO));
            final int bandTop = (height - bandH) / 2;
            final int bandBottom = bandTop + bandH;
            final int lineW = Math.max(3, Math.round(bandH * LINE_RATIO));
            final boolean namesBelow = model.namesBelow;

            final int lineY = bandTop + Math.round(bandH * (namesBelow ? 0.30f : 0.64f));

            final int padX = Math.max(PAD_X_MIN, Math.round(width * PAD_X_RATIO));

            final int padLeft = Math.min(padX, Math.max(2, width / 3));
            final int padRight = padLeft;
            final int rightEdge = Math.max(padLeft + 2, width - padRight);

            final int termArrowLen = Math.max(4, Math.round(lineW * TERM_ARROW_LEN));
            final int termArrowHalf = Math.max(3, Math.round(lineW * TERM_ARROW_HALF));
            final float stepGuess = (float) Math.max(1, rightEdge - padLeft) / (count - 1);
            final float circle = Math.max(bandH * 0.09f,
                    Math.min(bandH * CIRCLE_RATIO, stepGuess * 0.62f));
            final int radius = Math.round(circle / 2f);

            final int ixRingD = Math.max(14, Math.round(bandH * IX_RING_RATIO));
            final float curD = circle + Math.max(1.2f, circle * RING_RATIO);

            final int nameTop = Math.max(2, Math.round(height * NAME_AREA_TOP_RATIO));
            final int nameCap = Math.max(9, Math.round(height * NAME_MAX_RATIO));

            final int xFirst = padLeft + radius;
            final int nominalXLast = Math.max(xFirst + 1, rightEdge - radius);

            final float tailR = markOuterRadius(circle, curD, ixRingD, swaps[count - 1] != null);
            int xLast = nominalXLast;
            float reserve = 0f;
            for (int iter = 0; iter < 6; iter++) {
                final float stepTry = (float) (xLast - xFirst) / (count - 1);
                final float need = namesBelow ? 0f
                        : tailNameReserve(g, names, namesEn, tailR, currentIndex, stepTry, nameTop,
                                lineY, rightEdge, padLeft, nameCap);
                final int wanted = namesBelow ? nominalXLast : (int) Math.floor(rightEdge - 6 - need);

                final int minXLast = xFirst + Math.max(1, Math.round((nominalXLast - xFirst) * 0.60f));
                final int target = Math.max(minXLast, Math.min(nominalXLast, wanted));
                final boolean settled = target == xLast && Math.abs(need - reserve) <= 0.5f;
                xLast = target;
                reserve = need;
                if (settled) {
                    break;
                }
            }

            final float step = (float) (xLast - xFirst) / (count - 1);
            final int[] xs = new int[count];
            for (int i = 0; i < count; i++) {
                xs[i] = Math.round(xFirst + step * i);
            }
            final int contentX = padLeft;
            lastNameReserve = Math.round(reserve);
            lastStationXs = xs.clone();

            final float[] visR = new float[count];
            for (int i = 0; i < count; i++) {
                visR[i] = markOuterRadius(circle, curD, ixRingD, swaps[i] != null);
            }
            float maxVisR = 0f;
            for (final float r : visR) {
                maxVisR = Math.max(maxVisR, r);
            }

            final float[] markR = new float[count];
            for (int i = 0; i < count; i++) {
                markR[i] = swaps[i] == null && i == currentIndex
                        ? currentDotDiameter(curD) / 2f
                        : visR[i];
            }

            final boolean arrowLeft = arrowDir == 1 || arrowDir == 3;
            final boolean arrowRight = arrowDir == 2 || arrowDir == 3;
            final int leftTipInset = Math.max(0, Math.round(visR[0]) - TERM_ARROW_TIP_OVERLAP);
            final int rightTipInset = Math.max(0, Math.round(visR[count - 1]) - TERM_ARROW_TIP_OVERLAP);

            final int leftTipX = xs[0] + leftTipInset;
            final int leftBaseX = leftTipX + termArrowLen;
            final int rightTipX = xs[count - 1] - rightTipInset;
            final int rightBaseX = rightTipX - termArrowLen;

            final int lineStartX = Math.max(0, Math.round(xs[0] - markR[0]) + END_JOINT_OVERLAP);
            final int lineEndX = Math.min(width, Math.round(xs[count - 1] + markR[count - 1]) - END_JOINT_OVERLAP);

            final int lineFrom = arrowLeft ? leftBaseX : lineStartX;
            final int lineTo = arrowRight ? rightBaseX : lineEndX;

            g.setColor(new Color(lineRgb));
            g.fillRect(lineFrom, lineY - lineW / 2, Math.max(1, lineTo - lineFrom), lineW);
            if (arrowDir == 1 || arrowDir == 2) {
                final int curX = xs[currentIndex];
                final int greyFrom = arrowDir == 1 ? Math.min(Math.max(curX, lineFrom), lineTo) : lineFrom;
                final int greyTo = arrowDir == 1 ? lineTo : Math.min(Math.max(curX, lineFrom), lineTo);
                if (greyTo > greyFrom) {
                    g.setColor(new Color(PASSED_SEGMENT_GREY));
                    g.fillRect(greyFrom, lineY - lineW / 2, greyTo - greyFrom, lineW);
                }
            }

            final int marginV = Math.max(0, (height - bandH) / 2);
            final int plateFloorY = bandBottom + Math.round(marginV * 0.55f)
                    - Math.max(1, Math.round(height * 0.010f));
            int swapDrawn = 0;
            int plateBottomMax = 0;
            for (int i = 0; i < count; i++) {
                if (i == currentIndex) {
                    continue;
                }
                final Interchange[] swap = swaps[i];
                if (swap != null) {
                    final int[] box = new int[2];

                    if (drawSwap(g, xs[i], lineY, lineRgb, swap, bandH, step, width, plateFloorY, box,
                            passed[i], false)) {
                        swapDrawn++;
                        plateBottomMax = Math.max(plateBottomMax, box[1]);
                    }
                } else {

                    drawDot(g, xs[i], lineY, circle, passed[i] ? PASSED_GREY : lineRgb, passed[i]);
                }
            }
            final Interchange[] currentSwap = swaps[currentIndex];
            if (currentSwap != null) {
                final int[] box = new int[2];

                if (drawSwap(g, xs[currentIndex], lineY, lineRgb, currentSwap, bandH, step, width,
                        plateFloorY, box, false, true)) {
                    swapDrawn++;
                    plateBottomMax = Math.max(plateBottomMax, box[1]);
                }
            } else {
                drawCurrentDot(g, xs[currentIndex], lineY, curD);
            }
            lastInterchangeCount = swapDrawn;

            final float belowExtra = namesBelow && plateBottomMax > 0
                    ? Math.max(0f, plateBottomMax - (lineY + maxVisR)) : 0f;
            final float nameSize = drawNames(g, names, namesEn, xs, visR, currentIndex, passed, lineRgb, nameTop,
                    bandBottom, lineY, step, namesBelow, rightEdge, width, contentX, belowExtra, nameCap);

            if (arrowLeft) {
                drawTerminalArrow(g, leftTipX, leftBaseX, lineY, termArrowHalf, lineRgb);
            }
            if (arrowRight) {
                drawTerminalArrow(g, rightTipX, rightBaseX, lineY, termArrowHalf, lineRgb);
            }

            lastBandH = bandH;
            lastLineW = lineW;
            lastCircle = Math.round(circle);
            lastCurrent = Math.round(curD);
            lastNameSize = Math.round(nameSize);
            lastTerminalRing = Math.round(circle);
            lastTerminalArrow = termArrowLen;
        } finally {
            g.dispose();
        }
        return image;
    }

    private static void drawTerminalArrow(final Graphics2D g, final int tipX, final int baseX, final int lineY,
                                          final int half, final int rgb) {
        if (half <= 0 || tipX == baseX) {
            return;
        }
        g.setColor(new Color(rgb));
        g.fillPolygon(new int[]{tipX, baseX, baseX}, new int[]{lineY, lineY - half, lineY + half}, 3);
    }

    private static void drawDot(final Graphics2D g, final int cx, final int cy, final float size, final int rgb,
                                final boolean grey) {
        ring(g, cx, cy, size, grey ? PASSED_GREY : ringColor(rgb), 0f, 0f);
    }

    private static void drawCurrentDot(final Graphics2D g, final int cx, final int cy, final float size) {

        final int fd = currentDotDiameter(size);
        g.setColor(new Color(CURRENT_FILL));
        g.fillOval(cx - fd / 2, cy - fd / 2, fd, fd);
    }

    private static int currentDotDiameter(final float size) {
        final int d = Math.max(4, Math.round(size));
        final int inset = Math.max(1, Math.round(d * RING_RATIO));
        return Math.max(2, d - inset * 2);
    }

    private static int ringColor(final int rgb) {
        return isLight(rgb) ? darken(rgb, 0.72) : rgb;
    }

    private static void ring(final Graphics2D g, final int cx, final int cy, final float size, final int rgb,
                             final float innerStroke, final float innerRatio) {
        final int d = Math.max(4, Math.round(size));
        final int left = cx - d / 2;
        final int top = cy - d / 2;
        g.setColor(Color.WHITE);
        g.fillOval(left, top, d, d);
        g.setColor(new Color(rgb));
        g.setStroke(new BasicStroke(Math.max(1.2f, d * RING_RATIO), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.drawOval(left, top, d - 1, d - 1);
        if (innerStroke > 0f && innerRatio > 0f) {
            final float inner = d * innerRatio;
            final int innerLeft = Math.round(cx - inner / 2f);
            final int innerTop = Math.round(cy - inner / 2f);
            g.setStroke(new BasicStroke(Math.max(1f, d * innerStroke), BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_ROUND));
            g.drawOval(innerLeft, innerTop, Math.round(inner) - 1, Math.round(inner) - 1);
        }
        g.setStroke(new BasicStroke(1f));
    }

    private static Interchange[] dataInterchanges(final Model model, final int dataIndex) {
        if (model.interchanges == null || model.interchanges.length == 0) {
            return null;
        }
        int n = 0;
        for (final Interchange ic : model.interchanges) {
            if (ic != null && ic.stationIndex == dataIndex) {
                n++;
            }
        }
        if (n == 0) {
            return null;
        }
        final Interchange[] found = new Interchange[n];
        int k = 0;
        for (final Interchange ic : model.interchanges) {
            if (ic != null && ic.stationIndex == dataIndex) {
                found[k++] = ic;
            }
        }
        return found;
    }

    private static boolean drawInterchange(final Graphics2D g, final int cx, final int lineY, final int lineRgb,
                                           final Interchange swap, final int bandH, final float step,
                                           final int width, final int floorY, final int[] box,
                                           final boolean grey, final boolean asCurrent) {
        final int swapRgb = grey ? PASSED_GREY : (swap.rgb & 0xFFFFFF);
        final int ringD = Math.max(14, Math.round(bandH * IX_RING_RATIO));

        final float bodyR = ringD / 2f;
        final int gap = Math.max(3, Math.round(bandH * IX_PLATE_GAP_RATIO));

        int plateH = Math.max(10, Math.round(bandH * IX_PLATE_H_RATIO));
        int plateTop = lineY + Math.round(bodyR) + gap;
        if (plateTop + plateH > floorY) {
            plateH = Math.max(10, floorY - plateTop);
        }

        final int maxByEdge = Math.max(18, 2 * (Math.min(cx, width - cx) - 2));
        final int maxByStep = Math.max(18, Math.round(step * 1.50f));
        final int maxW = Math.max(18, Math.min(Math.min(maxByEdge, maxByStep),
                Math.round(width * BADGE_MAX_W_RATIO)));

        final String cn = plateCjk(swap);
        final String en = plateEn(swap);
        float cjkSize = 0f;
        float enSize = 0f;
        int cjkW = 0;
        int enW = 0;
        for (int attempt = 0; attempt < 6; attempt++) {
            cjkSize = plateH * (IX_PLATE_TEXT_RATIO - 0.05f * attempt);
            enSize = cjkSize * 0.62f;
            final Font cjkFont = font().deriveFont(Font.BOLD, cjkSize);
            final Font enFont = font().deriveFont(Font.BOLD, enSize);
            cjkW = cn.isEmpty() ? 0 : g.getFontMetrics(cjkFont).stringWidth(cn);
            enW = en.isEmpty() ? 0 : g.getFontMetrics(enFont).stringWidth(en);
            final int need = Math.max(cjkW, enW) + Math.round(plateH * IX_PLATE_PAD_RATIO * 2f);
            if (need <= maxW || cjkSize <= 7f) {
                break;
            }
        }
        if (cn.isEmpty() && en.isEmpty()) {
            return false;
        }
        final int padX = Math.max(3, Math.round(plateH * IX_PLATE_PAD_RATIO));
        final int plateW = Math.max(18, Math.min(maxW, Math.max(cjkW, enW) + padX * 2));
        final int px = cx - plateW / 2;

        final int ringRgb = asCurrent ? CURRENT_FILL : (grey ? PASSED_GREY : ringColor(lineRgb));
        drawSwapBody(g, cx, lineY, ringRgb, swapRgb, ringD, plateTop - 2f);

        if (plateW <= 0 || plateH <= 0) {
            return false;
        }
        g.setColor(new Color(swapRgb));
        g.fill(new RoundRectangle2D.Float(px, plateTop, plateW, plateH,
                plateH * 0.34f, plateH * 0.34f));
        g.setColor(new Color(contrastText(swapRgb), true));
        if (!cn.isEmpty()) {
            final Font cjkFont = font().deriveFont(Font.BOLD, cjkSize);
            g.setFont(cjkFont);
            final FontMetrics fm = g.getFontMetrics(cjkFont);
            final String text = cjkW > plateW - 2 * padX ? fitText(g, cjkFont, cn, plateW - 2 * padX) : cn;
            final int tw = g.getFontMetrics(cjkFont).stringWidth(text);
            final float baseline = plateTop + plateH * (en.isEmpty() ? 0.5f : 0.44f)
                    + (fm.getAscent() - fm.getDescent()) / 2f - plateH * 0.04f;
            g.drawString(text, px + (plateW - tw) / 2f, baseline);
        }
        if (!en.isEmpty()) {
            final float size = cn.isEmpty() ? plateH * 0.50f : enSize;
            final Font enFont = font().deriveFont(Font.BOLD, size);
            g.setFont(enFont);
            final FontMetrics fm = g.getFontMetrics(enFont);
            final String text = enW > plateW - 2 * padX ? fitText(g, enFont, en, plateW - 2 * padX) : en;
            final int tw = g.getFontMetrics(enFont).stringWidth(text);
            g.drawString(text, px + (plateW - tw) / 2f, plateTop + plateH * 0.86f
                    + (fm.getAscent() - fm.getDescent()) / 2f - plateH * 0.06f);
        }

        box[0] = plateTop;
        box[1] = plateTop + plateH;
        lastSwapHead = ringD;
        lastSwapPlate = plateW;
        lastSwapPlateH = plateH;
        return true;
    }

    private static boolean drawSwap(final Graphics2D g, final int cx, final int lineY, final int lineRgb,
                                    final Interchange[] swaps, final int bandH, final float step,
                                    final int width, final int floorY, final int[] box,
                                    final boolean grey, final boolean asCurrent) {
        if (swaps == null || swaps.length == 0) {
            return false;
        }
        if (swaps.length == 1) {
            return drawInterchange(g, cx, lineY, lineRgb, swaps[0], bandH, step, width, floorY, box, grey, asCurrent);
        }
        return drawInterchangeRow(g, cx, lineY, lineRgb, swaps, bandH, step, width, floorY, box, grey, asCurrent);
    }

    private static void drawSwapBody(final Graphics2D g, final int cx, final int lineY, final int ringRgb,
                                     final int swapRgb, final int ringD, final float tipY) {
        final float rOut = ringD / 2f;
        final float thick = ringD * IX_RING_THICK;
        final float rIn = Math.max(1f, rOut - thick);
        final float cy = lineY;

        g.setColor(Color.WHITE);
        g.fillOval(Math.round(cx - rOut), Math.round(cy - rOut), ringD, ringD);

        g.setColor(new Color(swapRgb));
        g.fill(annularSector(cx, cy, rOut, rIn, IX_ARC_BOTTOM_FROM, IX_ARC_BOTTOM_TO));
        arrowHead(g, cx, cy, rOut, rIn, IX_ARC_BOTTOM_TO, swapRgb);

        g.setColor(new Color(ringRgb));
        g.fill(annularSector(cx, cy, rOut, rIn, IX_ARC_TOP_FROM, IX_ARC_TOP_TO));
        arrowHead(g, cx, cy, rOut, rIn, IX_ARC_TOP_TO, ringRgb);

        drawSwapTail(g, cx, cy, rOut, ringD, tipY, swapRgb);
    }

    private static void drawSwapTail(final Graphics2D g, final int cx, final float cy, final float rOut,
                                     final int ringD, final float tipY, final int rgb) {
        final float thick = ringD * IX_RING_THICK;
        final float tailW = ringD * IX_TAIL_W;

        final float shaftTop = cy + rOut - thick * 0.45f;

        final float tailHead = Math.min(ringD * IX_TAIL_HEAD, Math.max(3f, (tipY - shaftTop) * 0.42f));
        final float headBaseY = tipY - tailHead;
        if (headBaseY > shaftTop + 1f) {
            g.setColor(new Color(rgb));

            g.fillRect(Math.round(cx - tailW / 2f), Math.round(shaftTop),
                    Math.max(1, Math.round(tailW)), Math.max(1, Math.round(headBaseY - shaftTop)));

            g.fillPolygon(
                    new int[]{Math.round(cx - tailW / 2f), Math.round(cx + tailW / 2f), cx},
                    new int[]{Math.round(headBaseY), Math.round(headBaseY), Math.round(tipY)}, 3);
        } else if (tipY > shaftTop) {
            g.setColor(new Color(rgb));
            g.fillRect(Math.round(cx - tailW / 2f), Math.round(shaftTop),
                    Math.max(1, Math.round(tailW)), Math.max(1, Math.round(tipY - shaftTop)));
        }
    }

    private static boolean drawInterchangeRow(final Graphics2D g, final int cx, final int lineY,
                                              final int lineRgb, final Interchange[] swaps, final int bandH,
                                              final float step, final int width, final int floorY,
                                              final int[] box, final boolean grey, final boolean asCurrent) {
        final int ringD = Math.max(14, Math.round(bandH * IX_RING_RATIO));
        final float bodyR = ringD / 2f;
        final int gap = Math.max(3, Math.round(bandH * IX_PLATE_GAP_RATIO));

        final int top = lineY + Math.round(bodyR) + gap;
        int badgeH = Math.max(9, Math.round(bandH * IX_PLATE_H_RATIO * BADGE_H_RATIO));
        if (top + badgeH > floorY) {
            badgeH = Math.max(9, floorY - top);
        }
        final float baseText = Math.max(5f, badgeH * BADGE_TEXT_RATIO);
        final Font baseFont = font().deriveFont(Font.BOLD, baseText);

        final String[] labels = new String[swaps.length];
        final float[] textW = new float[swaps.length];
        int nonEmpty = 0;
        for (int i = 0; i < swaps.length; i++) {
            String label = plateCjk(swaps[i]);
            if (label.isEmpty()) {
                label = plateEn(swaps[i]);
            }
            labels[i] = label;
            if (!label.isEmpty()) {
                nonEmpty++;
                textW[i] = g.getFontMetrics(baseFont).stringWidth(label);
            } else {
                textW[i] = 1f;
            }
        }
        if (nonEmpty == 0) {
            return false;
        }

        final float avail = Math.max(8f, step * BADGE_AVAIL_RATIO);
        final BadgeFit fit = fitBadgeRow(textW, avail, badgeH);

        final int firstRgb = grey ? PASSED_GREY : (swaps[0].rgb & 0xFFFFFF);
        final int ringRgb = asCurrent ? CURRENT_FILL : (grey ? PASSED_GREY : ringColor(lineRgb));
        drawSwapBody(g, cx, lineY, ringRgb, firstRgb, ringD, top - 2f);

        final int totalW = Math.max(1, Math.round(fit.total));
        int x = Math.round(cx - fit.total / 2f);
        if (x < 1) {
            x = 1;
        }
        if (x + totalW > width - 1) {
            x = Math.max(1, width - 1 - totalW);
        }
        for (int i = 0; i < fit.count; i++) {
            final int w = Math.max(4, Math.round(fit.widths[i]));
            final int rgb = grey ? PASSED_NAME_GREY : (swaps[i].rgb & 0xFFFFFF);
            g.setColor(new Color(rgb));
            g.fill(new RoundRectangle2D.Float(x, top, w, badgeH, badgeH * 0.34f, badgeH * 0.34f));
            final String label = labels[i];
            if (!label.isEmpty()) {
                final int inner = Math.max(2, w - Math.round(badgeH * BADGE_PAD_RATIO * fit.scale * 2f));
                float size = Math.max(4f, baseText * fit.scale);
                Font f = baseFont.deriveFont(size);

                for (int k = 0; k < 5 && size > 4f && g.getFontMetrics(f).stringWidth(label) > inner; k++) {
                    size *= 0.88f;
                    f = baseFont.deriveFont(size);
                }
                g.setFont(f);
                g.setColor(new Color(contrastText(rgb), true));
                final String text = label;
                final int tw = g.getFontMetrics(f).stringWidth(text);

                final Shape oldClip = g.getClip();
                g.setClip(new Rectangle(x, top, w, badgeH));
                g.drawString(text, x + (w - tw) / 2f,
                        top + badgeH * 0.5f + (g.getFontMetrics(f).getAscent()
                                - g.getFontMetrics(f).getDescent()) / 2f);
                g.setClip(oldClip);
            }
            x += w + Math.max(0, Math.round(fit.gap));
        }

        box[0] = top;
        box[1] = top + badgeH;
        lastSwapHead = ringD;
        lastSwapPlate = totalW;
        lastSwapPlateH = badgeH;

        lastBadgeCount += fit.count;
        lastBadgeDropped += swaps.length - fit.count;
        lastBadgeScale = Math.min(lastBadgeScale, fit.scale);
        return true;
    }

    private static String fitText(final Graphics2D g, final Font font, final String text, final int maxWidth) {
        if (maxWidth <= 4 || text.isEmpty()) {
            return text;
        }
        float size = font.getSize2D();
        for (int i = 0; i < 8 && size > 6f; i++) {
            size *= 0.9f;
            if (g.getFontMetrics(font.deriveFont(size)).stringWidth(text) <= maxWidth) {
                break;
            }
        }
        final Font smaller = font.deriveFont(size);
        g.setFont(smaller);
        return text;
    }

    private static Path2D.Float annularSector(final float cx, final float cy, final float rOut, final float rIn,
                                              final float a1, final float a2) {
        final int steps = 28;
        final Path2D.Float path = new Path2D.Float();
        for (int i = 0; i <= steps; i++) {
            final double a = Math.toRadians(a1 + (a2 - a1) * i / steps);
            final float x = (float) (cx + rOut * Math.cos(a));
            final float y = (float) (cy - rOut * Math.sin(a));
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        for (int i = steps; i >= 0; i--) {
            final double a = Math.toRadians(a1 + (a2 - a1) * i / steps);
            final float x = (float) (cx + rIn * Math.cos(a));
            final float y = (float) (cy - rIn * Math.sin(a));
            path.lineTo(x, y);
        }
        path.closePath();
        return path;
    }

    private static void arrowHead(final Graphics2D g, final float cx, final float cy, final float rOut, final float rIn,
                                  final float angleDeg, final int rgb) {
        final double a = Math.toRadians(angleDeg);
        final float rMid = (rOut + rIn) / 2f;
        final float px = (float) (cx + rMid * Math.cos(a));
        final float py = (float) (cy - rMid * Math.sin(a));

        final float tx = (float) -Math.sin(a);
        final float ty = (float) -Math.cos(a);
        final float nx = -ty;
        final float ny = tx;
        final float thick = rOut - rIn;
        final float headLen = thick * IX_HEAD_LEN;
        final float headW = thick * IX_HEAD_W / 2f;
        g.setColor(new Color(rgb));
        g.fillPolygon(
                new int[]{Math.round(px + tx * headLen), Math.round(px + nx * headW), Math.round(px - nx * headW)},
                new int[]{Math.round(py + ty * headLen), Math.round(py + ny * headW), Math.round(py - ny * headW)},
                3);
    }

    private static String plateCjk(final Interchange swap) {
        final String number = swap.number == null ? "" : swap.number.trim();
        if (isAllDigits(number)) {
            return number + "号线";
        }
        final String name = swap.name == null ? "" : swap.name.trim();
        return name.isEmpty() ? number : name;
    }

    private static String plateEn(final Interchange swap) {
        final String number = swap.number == null ? "" : swap.number.trim();
        if (isAllDigits(number)) {
            return "Line " + number;
        }
        return swap.en == null ? "" : swap.en.trim();
    }

    private static boolean isAllDigits(final String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) < '0' || text.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }

    private static float drawNames(final Graphics2D g, final String[] names, final String[] ens, final int[] xs,
                                   final float[] radii, final int currentIndex, final boolean[] passed,
                                   final int lineRgb, final int nameTop, final int bandBottom, final int lineY,
                                   final float step, final boolean namesBelow, final int rightEdge,
                                   final int imgW, final int firstTextX, final float belowExtra,
                                   final int nameCap) {
        final int count = names.length;
        float maxR = 0f;
        for (final float r : radii) {
            maxR = Math.max(maxR, r);
        }
        if (roomTop(namesBelow, bandBottom, lineY, maxR, nameTop, belowExtra) < NAME_FLOOR) {
            return 0f;
        }

        final Font base = font();
        final Font ref100 = base.deriveFont(Font.BOLD, 100f);
        final FontMetrics fm100 = g.getFontMetrics(ref100);
        final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
        final NamePlan plan = planNames(ref100, frc, fm100, names, ens, step, nameCap, namesBelow);
        if (!plan.ok) {
            return 0f;
        }
        final NameCtx ctx = new NameCtx(ref100, frc, Math.max(1f, fm100.getAscent()),
                Math.max(0f, fm100.getDescent()), plan, namesBelow, nameTop, lineY, bandBottom,
                rightEdge, firstTextX, belowExtra);

        final Shape clip = namesBelow
                ? new Rectangle(Math.max(0, firstTextX), Math.round(lineY + maxR) + 1,
                        Math.max(1, rightEdge - firstTextX), Math.max(1, bandBottom - lineY))
                : new Rectangle(Math.max(0, firstTextX), nameTop, Math.max(1, rightEdge - firstTextX),
                        Math.max(1, lineY - nameTop));

        int shrunk = 0;
        int clipped = 0;
        final Shape oldClip = g.getClip();
        g.setClip(clip);
        for (int i = 0; i < count; i += plan.stride) {
            final String raw = names[i];
            if (raw == null || raw.isEmpty()) {
                continue;
            }
            final boolean isCurrent = i == currentIndex;
            final String rawEn = plan.enScale > 0f && ens != null && i < ens.length ? ens[i] : null;

            final NameFit fit = fitName(ctx, raw, rawEn, radii[i], isCurrent);
            final float s = fit.s;
            final float boost = fit.boost;
            final float enStep = fit.enStep;
            final float enOffset = fit.enOffset;
            final float clr = fit.clr;
            final String label = fit.label;
            final String en = fit.en;
            if (fit.shrunk) {
                shrunk++;
            }
            if (fit.clipped) {
                clipped++;
            }

            final Font cjkFont = base.deriveFont(Font.BOLD, s * boost);
            final Font enFont = base.deriveFont(Font.PLAIN, Math.max(1f, fit.enSize));

            final boolean isPassed = passed != null && i < passed.length && passed[i];
            final int textRgb = isCurrent
                    ? CURRENT_FILL
                    : (isPassed ? PASSED_NAME_GREY : (namesBelow ? NAME_GREY : TEXT_DARK));

            final Color textColor = new Color(0xFF000000 | textRgb, true);
            final Color enColor = new Color(0xFF000000
                    | (isCurrent ? textRgb : (isPassed ? PASSED_NAME_GREY : TEXT_EN)), true);
            g.setFont(cjkFont);
            g.setColor(textColor);
            if (namesBelow) {
                final int textW = g.getFontMetrics(cjkFont).stringWidth(label);
                int x = Math.round(xs[i] - textW / 2f);
                x = Math.max(x, Math.min(Math.round(xs[i]), firstTextX));

                x = Math.min(x, Math.max(firstTextX, imgW - 2 - textW));
                x = Math.max(x, 2);
                if (i == count - 1) {
                    lastNameAnchorX = x + textW / 2;
                    lastNameRotationDeg = 0f;
                }
                final float baseline = lineY + radii[i] + belowExtra + clr
                        + g.getFontMetrics().getAscent();
                g.drawString(label, x, baseline);
                if (en != null) {
                    g.setFont(enFont);
                    g.setColor(enColor);
                    final int enW = g.getFontMetrics(enFont).stringWidth(en);
                    g.drawString(en, Math.min(imgW - 2 - enW, Math.max(firstTextX, xs[i] - enW / 2f)),
                            baseline + enOffset);
                }
            } else {

                final int projected = projectedWidth(g, cjkFont, enFont, label, en, enStep);
                final int baseY = Math.round(lineY - radii[i] - clr - s * 0.20f) - Math.round(enOffset);
                int x = xs[i];

                if (x + projected > rightEdge - 6) {
                    x = Math.max(firstTextX, rightEdge - 6 - projected);
                }
                if (i == count - 1) {
                    lastNameAnchorX = x;
                    lastNameRotationDeg = NAME_ROTATION_DEG;
                }
                drawRotatedName(g, label, en, x, baseY, cjkFont, enFont, enStep, enColor);
            }
        }
        g.setClip(oldClip);
        lastNameShrunk = shrunk;
        lastNameClipped = clipped;
        return plan.size;
    }

    private static String clipToWidth(final Font ref100, final FontRenderContext frc, final String text,
                                      final float size, final float maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 2f) {
            return text;
        }
        if (ref100.getStringBounds(text, frc).getWidth() * size / 100.0 <= maxWidth) {
            return text;
        }
        final String ellipsis = "…";
        for (int len = text.length() - 1; len >= 1; len--) {
            final String cut = text.substring(0, len) + ellipsis;
            if (ref100.getStringBounds(cut, frc).getWidth() * size / 100.0 <= maxWidth) {
                return cut;
            }
        }
        return ellipsis;
    }

    private static float enWidth(final Graphics2D g, final Font enFont, final String en) {
        return en == null || en.isEmpty() ? 0f : g.getFontMetrics(enFont).stringWidth(en);
    }

    private static boolean hasEnglish(final String[] ens) {
        for (final String en : ens) {
            if (en != null && !en.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void drawRotatedName(final Graphics2D g, final String cjk, final String en, final int x,
                                        final int baseY, final Font cjkFont, final Font enFont,
                                        final float lineStep, final Color enColor) {
        final AffineTransform old = g.getTransform();
        g.rotate(NAME_ROTATION, x, baseY);
        g.setFont(cjkFont);
        g.drawString(cjk, x, baseY);
        if (en != null && !en.isEmpty()) {
            g.setFont(enFont);
            g.setColor(enColor);
            g.drawString(en, x, baseY + lineStep);
        }
        g.setTransform(old);
    }

    private static int projectedWidth(final Graphics2D g, final Font cjkFont, final Font enFont,
                                      final String label, final String en, final float enStep) {
        final int textW = g.getFontMetrics(cjkFont).stringWidth(label);
        final int enW = en == null ? 0 : g.getFontMetrics(enFont).stringWidth(en);
        return (int) Math.ceil(Math.max(textW, enW) * DIAG)
                + (en == null ? 0 : (int) Math.ceil(enStep * DIAG)) + 4;
    }

    private static float markOuterRadius(final float circle, final float curD, final float ixRingD,
                                         final boolean interchange) {
        return interchange ? Math.max(circle, ixRingD) / 2f : curD / 2f;
    }

    private static float roomTop(final boolean namesBelow, final int bandBottom, final int lineY,
                                 final float maxR, final int nameTop, final float belowExtra) {
        return namesBelow
                ? bandBottom - lineY - maxR - NAME_CLEARANCE_MIN - belowExtra - 3f

                : lineY - maxR - NAME_CLEARANCE_MIN - nameTop;
    }

    private static final class NamePlan {
        int stride = 1;
        float size;
        float enScale;
        float minSize;
        boolean ok;
    }

    private static NamePlan planNames(final Font ref100, final FontRenderContext frc, final FontMetrics fm100,
                                      final String[] names, final String[] ens, final float step,
                                      final int nameCap, final boolean namesBelow) {
        final NamePlan plan = new NamePlan();
        double maxW100 = 0;
        for (final String name : names) {
            if (name != null && !name.isEmpty()) {
                maxW100 = Math.max(maxW100, ref100.getStringBounds(name, frc).getWidth());
            }
        }
        if (maxW100 <= 0) {
            return plan;
        }

        final double footprint = namesBelow ? maxW100 : maxW100 * DIAG;
        float size = 0f;
        for (int attempt = 0; attempt < 4; attempt++) {
            size = (float) (100.0 * step * plan.stride * NAME_GAP / footprint);
            size = Math.min(size, nameCap);
            if (size >= NAME_FLOOR) {
                break;
            }
            plan.stride++;
        }
        if (size < NAME_FLOOR) {
            return plan;
        }

        float enScale = 0f;
        if (ens != null && hasEnglish(ens)) {
            int maxEn100 = 0;
            for (final String en : ens) {
                if (en != null && !en.isEmpty()) {
                    maxEn100 = Math.max(maxEn100, fm100.stringWidth(en));
                }
            }
            if (maxEn100 > 0) {
                final double limit = step * plan.stride * NAME_GAP;
                final double maxEnSize = limit / (maxEn100 / 100.0 * (namesBelow ? 1.0 : DIAG));
                enScale = (float) Math.min(EN_RATIO, maxEnSize / Math.max(1f, size));
                if (enScale < 0.30f) {
                    enScale = 0f;
                }
            }
        }
        plan.size = size;
        plan.enScale = enScale;
        plan.minSize = Math.max(NAME_FLOOR, size * NAME_MIN_SCALE);
        plan.ok = true;
        return plan;
    }

    private static final class NameCtx {
        final Font ref100;
        final FontRenderContext frc;
        final float asc100;
        final float desc100;
        final NamePlan plan;
        final boolean namesBelow;
        final float nameTop;
        final float lineY;
        final float bandBottom;
        final int rightEdge;
        final int firstTextX;
        final float belowExtra;

        NameCtx(final Font ref100, final FontRenderContext frc, final float asc100, final float desc100,
                final NamePlan plan, final boolean namesBelow, final int nameTop, final int lineY,
                final int bandBottom, final int rightEdge, final int firstTextX, final float belowExtra) {
            this.ref100 = ref100;
            this.frc = frc;
            this.asc100 = asc100;
            this.desc100 = desc100;
            this.plan = plan;
            this.namesBelow = namesBelow;
            this.nameTop = nameTop;
            this.lineY = lineY;
            this.bandBottom = bandBottom;
            this.rightEdge = rightEdge;
            this.firstTextX = firstTextX;
            this.belowExtra = belowExtra;
        }
    }

    private static final class NameFit {
        String label;
        String en;
        float s;
        float boost;
        float enSize;
        float enStep;
        float enOffset;
        float clr;
        boolean shrunk;
        boolean clipped;
    }

    private static NameFit fitName(final NameCtx c, final String raw, final String rawEn,
                                   final float radius, final boolean isCurrent) {
        final NameFit f = new NameFit();
        final float size = c.plan.size;
        final boolean hasEn = rawEn != null && !rawEn.isEmpty();
        f.boost = isCurrent ? 1.06f : 1f;
        final double wCjk = c.ref100.getStringBounds(raw, c.frc).getWidth();
        final double wEnRaw = hasEn ? c.ref100.getStringBounds(rawEn, c.frc).getWidth() : 0.0;
        final double wEn = wEnRaw * c.plan.enScale;
        final float clr0 = Math.max(NAME_CLEARANCE_MIN, Math.min(NAME_CLEARANCE_MAX, size * 0.35f));
        final float enStep0 = (float) (size * c.plan.enScale * 1.30f);
        final float availV = c.namesBelow
                ? c.bandBottom - c.lineY - radius - c.belowExtra - clr0 - 2f
                : c.lineY - radius - clr0 - size * 0.20f - enStep0 - c.nameTop;
        final float availH = c.rightEdge - 6f - c.firstTextX;
        final double needV = c.namesBelow
                ? (c.asc100 + c.desc100 + 130.0 * c.plan.enScale) * f.boost
                : DIAG * (wCjk + c.asc100) * f.boost;
        final double needH = c.namesBelow
                ? Math.max(wCjk, wEn) * f.boost + 4.0
                : DIAG * Math.max(wCjk, wEn) * f.boost + 2.0;
        float s = (float) Math.min(size, Math.min(100.0 * Math.max(1f, availV) / Math.max(1.0, needV),
                100.0 * Math.max(1f, availH) / Math.max(1.0, needH)));
        s = Math.max(c.plan.minSize, Math.min(size, s));
        f.shrunk = s < size - 0.4f;
        f.s = s;

        final float clr = Math.max(NAME_CLEARANCE_MIN, Math.min(NAME_CLEARANCE_MAX, s * 0.35f));
        f.clr = clr;

        final float runAvailV = c.namesBelow ? Float.MAX_VALUE
                : (c.lineY - radius - clr - s * 0.20f - c.nameTop) / (float) DIAG;
        final float runAvailH = c.namesBelow ? (c.rightEdge - 6f - c.firstTextX)
                : (c.rightEdge - 6f - c.firstTextX) / (float) DIAG;
        final float runAll = Math.min(runAvailV, runAvailH);

        boolean showEn = hasEn;
        float enSize = hasEn ? s * c.plan.enScale : 0f;
        float enStep = enSize * 1.30f;
        if (hasEn && wEnRaw > 0) {
            for (int k = 0; k < 3; k++) {
                final float avail = runAll - enStep;
                if (avail <= 4f) {
                    break;
                }
                final float fit = (float) (100.0 * avail / wEnRaw);
                if (fit >= enSize - 0.2f) {
                    break;
                }
                enSize = Math.max(4f, fit);
                enStep = enSize * 1.30f;
            }
            if (enSize < 4.5f) {
                showEn = false;
                enSize = 0f;
                enStep = 0f;
            }
        }
        f.enSize = enSize;
        f.enStep = enStep;
        f.enOffset = showEn ? enStep : 0f;

        f.label = clipToWidth(c.ref100, c.frc, raw, s * f.boost, runAll - f.enOffset);
        f.en = showEn ? clipToWidth(c.ref100, c.frc, rawEn, enSize, Math.max(4f, runAll - enStep)) : null;
        f.clipped = !f.label.equals(raw) || (showEn && f.en != null && !f.en.equals(rawEn));
        return f;
    }

    private static float tailNameReserve(final Graphics2D g, final String[] names, final String[] ens,
                                         final float tailRadius, final int currentIndex, final float step,
                                         final int nameTop, final int lineY, final int rightEdge,
                                         final int firstTextX, final int nameCap) {
        final int count = names.length;
        final int i = count - 1;
        if (names[i] == null || names[i].isEmpty()) {
            return 0f;
        }
        if (roomTop(false, 0, lineY, tailRadius, nameTop, 0f) < NAME_FLOOR) {
            return 0f;
        }
        final Font base = font();
        final Font ref100 = base.deriveFont(Font.BOLD, 100f);
        final FontMetrics fm100 = g.getFontMetrics(ref100);
        final FontRenderContext frc = new FontRenderContext(new AffineTransform(), true, true);
        final NamePlan plan = planNames(ref100, frc, fm100, names, ens, step, nameCap, false);
        if (!plan.ok || i % plan.stride != 0) {

            return 0f;
        }
        final NameCtx ctx = new NameCtx(ref100, frc, Math.max(1f, fm100.getAscent()),
                Math.max(0f, fm100.getDescent()), plan, false, nameTop, lineY, lineY, rightEdge,
                firstTextX, 0f);
        final String rawEn = plan.enScale > 0f && ens != null && i < ens.length ? ens[i] : null;
        final NameFit fit = fitName(ctx, names[i], rawEn, tailRadius, i == currentIndex);
        final Font cjkFont = base.deriveFont(Font.BOLD, fit.s * fit.boost);
        final Font enFont = base.deriveFont(Font.PLAIN, Math.max(1f, fit.enSize));
        return projectedWidth(g, cjkFont, enFont, fit.label, fit.en, fit.enStep);
    }

    public static Font font() {
        Font font = cjkFont;
        if (font != null) {
            return font;
        }
        synchronized (XiamenStripPainter.class) {
            font = cjkFont;
            if (font == null) {
                font = resolveFont();
                cjkFont = font;
            }
        }
        return font;
    }

    private static Font resolveFont() {
        try {
            final GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
            Font best = null;
            int bestScore = Integer.MAX_VALUE;
            for (final Font f : env.getAllFonts()) {
                if (!f.canDisplay('厦') || !f.canDisplay('线')) {
                    continue;
                }

                final String key = (f.getPSName() + "|" + f.getFontName(Locale.ENGLISH) + "|"
                        + f.getFamily(Locale.ENGLISH)).toLowerCase(Locale.ROOT);
                int score;
                if (key.contains("simhei")) {
                    score = 0;
                } else if (key.contains("yahei")) {
                    score = key.contains("light") ? 4 : 1;
                } else if (key.contains("noto sans sc") || key.contains("source han sans")
                        || key.contains("noto sans cjk")) {
                    score = 3;
                } else if (key.contains("simsun") || key.contains("jhenghei")) {
                    score = 5;
                } else {
                    score = 8;
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = f;
                }
            }
            if (best != null) {
                lastFontName = best.getPSName();
                return best.deriveFont(Font.BOLD, 100f);
            }
        } catch (Throwable ignored) {
            lastFontName = "logical";
        }
        return new Font(Font.SANS_SERIF, Font.BOLD, 100);
    }

    public static String[] splitBilingual(final String raw) {
        final String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return new String[] {"", ""};
        }
        final String piped = text.replace("||", "|");
        final int cut = piped.indexOf('|');
        if (cut >= 0) {
            final String head = piped.substring(0, cut).trim();
            final String tail = piped.substring(cut + 1).trim();
            if (!head.isEmpty() || !tail.isEmpty()) {
                return new String[] {head, tail};
            }
        }
        int lastCjkEnd = -1;
        for (int i = 0; i < text.length(); ) {
            final int cp = text.codePointAt(i);
            if (isCjk(cp)) {
                lastCjkEnd = i + Character.charCount(cp);
            }
            i += Character.charCount(cp);
        }
        if (lastCjkEnd > 0 && lastCjkEnd < text.length()) {
            final String head = text.substring(0, lastCjkEnd).trim();
            final String tail = text.substring(lastCjkEnd).trim();
            if (!head.isEmpty() && !tail.isEmpty() && !isCjk(tail.codePointAt(0))
                    && Character.isLetter(tail.codePointAt(0))) {
                return new String[] {head, tail};
            }
        }
        return new String[] {text, ""};
    }

    private static boolean isCjk(final int cp) {
        return (cp >= 0x3400 && cp <= 0x4DBF) || (cp >= 0x4E00 && cp <= 0x9FFF)
                || (cp >= 0xF900 && cp <= 0xFAFF);
    }

    public static String cjkPart(final String raw) {
        final String text = raw == null ? "" : raw.replace("||", "|").trim();
        if (text.isEmpty()) {
            return "";
        }
        final int cut = text.indexOf('|');
        if (cut < 0) {
            return text;
        }
        final String head = text.substring(0, cut).trim();
        return head.isEmpty() ? text.substring(cut + 1).trim() : head;
    }

    public static String enPart(final String raw) {
        final String text = raw == null ? "" : raw.replace("||", "|").trim();
        final int cut = text.indexOf('|');
        if (cut < 0) {
            return "";
        }
        return text.substring(cut + 1).trim();
    }
}
