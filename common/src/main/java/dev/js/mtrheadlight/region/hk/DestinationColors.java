
package dev.js.mtrheadlight.region.hk;

import dev.js.mtrheadlight.LteLog;
import mtr.client.ClientData;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.ScheduleEntry;
import mtr.data.Station;
import mtr.data.TrainClient;
import mtr.path.PathData;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

public final class DestinationColors {

    private static final int SEARCH_RADIUS = 12;
    private static final int SEARCH_HORIZONTAL = 6;
    private static final int SEARCH_VERTICAL = 6;

    private static final long WINDOW_BEFORE_MS = 20_000L;

    private static final long WINDOW_AFTER_MS = 180_000L;

    private static final long DOOR_CLOSE_HOLD_MS = 10_000L;

    private static final long PARKED_HOLD_MS = 1_000L;

    private static final long SCHEDULE_HOLD_MS = 3_000L;

    private static final long TTL_MS = 400L;
    private static final int LIMIT = 1024;

    private static final boolean DEBUG = Boolean.getBoolean("lte.debug.destlight");
    private static final Map<Long, Long> DEBUG_AT = new HashMap<>();

    private static final Map<Long, Stamp> CACHE = new HashMap<>();
    private static final Map<String, DoorState> DOORS = new HashMap<>();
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
        DOORS.clear();
        LOCKS.clear();
    }

    private static int resolve(final BlockPos pos, final long now) {
        final long platformId;
        try {
            platformId = RailwayData.getClosePlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE,
                    pos, SEARCH_RADIUS, SEARCH_HORIZONTAL, SEARCH_VERTICAL);
        } catch (final Throwable t) {
            return 0;
        }
        if (platformId == 0L) {
            debug(pos, "no platform near");
            return 0;
        }

        final Lock lock = LOCKS.computeIfAbsent(platformId, id -> new Lock());

        final ScheduleEntry entry = nextEntry(platformId, now);
        if (entry != null) {
            final int scheduled = colorOfEntry(entry, platformId);
            if (scheduled != 0) {
                lock.rgb = scheduled;
            }
        }

        final TrainClient stopping = trainStoppingAt(platformId);
        if (stopping != null) {
            if (lock.rgb == 0) {
                final int fromTrain = terminusColorOf(stopping);
                if (fromTrain != 0) {
                    lock.rgb = fromTrain;
                }
            }
            final boolean justClosed = doorJustClosed(stopping, now);
            final long closedAt = closedAt(stopping);
            if (stopping.isDoorOpening() || justClosed) {
                lock.until = now + DOOR_CLOSE_HOLD_MS;
            } else if (closedAt != 0L) {
                lock.until = Math.max(lock.until, closedAt + DOOR_CLOSE_HOLD_MS);
            } else {
                lock.until = Math.max(lock.until, now + PARKED_HOLD_MS);
            }
        } else if (entry != null) {
            lock.until = Math.max(lock.until, now + SCHEDULE_HOLD_MS);
        }

        if (lock.until > now && lock.rgb != 0) {
            debug(pos, "platform " + platformId + " on " + hex(lock.rgb)
                    + (stopping != null ? " (train)" : " (schedule)"));
            return lock.rgb;
        }
        debug(pos, "platform " + platformId + " off");
        return 0;
    }

    private static ScheduleEntry nextEntry(final long platformId, final long now) {
        final java.util.Set<ScheduleEntry> entries = ClientData.SCHEDULES_FOR_PLATFORM.get(platformId);
        if (entries == null || entries.isEmpty()) {
            return null;
        }
        ScheduleEntry upcoming = null;
        long upcomingDelta = Long.MAX_VALUE;
        ScheduleEntry recent = null;
        long recentDelta = Long.MAX_VALUE;
        for (final ScheduleEntry entry : entries) {
            final long delta = entry.arrivalMillis - now;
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
    }

    private static int colorOfEntry(final ScheduleEntry entry, final long platformId) {
        final Route route = routeById(entry.routeId);
        if (route == null) {
            return 0;
        }
        final int hereIndex = route.getPlatformIdIndex(platformId);
        if (hereIndex < 0 || route.platformIds.isEmpty()) {
            return 0;
        }
        final boolean forward = entry.currentStationIndex <= hereIndex;
        final long terminusId = forward
                ? route.platformIds.get(route.platformIds.size() - 1).platformId
                : route.platformIds.get(0).platformId;
        final Station terminus = ClientData.DATA_CACHE.platformIdToStation.get(terminusId);
        return terminus == null ? 0 : terminus.color & 0xFFFFFF;
    }

    private static Route routeById(final long routeId) {
        for (final Route route : ClientData.ROUTES) {
            if (route.id == routeId) {
                return route;
            }
        }
        return null;
    }

    private static TrainClient trainStoppingAt(final long platformId) {
        for (final TrainClient train : ClientData.TRAINS) {
            if (train == null || train.isRemoved || train.path == null || train.path.isEmpty()) {
                continue;
            }
            final int index = Math.max(0, Math.min(train.path.size() - 1, train.getCurrentStationIndex()));
            final PathData stop = train.path.get(index);
            if (stop == null || stop.savedRailBaseId != platformId) {
                continue;
            }
            if (train.isDoorOpening() || closedAt(train) != 0L) {
                return train;
            }
        }
        return null;
    }

    private static int terminusColorOf(final TrainClient train) {
        if (train.path == null) {
            return 0;
        }
        for (int i = train.path.size() - 1; i >= 0; i--) {
            final PathData stop = train.path.get(i);
            if (stop == null || stop.dwellTime <= 0 || stop.savedRailBaseId == 0L) {
                continue;
            }
            final Station station = ClientData.DATA_CACHE.platformIdToStation.get(stop.savedRailBaseId);
            if (station != null && station.color != 0) {
                return station.color & 0xFFFFFF;
            }
        }
        return 0;
    }

    private static boolean doorJustClosed(final TrainClient train, final long now) {
        final DoorState state = DOORS.computeIfAbsent(train.trainId, id -> new DoorState());
        final boolean open = train.isDoorOpening();
        final boolean justClosed = state.open && !open;
        if (justClosed) {
            state.closedAt = now;
        }
        if (open) {
            state.closedAt = 0L;
        }
        state.open = open;
        if (DOORS.size() > 512) {
            DOORS.clear();
        }
        return justClosed;
    }

    private static long closedAt(final TrainClient train) {
        final DoorState state = DOORS.get(train.trainId);
        return state == null ? 0L : state.closedAt;
    }

    private static String hex(final int rgb) {
        return rgb == 0 ? "off" : String.format("#%06X", rgb);
    }

    private static void debug(final BlockPos pos, final String message) {
        if (!DEBUG) {
            return;
        }
        final long now = System.currentTimeMillis();
        final long last = DEBUG_AT.getOrDefault(pos.asLong(), 0L);
        if (now - last < 5000L) {
            return;
        }
        DEBUG_AT.put(pos.asLong(), now);
        LteLog.LOGGER.info("[lte] destlight @{}: {}", pos, message);
    }

    private static final class DoorState {
        private boolean open;
        private long closedAt;
    }

    private static final class Lock {
        private long until;
        private int rgb;
    }

    private record Stamp(int rgb, long at) {
    }
}
