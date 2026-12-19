
package dev.js.mtrheadlight.region.hk;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.bind.Mtr4Client;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Route;
import org.mtr.core.data.RoutePlatformData;
import org.mtr.core.data.Station;
import org.mtr.core.operation.ArrivalResponse;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongArrayList;
import org.mtr.mod.data.ArrivalsCacheClient;

import java.util.HashMap;
import java.util.Map;

public final class DestinationColors {

    private static final int SEARCH_RADIUS = 12;
    private static final int SEARCH_HORIZONTAL = 6;
    private static final int SEARCH_VERTICAL = 6;

    private static final long WINDOW_BEFORE_MS = 20_000L;

    private static final long WINDOW_AFTER_MS = 180_000L;

    private static final long SCHEDULE_HOLD_MS = 3_000L;

    private static final long TTL_MS = 400L;
    private static final int LIMIT = 1024;

    private static final boolean DEBUG = Boolean.getBoolean("lte.debug.destlight");
    private static final Map<Long, Long> DEBUG_AT = new HashMap<>();

    private static final Map<Long, Stamp> CACHE = new HashMap<>();
    private static final Map<Long, Lock> LOCKS = new HashMap<>();

    private DestinationColors() {
    }

    public static int colorAt(final World world, final BlockPos pos) {
        final long key = pos.asLong();
        final long now = System.currentTimeMillis();
        final Stamp cached = CACHE.get(key);
        if (cached != null && now - cached.at < TTL_MS) {
            return cached.rgb;
        }
        int rgb = 0;
        try {
            rgb = resolve(pos, now);
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] destination light: colour lookup failed", t);
        }
        if (CACHE.size() > LIMIT) {
            CACHE.clear();
        }
        CACHE.put(key, new Stamp(rgb, now));
        return rgb;
    }

    public static void clear() {
        CACHE.clear();
        LOCKS.clear();
    }

    private static int resolve(final BlockPos pos, final long now) {
        final long platformId;
        try {
            platformId = Mtr4Client.closePlatformId(pos, SEARCH_HORIZONTAL, SEARCH_VERTICAL);
        } catch (final Throwable t) {
            return 0;
        }
        if (platformId == 0L) {
            debug(pos, "no platform near");
            return 0;
        }

        final Lock lock = LOCKS.computeIfAbsent(Long.valueOf(platformId), id -> new Lock());

        final ArrivalResponse entry = nextEntry(platformId, now);
        if (entry != null) {
            final int scheduled = colorOfEntry(entry, platformId);
            if (scheduled != 0) {
                lock.rgb = scheduled;
            }
            lock.until = Math.max(lock.until, now + SCHEDULE_HOLD_MS);
        }

        if (lock.until > now && lock.rgb != 0) {
            debug(pos, "platform " + platformId + " on " + hex(lock.rgb));
            return lock.rgb;
        }
        debug(pos, "platform " + platformId + " off");
        return 0;
    }

    private static ArrivalResponse nextEntry(final long platformId, final long now) {
        try {
            final LongArrayList ids = new LongArrayList();
            ids.add(platformId);
            final org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList<ArrivalResponse> raw =
                    ArrivalsCacheClient.INSTANCE.requestArrivals(ids);
            if (raw == null || raw.isEmpty()) {
                return null;
            }
            ArrivalResponse upcoming = null;
            long upcomingDelta = Long.MAX_VALUE;
            ArrivalResponse recent = null;
            long recentDelta = Long.MAX_VALUE;
            for (final ArrivalResponse entry : raw) {
                if (entry == null || entry.getPlatformId() != platformId) {
                    continue;
                }
                final long delta = entry.getArrival() - now;
                if (delta >= 0) {
                    if (delta <= WINDOW_BEFORE_MS && delta < upcomingDelta) {
                        upcomingDelta = delta;
                        upcoming = entry;
                    }
                } else if (-delta <= WINDOW_AFTER_MS && -delta < recentDelta) {
                    recentDelta = -delta;
                    recent = entry;
                }
            }
            return upcoming != null ? upcoming : recent;
        } catch (final Throwable t) {
            return null;
        }
    }

    private static int colorOfEntry(final ArrivalResponse entry, final long platformId) {
        final Route route = Mtr4Client.routeById(entry.getRouteId());
        if (route == null) {
            return 0;
        }
        final String destination = entry.getDestination();
        Station fallback = null;
        try {
            for (final RoutePlatformData data : route.getRoutePlatforms()) {
                if (data == null) {
                    continue;
                }
                final Platform platform = data.getPlatform();
                if (platform == null) {
                    continue;
                }
                final Station station = platform.area;
                if (station == null) {
                    continue;
                }
                fallback = station;
                if (destination != null && destination.equals(station.getName())) {
                    final int rgb = station.getColor() & 0xFFFFFF;
                    if (rgb != 0) {
                        return rgb;
                    }
                }
            }
        } catch (final Throwable ignored) {

        }
        return fallback == null ? 0 : fallback.getColor() & 0xFFFFFF;
    }

    private static String hex(final int rgb) {
        return rgb == 0 ? "off" : String.format("#%06X", rgb);
    }

    private static void debug(final BlockPos pos, final String message) {
        if (!DEBUG) {
            return;
        }
        final long now = System.currentTimeMillis();
        final Long last = DEBUG_AT.get(Long.valueOf(pos.asLong()));
        if (last != null && now - last.longValue() < 5000L) {
            return;
        }
        DEBUG_AT.put(Long.valueOf(pos.asLong()), Long.valueOf(now));
        LteLog.LOGGER.info("[lte] destlight @{}: {}", pos, message);
    }

    private static final class Lock {
        private long until;
        private int rgb;
    }

    private record Stamp(int rgb, long at) {
    }
}
