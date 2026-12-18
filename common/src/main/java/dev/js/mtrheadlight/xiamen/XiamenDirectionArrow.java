
package dev.js.mtrheadlight.xiamen;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class XiamenDirectionArrow {

    public static final int IMG_HEIGHT = 256;

    public static final int MAX_WIDTH = 8192;

    private static final int TEXT_DARK = 0x111111;

    public static final float MARGIN_LEFT = 0.06f;
    public static final float MARGIN_RIGHT = 0.05f;

    public static final float CJK_RATIO = 0.30f;

    public static final float EN_RATIO = 0.14f;

    public static final float ARROW_LEN_RATIO = ShenzhenDirectionArrow.ARROW_LEN_RATIO;

    private XiamenDirectionArrow() {
    }

    public static BufferedImage paint(final String terminalCjk, final String terminalEn,
                                      final String nextCjk, final String nextEn,
                                      final int lineRgb, final int direction,
                                      final float aspectRatio) {

        return paint(terminalCjk, terminalEn, nextCjk, nextEn, lineRgb, direction, aspectRatio, false);
    }

    public static BufferedImage paint(final String terminalCjk, final String terminalEn,
                                      final String nextCjk, final String nextEn,
                                      final int lineRgb, final int direction,
                                      final float aspectRatio, final boolean transparent) {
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

            final int dir = direction & 0x3;
            final boolean arrowLeft = dir == 1 || dir == 3;
            final boolean arrowRight = dir == 2 || dir == 3;

            final boolean mirrored = dir == 1;

            final float h = height;
            final float ml = h * MARGIN_LEFT;
            final float mr = h * MARGIN_RIGHT;
            final float gapBadge = h * 0.05f;
            final float gapMin = h * 0.05f;

            final String next = nextCjk == null ? "" : nextCjk.trim();
            final String nextEnText = nextEn == null ? "" : nextEn.trim();
            final String terminal = terminalCjk == null ? "" : terminalCjk.trim();
            final String terminalEnText = terminalEn == null ? "" : terminalEn.trim();

            final String nextLine1 = next.isEmpty() ? "下一站" : "下一站：" + next;
            final String nextLine2 = nextEnText.isEmpty() ? "" : "Next station：" + nextEnText;
            final String dirLine1 = terminal.isEmpty() ? "终点站方向" : terminal + "方向";
            final String dirLine2 = terminalEnText.isEmpty() ? "" : "To " + terminalEnText;

            final String leftLine1 = mirrored ? dirLine1 : nextLine1;
            final String leftLine2 = mirrored ? dirLine2 : nextLine2;
            final String rightLine1 = mirrored ? nextLine1 : dirLine1;
            final String rightLine2 = mirrored ? nextLine2 : dirLine2;

            final Font cjkBase = XiamenStripPainter.font().deriveFont(Font.BOLD, 100f);
            final Font enBase = XiamenStripPainter.font().deriveFont(Font.PLAIN, 100f);

            float cjkSize = h * CJK_RATIO;
            float enSize = h * EN_RATIO;

            float arrowLen = ShenzhenDirectionArrow.arrowLength(cjkSize);
            final int arrows = (arrowLeft ? 1 : 0) + (arrowRight ? 1 : 0);
            final float avail = Math.max(16f, width - ml - mr
                    - arrows * (gapBadge + arrowLen));
            float leftW = 0f;
            float rightW = 0f;
            for (int iter = 0; iter < 4; iter++) {
                final Font cjkFont = cjkBase.deriveFont(cjkSize);
                final Font enFont = enBase.deriveFont(enSize);
                leftW = Math.max(textWidth(g, cjkFont, leftLine1),
                        textWidth(g, enFont, leftLine2));
                rightW = Math.max(textWidth(g, cjkFont, rightLine1),
                        textWidth(g, enFont, rightLine2));
                final float total = leftW + gapMin + rightW;
                if (total <= avail) {
                    break;
                }
                final float k = avail / total;
                cjkSize = Math.max(6f, cjkSize * k);
                enSize = Math.max(4f, enSize * k);
            }

            arrowLen = ShenzhenDirectionArrow.arrowLength(cjkSize);

            final Font cjkFont = cjkBase.deriveFont(cjkSize);
            final Font enFont = enBase.deriveFont(enSize);
            final FontMetrics cjkFm = g.getFontMetrics(cjkFont);
            final FontMetrics enFm = g.getFontMetrics(enFont);

            final float contentLeft = ml + (arrowLeft ? gapBadge + arrowLen : 0f);
            final float contentRight = width - mr - (arrowRight ? gapBadge + arrowLen : 0f);
            final float leftX = contentLeft;
            final float rightX = contentRight;

            final float totalTextH = cjkFm.getHeight() + enFm.getHeight() * 0.92f;
            final float top = h * 0.5f - totalTextH / 2f;
            final float line1Baseline = top + cjkFm.getAscent();
            final float line2Baseline = top + cjkFm.getHeight() * 0.92f + enFm.getAscent();
            final float inkBottom = (rightLine2.isEmpty() && leftLine2.isEmpty())
                    ? line1Baseline + cjkFm.getDescent()
                    : line2Baseline + enFm.getDescent();
            final float textCenterY = (top + inkBottom) / 2f;

            if (arrowLeft) {
                ShenzhenDirectionArrow.drawArrow(g, Color.BLACK, ml, textCenterY, cjkSize, false);
            }
            if (arrowRight) {
                ShenzhenDirectionArrow.drawArrow(g, Color.BLACK, contentRight + gapBadge,
                        textCenterY, cjkSize, true);
            }

            drawBlock(g, cjkFont, cjkFm, enFont, enFm, leftLine1, leftLine2,
                    leftX, true, line1Baseline, line2Baseline);
            drawBlock(g, cjkFont, cjkFm, enFont, enFm, rightLine1, rightLine2,
                    rightX, false, line1Baseline, line2Baseline);

        } finally {
            g.dispose();
        }
        return image;
    }

    private static void drawBlock(final Graphics2D g, final Font cjkFont, final FontMetrics cjkFm,
                                  final Font enFont, final FontMetrics enFm,
                                  final String line1, final String line2,
                                  final float edge, final boolean leftAligned,
                                  final float line1Baseline, final float line2Baseline) {
        final float w1 = cjkFm.stringWidth(line1);
        final float x1 = leftAligned ? edge : edge - w1;
        g.setColor(new Color(TEXT_DARK));
        g.setFont(cjkFont);
        g.drawString(line1, x1, line1Baseline);
        if (line2 != null && !line2.isEmpty()) {
            final float w2 = enFm.stringWidth(line2);
            final float x2 = leftAligned ? edge : edge - w2;
            g.setFont(enFont);
            g.drawString(line2, x2, line2Baseline);
        }
    }

    private static float textWidth(final Graphics2D g, final Font font, final String text) {
        return text == null || text.isEmpty() ? 0f : g.getFontMetrics(font).stringWidth(text);
    }
}
