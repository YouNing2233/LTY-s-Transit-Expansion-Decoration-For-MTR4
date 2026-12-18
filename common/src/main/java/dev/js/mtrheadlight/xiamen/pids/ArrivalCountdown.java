
package dev.js.mtrheadlight.xiamen.pids;

public final class ArrivalCountdown {

    private ArrivalCountdown() {
    }

    public static final long ARRIVING_SECONDS = 60L;

    public static final String KEY_ARRIVED_PIDS = "gui.mtrlte.pids.arrived";

    public static final String KEY_ARRIVED_PSD_LCD = "gui.mtrlte.psd_lcd.arrived";

    public static final String KEY_ARRIVING = "gui.mtrlte.pids.arriving";

    public static final String KEY_MINUTE = "gui.mtrlte.pids.minute";

    public static final String KEY_SECOND = "gui.mtrlte.pids.second";

    public enum State {

        ARRIVED,

        ARRIVING,

        MINUTES,

        SECONDS
    }

    public static State state(final long remainingSeconds, final boolean arriving) {

        if (remainingSeconds <= 0L) {
            return State.ARRIVED;
        }
        if (arriving && remainingSeconds <= ARRIVING_SECONDS) {
            return State.ARRIVING;
        }
        return remainingSeconds > 60L ? State.MINUTES : State.SECONDS;
    }

    public static String digits(final State state, final long remainingSeconds) {
        return switch (state) {
            case ARRIVED, ARRIVING -> "";
            case MINUTES -> String.valueOf(Math.max(1L, remainingSeconds / 60L));
            case SECONDS -> String.valueOf(Math.max(1L, remainingSeconds));
        };
    }

    public static String unitKey(final State state) {
        return switch (state) {
            case ARRIVED, ARRIVING -> null;
            case MINUTES -> KEY_MINUTE;
            case SECONDS -> KEY_SECOND;
        };
    }

    public static String stateKey(final State state, final boolean psdLcd) {
        return switch (state) {
            case ARRIVED -> psdLcd ? KEY_ARRIVED_PSD_LCD : KEY_ARRIVED_PIDS;
            case ARRIVING -> KEY_ARRIVING;
            case MINUTES, SECONDS -> null;
        };
    }
}
