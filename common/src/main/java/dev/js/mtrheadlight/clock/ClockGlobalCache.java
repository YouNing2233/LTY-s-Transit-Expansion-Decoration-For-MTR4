
package dev.js.mtrheadlight.clock;

public final class ClockGlobalCache {

    private static volatile ClockGlobalConfig current;

    private ClockGlobalCache() {
    }

    public static ClockGlobalConfig get() {
        final ClockGlobalConfig cfg = current;
        return cfg == null ? new ClockGlobalConfig() : cfg.copy();
    }

    public static boolean enabled() {
        final ClockGlobalConfig cfg = current;
        return cfg != null && cfg.enabled;
    }

    public static void set(final ClockGlobalConfig cfg) {
        current = cfg == null ? null : cfg.copy();
    }

    public static void clear() {
        current = null;
    }

    public static ClockConfig effectiveOr(final ClockConfig own) {
        final ClockGlobalConfig cfg = current;
        if (cfg == null || !cfg.enabled) {
            return own;
        }
        return cfg.config.copy();
    }
}
