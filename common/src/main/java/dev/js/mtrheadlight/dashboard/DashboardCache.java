package dev.js.mtrheadlight.dashboard;

public final class DashboardCache {

    private static volatile DashboardSettings current = new DashboardSettings();

    private DashboardCache() {
    }

    private static DashboardSettings copy(final DashboardSettings s) {
        return s == null ? new DashboardSettings() : s.copy();
    }

    public static DashboardSettings get() {
        return copy(current);
    }

    public static DashboardSettings live() {
        return current;
    }

    public static void set(final DashboardSettings s) {
        current = copy(s);
    }

    public static void setServerMirror(final DashboardSettings s) {
        current = copy(s);
    }

    public static void clear() {
        current = new DashboardSettings();
    }
}
