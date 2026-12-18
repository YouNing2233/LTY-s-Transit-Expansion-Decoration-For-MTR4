
package dev.js.mtrheadlight.xiamen.dep;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.math.BlockPos;

public final class DepOnWallDebug {

    private static final long INTERVAL_MILLIS = 1000L;

    private static final int MAX_POSITIONS = 256;

    private static volatile boolean enabled;

    private static final Map<BlockPos, Long> LAST = new ConcurrentHashMap<>();

    private DepOnWallDebug() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void set(final boolean on) {
        enabled = on;
        LAST.clear();
        LteLog.LOGGER.info("[lte] dep debug = {}", on ? "on" : "off");
    }

    public static String statusLine() {
        return "LTE：倒数器取证 = " + (enabled ? "on" : "off")
                + (enabled
                        ? "（每块牌子每秒一行 [lte] dep: …，带上 platform/entries/firstArrival/sec/dwell/phase）"
                        : "（默认关）")
                + " — /mtr_lte dep debug on|off";
    }

    static void log(final BlockPos pos, final long now, final String message) {
        if (!enabled) {
            return;
        }
        try {
            final BlockPos key = pos.toImmutable();
            final Long last = LAST.get(key);
            if (last != null && now >= last && now - last < INTERVAL_MILLIS) {
                return;
            }
            LAST.put(key, now);
            if (LAST.size() > MAX_POSITIONS) {
                LAST.clear();
            }
            LteLog.LOGGER.info(message);
        } catch (Throwable t) {

            try {
                LteLog.LOGGER.warn("[lte] dep debug: could not log", t);
            } catch (Throwable ignored) {

            }
        }
    }
}
