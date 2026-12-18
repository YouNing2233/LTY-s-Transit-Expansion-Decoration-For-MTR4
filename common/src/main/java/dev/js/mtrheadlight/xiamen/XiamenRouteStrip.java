
package dev.js.mtrheadlight.xiamen;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;

import dev.js.mtrheadlight.decor.DecorConfig;
import dev.js.mtrheadlight.LteLog;
import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.data.Route;
import net.minecraft.client.texture.NativeImage;

public final class XiamenRouteStrip {

    private XiamenRouteStrip() {
    }

    private static String modelName(final java.util.List<ClientCache.PlatformRouteDetails.StationDetails> stations,
                                    final int index) {
        final ClientCache.PlatformRouteDetails.StationDetails station = stations.get(index);
        return XiamenStripPainter.cjkPart(station == null ? "" : station.stationName);
    }

    private static String modelNameEn(final java.util.List<ClientCache.PlatformRouteDetails.StationDetails> stations,
                                      final int index) {
        final ClientCache.PlatformRouteDetails.StationDetails station = stations.get(index);
        return XiamenStripPainter.enPart(station == null ? "" : station.stationName);
    }

    public static NativeImage paint(final long platformId, final boolean vertical, final boolean flip,
                                    final float aspectRatio) {

        return paint(platformId, vertical, flip, aspectRatio, false);
    }

    public static NativeImage paint(final long platformId, final boolean vertical, final boolean flip,
                                    final float aspectRatio, final boolean transparentWhite) {
        try {

            if (!XiamenRouteScope.active()) {
                return null;
            }
            final DecorConfig cfg = DecorConfig.get();
            if (cfg == null || !cfg.xiamenRouteStrip || vertical || !(aspectRatio > 0.05f)) {
                return null;
            }
            final List<ClientCache.PlatformRouteDetails> all =
                    ClientData.DATA_CACHE.requestPlatformIdToRoutes(platformId);
            final ClientCache.PlatformRouteDetails details = primaryDetails(all);
            if (details == null) {
                return null;
            }
            final List<ClientCache.PlatformRouteDetails.StationDetails> stations = details.stationDetails;
            final int count = stations == null ? 0 : stations.size();
            if (count < 2) {
                return null;
            }
            final Route route = XiamenRouteStyle.findRoute(platformId, details.routeName);
            final int lineRgb = XiamenRouteStyle.lineColor(cfg, route, details.routeName);

            final XiamenStripPainter.Model model = new XiamenStripPainter.Model();
            model.names = new String[count];
            model.namesEn = new String[count];
            for (int i = 0; i < count; i++) {
                final ClientCache.PlatformRouteDetails.StationDetails station = stations.get(i);
                final String raw = station == null ? "" : station.stationName;
                model.names[i] = XiamenStripPainter.cjkPart(raw);
                model.namesEn[i] = XiamenStripPainter.enPart(raw);
            }
            model.currentIndex = details.currentStationIndex;
            model.lineRgb = lineRgb;
            model.lineNumber = XiamenRouteStyle.lineNumber(route, details.routeName);

            final int direction = XiamenRouteScope.arrowDirection();
            model.direction = direction != 0 ? direction : (flip ? 2 : 0);
            model.namesBelow = cfg.routeStripNamesBelow;
            model.aspectRatio = aspectRatio;

            model.transparent = transparentWhite;
            model.interchanges = interchanges(cfg, all, stations, details.routeName, route);

            if ("shenzhen".equals(XiamenRouteScope.brand())
                    && !"top".equals(XiamenRouteScope.kind())) {
                final BufferedImage szImage = ShenzhenRouteMap.paint(model.names, model.namesEn,
                        model.currentIndex, model.lineRgb, model.interchanges, model.direction,
                        model.aspectRatio);
                if (szImage != null) {
                    return toNativeImage(szImage);
                }
            }

            final BufferedImage image = XiamenStripPainter.paint(model);
            if (image == null) {
                return null;
            }
            return toNativeImage(image);
        } catch (Throwable t) {

            LteLog.LOGGER.warn("[lte] route strip: fell back to MTR's route map", t);
            return null;
        }
    }

    private static ClientCache.PlatformRouteDetails primaryDetails(
            final List<ClientCache.PlatformRouteDetails> all) {
        if (all == null || all.isEmpty()) {
            return null;
        }
        for (final ClientCache.PlatformRouteDetails details : all) {
            if (details == null) {
                continue;
            }

            if (details.circularState != Route.CircularState.NONE) {
                continue;
            }
            if (details.stationDetails != null && details.stationDetails.size() >= 2) {
                return details;
            }
        }
        return null;
    }

    private static XiamenStripPainter.Interchange[] interchanges(
            final DecorConfig cfg,
            final List<ClientCache.PlatformRouteDetails> allDetails,
            final List<ClientCache.PlatformRouteDetails.StationDetails> stations,
            final String routeName,
            final Route route) {

        final Set<Integer> ownColors = new java.util.HashSet<>();
        final Set<String> ownNames = new java.util.HashSet<>();
        if (allDetails != null) {
            for (final ClientCache.PlatformRouteDetails details : allDetails) {
                if (details == null) {
                    continue;
                }
                ownColors.add(Integer.valueOf(details.routeColor & 0xFFFFFF));
                ownNames.add(XiamenRouteStyle.shortName(details.routeName));
            }
        }

        ownColors.add(Integer.valueOf(XiamenRouteStyle.lineColor(cfg, route, routeName) & 0xFFFFFF));
        ownNames.add(XiamenRouteStyle.shortName(routeName));

        final java.util.List<XiamenStripPainter.Interchange> found = new java.util.ArrayList<>();
        for (int i = 0; i < stations.size(); i++) {
            final ClientCache.PlatformRouteDetails.StationDetails station = stations.get(i);

            java.util.List<ClientCache.ColorNameTuple> tuples = stationInterchangeTuples(route, i,
                    station == null ? null : station.stationName, ownColors, ownNames);

            if (tuples.isEmpty() && station != null) {
                tuples = foreignTuples(station.interchangeRoutes, ownColors, ownNames);
            }

            for (final ClientCache.ColorNameTuple tuple : tuples) {
                final Route swapRoute = XiamenRouteStyle.findRouteByName(tuple.name);
                final Integer override = XiamenRouteStyle.overrideColor(cfg, swapRoute, tuple.name);
                final int rgb;
                if (override != null) {
                    rgb = override.intValue();
                } else if ((tuple.color & 0xFFFFFF) != 0) {
                    rgb = tuple.color & 0xFFFFFF;
                } else {
                    rgb = XiamenRouteStyle.lineColor(cfg, swapRoute, tuple.name);
                }

                found.add(XiamenStripPainter.Interchange.ofLine(i, rgb,
                        XiamenRouteStyle.lineNumber(swapRoute, tuple.name), tuple.name));
            }
        }
        return found.isEmpty() ? null : found.toArray(new XiamenStripPainter.Interchange[0]);
    }

    private static java.util.List<ClientCache.ColorNameTuple> stationInterchangeTuples(
            final Route route, final int index, final String expectedStationName,
            final Set<Integer> ownColors, final Set<String> ownNames) {
        if (route == null || route.platformIds == null || index < 0 || index >= route.platformIds.size()) {
            return java.util.Collections.emptyList();
        }
        final long platformId = route.platformIds.get(index).platformId;
        final mtr.data.Station station =
                ClientData.DATA_CACHE.platformIdToStation.get(Long.valueOf(platformId));
        if (station == null) {
            return java.util.Collections.emptyList();
        }
        if (expectedStationName != null && !expectedStationName.isEmpty()
                && !XiamenStripPainter.cjkPart(expectedStationName).equals(XiamenStripPainter.cjkPart(station.name))) {
            return java.util.Collections.emptyList();
        }
        final java.util.Map<Integer, ClientCache.ColorNameTuple> all =
                ClientData.DATA_CACHE.stationIdToRoutes.get(Long.valueOf(station.id));
        return all == null ? java.util.Collections.<ClientCache.ColorNameTuple>emptyList()
                : foreignTuples(all.values(), ownColors, ownNames);
    }

    private static java.util.List<ClientCache.ColorNameTuple> foreignTuples(
            final java.util.Collection<ClientCache.ColorNameTuple> tuples,
            final Set<Integer> ownColors, final Set<String> ownNames) {
        if (tuples == null || tuples.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        final java.util.List<ClientCache.ColorNameTuple> found = new java.util.ArrayList<>();
        for (final ClientCache.ColorNameTuple tuple : tuples) {
            if (tuple == null || tuple.name == null || tuple.name.isEmpty()) {
                continue;
            }
            if (ownColors.contains(Integer.valueOf(tuple.color & 0xFFFFFF))
                    || ownNames.contains(XiamenRouteStyle.shortName(tuple.name))) {
                continue;
            }

            boolean dup = false;
            for (final ClientCache.ColorNameTuple kept : found) {
                if ((kept.color & 0xFFFFFF) == (tuple.color & 0xFFFFFF)
                        && XiamenRouteStyle.shortName(kept.name)
                        .equals(XiamenRouteStyle.shortName(tuple.name))) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                found.add(tuple);
            }
        }
        found.sort((a, b) -> Integer.compare(a.color & 0xFFFFFF, b.color & 0xFFFFFF));
        return found;
    }

    public static NativeImage colorStrip(final long platformId) {
        try {

            if (!XiamenRouteScope.active()) {
                return null;
            }
            final DecorConfig cfg = DecorConfig.get();
            if (cfg == null || cfg.lineColors == null || cfg.lineColors.isEmpty()) {
                return null;
            }
            final List<ClientCache.PlatformRouteDetails> all = ClientData.DATA_CACHE.requestPlatformIdToRoutes(platformId);
            if (all == null || all.isEmpty()) {
                return null;
            }
            boolean overridden = false;
            for (final ClientCache.PlatformRouteDetails details : all) {
                if (details == null) {
                    continue;
                }
                final Route route = XiamenRouteStyle.findRoute(platformId, details.routeName);
                if (XiamenRouteStyle.overrideColor(cfg, route, details.routeName) != null) {
                    overridden = true;
                    break;
                }
            }
            if (!overridden) {
                return null;
            }
            final NativeImage image = new NativeImage(NativeImage.Format.RGBA, 1, all.size(), false);
            int row = 0;
            for (final ClientCache.PlatformRouteDetails details : all) {
                if (details == null) {
                    continue;
                }
                final Route route = XiamenRouteStyle.findRoute(platformId, details.routeName);
                image.setColor(0, row++, abgr(0xFF000000 | XiamenRouteStyle.lineColor(cfg, route, details.routeName)));
            }
            return image;
        } catch (Throwable t) {
            return null;
        }
    }

    public static NativeImage directionArrow(final long platformId, final boolean hasLeft, final boolean hasRight,
                                             final boolean showToString, final float aspectRatio) {
        try {
            if (!XiamenRouteScope.active()) {
                return null;
            }
            final DecorConfig cfg = DecorConfig.get();
            if (cfg == null || !cfg.xiamenRouteStrip || !(aspectRatio > 0.05f)) {
                return null;
            }
            final List<ClientCache.PlatformRouteDetails> all =
                    ClientData.DATA_CACHE.requestPlatformIdToRoutes(platformId);
            if (all == null || all.isEmpty()) {
                return null;
            }
            final StringBuilder cjk = new StringBuilder();
            final StringBuilder en = new StringBuilder();
            for (final ClientCache.PlatformRouteDetails details : all) {
                if (details == null || details.stationDetails == null || details.stationDetails.isEmpty()) {
                    continue;
                }
                final int index = Math.max(0, Math.min(details.stationDetails.size() - 1,
                        details.currentStationIndex));
                final ClientCache.PlatformRouteDetails.StationDetails station = details.stationDetails.get(index);
                final String rawName = station == null ? "" : station.stationName;
                if (rawName == null || rawName.trim().isEmpty()) {
                    continue;
                }
                final String cjkName = XiamenStripPainter.cjkPart(rawName);
                final String enName = XiamenStripPainter.enPart(rawName);
                if (!cjkName.isEmpty() && cjk.indexOf(cjkName) < 0) {
                    if (cjk.length() > 0) {
                        cjk.append('／');
                    }
                    cjk.append(cjkName);
                }
                if (!enName.isEmpty() && en.indexOf(enName) < 0) {
                    if (en.length() > 0) {
                        en.append(" / ");
                    }
                    en.append(enName);
                }
            }
            if (cjk.length() == 0 && en.length() == 0) {
                return null;
            }

            if ("shenzhen".equals(XiamenRouteScope.brand())) {
                final ClientCache.PlatformRouteDetails primary = all.get(0);
                if (primary != null) {
                    final java.util.List<ClientCache.PlatformRouteDetails.StationDetails> stations =
                            primary.stationDetails;
                    final int idx = Math.max(0, Math.min(stations.size() - 1,
                            primary.currentStationIndex));
                    String prevCjk = "";
                    String prevEn = "";
                    String nextCjk = "";
                    String nextEn = "";
                    if (idx - 1 >= 0) {
                        final String n = stations.get(idx - 1).stationName;
                        prevCjk = XiamenStripPainter.cjkPart(n);
                        prevEn = XiamenStripPainter.enPart(n);
                    }
                    if (idx + 1 < stations.size()) {
                        final String n = stations.get(idx + 1).stationName;
                        nextCjk = XiamenStripPainter.cjkPart(n);
                        nextEn = XiamenStripPainter.enPart(n);
                    }

                    int szDir = XiamenRouteScope.arrowDirection();
                    if (szDir == 0) {
                        szDir = hasLeft && hasRight ? 3 : hasRight ? 2 : hasLeft ? 1 : 0;
                    }
                    final java.awt.image.BufferedImage sz = ShenzhenDirectionPanel.paint(
                            cjk.toString(), en.toString(), prevCjk, prevEn, nextCjk, nextEn,
                            primary.routeColor, szDir, aspectRatio);
                    if (sz != null) {
                        return toNativeImage(sz);
                    }
                }
            }

            final java.awt.image.BufferedImage image = XiamenDirectionPanel.paint(
                    cjk.toString(), en.toString(), aspectRatio, hasLeft, hasRight);
            if (image == null) {
                return null;
            }
            return toNativeImage(image);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] direction panel: fell back to MTR's direction arrow", t);
            return null;
        }
    }

    private static int abgr(final int argb) {
        return (argb & 0xFF00FF00)
                | ((argb & 0x00FF0000) >>> 16)
                | ((argb & 0x000000FF) << 16);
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
                nativeImage.setColor(x, y, abgr(quantized));
            }
        }
        return nativeImage;
    }

}
