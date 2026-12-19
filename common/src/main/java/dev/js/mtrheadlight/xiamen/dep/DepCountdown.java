
package dev.js.mtrheadlight.xiamen.dep;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import dev.js.mtrheadlight.bind.Mtr4Client;
import net.minecraft.util.math.BlockPos;
import org.mtr.core.data.Platform;
import org.mtr.core.operation.ArrivalResponse;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongArrayList;
import org.mtr.mod.data.ArrivalsCacheClient;

final class DepCountdown {

    private static final int SEARCH_RADIUS = 5;
    private static final int SEARCH_MARGIN = 3;

    record Search(int radius, int horizontalMargin, int verticalMargin) {
    }

    static final Search WALL_SEARCH = new Search(SEARCH_RADIUS, SEARCH_MARGIN, SEARCH_MARGIN);

    static final Search ROOF_SEARCH = new Search(7, 4, 5);

    private DepCountdown() {
    }

    record Display(String text, boolean overdue) {
    }

    interface Holder {

        DepOnWallLock depLock();

        void setDepLock(DepOnWallLock lock);

        default Search search() {
            return WALL_SEARCH;
        }
    }

    static Display display(final Holder holder, final BlockPos pos) {
        final long now = System.currentTimeMillis();

        long platformId = 0L;
        int entries = 0;
        ArrivalResponse head = null;
        Long sec = null;
        int dwellRaw = 0;
        int dwellHalf = 0;
        Integer remain = null;
        String phase = "blank";
        Long lockArrival = null;
        Display result = null;

        try {

            final Search search = holder.search();
            platformId = Mtr4Client.closePlatformId(pos, search.radius() + search.horizontalMargin(), search.radius() + search.verticalMargin());
            if (platformId == 0L) {

                holder.setDepLock(null);
            } else {
                final Platform platform = Mtr4Client.platformById(platformId);

                dwellRaw = platform == null ? 0 : (int) platform.getDwellTime();
                dwellHalf = dwellRaw / 2;

                final List<ArrivalResponse> list = schedules(platformId);
                entries = list == null ? 0 : list.size();

                head = firstLive(list, dwellHalf, now);

                DepOnWallLock lock = holder.depLock();
                if (lock != null && (!lock.samePlatform(platformId) || lock.finished(now))) {

                    lock = null;
                }
                if (lock != null && !lock.started() && head != null && !lock.matches(head)) {

                    lock = null;
                }
                if (lock == null && head != null) {

                    lock = DepOnWallLock.of(platformId, head, dwellHalf);
                }

                if (lock != null) {
                    lockArrival = Long.valueOf(lock.arrivalMillis());
                    sec = Long.valueOf((lock.arrivalMillis() - now) / 1000L);
                    final DepOnWallLock.Reading reading = lock.tick(now);
                    if (reading != null) {
                        remain = Integer.valueOf(reading.remain());
                        phase = reading.overdue() ? "red" : "green";
                        result = new Display(format(reading.remain()), reading.overdue());
                    }
                    if (lock.done()) {

                        lock = null;
                    }
                }
                holder.setDepLock(lock);
            }
        } catch (Throwable t) {

            result = null;
        }

        if (DepOnWallDebug.enabled()) {
            DepOnWallDebug.log(pos, now, "[lte] dep: pos=(" + pos.getX() + "," + pos.getY() + ","
                    + pos.getZ() + ") platform=" + platformId
                    + " entries=" + entries
                    + " firstArrival=" + (head == null ? "none" : Long.toString(head.getArrival()))
                    + " now=" + now
                    + " sec=" + (sec == null ? "none" : sec.toString())
                    + " dwell=" + dwellRaw
                    + " dwellHalf=" + dwellHalf
                    + " remain=" + (remain == null ? "none" : remain.toString())
                    + " phase=" + phase
                    + " lockArrival=" + (lockArrival == null ? "none" : lockArrival.toString()));
        }
        return result;
    }

    private static List<ArrivalResponse> schedules(final long platformId) {
        try {
            final LongArrayList ids = new LongArrayList();
            ids.add(platformId);
            final org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList<ArrivalResponse> raw =
                    ArrivalsCacheClient.INSTANCE.requestArrivals(ids);
            if (raw == null) {
                return null;
            }
            final List<ArrivalResponse> list = new ArrayList<>();
            for (final ArrivalResponse entry : raw.toArray(new ArrivalResponse[0])) {
                if (entry != null && entry.getPlatformId() == platformId) {
                    list.add(entry);
                }
            }
            list.sort((a, b) -> Long.compare(a.getArrival(), b.getArrival()));
            return list;
        } catch (Throwable t) {
            return null;
        }
    }

    private static ArrivalResponse firstLive(final List<ArrivalResponse> list, final int dwellHalf,
                                             final long now) {
        if (list == null) {
            return null;
        }
        for (final ArrivalResponse entry : list) {
            if (!DepOnWallLock.finished(entry.getArrival(), dwellHalf, now)) {
                return entry;
            }
        }
        return null;
    }

    private static String format(final long seconds) {
        final long s = Math.max(0L, seconds);
        return String.format("%02d:%02d", s / 60L, s % 60L);
    }
}
