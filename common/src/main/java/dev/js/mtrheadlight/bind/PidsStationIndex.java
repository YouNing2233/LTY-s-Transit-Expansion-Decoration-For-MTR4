package dev.js.mtrheadlight.bind;

import org.mtr.core.data.Platform;
import org.mtr.core.data.Position;
import org.mtr.core.data.Station;
import org.mtr.mod.client.MinecraftClientData;

import java.util.HashMap;
import java.util.Map;

public final class PidsStationIndex {

    public static final String SRC_MTR = "mtr";

    public static final String SRC_OURS = "ours";

    private static final Map<Long, Station> STATIONS = new HashMap<>();

    private static final Map<Long, String> SOURCES = new HashMap<>();

    private static final Map<Long, Long> RETRY_AT = new HashMap<>();

    private static final long RETRY_MS = 500L;

    private static int misses;

    private PidsStationIndex() {
    }

    public static Station stationOf(final long platformId) {
        if (platformId == 0L) {
            return null;
        }
        final Station known = STATIONS.get(Long.valueOf(platformId));
        if (known != null) {
            return known;
        }
        final long now = System.currentTimeMillis();
        final Long retryAt = RETRY_AT.get(Long.valueOf(platformId));
        if (retryAt != null && now < retryAt.longValue()) {
            return null;
        }
        final Station found = resolve(platformId);
        if (found == null) {
            RETRY_AT.put(Long.valueOf(platformId), Long.valueOf(now + RETRY_MS));
            misses++;
            return null;
        }
        STATIONS.put(Long.valueOf(platformId), found);
        RETRY_AT.remove(Long.valueOf(platformId));
        return found;
    }

    public static String sourceOf(final long platformId) {
        return SOURCES.get(Long.valueOf(platformId));
    }

    public static int size() {
        return STATIONS.size();
    }

    public static int misses() {
        return misses;
    }

    public static void reset() {
        STATIONS.clear();
        SOURCES.clear();
        RETRY_AT.clear();
        misses = 0;
    }

    private static Station resolve(final long platformId) {
        try {
            final MinecraftClientData data = MinecraftClientData.getInstance();
            if (data == null) {
                return null;
            }
            final Platform platform = data.platformIdMap.get(platformId);
            if (platform == null) {
                return null;
            }
            if (platform.area != null) {
                SOURCES.put(Long.valueOf(platformId), SRC_MTR);
                return platform.area;
            }
            final Position mid = platform.getMidPosition();
            if (mid == null) {
                return null;
            }
            final Station byArea = stationContaining(data, mid);
            if (byArea != null) {
                SOURCES.put(Long.valueOf(platformId), SRC_OURS);
                return byArea;
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    private static Station stationContaining(final MinecraftClientData data, final Position position) {
        try {
            for (final Station station : data.stations) {
                if (station != null && station.inArea(position)) {
                    return station;
                }
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    public static Station firstResolvable(final Iterable<Long> platformIds) {
        if (platformIds == null) {
            return null;
        }
        for (final Long id : platformIds) {
            if (id == null) {
                continue;
            }
            final Station station = stationOf(id.longValue());
            if (station != null) {
                return station;
            }
        }
        return null;
    }
}
