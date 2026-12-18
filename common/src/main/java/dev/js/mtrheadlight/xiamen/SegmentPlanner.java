
package dev.js.mtrheadlight.xiamen;

public final class SegmentPlanner {

    public static final int GLASS_CYCLE = 8;

    public static final int TOP_CYCLE = 12;

    public static final int SEGMENT_LENGTH = 4;

    public enum Segment {

        ROUTE,

        STATION,

        DIRECTION
    }

    private SegmentPlanner() {
    }

    public static Segment forGlass(final int x, final int z) {
        final int slot = Math.floorMod(x + z, TOP_CYCLE);
        if (slot < SEGMENT_LENGTH) {
            return Segment.ROUTE;
        }
        if (slot < SEGMENT_LENGTH * 2) {
            return Segment.STATION;
        }
        return Segment.DIRECTION;
    }

    public static Segment forTop(final int x, final int z, final boolean runAlongX,
                                final boolean belowIsDoor) {

        if (belowIsDoor) {
            return Segment.STATION;
        }

        return Math.floorMod(runAlongX ? x : z, GLASS_CYCLE) < SEGMENT_LENGTH
                ? Segment.ROUTE
                : Segment.DIRECTION;
    }

}