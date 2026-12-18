
package dev.js.mtrheadlight.clock;

import net.minecraft.world.World;

import java.time.ZonedDateTime;

public final class ClockTime {

    public static final double DAY_SECONDS = 86400.0D;

    private ClockTime() {
    }

    public static double wrap(final double seconds) {
        double s = seconds % DAY_SECONDS;
        if (s < 0) {
            s += DAY_SECONDS;
        }
        return s;
    }

    public static double secondsOfDay(final World world, final ClockConfig.TimeSource source,
                                      final double tickDelta) {
        if (source == ClockConfig.TimeSource.REAL) {
            final ZonedDateTime now = ZonedDateTime.now();
            return now.getHour() * 3600.0D + now.getMinute() * 60.0D + now.getSecond()
                    + now.getNano() / 1.0E9D + tickDelta * 0.05D;
        }
        if (world == null) {
            return 0.0D;
        }
        final long tod = world.getTimeOfDay() % 24000L;
        return wrap(tod / 24000.0D * DAY_SECONDS + 6.0D * 3600.0D
                + tickDelta * (DAY_SECONDS / 24000.0D));
    }

    public static double displayTarget(final World world, final ClockConfig config, final double tickDelta) {
        return wrap(secondsOfDay(world, config.timeSource, tickDelta) + config.offsetMinutes * 60.0D);
    }

    public static int hour(final double secondsOfDay) {
        return (int) (wrap(secondsOfDay) / 3600.0D);
    }

    public static int minute(final double secondsOfDay) {
        return (int) ((wrap(secondsOfDay) % 3600.0D) / 60.0D);
    }

    public static double second(final double secondsOfDay) {
        return wrap(secondsOfDay) % 60.0D;
    }

    public static int hour12(final double secondsOfDay) {
        int h = hour(secondsOfDay) % 12;
        return h == 0 ? 12 : h;
    }

    public static String formatHhMm(final double secondsOfDay) {
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hour(secondsOfDay), minute(secondsOfDay));
    }

    public static double hourFraction(final double secondsOfDay) {
        final double s = wrap(secondsOfDay);
        final double h12 = s / 3600.0D % 12.0D;
        return h12 / 12.0D;
    }

    public static double minuteFraction(final double secondsOfDay) {
        final double s = wrap(secondsOfDay);
        return (s % 3600.0D) / 3600.0D;
    }

    public static double secondFraction(final double secondsOfDay) {
        final double s = wrap(secondsOfDay);
        return (s % 60.0D) / 60.0D;
    }
}
