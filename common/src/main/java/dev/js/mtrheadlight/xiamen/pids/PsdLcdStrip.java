
package dev.js.mtrheadlight.xiamen.pids;

import java.util.ArrayList;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.decor.DecorConfig;
import dev.js.mtrheadlight.xiamen.XiamenRouteStyle;
import mtr.client.ClientData;
import mtr.data.Route;

public final class PsdLcdStrip {

    private static final int WHITE = 0xFFFFFFFF;

    private static boolean warned;

    private static long cachedPlatform = Long.MIN_VALUE;

    private static int[] cachedColors;

    private static long cachedAt;

    private static final long CACHE_MS = 500L;

    private PsdLcdStrip() {
    }

    public static int[] colors(final long platformId) {
        final long now = System.currentTimeMillis();
        final int[] cached = cachedColors;
        if (cached != null && cachedPlatform == platformId && now - cachedAt < CACHE_MS) {
            return cached;
        }
        final int[] out = compute(platformId);
        cachedPlatform = platformId;
        cachedColors = out;
        cachedAt = now;
        return out;
    }

    private static int[] compute(final long platformId) {
        final List<Integer> colors = resolve(platformId);
        if (!colors.isEmpty()) {
            final int[] out = new int[colors.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = colors.get(i).intValue();
            }
            return out;
        }
        if (!warned) {
            warned = true;
            LteLog.LOGGER.warn("[lte] psd lcd: no route colour for platform {} "
                    + "(no route contains it / MTR data not synced yet) — drawing the line strip white",
                    Long.valueOf(platformId));
        }
        return new int[]{WHITE};
    }

    private static List<Integer> resolve(final long platformId) {
        final List<Integer> primary = new ArrayList<>();
        final List<Integer> terminating = new ArrayList<>();
        if (platformId == 0L) {
            return primary;
        }
        try {
            final List<Route> routes = new ArrayList<>();
            for (final Route route : ClientData.ROUTES) {
                if (route != null && !route.isHidden && route.containsPlatformId(platformId)) {
                    routes.add(route);
                }
            }

            routes.sort((a, b) -> {
                final int ca = a.color & 0xFFFFFF;
                final int cb = b.color & 0xFFFFFF;
                if (ca != cb) {
                    return Integer.compare(ca, cb);
                }
                final String na = a.name == null ? "" : a.name;
                final String nb = b.name == null ? "" : b.name;
                return na.compareTo(nb);
            });
            for (final Route route : routes) {
                final int rgb = rgbOf(route);
                if (rgb == 0) {
                    continue;
                }
                final int index = route.getPlatformIdIndex(platformId);
                final boolean terminatesHere = index < 0
                        || index >= route.platformIds.size() - 1;
                final List<Integer> target = terminatesHere ? terminating : primary;
                if (!target.contains(Integer.valueOf(rgb))) {
                    target.add(Integer.valueOf(rgb));
                }
            }
            if (primary.isEmpty()) {
                primary.addAll(terminating);
            }
        } catch (final Throwable t) {

            LteLog.LOGGER.debug("[lte] psd lcd: could not resolve the line colours", t);
        }
        return primary;
    }

    private static int rgbOf(final Route route) {
        final int rgb;
        try {
            rgb = XiamenRouteStyle.lineColor(DecorConfig.get(), route, route.name) & 0xFFFFFF;
        } catch (final Throwable t) {
            return (route.color & 0xFFFFFF) == 0 ? 0 : 0xFF000000 | (route.color & 0xFFFFFF);
        }

        return 0xFF000000 | rgb;
    }

}
