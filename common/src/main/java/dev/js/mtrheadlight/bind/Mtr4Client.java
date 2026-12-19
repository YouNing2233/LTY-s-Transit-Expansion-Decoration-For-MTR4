package dev.js.mtrheadlight.bind;

import net.minecraft.util.math.BlockPos;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Route;
import org.mtr.core.data.RoutePlatformData;
import org.mtr.core.data.Station;
import org.mtr.mod.client.MinecraftClientData;

import java.util.ArrayList;
import java.util.List;

public final class Mtr4Client {

    private Mtr4Client() {
    }

    public static MinecraftClientData data() {
        try {
            return MinecraftClientData.getInstance();
        } catch (Throwable t) {
            return null;
        }
    }

    public static Position positionOf(final BlockPos pos) {
        return new Position(pos.getX(), pos.getY(), pos.getZ());
    }

    public static Station stationAt(final BlockPos pos) {
        if (pos == null) {
            return null;
        }
        final MinecraftClientData data = data();
        if (data == null) {
            return null;
        }
        final Position position = positionOf(pos);
        Station best = null;
        double bestDist = Double.MAX_VALUE;
        for (final Station station : data.stations.toArray(new Station[0])) {
            if (station == null) {
                continue;
            }
            if (station.inArea(position)) {
                return station;
            }
            final Position center = station.getCenter();
            if (center == null) {
                continue;
            }
            final double dx = center.getX() - pos.getX();
            final double dy = center.getY() - pos.getY();
            final double dz = center.getZ() - pos.getZ();
            if (Math.abs(dx) > 24.0D || Math.abs(dy) > 24.0D || Math.abs(dz) > 24.0D) {
                continue;
            }
            final double dist = dx * dx + dy * dy + dz * dz;
            if (dist < bestDist) {
                bestDist = dist;
                best = station;
            }
        }
        return best;
    }

    public static long closePlatformId(final BlockPos pos) {
        return closePlatformId(pos, 24, 8);
    }

    public static long closePlatformId(final BlockPos pos, final int horizontal, final int vertical) {
        if (pos == null) {
            return 0L;
        }
        final MinecraftClientData data = data();
        if (data == null) {
            return 0L;
        }
        final Position position = positionOf(pos);
        long bestId = 0L;
        double bestDist = Double.MAX_VALUE;
        for (final Platform platform : data.platforms.toArray(new Platform[0])) {
            if (platform == null) {
                continue;
            }
            if (platform.containsPos(position)) {
                return platform.getId();
            }
            final Position mid = platform.getMidPosition();
            if (mid == null) {
                continue;
            }
            final double dx = Math.abs(mid.getX() - pos.getX());
            final double dy = Math.abs(mid.getY() - pos.getY());
            final double dz = Math.abs(mid.getZ() - pos.getZ());
            if (dx > horizontal || dz > horizontal || dy > vertical) {
                continue;
            }
            final double dist = dx * dx + dy * dy + dz * dz;
            if (dist < bestDist) {
                bestDist = dist;
                bestId = platform.getId();
            }
        }
        return bestId;
    }

    public static Station stationOfPlatform(final long platformId) {
        final MinecraftClientData data = data();
        if (data == null) {
            return null;
        }
        final Platform platform = data.platformIdMap.get(platformId);
        return platform == null ? null : platform.area;
    }

    public static Route routeById(final long routeId) {
        final MinecraftClientData data = data();
        return data == null ? null : data.routeIdMap.get(routeId);
    }

    public static Platform platformById(final long platformId) {
        final MinecraftClientData data = data();
        return data == null ? null : data.platformIdMap.get(platformId);
    }

    public static List<Route> routesOfPlatform(final long platformId) {
        final List<Route> out = new ArrayList<>();
        final MinecraftClientData data = data();
        if (data == null) {
            return out;
        }
        final Platform platform = data.platformIdMap.get(platformId);
        if (platform != null) {
            for (final Route route : platform.routes.toArray(new Route[0])) {
                if (route != null && !out.contains(route)) {
                    out.add(route);
                }
            }
        }
        if (out.isEmpty()) {
            for (final Route route : data.routes.toArray(new Route[0])) {
                if (route != null && routeServesPlatform(route, platformId) && !out.contains(route)) {
                    out.add(route);
                }
            }
        }
        return out;
    }

    public static List<Route> routesOfStation(final Station station) {
        final List<Route> out = new ArrayList<>();
        if (station == null) {
            return out;
        }
        try {
            for (final Platform platform : station.savedRails.toArray(new Platform[0])) {
                if (platform == null) {
                    continue;
                }
                for (final Route route : routesOfPlatform(platform.getId())) {
                    if (!out.contains(route)) {
                        out.add(route);
                    }
                }
            }
        } catch (Throwable ignored) {

        }
        return out;
    }

    public static int platformIndexInRoute(final Route route, final long platformId) {
        if (route == null) {
            return -1;
        }
        try {
            final RoutePlatformData[] platforms = route.getRoutePlatforms().toArray(new RoutePlatformData[0]);
            for (int i = 0; i < platforms.length; i++) {
                final RoutePlatformData data = platforms[i];
                if (data == null) {
                    continue;
                }
                final Platform platform = data.getPlatform();
                if (platform != null && platform.getId() == platformId) {
                    return i;
                }
            }
        } catch (Throwable ignored) {

        }
        return -1;
    }

    public static boolean routeServesPlatform(final Route route, final long platformId) {
        if (route == null) {
            return false;
        }
        try {
            for (final RoutePlatformData data : route.getRoutePlatforms().toArray(new RoutePlatformData[0])) {
                if (data == null) {
                    continue;
                }
                final Platform platform = data.getPlatform();
                if (platform != null && platform.getId() == platformId) {
                    return true;
                }
            }
        } catch (Throwable ignored) {

        }
        return false;
    }
}
