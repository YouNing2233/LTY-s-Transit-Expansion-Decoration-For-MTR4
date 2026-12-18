
package dev.js.mtrheadlight.xiamen;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

public final class ShenzhenDirectionArrow {

    public static final int IMG_HEIGHT = 256;

    public static final int MAX_WIDTH = 8192;

    private static final int TEXT_DARK = 0x111111;

    private static final int TEXT_GRAY = 0x3A3A3A;

    public static final float MARGIN_LEFT = 0.06f;
    public static final float MARGIN_RIGHT = 0.05f;

    public static final float CJK_RATIO = 0.40f;

    public static final float EN_RATIO = 0.28f;

    public static final float BADGE_RATIO = 0.55f;

    public static final float BADGE_NUMBER_RATIO = 0.62f;

    public static final float BADGE_SIDE_RATIO = 0.23f;

    public static final float ARROW_HEIGHT_RATIO = 0.90f;

    public static final float ARROW_THICK_RATIO = 0.16f;

    public static final float ARROW_LEN_RATIO = 1.10f;

    private ShenzhenDirectionArrow() {
    }

    public static float arrowLength(final float textSize) {
        return textSize * ARROW_HEIGHT_RATIO * ARROW_LEN_RATIO;
    }

    public static BufferedImage paint(final String terminalCjk, final String terminalEn,
                                      final int lineRgb, final String lineNumber,
                                      final int direction, final float aspectRatio) {

        return paint(terminalCjk, terminalEn, lineRgb, lineNumber, direction, aspectRatio, false);
    }

    public static BufferedImage paint(final String terminalCjk, final String terminalEn,
                                      final int lineRgb, final String lineNumber,
                                      final int direction, final float aspectRatio,
                                      final boolean transparent) {
        if (!(aspectRatio > 0.05f)) {
            return null;
        }
        int height = IMG_HEIGHT;
        int width = Math.max(height, Math.round(height * aspectRatio));
        if (width > MAX_WIDTH) {
            height = Math.max(48, Math.round(height * (float) MAX_WIDTH / width));
            width = MAX_WIDTH;
        }

        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            if (!transparent) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, width, height);
            }

            final Color lineColor = new Color((lineRgb >> 16) & 0xFF, (lineRgb >> 8) & 0xFF,
                    lineRgb & 0xFF);

            final int dir = direction & 0x3;
            final boolean arrowLeft = dir == 1 || dir == 3;
            final boolean arrowRight = dir == 2 || dir == 3;

            final boolean mirrored = dir == 1;

            final float h = height;
            final float ml = h * MARGIN_LEFT;
            final float mr = h * MARGIN_RIGHT;
            final float gapText = h * 0.045f;
            final float gapBadge = h * 0.05f;

            final String number = lineNumber == null ? "" : lineNumber.trim();
            final String cjk = terminalCjk == null ? "" : terminalCjk.trim();
            final String en = terminalEn == null ? "" : terminalEn.trim();
            final String line1 = cjk.isEmpty() ? "往 终点站" : "往" + cjk;
            final String line2 = en.isEmpty() ? "" : "To " + en;

            final Font cjkBase = XiamenStripPainter.font().deriveFont(Font.BOLD, 100f);
            final Font enBase = XiamenStripPainter.font().deriveFont(Font.PLAIN, 100f);

            final boolean groupArrow = mirrored ? arrowLeft : arrowRight;
            final boolean fixedLeftArrow = arrowLeft && !mirrored;
            float cjkSize = h * CJK_RATIO;
            float badgeH = h * BADGE_RATIO;

            float arrowLen = arrowLength(cjkSize);
            final float avail = Math.max(16f, width - ml - mr);
            float textW = 0f;
            float badgeW = 0f;
            float lead = 0f;
            float groupW = 0f;
            for (int iter = 0; iter < 4; iter++) {
                final Font cjkFont = cjkBase.deriveFont(cjkSize);
                final Font enFont = enBase.deriveFont(cjkSize * EN_RATIO);
                final float cjkW = textWidth(g, cjkFont, line1);
                final float enW = line2.isEmpty() ? 0f : textWidth(g, enFont, line2);
                textW = Math.max(cjkW, enW);
                badgeW = number.isEmpty() ? 0f : badgeWidth(g, badgeH, number);
                arrowLen = arrowLength(cjkSize);
                lead = fixedLeftArrow ? arrowLen + gapBadge : 0f;
                groupW = lead + textW
                        + (badgeW > 0f ? gapText + badgeW : 0f)
                        + (groupArrow ? gapBadge + arrowLen : 0f);
                if (groupW <= avail) {
                    break;
                }
                final float k = avail / groupW;
                cjkSize = Math.max(6f, cjkSize * k);
                badgeH = Math.max(8f, badgeH * k);
            }

            final Font cjkFont = cjkBase.deriveFont(cjkSize);
            final Font enFont = enBase.deriveFont(cjkSize * EN_RATIO);
            final FontMetrics cjkFm = g.getFontMetrics(cjkFont);
            final FontMetrics enFm = g.getFontMetrics(enFont);
            textW = Math.max(cjkFm.stringWidth(line1),
                    line2.isEmpty() ? 0 : enFm.stringWidth(line2));

            final float groupX = ml + Math.max(0f, (avail - groupW) * 0.42f);

            final float cy = h * 0.5f;

            final float totalTextH = cjkFm.getHeight() + enFm.getHeight() * 0.92f;
            final float textTop = cy - totalTextH / 2f;
            final float line1Baseline = textTop + cjkFm.getAscent();
            final float line2Baseline = textTop + cjkFm.getHeight() * 0.92f + enFm.getAscent();
            final float inkBottom = line2.isEmpty()
                    ? line1Baseline + cjkFm.getDescent()
                    : line2Baseline + enFm.getDescent();
            final float textCenterY = (line1Baseline - cjkFm.getAscent() + inkBottom) / 2f;

            float textLeft;
            float textRight;
            float badgeX;
            float arrowX;
            if (mirrored) {

                arrowX = groupX;
                badgeX = groupX + arrowLen + gapBadge;
                textRight = groupX + groupW;
                textLeft = textRight - textW;
            } else {

                textLeft = groupX + lead;
                textRight = textLeft + textW;
                badgeX = badgeW > 0f ? textRight + gapText : textRight;
                arrowX = badgeX + badgeW + (groupArrow ? gapBadge : 0f);
            }

            if (fixedLeftArrow) {
                drawArrow(g, Color.BLACK, groupX, textCenterY, cjkSize, false);
            }
            if (arrowRight && !mirrored) {
                drawArrow(g, Color.BLACK, arrowX, textCenterY, cjkSize, true);
            }
            if (mirrored && arrowLeft) {
                drawArrow(g, Color.BLACK, arrowX, textCenterY, cjkSize, false);
            }

            final float cjkW = cjkFm.stringWidth(line1);
            final float cjkX = mirrored ? textRight - cjkW : textLeft;
            g.setColor(new Color(TEXT_DARK));
            g.setFont(cjkFont);
            g.drawString(line1, cjkX, line1Baseline);
            if (!line2.isEmpty()) {
                g.setColor(new Color(TEXT_GRAY));
                g.setFont(enFont);
                final float enW = enFm.stringWidth(line2);
                g.drawString(line2, cjkX + (cjkW - enW) / 2f, line2Baseline);
            }

            if (badgeW > 0f) {
                drawBadge(g, lineColor, badgeX, cy - badgeH / 2f, badgeH, number);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    private static float badgeWidth(final Graphics2D g, final float badgeH, final String number) {
        final Font numFont = XiamenStripPainter.font().deriveFont(Font.BOLD,
                badgeH * BADGE_NUMBER_RATIO);
        final Font sideFont = XiamenStripPainter.font().deriveFont(Font.PLAIN,
                badgeH * BADGE_SIDE_RATIO);
        final float numW = textWidth(g, numFont, number);
        final float sideW = Math.max(textWidth(g, sideFont, "号线"),
                textWidth(g, sideFont, "Line " + number));
        final float pad = badgeH * 0.16f;
        final float inner = badgeH * 0.12f;
        return pad + numW + inner + sideW + pad;
    }

    private static void drawBadge(final Graphics2D g, final Color lineColor,
                                  final float x, final float y, final float badgeH,
                                  final String number) {
        final float radius = badgeH * 0.30f;
        g.setColor(lineColor);
        g.fill(new RoundRectangle2D.Float(x, y, badgeWidth(g, badgeH, number), badgeH,
                radius, radius));

        final Font numFont = XiamenStripPainter.font().deriveFont(Font.BOLD,
                badgeH * BADGE_NUMBER_RATIO);
        final Font sideFont = XiamenStripPainter.font().deriveFont(Font.PLAIN,
                badgeH * BADGE_SIDE_RATIO);
        final FontMetrics numFm = g.getFontMetrics(numFont);
        final FontMetrics sideFm = g.getFontMetrics(sideFont);
        final float pad = badgeH * 0.16f;
        final float numW = numFm.stringWidth(number);
        final float sideX = x + pad + numW + badgeH * 0.12f;

        g.setColor(Color.WHITE);
        g.setFont(numFont);
        g.drawString(number, x + pad,
                y + (badgeH + numFm.getAscent() - numFm.getDescent()) / 2f);

        g.setFont(sideFont);
        final float half = badgeH * 0.5f;
        g.drawString("号线", sideX,
                y + half * 0.60f + (sideFm.getAscent() - sideFm.getDescent()) / 2f);
        g.drawString("Line " + number, sideX,
                y + half * 1.40f + (sideFm.getAscent() - sideFm.getDescent()) / 2f);
    }

    private static float textWidth(final Graphics2D g, final Font font, final String text) {
        return text == null || text.isEmpty() ? 0f : g.getFontMetrics(font).stringWidth(text);
    }

    static void drawArrow(final Graphics2D g, final Color color, final float x, final float cy,
                          final float textSize, final boolean rightward) {
        final float len = arrowLength(textSize);
        final float arrowH = textSize * ARROW_HEIGHT_RATIO;
        final float tipX = rightward ? x + len : x;
        ChevronArrow.paintStandalone(g, color, tipX, cy, arrowH,
                ARROW_THICK_RATIO, ARROW_LEN_RATIO, rightward);
    }
}
