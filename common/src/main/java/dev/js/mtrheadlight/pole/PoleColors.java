
package dev.js.mtrheadlight.pole;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.js.mtrheadlight.LteLog;
import mtr.data.DataCache;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.Station;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class PoleColors {

    public static final int WHITE = 0xFFFFFFFF;

    public static final int SCAN_RADIUS = 24;

    private static boolean loggedFailure;

    private PoleColors() {
    }

    public static int resolve(final World world, final BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        try {
            if (world.isClient) {
                return PoleColorsClient.resolve(pos);
            }
            final RailwayData data = RailwayData.getInstance(world);
            if (data == null || data.dataCache == null) {
                return 0;
            }
            final Station station = findStation(data.dataCache, pos, data.stations);
            if (station == null) {
                return 0;
            }

            final int stationRgb = station.color & 0xFFFFFF;
            if (stationRgb != 0) {
                return stationRgb;
            }
            return routeColor(data.routes, data.dataCache, station);
        } catch (final Throwable t) {
            if (!loggedFailure) {
                loggedFailure = true;
                LteLog.LOGGER.warn("[lte] pole: could not resolve the station colour at {}", pos, t);
            }
            return 0;
        }
    }

    public static int resolveLine(final World world, final BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        try {
            if (world.isClient) {
                return PoleColorsClient.resolveLine(pos);
            }
            final RailwayData data = RailwayData.getInstance(world);
            if (data == null || data.dataCache == null) {
                return 0;
            }
            final Station station = findStation(data.dataCache, pos, data.stations);
            return station == null ? 0 : routeColor(data.routes, data.dataCache, station);
        } catch (final Throwable t) {
            return 0;
        }
    }

    public static Station findStation(final DataCache cache, final BlockPos pos, final Set<Station> stations) {
        if (cache == null || pos == null) {
            return null;
        }

        final Station exact = cache.blockPosToStation.get(pos);
        if (exact != null) {
            return exact;
        }

        final Station near = nearest(cache.blockPosToStation, pos);
        if (near != null) {
            return near;
        }

        try {
            return RailwayData.getStation(stations, cache, pos);
        } catch (final Throwable ignored) {
            return null;
        }
    }

    private static Station nearest(final Map<BlockPos, Station> map, final BlockPos pos) {
        if (map == null || map.isEmpty()) {
            return null;
        }
        Station best = null;
        double bestDistance = Double.MAX_VALUE;
        for (final Map.Entry<BlockPos, Station> entry : map.entrySet()) {
            final BlockPos other = entry.getKey();
            final Station station = entry.getValue();
            if (other == null || station == null) {
                continue;
            }
            if (Math.abs(other.getX() - pos.getX()) > SCAN_RADIUS
                    || Math.abs(other.getY() - pos.getY()) > SCAN_RADIUS
                    || Math.abs(other.getZ() - pos.getZ()) > SCAN_RADIUS) {
                continue;
            }
            final double distance = other.getSquaredDistance(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = station;
            }
        }
        return best;
    }

    public static int routeColor(final java.util.Collection<Route> routes, final DataCache cache,
                                 final Station station) {
        if (routes == null || routes.isEmpty() || station == null) {
            return 0;
        }
        final List<Route> sorted = new ArrayList<>(routes);
        sorted.sort(Comparator.comparingLong(route -> route == null ? Long.MAX_VALUE : route.id));
        for (final Route route : sorted) {
            if (route == null) {
                continue;
            }
            final int rgb = route.color & 0xFFFFFF;
            if (rgb == 0) {
                continue;
            }
            if (servesStation(cache, route, station)) {
                return rgb;
            }
        }
        return 0;
    }

    private static boolean servesStation(final DataCache cache, final Route route, final Station station) {
        if (route.platformIds == null || route.platformIds.isEmpty() || cache == null) {
            return false;
        }
        for (final Route.RoutePlatform platform : route.platformIds) {
            if (platform == null) {
                continue;
            }
            final Station owner = cache.platformIdToStation.get(Long.valueOf(platform.platformId));
            if (owner != null && owner.id == station.id) {
                return true;
            }
        }
        return false;
    }
}
