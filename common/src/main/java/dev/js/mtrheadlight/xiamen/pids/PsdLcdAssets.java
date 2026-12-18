
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;

final class PsdLcdAssets {

    private static final String DIR = "textures/gui/psd_lcd/";

    private static PsdLcdPainter.Assets cached;

    private PsdLcdAssets() {
    }

    static PsdLcdPainter.Assets get() {
        final PsdLcdPainter.Assets local = cached;
        if (local != null) {
            return local;
        }
        final PsdLcdPainter.Assets loaded = new PsdLcdPainter.Assets();
        loaded.logo = image("xiamen_logo.png");
        loaded.nose = image("train_nose.png");
        loaded.carEnd = image("car_end.png");
        loaded.carMiddle = image("car_middle.png");

        loaded.cjk = PsdLcdTypeface.cjk();
        loaded.latin = PsdLcdTypeface.latin();
        loaded.digits = PsdLcdTypeface.digits();
        cached = loaded;
        LteLog.LOGGER.info("[lte] psd lcd: cjk={} latin={} digits={} logo={}x{}", PsdLcdTypeface.name(loaded.cjk),
                PsdLcdTypeface.name(loaded.latin), PsdLcdTypeface.name(loaded.digits),
                loaded.logo == null ? "?" : String.valueOf(loaded.logo.getWidth()),
                loaded.logo == null ? "?" : String.valueOf(loaded.logo.getHeight()));
        return loaded;
    }

    private static BufferedImage image(final String name) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) {
                return null;
            }
            final Identifier id = new Identifier(PsdLcdObjects.NAMESPACE, DIR + name);
            return load(id);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psd lcd: cannot load texture {}", name, t);
            return null;
        }
    }

    private static final java.util.Map<String, BufferedImage> AD_CACHE_MAP =
            new java.util.LinkedHashMap<String, BufferedImage>(8, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(final java.util.Map.Entry<String, BufferedImage> eldest) {
                    return size() > 8;
                }
            };

    static BufferedImage ad(final Identifier id) {
        if (id == null) {
            return null;
        }
        final String key = id.toString();
        synchronized (AD_CACHE_MAP) {
            if (AD_CACHE_MAP.containsKey(key)) {
                return AD_CACHE_MAP.get(key);
            }
            final BufferedImage loaded = load(id);
            AD_CACHE_MAP.put(key, loaded);
            return loaded;
        }
    }

    static void invalidateAds() {
        synchronized (AD_CACHE_MAP) {
            AD_CACHE_MAP.clear();
        }
    }

    private static BufferedImage load(final Identifier id) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) {
                return null;
            }
            final var resource = client.getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                LteLog.LOGGER.debug("[lte] psd lcd: ad image missing {}", id);
                return null;
            }
            try (InputStream in = resource.get().getInputStream()) {
                return ImageIO.read(in);
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psd lcd: cannot load ad image {}", id, t);
            return null;
        }
    }
}
