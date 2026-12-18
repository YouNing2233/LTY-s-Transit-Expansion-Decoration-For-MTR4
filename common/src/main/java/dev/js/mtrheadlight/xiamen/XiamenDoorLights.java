
package dev.js.mtrheadlight.xiamen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.js.mtrheadlight.decor.DecorConfig;
import mtr.client.ClientCache;
import mtr.client.ClientData;
import mtr.data.RailwayData;
import mtr.data.Route;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;

public final class XiamenDoorLights {

    private static final Map<Long, String> LINE_BY_POS = new HashMap<>();
    private static long lastRefresh;

    private XiamenDoorLights() {
    }

    public static String colorFor(final Block block, final BlockPos pos) {
        try {
            final XiamenLine line = XiamenObjects.lineOf(block);
            final DecorConfig cfg = DecorConfig.get();
            if (cfg == null) {
                return line.doorLight();
            }

            final String byLine = lookup(cfg.doorLightByLine, line.number);
            if (byLine != null) {
                return DecorConfig.normalizeDoorLightColor(byLine);
            }

            final String global = DecorConfig.normalizeDoorLightColor(cfg.doorLightColor);
            if (!DecorConfig.DOOR_LIGHT_ORANGE.equals(global)) {
                return global;
            }

            return line.doorLight();
        } catch (Throwable t) {
            return DecorConfig.DOOR_LIGHT_ORANGE;
        }
    }

    public static String colorFor(final BlockPos pos) {
        try {
            final DecorConfig cfg = DecorConfig.get();
            if (cfg == null) {
                return DecorConfig.DOOR_LIGHT_ORANGE;
            }

            if (cfg.doorLightByLine == null || cfg.doorLightByLine.isEmpty()) {
                return DecorConfig.normalizeDoorLightColor(cfg.doorLightColor);
            }
            return XiamenRouteStyle.doorLightColor(cfg, lineNumberAt(pos));
        } catch (Throwable t) {
            return DecorConfig.DOOR_LIGHT_ORANGE;
        }
    }

    private static String lookup(final Map<String, String> map, final String number) {
        if (map == null || map.isEmpty() || number == null || number.isEmpty()) {
            return null;
        }
        String value = map.get(number);
        if (value == null) {
            value = map.get(number + "号线");
        }
        if (value == null) {
            final String lower = number.toLowerCase(java.util.Locale.ROOT);
            for (final Map.Entry<String, String> entry : map.entrySet()) {
                final String key = entry.getKey() == null ? "" : entry.getKey().trim().toLowerCase(java.util.Locale.ROOT);
                if (key.equals(lower) || key.equals(lower + "号线")) {
                    value = entry.getValue();
                    break;
                }
            }
        }
        return value;
    }

    public static String lineNumberAt(final BlockPos pos) {
        if (pos == null) {
            return "";
        }
        final String cached = cachedLine(pos);
        if (cached != null) {
            return cached;
        }
        String number = "";
        try {
            final long platformId = RailwayData.getClosePlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE, pos);
            if (platformId != 0L) {
                final List<ClientCache.PlatformRouteDetails> routes =
                        ClientData.DATA_CACHE.requestPlatformIdToRoutes(platformId);
                if (routes != null) {
                    for (final ClientCache.PlatformRouteDetails details : routes) {
                        if (details == null) {
                            continue;
                        }
                        final Route route = XiamenRouteStyle.findRoute(platformId, details.routeName);
                        number = XiamenRouteStyle.lineNumber(route, details.routeName);
                        if (!number.isEmpty()) {
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
            number = "";
        }
        synchronized (LINE_BY_POS) {
            if (LINE_BY_POS.size() > 4096) {
                LINE_BY_POS.clear();
            }
            LINE_BY_POS.put(Long.valueOf(pos.asLong()), number);
        }
        return number;
    }

    private static String cachedLine(final BlockPos pos) {
        try {
            if (ClientData.DATA_CACHE.needsRefresh(lastRefresh)) {
                synchronized (LINE_BY_POS) {
                    LINE_BY_POS.clear();
                }
                lastRefresh = System.currentTimeMillis();
            }
        } catch (Throwable ignored) {
            return null;
        }
        synchronized (LINE_BY_POS) {
            return LINE_BY_POS.get(Long.valueOf(pos.asLong()));
        }
    }
}
