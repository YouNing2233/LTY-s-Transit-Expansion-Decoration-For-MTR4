
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public final class PsdLcdTextures {

    private static final long TTL_MS = 30_000L;

    private static final Map<String, Entry> ENTRIES = new HashMap<>();

    private static boolean warned;

    private PsdLcdTextures() {
    }

    static final class Entry {
        Identifier id;
        NativeImageBackedTexture texture;
        int width;
        int height;
        String hash = "";
        BufferedImage last;

        int[] lastPixels;

        int lastPhasePx = Integer.MIN_VALUE;
        long lastUse;
    }

    private static final java.util.Map<String, Long> PAINT_AT = new java.util.HashMap<>();

    static boolean mayPaint(final String key, final long intervalMs) {
        final long now = System.currentTimeMillis();
        final Long last = PAINT_AT.get(key);
        if (last != null && now - last < intervalMs) {
            return false;
        }
        if (PAINT_AT.size() > 256) {
            PAINT_AT.clear();
        }
        PAINT_AT.put(key, now);
        return true;
    }

    static Entry acquire(final String key, final int width, final int height) {
        final long now = System.currentTimeMillis();
        final Entry existing = ENTRIES.get(key);
        if (existing != null && existing.width == width && existing.height == height
                && stillRegistered(existing)) {
            existing.lastUse = now;
            return existing;
        }
        if (existing != null) {
            release(key);
        }
        try {
            final NativeImage image = new NativeImage(NativeImage.Format.RGBA, width, height, true);
            final NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
            final Identifier id = MinecraftClient.getInstance().getTextureManager()
                    .registerDynamicTexture("psd_lcd_" + key.replaceAll("[^A-Za-z0-9_]", "_"), texture);
            final Entry entry = new Entry();
            entry.id = id;
            entry.texture = texture;
            entry.width = width;
            entry.height = height;
            entry.lastUse = now;
            ENTRIES.put(key, entry);
            return entry;
        } catch (final Throwable t) {
            if (!warned) {
                warned = true;
                LteLog.LOGGER.warn("[lte] psd lcd: cannot create dynamic texture", t);
            }
            return null;
        }
    }

    static void upload(final Entry entry, final BufferedImage image) {
        if (entry == null || image == null || entry.texture == null) {
            return;
        }
        final NativeImage target = entry.texture.getImage();
        if (target == null || target.getWidth() != image.getWidth()
                || target.getHeight() != image.getHeight()) {
            return;
        }
        final int w = image.getWidth();
        final int h = image.getHeight();
        final int[] pixels = image.getRGB(0, 0, w, h, null, 0, w);
        final int[] old = entry.lastPixels;

        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;
        if (old == null || old.length != pixels.length) {
            minX = 0;
            minY = 0;
            maxX = w - 1;
            maxY = h - 1;
        } else {
            for (int y = 0; y < h; y++) {
                final int row = y * w;
                for (int x = 0; x < w; x++) {
                    if (pixels[row + x] == old[row + x]) {
                        continue;
                    }
                    if (x < minX) {
                        minX = x;
                    }
                    if (x > maxX) {
                        maxX = x;
                    }
                    if (y < minY) {
                        minY = y;
                    }
                    maxY = y;
                }
            }
        }
        if (maxX >= minX) {
            for (int y = minY; y <= maxY; y++) {
                final int row = y * w;
                for (int x = minX; x <= maxX; x++) {
                    final int argb = pixels[row + x];

                    target.setColor(x, y, ((argb & 0xFF00FF00)) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
                }
            }
            entry.texture.upload();
        }
        entry.lastPixels = pixels;
        entry.last = image;
    }

    private static boolean stillRegistered(final Entry entry) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            return client != null && client.getTextureManager().getTexture(entry.id) == entry.texture;
        } catch (final Throwable ignored) {
            return false;
        }
    }

    static void invalidateTicker(final String key) {
        final Entry entry = ENTRIES.get(key + "|ticker");
        if (entry != null) {
            entry.lastPhasePx = Integer.MIN_VALUE;
        }
    }

    public static void sweep() {
        if (ENTRIES.isEmpty()) {
            return;
        }
        final long now = System.currentTimeMillis();
        final Iterator<Map.Entry<String, Entry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            final Entry entry = it.next().getValue();
            if (now - entry.lastUse > TTL_MS) {
                it.remove();
                destroy(entry);
            }
        }
    }

    private static void release(final String key) {
        final Entry entry = ENTRIES.remove(key);
        if (entry != null) {
            destroy(entry);
        }
    }

    private static void destroy(final Entry entry) {
        try {
            if (entry.id != null && MinecraftClient.getInstance() != null) {
                MinecraftClient.getInstance().getTextureManager().destroyTexture(entry.id);
            }
        } catch (final Throwable ignored) {

        }
    }

    public static void clear() {
        for (final Entry entry : ENTRIES.values()) {
            destroy(entry);
        }
        ENTRIES.clear();
    }
}
