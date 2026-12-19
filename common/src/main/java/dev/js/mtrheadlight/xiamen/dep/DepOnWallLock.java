
package dev.js.mtrheadlight.xiamen.dep;

import org.mtr.core.operation.ArrivalResponse;

final class DepOnWallLock {

    static final int OVERTIME_SECONDS = 5;

    private final long platformId;

    private final long arrivalMillis;
    private final long routeId;

    private final int dwellHalf;

    private boolean started;

    private boolean overdue;

    private boolean done;

    private int lastRemain;

    private DepOnWallLock(final long platformId, final ArrivalResponse entry, final int dwellHalf) {
        this.platformId = platformId;
        this.arrivalMillis = entry.getArrival();
        this.routeId = entry.getRouteId();
        this.dwellHalf = Math.max(0, dwellHalf);
    }

    static DepOnWallLock of(final long platformId, final ArrivalResponse entry, final int dwellHalf) {
        return new DepOnWallLock(platformId, entry, dwellHalf);
    }

    boolean matches(final ArrivalResponse entry) {
        return entry != null && entry.getArrival() == arrivalMillis && entry.getRouteId() == routeId;
    }

    boolean samePlatform(final long platformId) {
        return platformId == this.platformId;
    }

    long arrivalMillis() {
        return arrivalMillis;
    }

    int dwellHalf() {
        return dwellHalf;
    }

    boolean started() {
        return started;
    }

    boolean done() {
        return done;
    }

    boolean finished(final long now) {
        return finished(arrivalMillis, dwellHalf, now);
    }

    static boolean finished(final long arrivalMillis, final int dwellHalf, final long now) {
        final long sec = (arrivalMillis - now) / 1000L;

        return sec <= 0L && Math.abs(sec) > (long) Math.max(0, dwellHalf) + OVERTIME_SECONDS;
    }

    Reading tick(final long now) {
        if (done) {
            return null;
        }
        final long secRaw = (arrivalMillis - now) / 1000L;

        if (!started) {

            if (secRaw > 0L) {
                return null;
            }
            started = true;
            final long abs = Math.abs(secRaw);

            overdue = abs >= dwellHalf;
            lastRemain = remain(abs);
        } else {

            final long sec = Math.min(0L, secRaw);
            final long abs = Math.abs(sec);
            if (!overdue) {
                if (abs >= dwellHalf) {

                    overdue = true;
                    lastRemain = 0;
                } else {

                    lastRemain = Math.min(remain(abs), lastRemain);
                }
            } else {

                lastRemain = Math.max(remain(abs), lastRemain);
            }
        }

        if (!overdue) {
            return new Reading(lastRemain, false);
        }
        if (lastRemain > OVERTIME_SECONDS) {
            done = true;
            return null;
        }
        return new Reading(lastRemain, true);
    }

    private int remain(final long absSec) {
        final long remain = Math.abs((long) dwellHalf - absSec);
        return (int) Math.min(Integer.MAX_VALUE, remain);
    }

    record Reading(int remain, boolean overdue) {
    }
}
