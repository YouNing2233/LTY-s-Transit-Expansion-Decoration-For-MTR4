
package dev.js.mtrheadlight.region.fuzhou;

import dev.js.mtrheadlight.LteLog;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class FuzhouLedTextures {

    private static final int DOT = 3;

    private static final int DOT_FILL = 2;
    private static final int LED_COLOR = 0x2FA34C;
    private static final int EN_FONT_SIZE = 14;

    private static final int CN_FONT_SIZE = 21;

    private static final double SQUEEZE = 0.72D;
    private static final int LINE_GAP = 2;
    private static final int MAX_TEXT = 64;
    private static final long TTL_MS = 10_000L;
    private static final long SWEEP_INTERVAL_MS = 5_000L;

    private static final Map<String, Entry> ENTRIES = new HashMap<>();
    private static final Map<String, String> FIT_CACHE = new HashMap<>();
    private static long lastSweep;

    private FuzhouLedTextures() {
    }

    public static final class Entry {
        public final Identifier id;
        public final float aspect;

        private final NativeImageBackedTexture texture;
        private volatile long lastUse;

        Entry(final Identifier id, final float aspect, final NativeImageBackedTexture texture) {
            this.id = id;
            this.aspect = aspect;
            this.texture = texture;
            this.lastUse = System.currentTimeMillis();
        }
    }

    public static Entry get(final String rawText, final int color) {
        final String text = truncate(rawText);
        final int rgb = color & 0xFFFFFF;
        final String key = rgb + "#" + text;
        final Entry cached = ENTRIES.get(key);
        if (cached != null) {
            cached.lastUse = System.currentTimeMillis();
            return cached;
        }
        try {
            final Entry entry = build(text, rgb);
            ENTRIES.put(key, entry);
            sweep();
            return entry;
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] led texture unavailable", t);
            return null;
        }
    }

    public static Entry getFitted(final String rawText, final float maxAspect, final int color) {
        final String text = truncate(rawText);
        final String key = text + "@" + Math.round(maxAspect * 1000.0F);
        String chosen = FIT_CACHE.get(key);
        if (chosen == null) {
            chosen = fitSentence(text, maxAspect);
            FIT_CACHE.put(key, chosen);
        }
        return get(chosen, color);
    }

    public static void sweep() {
        final long now = System.currentTimeMillis();
        if (now - lastSweep < SWEEP_INTERVAL_MS) {
            return;
        }
        lastSweep = now;
        final Iterator<Map.Entry<String, Entry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            final Map.Entry<String, Entry> entry = it.next();
            if (now - entry.getValue().lastUse > TTL_MS) {
                it.remove();
                destroy(entry.getValue());
            }
        }
    }

    public static void clear() {
        for (final Entry entry : ENTRIES.values()) {
            destroy(entry);
        }
        ENTRIES.clear();
        FIT_CACHE.clear();
        lastSweep = 0L;
    }

    private static void destroy(final Entry entry) {
        try {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(entry.id);
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] led texture could not be released", t);
        }
    }

    private static String truncate(final String rawText) {
        if (rawText == null || rawText.isEmpty()) {
            return FuzhouMachineBlockEntity.DEFAULT_TEXT;
        }
        return rawText.length() > MAX_TEXT ? rawText.substring(0, MAX_TEXT) : rawText;
    }

    private static Identifier idOf(final String text, final int color) {
        final StringBuilder slug = new StringBuilder();
        for (int i = 0; i < text.length() && slug.length() < 16; i++) {
            final char c = text.charAt(i);
            slug.append(c < 128 && Character.isLetterOrDigit(c)
                    ? Character.toLowerCase(c)
                    : '_');
        }
        return new Identifier("mtrlte", "led/" + slug + "_"
                + Integer.toHexString(text.hashCode() ^ (color * 31)));
    }

    private static final Font EN_FONT = new Font(Font.SANS_SERIF, Font.BOLD, EN_FONT_SIZE);
    private static final Font CN_FONT = new Font(Font.SANS_SERIF, Font.BOLD, CN_FONT_SIZE);

    private record Lines(String cn, String en, boolean two) {
    }

    private static Lines split(String text) {
        final int bar = text.indexOf('|');
        if (bar >= 0) {
            String cn = text.substring(0, bar);
            String en = text.substring(bar + 1);
            if (cn.isEmpty()) {
                cn = en;
                en = "";
            }
            return new Lines(cn, en, !cn.isEmpty() && !en.isEmpty());
        }
        if (containsCjk(text)) {
            return new Lines(text, "", false);
        }
        return new Lines("", text, false);
    }

    private static boolean containsCjk(final String text) {
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            if (c >= 0x2E80 && c <= 0x9FFF || c >= 0xF900 && c <= 0xFAFF) {
                return true;
            }
        }
        return false;
    }

    private static Font fontOf(final String text, final boolean cnLine) {

        return text != null && containsCjk(text) ? CN_FONT : EN_FONT;
    }

    private static final class Metrics {
        Font font;
        FontMetrics fm;
        int ascent;
        int height;
        int width;
    }

    private static Metrics measure(final String text, final Font font) {
        final BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = probe.createGraphics();
        g.setFont(font);
        final FontMetrics fm = g.getFontMetrics();
        g.dispose();
        final Metrics m = new Metrics();
        m.font = font;
        m.fm = fm;
        m.ascent = fm.getAscent();
        m.height = fm.getHeight();
        m.width = Math.max(1, (int) Math.round(fm.stringWidth(text) * SQUEEZE));
        return m;
    }

    private static String fitLine(final String text, final Font font, final int maxW) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        final Metrics full = measure(text, font);
        if (full.width <= maxW) {
            return text;
        }
        final String ellipsis = "……";
        final int ellW = measure(ellipsis, font).width;
        final int budget = maxW - ellW;
        if (budget <= 0) {
            return ellipsis;
        }
        final StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            final int cp = text.codePointAt(i);
            final String next = new StringBuilder(sb).appendCodePoint(cp).toString();
            if (measure(next, font).width > budget) {
                break;
            }
            sb.appendCodePoint(cp);
            i += Character.charCount(cp);
        }
        return sb + ellipsis;
    }

    private static String fitSentence(final String text, final float maxAspect) {
        final Lines lines = split(text);
        final Metrics mCn = lines.cn.isEmpty() ? null : measure(lines.cn, fontOf(lines.cn, true));
        final Metrics mEn = lines.en.isEmpty() ? null : measure(lines.en, fontOf(lines.en, false));
        int height = 0;
        if (mCn != null) {
            height += mCn.height;
        }
        if (mEn != null) {
            if (height > 0) {
                height += LINE_GAP;
            }
            height += mEn.height;
        }
        if (height <= 0) {
            return text;
        }
        final int maxW = Math.max(1, (int) Math.floor(maxAspect * height));
        final String cn = mCn == null ? "" : fitLine(lines.cn, mCn.font, maxW);
        final String en = mEn == null ? "" : fitLine(lines.en, mEn.font, maxW);
        if (lines.two) {
            return cn + "|" + en;
        }
        return cn.isEmpty() ? en : cn;
    }

    private static Entry build(final String text, final int color) {
        final Lines lines = split(text);
        final List<Metrics> metrics = new ArrayList<>();
        final List<String> texts = new ArrayList<>();
        if (!lines.cn.isEmpty()) {
            texts.add(lines.cn);
            metrics.add(measure(lines.cn, fontOf(lines.cn, true)));
        }
        if (!lines.en.isEmpty()) {
            texts.add(lines.en);
            metrics.add(measure(lines.en, fontOf(lines.en, false)));
        }
        if (texts.isEmpty()) {
            texts.add(text);
            metrics.add(measure(text, EN_FONT));
        }

        int textWidth = 1;
        int textHeight = 0;
        for (final Metrics m : metrics) {
            textWidth = Math.max(textWidth, m.width);
            if (textHeight > 0) {
                textHeight += LINE_GAP;
            }
            textHeight += m.height;
        }

        final BufferedImage mask = new BufferedImage(textWidth, textHeight, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = mask.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setColor(java.awt.Color.WHITE);
        int y = 0;
        for (int i = 0; i < texts.size(); i++) {
            final Metrics m = metrics.get(i);
            g.setFont(m.font);
            final int lineW = m.width;
            final int x = Math.max(0, (textWidth - lineW) / 2);

            final java.awt.geom.AffineTransform old = g.getTransform();
            final int lineTop = y;
            y += m.height + (i + 1 < texts.size() ? LINE_GAP : 0);
            g.translate(x, lineTop + m.ascent);
            g.scale(SQUEEZE, 1.0D);
            g.drawString(texts.get(i), 0, 0);
            g.setTransform(old);
        }
        g.dispose();

        final int outW = Math.max(1, textWidth * DOT);
        final int outH = Math.max(1, textHeight * DOT);
        final NativeImage image = new NativeImage(NativeImage.Format.RGBA, outW, outH, true);
        try {
            final int r = (color >> 16) & 0xFF;
            final int gg = (color >> 8) & 0xFF;
            final int b = color & 0xFF;

            final int invisible = (b << 16) | (gg << 8) | r;
            for (int py = 0; py < outH; py++) {
                for (int px = 0; px < outW; px++) {
                    image.setColor(px, py, invisible);
                }
            }
            for (int py = 0; py < textHeight; py++) {
                for (int px = 0; px < textWidth; px++) {
                    if ((mask.getRGB(px, py) >>> 24) <= 96) {
                        continue;
                    }
                    for (int dy = 0; dy < DOT_FILL; dy++) {
                        for (int dx = 0; dx < DOT_FILL; dx++) {

                            image.setColor(px * DOT + dx, py * DOT + dy,
                                    (0xFF << 24) | (b << 16) | (gg << 8) | r);
                        }
                    }
                }
            }

            final Identifier id = idOf(text, color);
            final NativeImageBackedTexture texture = new LedTexture(image);
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            return new Entry(id, (float) outW / (float) outH, texture);
        } catch (final Throwable t) {
            image.close();
            throw t;
        }
    }

    private static final class LedTexture extends NativeImageBackedTexture {

        LedTexture(final NativeImage image) {
            super(image);
            try {
                final int w = image.getWidth();
                final int h = image.getHeight();
                final int min = Math.min(w, h);
                final int levels = min <= 1 ? 0 : 31 - Integer.numberOfLeadingZeros(min);
                if (levels <= 0) {
                    setFilter(true, false);
                    return;
                }
                TextureUtil.prepareImage(getGlId(), levels, w, h);
                upload();
                GlStateManager._bindTexture(getGlId());
                GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
                setFilter(true, true);
            } catch (final Throwable t) {
                LteLog.LOGGER.warn("[lte] led texture mipmap unavailable", t);
                try {
                    setFilter(true, false);
                } catch (final Throwable ignored) {

                }
            }
        }
    }
}
