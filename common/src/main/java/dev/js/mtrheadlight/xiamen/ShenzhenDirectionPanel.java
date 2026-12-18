
package dev.js.mtrheadlight.xiamen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class ShenzhenDirectionPanel {

    public static final int IMG_HEIGHT = 256;

    public static final int MAX_WIDTH = 8192;

    private static final float PAD_RATIO = 0.055f;

    private ShenzhenDirectionPanel() {
    }

    private static final int TEXT_DARK = 0x1A1A1A;
    private static final int TEXT_GRAY = 0x8A8A8A;
    private static final int LINE_GRAY = 0xB0B0B0;
    private static final int DOT_RED = 0xE01B1B;

    public static BufferedImage paint(final String curCjk, final String curEn,
                                      final String prevCjk, final String prevEn,
                                      final String nextCjk, final String nextEn,
                                      final int lineRgb, final int direction, final float aspectRatio) {

        return paint(curCjk, curEn, prevCjk, prevEn, nextCjk, nextEn, lineRgb, direction, aspectRatio, false);
    }

    public static BufferedImage paint(final String curCjk, final String curEn,
                                      final String prevCjk, final String prevEn,
                                      final String nextCjk, final String nextEn,
                                      final int lineRgb, final int direction, final float aspectRatio,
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

            if (!transparent) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, width, height);
            }

            final int lineY = Math.round(height * 0.72f);
            final int stroke = Math.max(2, Math.round(height * 0.028f));
            final int leftX = Math.round(width * 0.115f);
            final int rightX = Math.round(width * 0.885f);
            final int midX = width / 2;
            final int radius = Math.max(3, Math.round(height * 0.038f));

            final int dir = direction & 0x3;
            final boolean arrowLeft = dir == 1 || dir == 3;
            final boolean arrowRight = dir == 2 || dir == 3;

            final boolean mirrored = dir == 1;

            final Color lineColor = new Color((lineRgb >> 16) & 0xFF, (lineRgb >> 8) & 0xFF,
                    lineRgb & 0xFF);

            final float arrowT = Math.max(2f, stroke);
            final float arrowSpan = arrowT * 2.0f;
            final int arrowNotch = Math.round(ChevronArrow.notchInset(arrowT));

            final int arrowClear = 0;
            final int rightTip = rightX - radius - arrowClear;
            final int leftTip = leftX + radius + arrowClear;
            final int lineLeft = arrowLeft ? leftTip + arrowNotch : leftX + radius;
            final int lineRight = arrowRight ? rightTip - arrowNotch : rightX - radius;

            g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            final int bandLeft = dir == 2 ? LINE_GRAY : lineRgb;
            final int bandRight = dir == 1 ? LINE_GRAY : lineRgb;
            if (bandLeft == bandRight) {
                g.setColor(new Color(lineRgb));
                g.drawLine(lineLeft, lineY, lineRight, lineY);
            } else {
                g.setColor(new Color(bandLeft));
                g.drawLine(lineLeft, lineY, midX, lineY);
                g.setColor(new Color(bandRight));
                g.drawLine(midX, lineY, lineRight, lineY);
            }

            if (arrowLeft) {
                ChevronArrow.paint(g, lineColor, lineLeft, leftTip, lineY, arrowT, arrowSpan, false);
            }
            if (arrowRight) {
                ChevronArrow.paint(g, lineColor, lineRight, rightTip, lineY, arrowT, arrowSpan, true);
            }

            g.setStroke(new BasicStroke(Math.max(2, stroke / 2f)));
            final int nextCircleX = mirrored ? leftX : rightX;
            final int prevCircleX = mirrored ? rightX : leftX;

            g.setColor(dir == 0 || dir == 3 ? lineColor : new Color(LINE_GRAY));
            g.drawOval(prevCircleX - radius, lineY - radius, radius * 2, radius * 2);
            g.setColor(lineColor);
            g.drawOval(nextCircleX - radius, lineY - radius, radius * 2, radius * 2);
            g.setColor(new Color(DOT_RED));
            g.fillOval(midX - radius, lineY - radius, radius * 2, radius * 2);

            final Font base = XiamenStripPainter.font().deriveFont(Font.BOLD, 100f);
            final Font basePlain = XiamenStripPainter.font().deriveFont(Font.PLAIN, 100f);

            drawFit(g, curCjk, base, height * 0.34f, width * 0.42f,
                    width * 0.29f, height * 0.17f, height * 0.47f, TEXT_DARK, true);
            drawFit(g, curEn, basePlain, height * 0.13f, width * 0.36f,
                    width * 0.32f, height * 0.47f, height * 0.57f, TEXT_DARK, true);

            final String leftCjk = mirrored ? nextCjk : prevCjk;
            final String leftEn = mirrored ? nextEn : prevEn;
            final int leftRgb = mirrored ? TEXT_DARK : TEXT_GRAY;
            final String rightCjk = mirrored ? prevCjk : nextCjk;
            final String rightEn = mirrored ? prevEn : nextEn;
            final int rightRgb = mirrored ? TEXT_GRAY : TEXT_DARK;

            drawFit(g, leftCjk, base, height * 0.16f, width * 0.26f,
                    leftX - width * 0.13f + width * 0.035f, height * 0.42f, height * 0.52f, leftRgb, true);
            drawFit(g, leftEn, basePlain, height * 0.085f, width * 0.24f,
                    leftX - width * 0.12f + width * 0.035f, height * 0.52f, height * 0.59f, leftRgb, true);
            drawFit(g, rightCjk, base, height * 0.175f, width * 0.26f,
                    rightX - width * 0.13f - width * 0.035f, height * 0.40f, height * 0.51f, rightRgb, true);
            drawFit(g, rightEn, basePlain, height * 0.09f, width * 0.24f,
                    rightX - width * 0.12f - width * 0.035f, height * 0.51f, height * 0.58f, rightRgb, true);

            drawFit(g, mirrored ? "下一站" : "上一站", base, height * 0.075f, width * 0.16f,
                    leftX - width * 0.08f, height * 0.80f, height * 0.875f, leftRgb, true);
            drawFit(g, mirrored ? "Next Station" : "Previous Station", basePlain, height * 0.052f,
                    width * 0.20f, leftX - width * 0.10f, height * 0.875f, height * 0.94f, leftRgb, true);
            drawFit(g, mirrored ? "上一站" : "下一站", base, height * 0.075f, width * 0.16f,
                    rightX - width * 0.08f, height * 0.80f, height * 0.875f, rightRgb, true);
            drawFit(g, mirrored ? "Previous Station" : "Next Station", basePlain, height * 0.052f,
                    width * 0.20f, rightX - width * 0.10f, height * 0.875f, height * 0.94f, rightRgb, true);

        } finally {
            g.dispose();
        }
        return image;
    }

    private static void drawFit(final Graphics2D g, final String text, final Font base,
                                final float maxSize, final float boxWidth,
                                final float boxLeft, final float boxTop, final float boxBottom,
                                final int rgb, final boolean centered) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        float size = Math.max(5f, maxSize);
        int textWidth = g.getFontMetrics(base.deriveFont(size)).stringWidth(text);
        if (textWidth > 0 && textWidth > boxWidth) {
            size = Math.max(5f, size * boxWidth / textWidth);
        }
        final FontMetrics fm = g.getFontMetrics(base.deriveFont(size));
        final float boxHeight = boxBottom - boxTop;
        if (fm.getHeight() > boxHeight) {
            size = Math.max(5f, size * boxHeight / fm.getHeight());
        }
        final Font font = base.deriveFont(size);
        final FontMetrics fit = g.getFontMetrics(font);
        final int w = fit.stringWidth(text);
        final int x = Math.round(centered ? boxLeft + (boxWidth - w) / 2f : boxLeft);
        final int y = Math.round(boxTop + (boxHeight + fit.getAscent() - fit.getDescent()) / 2f);
        g.setFont(font);
        g.setColor(new Color(rgb));
        g.drawString(text, x, y);
    }
}
