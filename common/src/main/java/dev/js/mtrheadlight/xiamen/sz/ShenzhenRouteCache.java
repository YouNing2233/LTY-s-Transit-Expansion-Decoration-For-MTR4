
package dev.js.mtrheadlight.xiamen.sz;

import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.ShenzhenDirectionArrow;
import dev.js.mtrheadlight.xiamen.ShenzhenDirectionPanel;
import dev.js.mtrheadlight.xiamen.ShenzhenRouteMap;
import dev.js.mtrheadlight.xiamen.XiamenDirectionArrow;
import dev.architectury.event.events.client.ClientLifecycleEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.resource.ResourceReloader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;

public final class ShenzhenRouteCache {

    private static final String NAMESPACE = "mtrlte";

    private static final String BRAND_SHENZHEN = "sz";

    private static final String BRAND_XIAMEN = "xm";

    private static final char KIND_TOP = 't';

    private static final char KIND_GLASS = 'g';

    private static final char KIND_DIRECTION = 'd';

    private static final char KIND_NAME = 'n';

    private static final Map<String, Entry> ENTRIES = new ConcurrentHashMap<>();

    private static volatile boolean warned;

    private static boolean eventsRegistered;

    private ShenzhenRouteCache() {
    }

    @FunctionalInterface
    private interface Painter {
        BufferedImage paint(ShenzhenRouteData data, int direction, float aspectRatio, boolean transparent);
    }

    private static final class Entry {
        final Identifier id;
        final NativeImageBackedTexture texture;

        Entry(final Identifier id, final NativeImageBackedTexture texture) {
            this.id = id;
            this.texture = texture;
        }
    }

    public static Identifier stationPanel(final long platformId, final int direction, final float aspectRatio,
                                          final boolean transparent) {
        return get(BRAND_SHENZHEN, KIND_TOP, platformId, direction, aspectRatio, transparent,
                (data, dir, aspect, clear) -> ShenzhenDirectionPanel.paint(
                        data.currentCjk, data.currentEn,
                        data.prevCjk, data.prevEn,
                        data.nextCjk, data.nextEn,
                        data.lineRgb, dir, aspect, clear));
    }

    public static Identifier routeMap(final long platformId, final int direction, final float aspectRatio,
                                      final boolean transparent) {
        return get(BRAND_SHENZHEN, KIND_GLASS, platformId, direction, aspectRatio, transparent,
                (data, dir, aspect, clear) -> ShenzhenRouteMap.paint(
                        data.names, data.namesEn, data.currentIndex,
                        data.lineRgb, data.interchanges, dir, aspect, clear));
    }

    public static Identifier directionArrow(final long platformId, final int direction,
                                            final float aspectRatio, final boolean transparent) {
        return get(BRAND_SHENZHEN, KIND_DIRECTION, platformId, direction, aspectRatio, transparent,
                (data, dir, aspect, clear) -> ShenzhenDirectionArrow.paint(
                        data.terminalCjk, data.terminalEn, data.lineRgb, data.lineNumber,
                        dir, aspect, clear));
    }

    public static Identifier xiamenDirectionArrow(final long platformId, final int direction,
                                                  final float aspectRatio, final boolean transparent) {
        return get(BRAND_XIAMEN, KIND_DIRECTION, platformId, direction, aspectRatio, transparent,
                (data, dir, aspect, clear) -> XiamenDirectionArrow.paint(
                        data.terminalCjk, data.terminalEn, data.nextCjk, data.nextEn,
                        data.lineRgb, dir, aspect, clear));
    }

    public static Identifier xiamenStationPanel(final long platformId, final int direction,
                                                final float aspectRatio, final boolean transparent) {
        return get(BRAND_XIAMEN, KIND_TOP, platformId, direction, aspectRatio, transparent,
                (data, dir, aspect, clear) -> dev.js.mtrheadlight.xiamen.XiamenDirectionPanel.paint(
                        data.currentCjk, data.currentEn, aspect));
    }

    public static Identifier xiamenStationName(final long platformId, final float aspectRatio,
                                               final boolean transparent) {
        return get(BRAND_XIAMEN, KIND_NAME, platformId, 0, aspectRatio, transparent, false,
                (data, dir, aspect, clear) -> {
                    final org.mtr.core.data.Station station =
                            dev.js.mtrheadlight.bind.Mtr4Client.stationOfPlatform(platformId);
                    if (station == null) {
                        return null;
                    }
                    final String name = station.getName();
                    if (name == null || name.isEmpty()) {
                        return null;
                    }
                    return dev.js.mtrheadlight.xiamen.XiamenDirectionPanel.paint(
                            dev.js.mtrheadlight.xiamen.XiamenStripPainter.cjkPart(name),
                            dev.js.mtrheadlight.xiamen.XiamenStripPainter.enPart(name), aspect);
                });
    }

    private static Identifier get(final String brand, final char kind, final long platformId,
                                  final int direction, final float aspectRatio, final boolean transparent,
                                  final Painter painter) {
        return get(brand, kind, platformId, direction, aspectRatio, transparent, true, painter);
    }

    private static Identifier get(final String brand, final char kind, final long platformId,
                                  final int direction, final float aspectRatio, final boolean transparent,
                                  final boolean needsRouteData, final Painter painter) {
        if (platformId == 0L || !(aspectRatio > 0.05f)) {
            return null;
        }
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || !client.isOnThread()) {

            return null;
        }
        final int dir = direction & 0x3;
        final int aspectBits = Float.floatToIntBits(aspectRatio);
        final String key = brand + "|" + kind + "|" + (transparent ? "tr" : "op") + "|" + platformId + "|"
                + dir + "|" + Integer.toHexString(aspectBits);

        final Entry existing = ENTRIES.get(key);
        if (existing != null) {
            if (stillRegistered(client, existing)) {
                return existing.id;
            }

            ENTRIES.remove(key);
            destroy(client, existing);
        }

        try {
            final ShenzhenRouteData data = needsRouteData ? ShenzhenRouteData.load(platformId) : null;
            if (needsRouteData && data == null) {
                return null;
            }
            if (needsRouteData && kind != KIND_TOP && !data.hasRoute()) {
                return null;
            }
            final BufferedImage image = painter.paint(data, dir, aspectRatio, transparent);
            if (image == null) {
                return null;
            }
            final Identifier id = idOf(brand, kind, platformId, dir, aspectBits, transparent);
            final NativeImageBackedTexture texture = new NativeImageBackedTexture(toNativeImage(image));
            client.getTextureManager().registerTexture(id, texture);
            ENTRIES.put(key, new Entry(id, texture));
            return id;
        } catch (final Throwable t) {

            if (!warned) {
                warned = true;
                LteLog.LOGGER.warn("[lte] sz route cache: cannot build the panel texture", t);
            }
            return null;
        }
    }

    private static Identifier idOf(final String brand, final char kind, final long platformId,
                                   final int direction, final int aspectBits, final boolean transparent) {
        final String path = "dynamic/" + brand + "_" + kind + (transparent ? "t" : "w") + direction
                + "_" + Long.toString(platformId, 36)
                + "_" + Integer.toHexString(aspectBits);
        return new Identifier(NAMESPACE, path);
    }

    private static boolean stillRegistered(final MinecraftClient client, final Entry entry) {
        try {
            return client.getTextureManager().getTexture(entry.id) == entry.texture;
        } catch (final Throwable ignored) {
            return false;
        }
    }

    public static void clear() {
        final MinecraftClient client = MinecraftClient.getInstance();
        for (final Entry entry : ENTRIES.values()) {
            destroy(client, entry);
        }
        ENTRIES.clear();
    }

    private static void destroy(final MinecraftClient client, final Entry entry) {
        try {
            if (client != null && entry.id != null) {
                client.getTextureManager().destroyTexture(entry.id);
            }
        } catch (final Throwable ignored) {

        }
    }

    public static synchronized void registerClientEvents() {
        if (eventsRegistered) {
            return;
        }
        eventsRegistered = true;
        try {
            ClientLifecycleEvent.CLIENT_STOPPING.register(client -> clear());
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] sz route cache: could not hook client stopping", t);
        }
        try {
            ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(client -> clear());
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] sz route cache: could not hook disconnect", t);
        }
        try {
            ReloadListenerRegistry.register(ResourceType.CLIENT_RESOURCES, new CacheReloadListener(),
                    new Identifier(NAMESPACE, "sz_route_cache"));
        } catch (final Throwable t) {

            LteLog.LOGGER.warn("[lte] sz route cache: reload listener unavailable", t);
        }
    }

    private static final class CacheReloadListener implements ResourceReloader {

        @Override
        public CompletableFuture<Void> reload(final ResourceReloader.Synchronizer synchronizer,
                                              final ResourceManager manager, final Profiler prepareProfiler,
                                              final Profiler applyProfiler, final Executor prepareExecutor,
                                              final Executor applyExecutor) {
            try {
                clear();
            } catch (final Throwable t) {
                LteLog.LOGGER.warn("[lte] sz route cache: could not clear on reload", t);
            }
            final CompletableFuture<Void> prepared = CompletableFuture.completedFuture(null);
            return synchronizer.whenPrepared(prepared).thenCompose(future -> future);
        }
    }

    private static NativeImage toNativeImage(final BufferedImage image) {
        final int w = image.getWidth();
        final int h = image.getHeight();
        final int[] argb = image.getRGB(0, 0, w, h, null, 0, w);
        final NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        for (int y = 0; y < h; y++) {
            final int row = y * w;
            for (int x = 0; x < w; x++) {
                final int color = argb[row + x];
                final int a = (color >>> 24) & 0xFF;
                final int quantized = a < 64 ? 0 : 0xFF000000 | (color & 0xFFFFFF);

                nativeImage.setColor(x, y, ((quantized & 0xFF00FF00))
                        | ((quantized & 0x00FF0000) >>> 16)
                        | ((quantized & 0x000000FF) << 16));
            }
        }
        return nativeImage;
    }
}
