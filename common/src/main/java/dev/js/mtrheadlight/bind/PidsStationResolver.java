package dev.js.mtrheadlight.bind;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import org.mtr.core.data.Position;
import org.mtr.core.data.Station;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class PidsStationResolver {

    public static final String SRC_BE = "be";

    public static final String SRC_MTR = "mtr";

    public record Result(Station station, String src, Set<Long> platformIds) {
    }

    private static final Map<String, String> LAST_LINE = new HashMap<>();

    private static final int LOG_LIMIT = 512;

    private static ClientWorld lastWorld;

    private PidsStationResolver() {
    }

    public static Result resolve(final Set<Station> stations, final BlockPos pos) {
        lte$resetIfWorldChanged();
        if (pos == null) {
            return new Result(null, SRC_MTR, Collections.emptySet());
        }
        final Station inside = lte$stationAt(stations, pos);
        final Set<Long> ids = lte$idsAt(pos);
        if (ids.isEmpty()) {
            return new Result(inside, SRC_MTR, ids);
        }
        final Station bound = PidsStationIndex.firstResolvable(ids);
        if (bound == null) {
            return new Result(inside, SRC_MTR, ids);
        }
        if (inside == null) {
            return new Result(bound, SRC_BE, ids);
        }
        if (bound.getId() == inside.getId()) {
            return new Result(inside, SRC_BE, ids);
        }
        if (lte$anyBelongsTo(ids, inside)) {
            return new Result(inside, SRC_BE, ids);
        }
        return new Result(bound, SRC_BE, ids);
    }

    private static Station lte$stationAt(final Set<Station> stations, final BlockPos pos) {
        if (stations == null || pos == null) {
            return null;
        }
        final Position position = new Position(pos.getX(), pos.getY(), pos.getZ());
        try {
            for (final Station station : stations) {
                if (station != null && station.inArea(position)) {
                    return station;
                }
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    private static boolean lte$anyBelongsTo(final Set<Long> ids, final Station station) {
        for (final Long id : ids) {
            if (id == null) {
                continue;
            }
            final Station owner = PidsStationIndex.stationOf(id.longValue());
            if (owner != null && owner.getId() == station.getId()) {
                return true;
            }
        }
        return false;
    }

    private static Set<Long> lte$idsAt(final BlockPos pos) {
        try {
            final ClientWorld world = MinecraftClient.getInstance().world;
            if (world == null) {
                return Collections.emptySet();
            }
            final Object tile = world.getBlockEntity(pos);
            if (tile == null) {
                return Collections.emptySet();
            }
            if (MtrTiles.isProjector(tile)) {
                return new LinkedHashSet<>(MtrTiles.projectorPlatformIds(tile));
            }
            if (MtrTiles.isPids(tile)) {
                return new LinkedHashSet<>(MtrTiles.pidsPlatformIds(tile));
            }
        } catch (Throwable ignored) {

        }
        return Collections.emptySet();
    }

    public static void resetCaches() {
        lastWorld = null;
        PidsStationIndex.reset();
        LAST_LINE.clear();
    }

    private static void lte$resetIfWorldChanged() {
        try {
            final ClientWorld world = MinecraftClient.getInstance().world;
            if (world != lastWorld) {
                lastWorld = world;
                PidsStationIndex.reset();
                LAST_LINE.clear();
            }
        } catch (Throwable ignored) {

        }
    }

    public static void log(final String tag, final BlockPos pos, final Result result) {
        final Set<Long> ids = result.platformIds();
        final String idsText = ids.isEmpty() ? "[]" : new TreeSet<>(ids).toString();
        final Station station = result.station();
        final String stationText = station == null ? "null" : (station.getId() + "/" + station.getName());
        final String line = "pos=" + pos + " be=" + idsText + " -> station=" + stationText
                + " src=" + result.src();
        final String key = tag + "@" + pos;
        if (line.equals(LAST_LINE.get(key))) {
            return;
        }
        if (LAST_LINE.size() > LOG_LIMIT) {
            LAST_LINE.clear();
        }
        LAST_LINE.put(key, line);
        LteLog.LOGGER.info("[lte] pids station: {}", line);
    }
}
