
package dev.js.mtrheadlight.region.fuzhou;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class FuzhouLedTextures {

    private static final int DOT = 3;

    private static final int DOT_FILL = 2;

    private static final int LED_COLOR = 0x2FA34C;
    private static final int FONT_SIZE = 12;

    private static final int MAX_TEXT = 64;

    private static final long TTL_MS = 10_000L;

    private static final long SWEEP_INTERVAL_MS = 5_000L;

    private static final Map<String, Entry> ENTRIES = new HashMap<>();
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

    public static Entry get(final String rawText) {
        final String text = truncate(rawText);
        final Entry cached = ENTRIES.get(text);
        if (cached != null) {
            cached.lastUse = System.currentTimeMillis();
            return cached;
        }
        try {
            final Entry entry = build(text);
            ENTRIES.put(text, entry);
            sweep();
            return entry;
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] led texture unavailable", t);
            return null;
        }
    }

    public static void sweep() {
        final long now = System.currentTimeMillis();
        if (now - lastSweep < SWEEP_INTERVAL_MS) {
            return;
        }
        lastSweep = now;
        final Iterator<Map.Entry<String, Entry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            final Entry entry = it.next().getValue();
            if (now - entry.lastUse > TTL_MS) {
                it.remove();
                destroy(entry);
            }
        }
    }

    public static void clear() {
        for (final Entry entry : ENTRIES.values()) {
            destroy(entry);
        }
        ENTRIES.clear();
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

    private static Identifier idOf(final String text) {
        final StringBuilder slug = new StringBuilder();
        for (int i = 0; i < text.length() && slug.length() < 16; i++) {
            final char c = text.charAt(i);

            slug.append(c < 128 && Character.isLetterOrDigit(c)
                    ? Character.toLowerCase(c)
                    : '_');
        }
        return new Identifier("mtrlte", "led/" + slug + "_" + Integer.toHexString(text.hashCode()));
    }

    private static Entry build(final String text) {

        final Font font = new Font(Font.SANS_SERIF, Font.BOLD, FONT_SIZE);
        final BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D pg = probe.createGraphics();
        pg.setFont(font);
        final int textWidth = Math.max(1, pg.getFontMetrics().stringWidth(text));
        final int textHeight = Math.max(1, pg.getFontMetrics().getHeight());
        pg.dispose();

        final BufferedImage mask = new BufferedImage(textWidth, textHeight, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = mask.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        g.scale(0.72D, 1.0D);
        g.setFont(font);
        g.setColor(java.awt.Color.WHITE);
        g.drawString(text, 0, pg.getFontMetrics(font).getAscent());
        g.dispose();

        final int outW = textWidth * DOT;
        final int outH = textHeight * DOT;

        final NativeImage image = new NativeImage(NativeImage.Format.RGBA, outW, outH, true);
        try {
            final int r = (LED_COLOR >> 16) & 0xFF;
            final int gg = (LED_COLOR >> 8) & 0xFF;
            final int b = LED_COLOR & 0xFF;
            for (int y = 0; y < textHeight; y++) {
                for (int x = 0; x < textWidth; x++) {
                    if ((mask.getRGB(x, y) >>> 24) <= 96) {
                        continue;
                    }
                    for (int dy = 0; dy < DOT_FILL; dy++) {
                        for (int dx = 0; dx < DOT_FILL; dx++) {

                            image.setColor(x * DOT + dx, y * DOT + dy,
                                    (0xFF << 24) | (b << 16) | (gg << 8) | r);
                        }
                    }
                }
            }

            final Identifier id = idOf(text);
            final NativeImageBackedTexture texture = new NativeImageBackedTexture(image);

            MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            return new Entry(id, (float) outW / (float) outH, texture);
        } catch (final Throwable t) {

            image.close();
            throw t;
        }
    }
}
