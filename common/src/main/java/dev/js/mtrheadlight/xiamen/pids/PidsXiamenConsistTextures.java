
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

import javax.imageio.ImageIO;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

public final class PidsXiamenConsistTextures {

    private static final long TTL_MS = 30_000L;

    private static final Map<String, Entry> ENTRIES = new HashMap<>();

    private static int generation;

    private static BufferedImage band;
    private static BufferedImage card;
    private static BufferedImage flake;

    private static boolean warned;

    private PidsXiamenConsistTextures() {
    }

    private static final class Entry {
        Identifier id;
        NativeImageBackedTexture texture;
        long hash = Long.MIN_VALUE;
        long lastUse;
    }

    static Identifier texture(final int cars) {
        final int n = Math.max(0, Math.min(PidsXiamenConsist.MAX_CARS, cars));
        final BufferedImage bandImage = n > 0 ? asset(BAND_ID) : null;
        final BufferedImage cardImage = n > 0 ? asset(CARD_ID) : null;
        final BufferedImage flakeImage = n > 0 ? asset(FLAKE_ID) : null;
        if (n > 0 && (bandImage == null || cardImage == null || flakeImage == null)) {
            return null;
        }

        final String key = "consist|" + generation + "|" + n;
        final long hash = PidsXiamenConsist.hash(n, bandImage, cardImage, flakeImage);
        Entry entry = ENTRIES.get(key);
        if (entry != null && stillRegistered(entry) && entry.hash == hash) {
            entry.lastUse = System.currentTimeMillis();
            return entry.id;
        }
        if (entry != null) {
            release(key);
        }
        try {
            final int w = PidsXiamenConsist.overlayWidth();
            final int h = PidsXiamenConsist.overlayHeight();
            final BufferedImage image = PidsXiamenConsist.paint(bandImage, cardImage, flakeImage, n);
            if (image == null) {
                return null;
            }
            final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, w, h, true);
            final NativeImageBackedTexture texture = new NativeImageBackedTexture(nativeImage);

            texture.setFilter(false, false);
            final Identifier id = MinecraftClient.getInstance().getTextureManager()
                    .registerDynamicTexture("pids_consist_" + generation + "_" + n, texture);

            final Entry created = new Entry();
            created.id = id;
            created.texture = texture;
            created.hash = hash;
            created.lastUse = System.currentTimeMillis();
            upload(created, image);
            ENTRIES.put(key, created);
            return id;
        } catch (final Throwable t) {
            if (!warned) {
                warned = true;
                LteLog.LOGGER.warn("[lte] xiamen pids consist: cannot build the overlay texture", t);
            }
            return null;
        }
    }

    private static void upload(final Entry entry, final BufferedImage image) {
        final NativeImage target = entry.texture.getImage();
        if (target == null || target.getWidth() != image.getWidth()
                || target.getHeight() != image.getHeight()) {
            return;
        }
        final int w = image.getWidth();
        final int h = image.getHeight();
        final int[] pixels = image.getRGB(0, 0, w, h, null, 0, w);
        for (int y = 0; y < h; y++) {
            final int row = y * w;
            for (int x = 0; x < w; x++) {
                final int argb = pixels[row + x];

                target.setColor(x, y, ((argb & 0xFF00FF00)) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
            }
        }
        entry.texture.upload();
    }

    private static final Identifier BAND_ID =
            new Identifier("mtrlte", "textures/gui/pids/consist_band.png");
    private static final Identifier CARD_ID =
            new Identifier("mtrlte", "textures/gui/pids/consist_card.png");
    private static final Identifier FLAKE_ID =
            new Identifier("mtrlte", "textures/gui/pids/consist_flake.png");

    private static BufferedImage asset(final Identifier id) {
        if (id == BAND_ID) {
            if (band == null) {
                band = read(id);
            }
            return band;
        }
        if (id == CARD_ID) {
            if (card == null) {
                card = read(id);
            }
            return card;
        }
        if (flake == null) {
            flake = read(id);
        }
        return flake;
    }

    private static BufferedImage read(final Identifier id) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            final ResourceManager manager = client == null ? null : client.getResourceManager();
            if (manager == null) {
                return null;
            }
            final Optional<Resource> resource = manager.getResource(id);
            if (resource.isEmpty()) {
                return null;
            }
            try (InputStream in = resource.get().getInputStream()) {
                return ImageIO.read(in);
            }
        } catch (final Throwable t) {
            if (!warned) {
                warned = true;
                LteLog.LOGGER.warn("[lte] xiamen pids consist: cannot read {}", id, t);
            }
            return null;
        }
    }

    private static boolean stillRegistered(final Entry entry) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            return client != null && client.getTextureManager().getTexture(entry.id) == entry.texture;
        } catch (final Throwable ignored) {
            return false;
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

    public static void clear() {
        invalidate();
    }

    static void invalidate() {
        band = null;
        card = null;
        flake = null;
        generation++;
        for (final Entry entry : ENTRIES.values()) {
            destroy(entry);
        }
        ENTRIES.clear();
    }

    private static void release(final String key) {
        final Entry entry = ENTRIES.remove(key);
        if (entry != null) {
            destroy(entry);
        }
    }

    private static void destroy(final Entry entry) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (entry.id != null && client != null) {
                client.getTextureManager().destroyTexture(entry.id);
            }
        } catch (final Throwable ignored) {

        }
    }
}
