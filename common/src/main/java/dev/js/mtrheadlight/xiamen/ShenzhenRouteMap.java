
package dev.js.mtrheadlight.xiamen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

public final class ShenzhenRouteMap {

    public static final int IMG_HEIGHT = 320;
    public static final int MAX_WIDTH = 8192;

    private static final int TEXT_DARK = 0x1A1A1A;
    private static final int TEXT_GRAY = 0x6E6E6E;
    private static final int PASSED_GRAY = 0xB0B0B0;
    private static final int DOT_RED = 0xE01B1B;

    private static final float NO_NUM_MAX_W_RATIO = 0.22f;

    private static final java.util.concurrent.atomic.AtomicBoolean BADGE_LOGGED =
            new java.util.concurrent.atomic.AtomicBoolean();

    private ShenzhenRouteMap() {
    }

    public static BufferedImage paint(final String[] cjk, final String[] en, final int current,
                                      final int lineRgb, final XiamenStripPainter.Interchange[] interchanges,
                                      final int direction, final float aspectRatio) {

        return paint(cjk, en, current, lineRgb, interchanges, direction, aspectRatio, false);
    }

    public static BufferedImage paint(final String[] cjk, final String[] en, final int current,
                                      final int lineRgb, final XiamenStripPainter.Interchange[] interchanges,
                                      final int direction, final float aspectRatio,
                                      final boolean transparent) {
        if (cjk == null || cjk.length < 2 || !(aspectRatio > 0.05f)) {
            return null;
        }
        int height = IMG_HEIGHT;
        int width = Math.max(height, Math.round(height * aspectRatio));
        if (width > MAX_WIDTH) {
            height = Math.max(64, Math.round(height * (float) MAX_WIDTH / width));
            width = MAX_WIDTH;
        }

        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            if (!transparent) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, width, height);
            }

            final int n = cjk.length;
            final int pad = Math.max(6, Math.round(width * 0.045f));
            final int bandY = Math.round(height * 0.60f);
            final int thick = Math.max(3, Math.round(height * 0.042f));
            final int radius = Math.max(4, Math.round(height * 0.046f));
            final Color lineColor = new Color((lineRgb >> 16) & 0xFF, (lineRgb >> 8) & 0xFF,
                    lineRgb & 0xFF);
            final int dir = direction & 0x3;

            final boolean mirrored = dir == 1;

            final boolean showPassed = dir == 1 || dir == 2;
            final boolean arrowLeft = dir == 1 || dir == 3;
            final boolean arrowRight = dir == 2 || dir == 3;

            final int fromX = pad + radius;
            final int toX = width - pad - radius;
            final float step = (float) (toX - fromX) / (float) (n - 1);

            final int[] xs = new int[n];
            for (int i = 0; i < n; i++) {
                final int logical = mirrored ? (n - 1 - i) : i;
                xs[logical] = Math.round(fromX + step * i);
            }

            final float arrowT = Math.max(2f, thick);
            final float arrowSpan = arrowT * 1.7f;
            final int arrowNotch = Math.round(ChevronArrow.notchInset(arrowT));
            final int leftCx = xs[minIndex(xs)];
            final int rightCx = xs[maxIndex(xs)];

            final int leftTipX = leftCx + radius + 2;
            final int rightTipX = rightCx - radius - 2;
            final int lineLeft = arrowLeft ? leftTipX + arrowNotch : leftCx;
            final int lineRight = arrowRight ? rightTipX - arrowNotch : rightCx;

            g.setStroke(new BasicStroke(thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            final int curX = xs[current];
            if (!showPassed) {

                g.setColor(lineColor);
                g.drawLine(lineLeft, bandY, lineRight, bandY);
            } else if (mirrored) {

                g.setColor(new Color(PASSED_GRAY));
                g.drawLine(curX, bandY, lineRight, bandY);
                g.setColor(lineColor);
                g.drawLine(lineLeft, bandY, curX, bandY);
            } else {

                g.setColor(new Color(PASSED_GRAY));
                g.drawLine(lineLeft, bandY, curX, bandY);
                g.setColor(lineColor);
                g.drawLine(curX, bandY, lineRight, bandY);
            }

            if (arrowLeft) {
                drawChevron(g, lineColor, lineLeft, leftTipX, bandY, arrowT, arrowSpan, false);
            }
            if (arrowRight) {
                drawChevron(g, lineColor, lineRight, rightTipX, bandY, arrowT, arrowSpan, true);
            }

            for (int i = 0; i < n; i++) {
                final int cx = xs[i];
                g.setColor(Color.WHITE);
                g.fillOval(cx - radius, bandY - radius, radius * 2, radius * 2);
                if (i == current) {
                    final int dot = radius + Math.max(1, Math.round(thick * 0.30f));
                    g.setColor(new Color(DOT_RED));
                    g.fillOval(cx - dot, bandY - dot, dot * 2, dot * 2);
                }
                final boolean ringPassed = showPassed && i < current;
                g.setColor(ringPassed ? new Color(PASSED_GRAY) : lineColor);
                g.setStroke(new BasicStroke(Math.max(2f, thick * 0.55f)));
                g.drawOval(cx - radius, bandY - radius, radius * 2, radius * 2);
            }

            if (interchanges != null) {
                final java.util.Map<Integer, java.util.List<XiamenStripPainter.Interchange>> byStation =
                        new java.util.TreeMap<>();
                for (final XiamenStripPainter.Interchange swap : interchanges) {
                    if (swap == null || swap.stationIndex < 0 || swap.stationIndex >= n) {
                        continue;
                    }
                    byStation.computeIfAbsent(Integer.valueOf(swap.stationIndex),
                            k -> new java.util.ArrayList<>()).add(swap);
                }
                for (final java.util.Map.Entry<Integer, java.util.List<XiamenStripPainter.Interchange>> entry
                        : byStation.entrySet()) {
                    final int idx = entry.getKey().intValue();
                    final boolean swapPassed = showPassed && idx < current;
                    drawInterchangeRow(g, xs[idx], bandY, radius,
                            entry.getValue(), height, width,
                            swapPassed ? new Color(PASSED_GRAY) : lineColor,
                            swapPassed);
                }
            }

            drawNames(g, xs, cjk, en, bandY - radius - Math.round(height * 0.12f), height, current,
                    showPassed);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static void drawInterchangeRow(final Graphics2D g, final int cx, final int bandY,
                                           final int radius,
                                           final java.util.List<XiamenStripPainter.Interchange> swaps,
                                           final int height, final int imageWidth,
                                           final Color lineColor, final boolean passed) {

        final int count = swaps.size();
        final int plateY = bandY + radius + Math.round(height * 0.075f);
        final int avail = Math.max(10, height - plateY - Math.max(2, Math.round(height * 0.02f)));
        int boxH = Math.max(9, Math.round(height * 0.082f));
        int gapV = Math.round(boxH * 0.26f);
        while (count > 0 && count * boxH + (count - 1) * gapV > avail && boxH > 8) {
            boxH--;
            gapV = Math.round(boxH * 0.26f);
        }

        final Color pinColor = lineColor;
        final int tipY = plateY - 1;
        final int baseY = bandY + radius - 1;
        final int halfW = Math.max(3, Math.round(radius * 0.55f));
        final int taperY = tipY - Math.round((tipY - baseY) * 0.38f);
        g.setColor(pinColor);
        g.fillRect(cx - halfW, baseY, halfW * 2, taperY - baseY);
        g.fillPolygon(new int[] {cx, cx - halfW, cx + halfW}, new int[] {tipY, taperY, taperY}, 3);

        final int maxBadgeW = Math.max(boxH * 3, Math.round(imageWidth * NO_NUM_MAX_W_RATIO));
        logBadgesOnce(swaps, imageWidth);

        for (int i = 0; i < swaps.size(); i++) {
            final int y = plateY + i * (boxH + gapV);
            drawBadge(g, cx, y, boxH, swaps.get(i), maxBadgeW, passed);
        }
    }

    private static int drawBadge(final Graphics2D g, final int cx, final int y, final int boxH,
                                 final XiamenStripPainter.Interchange swap, final int maxBadgeW,
                                 final boolean passed) {
        final String number = digitsOnly(swap.number);
        final boolean digits = !number.isEmpty();
        String lead = digits ? number : shortLineName(swap.name);
        final String sub = digits ? "号线" : "";
        String sub2 = digits ? "Line " + number : (swap.en == null ? "" : swap.en.trim());
        if (lead.isEmpty() && sub2.isEmpty()) {
            return 0;
        }

        final int padX = Math.max(2, Math.round(boxH * 0.20f));
        final int gap = Math.max(1, Math.round(boxH * 0.10f));
        final float leadBase = boxH * (digits ? 0.74f : 0.40f);
        final float subBase = boxH * (digits ? 0.30f : 0.28f);
        final float sub2Base = boxH * (digits ? 0.24f : 0.28f);

        float scale = 1f;
        Font leadFont = null;
        Font subFont = null;
        Font sub2Font = null;
        int leadW = 0;
        int subW = 0;
        int sub2W = 0;
        int needW = 0;
        for (int attempt = 0; attempt <= 16; attempt++) {
            leadFont = XiamenStripPainter.font().deriveFont(Font.BOLD, Math.max(5f, leadBase * scale));
            subFont = XiamenStripPainter.font().deriveFont(Font.PLAIN, Math.max(4.5f, subBase * scale));
            sub2Font = XiamenStripPainter.font().deriveFont(Font.PLAIN, Math.max(4.5f, sub2Base * scale));
            leadW = lead.isEmpty() ? 0 : g.getFontMetrics(leadFont).stringWidth(lead);
            subW = sub.isEmpty() ? 0 : g.getFontMetrics(subFont).stringWidth(sub);
            sub2W = sub2.isEmpty() ? 0 : g.getFontMetrics(sub2Font).stringWidth(sub2);
            needW = digits
                    ? leadW + gap + Math.max(subW, sub2W) + padX * 2
                    : Math.max(leadW, sub2W) + padX * 2;
            if (needW <= maxBadgeW || attempt == 16) {
                break;
            }
            scale *= 0.90f;
        }

        if (needW > maxBadgeW) {
            final int room = Math.max(6, maxBadgeW - padX * 2);
            if (digits) {
                sub2 = fitToWidth(g, sub2Font, sub2, Math.max(6, room - leadW - gap));
                sub2W = g.getFontMetrics(sub2Font).stringWidth(sub2);
                needW = leadW + gap + Math.max(subW, sub2W) + padX * 2;
            } else if (leadW >= sub2W) {
                lead = fitToWidth(g, leadFont, lead, room);
                leadW = g.getFontMetrics(leadFont).stringWidth(lead);
                needW = Math.max(leadW, sub2W) + padX * 2;
            } else {
                sub2 = fitToWidth(g, sub2Font, sub2, room);
                sub2W = g.getFontMetrics(sub2Font).stringWidth(sub2);
                needW = Math.max(leadW, sub2W) + padX * 2;
            }
        }

        final int boxW = Math.min(maxBadgeW, Math.max(boxH, needW));
        final int x = cx - boxW / 2;
        final int rgb = passed ? PASSED_GRAY : swap.rgb;
        g.setColor(new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF));
        g.fill(new RoundRectangle2D.Float(x, y, boxW, boxH,
                Math.min(boxW, boxH) * 0.30f, Math.min(boxW, boxH) * 0.30f));

        g.setColor(Color.WHITE);
        if (digits) {
            final FontMetrics lfm = g.getFontMetrics(leadFont);
            g.setFont(leadFont);
            g.drawString(lead, x + padX, y + (boxH + lfm.getAscent() - lfm.getDescent()) / 2f);
            final int textX = x + padX + leadW + gap;
            g.setFont(subFont);
            final FontMetrics sfm = g.getFontMetrics(subFont);
            g.drawString(sub, textX, y + boxH * 0.34f + (sfm.getAscent() - sfm.getDescent()) / 2f);
            g.setFont(sub2Font);
            final FontMetrics s2fm = g.getFontMetrics(sub2Font);
            g.drawString(sub2, textX, y + boxH * 0.74f + (s2fm.getAscent() - s2fm.getDescent()) / 2f);
        } else {
            final boolean twoLines = !lead.isEmpty() && !sub2.isEmpty();
            if (!lead.isEmpty()) {
                drawCenteredLine(g, leadFont, lead, cx, y + boxH * (twoLines ? 0.34f : 0.5f));
            }
            if (!sub2.isEmpty()) {
                drawCenteredLine(g, sub2Font, sub2, cx,
                        y + boxH * (lead.isEmpty() ? 0.5f : 0.74f));
            }
        }
        return boxW;
    }

    private static void drawCenteredLine(final Graphics2D g, final Font font, final String text,
                                         final int cx, final float cy) {
        g.setFont(font);
        final FontMetrics fm = g.getFontMetrics(font);
        final int tw = fm.stringWidth(text);
        g.drawString(text, cx - tw / 2f, cy + (fm.getAscent() - fm.getDescent()) / 2f);
    }

    private static String digitsOnly(final String raw) {
        final String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) {
            return "";
        }
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return "";
            }
        }
        return text;
    }

    private static void logBadgesOnce(final java.util.List<XiamenStripPainter.Interchange> swaps,
                                      final int imageWidth) {
        if (swaps == null || !BADGE_LOGGED.compareAndSet(false, true)) {
            return;
        }
        final StringBuilder sb = new StringBuilder("[lte][sz-badge] imgW=").append(imageWidth)
                .append(" cap=").append(Math.round(imageWidth * NO_NUM_MAX_W_RATIO));
        for (final XiamenStripPainter.Interchange s : swaps) {
            sb.append(" | idx=").append(s.stationIndex)
                    .append(" number=[").append(s.number == null ? "null" : s.number)
                    .append("] name=[").append(s.name == null ? "null" : s.name)
                    .append("] en=[").append(s.en == null ? "null" : s.en).append(']');
        }
        System.out.println(sb);
    }

    private static String shortLineName(final String raw) {
        final String original = raw == null ? "" : raw.trim();

        String name = XiamenStripPainter.splitBilingual(original)[0].trim();
        if (name.isEmpty()) {
            name = original;
        }
        name = name.replaceAll("(?i)\\s*line\\s*\\d*$", "").trim();
        if (name.endsWith("号线")) {
            name = name.substring(0, name.length() - 2).trim();
        } else if (name.endsWith("线")) {
            name = name.substring(0, name.length() - 1).trim();
        }
        return name.isEmpty() ? original : name;
    }

    private static String fitToWidth(final Graphics2D g, final Font font, final String text,
                                     final int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 4) {
            return text == null ? "" : text;
        }
        String cut = text;
        while (cut.length() > 1
                && g.getFontMetrics(font).stringWidth(cut + "…") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut.length() < text.length() ? cut + "…" : text;
    }

    private static void drawNames(final Graphics2D g, final int[] xs, final String[] cjk,
                                  final String[] en, final int baselineY, final int height, final int currentIndex,
                                  final boolean showPassed) {
        final float cjkSize = Math.max(7f, height * 0.072f);
        final float enSize = Math.max(5f, height * 0.034f);
        final Font cjkFont = XiamenStripPainter.font().deriveFont(Font.BOLD, cjkSize);
        final Font enFont = XiamenStripPainter.font().deriveFont(Font.PLAIN, enSize);
        for (int i = 0; i < xs.length; i++) {
            final String name = cjk[i] == null ? "" : cjk[i].trim();
            if (name.isEmpty()) {
                continue;
            }
            final AffineTransform old = g.getTransform();
            g.rotate(Math.toRadians(45), xs[i], baselineY);

            final boolean passed = showPassed && i < currentIndex;
            final int cjkRgb = i == currentIndex ? DOT_RED : (passed ? TEXT_GRAY : TEXT_DARK);
            final int enRgb = i == currentIndex ? DOT_RED : (passed ? PASSED_GRAY : TEXT_GRAY);
            g.setFont(cjkFont);
            g.setColor(new Color(cjkRgb));
            final int nameW = g.getFontMetrics().stringWidth(name);
            g.drawString(name, xs[i] - nameW, baselineY);
            final String enText = en[i] == null ? "" : en[i].trim();
            if (!enText.isEmpty()) {
                g.setFont(enFont);
                g.setColor(new Color(enRgb));
                final int enW = g.getFontMetrics().stringWidth(enText);
                g.drawString(enText, xs[i] - enW, baselineY + Math.round(cjkSize * 0.70f));
            }
            g.setTransform(old);
        }
    }

    private static void drawChevron(final Graphics2D g, final Color color, final float baseX,
                                    final int tipX, final int lineY, final float thickness,
                                    final float span, final boolean rightward) {
        ChevronArrow.paint(g, color, baseX, tipX, lineY, thickness, span, rightward);
    }

    private static int minIndex(final int[] values) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] < values[best]) {
                best = i;
            }
        }
        return best;
    }

    private static int maxIndex(final int[] values) {
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] > values[best]) {
                best = i;
            }
        }
        return best;
    }

    public static void main(final String[] args) throws Exception {
        final java.io.File dir = new java.io.File(args.length > 0 ? args[0] : ".");
        dir.mkdirs();

        final String[] cjk = {"后海", "科苑", "红树湾南", "深圳湾公园", "侨城东", "竹子林", "车公庙", "香蜜湖"};
        final String[] en = {"Houhai", "Keyuan", "Hongshuwan South", "Shenzhen Bay Park",
                "Qiaocheng East", "Zhuzilin", "Chegongmiao", "Xiangmihu"};
        final XiamenStripPainter.Interchange[] swaps = new XiamenStripPainter.Interchange[] {
                new XiamenStripPainter.Interchange(0, 0x7B4EA3, "2", "2号线"),
                new XiamenStripPainter.Interchange(0, 0x8E2B32, "11", "11号线"),
                new XiamenStripPainter.Interchange(5, 0x2E8B57, "1", "1号线"),
                new XiamenStripPainter.Interchange(5, 0x2F6FB2, "7", "7号线"),
                new XiamenStripPainter.Interchange(5, 0x8E2B32, "9", "9号线"),
                new XiamenStripPainter.Interchange(5, 0x8E2B32, "11", "11号线"),
        };
        final BufferedImage map = paint(cjk, en, 5, 0x0DA64A, swaps, 0, 5.2f);
        javax.imageio.ImageIO.write(map, "png", new java.io.File(dir, "sz-route-map.png"));

        for (int d = 0; d <= 3; d++) {
            final BufferedImage variant = paint(cjk, en, 5, 0x0DA64A, swaps, d, 5.2f);
            javax.imageio.ImageIO.write(variant, "png", new java.io.File(dir, "sz-route-map-d" + d + ".png"));
        }

        final XiamenStripPainter.Interchange[] noNumber = new XiamenStripPainter.Interchange[] {
                new XiamenStripPainter.Interchange(2, 0x00A551, "", "单轨线", "Monorail"),
                new XiamenStripPainter.Interchange(5, 0x8E2B32, "11", "11号线"),
                new XiamenStripPainter.Interchange(5, 0x00A551, "", "单轨线", "Monorail"),
                new XiamenStripPainter.Interchange(6, 0x2F6FB2, "", "机场线", ""),
        };
        final BufferedImage noNumMap = paint(cjk, en, 5, 0x0DA64A, noNumber, 2, 5.2f);
        javax.imageio.ImageIO.write(noNumMap, "png", new java.io.File(dir, "sz-route-map-nonumber.png"));

        final XiamenStripPainter.Interchange[] realRaw = new XiamenStripPainter.Interchange[] {
                XiamenStripPainter.Interchange.ofLine(2, 0x00A551, "", "单轨线 monorail line"),
                XiamenStripPainter.Interchange.ofLine(5, 0x8E2B32, "11", "11号线||Line 11"),
                XiamenStripPainter.Interchange.ofLine(5, 0x00A551, "", "单轨线 monorail line"),
                XiamenStripPainter.Interchange.ofLine(6, 0x2F6FB2, "", "机场线 Airport Line"),
        };
        final BufferedImage realMap = paint(cjk, en, 5, 0x0DA64A, realRaw, 2, 5.2f);
        javax.imageio.ImageIO.write(realMap, "png", new java.io.File(dir, "sz-route-map-nonumber-real.png"));
        for (final XiamenStripPainter.Interchange s : realRaw) {
            System.out.println("[preview] raw->number=[" + s.number + "] name=[" + s.name
                    + "] en=[" + s.en + "]");
        }

        final BufferedImage panel = ShenzhenDirectionPanel.paint("老街", "Laojie",
                "国贸", "Guomao", "大剧院", "Grand Theater", 0x0DA64A, 0, 4.6f);
        javax.imageio.ImageIO.write(panel, "png", new java.io.File(dir, "sz-door-panel.png"));
        System.out.println("wrote previews to " + dir.getAbsolutePath());
    }
}
