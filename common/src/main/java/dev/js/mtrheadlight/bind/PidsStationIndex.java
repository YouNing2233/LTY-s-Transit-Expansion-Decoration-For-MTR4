package dev.js.mtrheadlight.bind;

import mtr.client.ClientData;
import mtr.data.DataCache;
import mtr.data.Platform;
import mtr.data.Station;
import net.minecraft.util.math.BlockPos;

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

    public static Station stationOf(final DataCache dataCache, final long platformId) {
        if (platformId == 0L) {
            return null;
        }
        final Station known = STATIONS.get(platformId);
        if (known != null) {
            return known;
        }
        final long now = System.currentTimeMillis();
        final Long retryAt = RETRY_AT.get(platformId);
        if (retryAt != null && now < retryAt.longValue()) {
            return null;
        }
        final Station found = resolve(dataCache, platformId);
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

    private static Station resolve(final DataCache dataCache, final long platformId) {
        if (dataCache == null) {
            return null;
        }

        try {
            final Station byCache = dataCache.platformIdToStation.get(Long.valueOf(platformId));
            if (byCache != null) {
                SOURCES.put(Long.valueOf(platformId), SRC_MTR);
                return byCache;
            }
        } catch (Throwable ignored) {

        }

        try {
            final Platform platform = dataCache.platformIdMap.get(Long.valueOf(platformId));
            if (platform == null) {
                return null;
            }
            final BlockPos mid = platform.getMidPos();
            if (mid == null) {
                return null;
            }
            final Station byArea = stationContaining(mid.getX(), mid.getZ());
            if (byArea != null) {
                SOURCES.put(Long.valueOf(platformId), SRC_OURS);
                return byArea;
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    private static Station stationContaining(final int x, final int z) {
        try {
            for (final Station station : ClientData.STATIONS) {
                if (station != null && station.inArea(x, z)) {
                    return station;
                }
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    public static Station firstResolvable(final DataCache dataCache, final Iterable<Long> platformIds) {
        if (platformIds == null) {
            return null;
        }
        for (final Long id : platformIds) {
            if (id == null) {
                continue;
            }
            final Station station = stationOf(dataCache, id.longValue());
            if (station != null) {
                return station;
            }
        }
        return null;
    }
}
