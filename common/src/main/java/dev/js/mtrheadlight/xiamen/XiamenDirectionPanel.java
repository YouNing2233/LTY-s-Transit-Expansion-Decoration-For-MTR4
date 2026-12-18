
package dev.js.mtrheadlight.xiamen;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

public final class XiamenDirectionPanel {

    public static final int IMG_HEIGHT = 256;

    public static final int MAX_WIDTH = 8192;

    public static final float PAD_RATIO = 0.055f;

    public static final float CJK_RATIO = 0.385f;

    public static final float EN_RATIO = 0.41f;

    public static final int TEXT_DARK = 0x1A1A1A;

    public static volatile int lastWidth;
    public static volatile int lastHeight;
    public static volatile int lastCjkSize;
    public static volatile int lastEnSize;

    public static volatile boolean lastHasLeft;
    public static volatile boolean lastHasRight;

    private XiamenDirectionPanel() {
    }

    public static BufferedImage paint(final String cjk, final String en, final float aspectRatio) {
        return paint(cjk, en, aspectRatio, false, false);
    }

    public static BufferedImage paint(final String cjk, final String en, final float aspectRatio,
                                      final boolean hasLeft, final boolean hasRight) {
        if (!(aspectRatio > 0.05f)) {
            return null;
        }
        int height = IMG_HEIGHT;
        int width = Math.max(height, Math.round(height * aspectRatio));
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

            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);

            final int pad = Math.max(2, Math.round(height * PAD_RATIO));

            final String line = cjk == null ? "" : cjk.trim();
            final String enText = en == null ? "" : en.trim();
            if (line.isEmpty() && enText.isEmpty()) {
                lastHasLeft = hasLeft;
                lastHasRight = hasRight;
                return image;
            }

            final int left = pad;
            final int avail = Math.max(8, width - pad * 2);

            final Font ref = XiamenStripPainter.font().deriveFont(Font.BOLD, 100f);
            final int cjkW100 = line.isEmpty() ? 0 : g.getFontMetrics(ref).stringWidth(line);
            final int enW100 = enText.isEmpty() ? 0 : g.getFontMetrics(ref).stringWidth(enText);

            float cjkSize = Math.max(7f, height * CJK_RATIO);
            if (cjkW100 > 0) {
                cjkSize = Math.min(cjkSize, 100.0f * avail / cjkW100);
            }
            float enSize = cjkSize * EN_RATIO;
            if (enW100 > 0) {

                enSize = Math.min(enSize, 100.0f * avail / enW100);
            }
            if (line.isEmpty()) {

                cjkSize = Math.max(7f, enSize / EN_RATIO);
            }
            cjkSize = Math.max(7f, cjkSize);
            enSize = Math.max(5f, enSize);

            Font cjkFont = ref.deriveFont(cjkSize);
            Font enFont = ref.deriveFont(Font.PLAIN, enSize);
            FontMetrics cjkFm = g.getFontMetrics(cjkFont);
            FontMetrics enFm = g.getFontMetrics(enFont);
            int totalH = (line.isEmpty() ? 0 : cjkFm.getHeight())
                    + (enText.isEmpty() ? 0 : enFm.getHeight());

            final int availH = Math.max(8, height - pad * 2);
            if (totalH > availH) {
                final float k = (float) availH / (float) totalH;
                cjkSize = Math.max(6f, cjkSize * k);
                enSize = Math.max(5f, enSize * k);
                cjkFont = ref.deriveFont(cjkSize);
                enFont = ref.deriveFont(Font.PLAIN, enSize);
                cjkFm = g.getFontMetrics(cjkFont);
                enFm = g.getFontMetrics(enFont);
                totalH = (line.isEmpty() ? 0 : cjkFm.getHeight())
                        + (enText.isEmpty() ? 0 : enFm.getHeight());
            }
            final int cjkW = line.isEmpty() ? 0 : cjkFm.stringWidth(line);
            final int enW = enText.isEmpty() ? 0 : enFm.stringWidth(enText);
            final int blockTop = (height - totalH) / 2;

            g.setColor(new Color(TEXT_DARK));
            int y = blockTop;
            if (!line.isEmpty()) {
                g.setFont(cjkFont);
                g.drawString(line, left + (avail - cjkW) / 2f, y + cjkFm.getAscent());
                y += cjkFm.getHeight();
            }
            if (!enText.isEmpty()) {
                g.setFont(enFont);
                g.drawString(enText, left + (avail - enW) / 2f, y + enFm.getAscent());
            }

            lastWidth = width;
            lastHeight = height;
            lastCjkSize = Math.round(cjkSize);
            lastEnSize = Math.round(enSize);
            lastHasLeft = hasLeft;
            lastHasRight = hasRight;
        } finally {
            g.dispose();
        }
        return image;
    }

    public static BufferedImage paintShenzhen(final String curCjk, final String curEn,
                                              final String prevCjk, final String prevEn,
                                              final String nextCjk, final String nextEn,
                                              final int lineRgb, final float aspectRatio) {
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
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);

            final int pad = Math.max(2, Math.round(height * PAD_RATIO));
            final int lineY = Math.round(height * 0.72f);
            final int stroke = Math.max(2, Math.round(height * 0.028f));
            final int leftX = Math.round(width * 0.08f);
            final int rightX = Math.round(width * 0.92f);
            final int midX = width / 2;
            final int radius = Math.max(3, Math.round(height * 0.038f));

            g.setStroke(new java.awt.BasicStroke(stroke, java.awt.BasicStroke.CAP_BUTT,
                    java.awt.BasicStroke.JOIN_MITER));
            g.setColor(new Color(0xB0, 0xB0, 0xB0));
            g.drawLine(leftX, lineY, midX, lineY);
            final Color lineColor = new Color((lineRgb >> 16) & 0xFF, (lineRgb >> 8) & 0xFF, lineRgb & 0xFF);
            g.setColor(lineColor);
            g.drawLine(midX, lineY, rightX - radius, lineY);

            final int ah = Math.max(4, Math.round(height * 0.045f));
            final int ax = rightX - radius - Math.round(height * 0.02f);
            g.setColor(lineColor);
            g.fillPolygon(new int[] {ax, ax - ah, ax - ah}, new int[] {lineY, lineY - ah / 2, lineY + ah / 2}, 3);

            g.setStroke(new java.awt.BasicStroke(Math.max(2, stroke / 2)));
            g.setColor(new Color(0xB0, 0xB0, 0xB0));
            g.drawOval(leftX - radius, lineY - radius, radius * 2, radius * 2);
            g.drawOval(rightX - radius, lineY - radius, radius * 2, radius * 2);
            g.setColor(new Color(0xE0, 0x1B, 0x1B));
            g.fillOval(midX - radius, lineY - radius, radius * 2, radius * 2);

            final Font base = XiamenStripPainter.font().deriveFont(Font.BOLD, 100f);
            drawFit(g, curCjk, base, Math.round(height * 0.26f),
                    Math.round(width * 0.30f), Math.round(width * 0.40f), Math.round(height * 0.06f),
                    Math.round(height * 0.30f), TEXT_DARK, true);
            drawFit(g, curEn, base.deriveFont(Font.PLAIN, 100f), Math.round(height * 0.105f),
                    Math.round(width * 0.34f), Math.round(width * 0.40f), Math.round(height * 0.34f),
                    Math.round(height * 0.40f), TEXT_DARK, true);
            drawFit(g, prevCjk, base, Math.round(height * 0.135f),
                    Math.round(width * 0.20f), Math.round(width * 0.02f), Math.round(height * 0.50f),
                    Math.round(height * 0.58f), 0x8A8A8A, false);
            drawFit(g, prevEn, base.deriveFont(Font.PLAIN, 100f), Math.round(height * 0.075f),
                    Math.round(width * 0.20f), Math.round(width * 0.02f), Math.round(height * 0.58f),
                    Math.round(height * 0.63f), 0x8A8A8A, false);
            drawFit(g, nextCjk, base, Math.round(height * 0.15f),
                    Math.round(width * 0.22f), Math.round(width * 0.78f), Math.round(height * 0.48f),
                    Math.round(height * 0.57f), TEXT_DARK, false);
            drawFit(g, nextEn, base.deriveFont(Font.PLAIN, 100f), Math.round(height * 0.08f),
                    Math.round(width * 0.22f), Math.round(width * 0.78f), Math.round(height * 0.57f),
                    Math.round(height * 0.62f), TEXT_DARK, false);

            drawFit(g, "上一站", base, Math.round(height * 0.075f), Math.round(width * 0.14f),
                    Math.round(width * 0.01f), Math.round(height * 0.80f), Math.round(height * 0.88f),
                    0x8A8A8A, true);
            drawFit(g, "Previous Station", base.deriveFont(Font.PLAIN, 100f), Math.round(height * 0.055f),
                    Math.round(width * 0.20f), Math.round(width * 0.01f), Math.round(height * 0.88f),
                    Math.round(height * 0.94f), 0x8A8A8A, true);
            drawFit(g, "下一站", base, Math.round(height * 0.075f), Math.round(width * 0.14f),
                    Math.round(width * 0.85f), Math.round(height * 0.80f), Math.round(height * 0.88f),
                    TEXT_DARK, true);
            drawFit(g, "Next Station", base.deriveFont(Font.PLAIN, 100f), Math.round(height * 0.055f),
                    Math.round(width * 0.20f), Math.round(width * 0.79f), Math.round(height * 0.88f),
                    Math.round(height * 0.94f), TEXT_DARK, true);
        } finally {
            g.dispose();
        }
        return image;
    }

    private static void drawFit(final Graphics2D g, final String text, final Font base, final int maxSize,
                                final int boxWidth, final int boxLeft, final int boxTop, final int boxBottom,
                                final int rgb, final boolean centered) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        float size = maxSize;
        int textWidth = g.getFontMetrics(base.deriveFont(size)).stringWidth(text);
        if (textWidth > 0 && textWidth > boxWidth) {
            size = Math.max(5f, size * (float) boxWidth / textWidth);
        }
        final Font font = base.deriveFont(size);
        final FontMetrics fm = g.getFontMetrics(font);
        final int h = boxBottom - boxTop;
        if (fm.getHeight() > h) {
            size = Math.max(5f, size * (float) h / fm.getHeight());
        }
        final Font fit = base.deriveFont(size);
        final FontMetrics fitFm = g.getFontMetrics(fit);
        final int w = fitFm.stringWidth(text);
        final int x = centered ? boxLeft + (boxWidth - w) / 2 : boxLeft;
        g.setFont(fit);
        g.setColor(new Color(rgb));
        g.drawString(text, x, boxTop + (h + fitFm.getAscent() - fitFm.getDescent()) / 2);
    }
}
