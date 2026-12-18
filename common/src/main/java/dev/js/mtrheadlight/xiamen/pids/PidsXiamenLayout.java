
package dev.js.mtrheadlight.xiamen.pids;

public final class PidsXiamenLayout {

    private PidsXiamenLayout() {
    }

    public static final float SCREEN_WIDTH = 512.0F;

    public static final float SCREEN_HEIGHT = 235.0F;

    public static final float SCREEN_SCALE_DIVISOR = 261.1F;

    public static final float ANCHOR_OUT = 0.4797F;

    public static final float ANCHOR_ALONG = 0.48F;

    public static final float ANCHOR_Y = 0.8467F;

    public static final float SCREEN_TILT_X = 22.5F;

    public static final float TEXT_LAYER_Z = -0.7F;

    public static final float AD_LAYER_Z = 0.35F;

    public static final int FULL_LIGHT = 15728880;

    public static final float FONT_UNIT_PX = 8.0F;

    public static final int COLOR_WHITE = -1;

    public static final boolean AD_KEEP_ASPECT = false;

    public static final int AD_ADVANCE_TICKS = 200;

    public static final float TICKER_INSET = 5.0F;

    public static final int LINES_PER_ARRIVAL = 1;

    public enum HAlign {
        LEFT,
        CENTER,
        RIGHT
    }

    public record Rect(float x0, float y0, float x1, float y1) {

        public float w() {
            return this.x1 - this.x0;
        }

        public float h() {
            return this.y1 - this.y0;
        }

        public float cx() {
            return (this.x0 + this.x1) * 0.5F;
        }

        public float cy() {
            return (this.y0 + this.y1) * 0.5F;
        }

        public float x(final float ratio) {
            return this.x0 + w() * ratio;
        }

        public float y(final float ratio) {
            return this.y0 + h() * ratio;
        }
    }

    public record TextStyle(float sizeRatio, int color, float xRatio, HAlign align, float maxWidthRatio) {
    }

    public record Row(Rect card, float padRatio, float gapRatio, float labelXInset,
                      TextStyle label, TextStyle labelSub,
                      TextStyle dest, TextStyle destSub,
                      TextStyle count, TextStyle unit) {
    }

    public record BrtRow(Rect card, float padRatio, float gapRatio,
                         TextStyle dest, TextStyle route, TextStyle about,
                         TextStyle count, TextStyle unit) {
    }

    public record Clock(Rect card, float padRatio, float gapRatio, TextStyle date, TextStyle time) {
    }

    public record Metro(Clock clock, Rect ad, Rect ticker, TextStyle tickerText, Row[] rows) {
    }

    public record Brt(Clock clock, Rect ad, Rect ticker, TextStyle tickerText, BrtRow[] rows) {
    }

    private static final Clock METRO_CLOCK = new Clock(
            new Rect(7, 6, 169, 47), 0.12F, 0.10F,

            new TextStyle(0.22F, COLOR_WHITE, 0.33F, HAlign.LEFT, 0.62F),
            new TextStyle(0.30F, COLOR_WHITE, 0.33F, HAlign.LEFT, 0.62F));

    private static final Row[] METRO_ROWS = {
            metroRow(new Rect(7, 51, 169, 107)),
            metroRow(new Rect(7, 111, 169, 166)),
            metroRow(new Rect(7, 172, 169, 227))
    };

    private static Row metroRow(final Rect card) {

        return new Row(card, 0.07F, 0.05F, 9.0F,
                new TextStyle(0.18F, COLOR_WHITE, 0, HAlign.LEFT, 0),
                new TextStyle(0.105F, COLOR_WHITE, 0, HAlign.LEFT, 0),
                new TextStyle(0.27F, COLOR_WHITE, 0, HAlign.LEFT, 0),
                new TextStyle(0.125F, COLOR_WHITE, 0, HAlign.LEFT, 0),

                new TextStyle(0.36F, COLOR_WHITE, 0, HAlign.LEFT, 0),
                new TextStyle(0.16F, COLOR_WHITE, 0, HAlign.LEFT, 0));
    }

    public static final Metro METRO = new Metro(
            METRO_CLOCK,

            new Rect(179, 33, 512, 198),

            new Rect(178, 199, 501, 227),

            new TextStyle(0.52F, COLOR_WHITE, 0.5F, HAlign.CENTER, 1.0F),
            METRO_ROWS);

    private static final Clock BRT_CLOCK = new Clock(
            new Rect(9, 9, 167, 70), 0.12F, 0.10F,

            new TextStyle(0.15F, COLOR_WHITE, 0.41F, HAlign.LEFT, 0.57F),
            new TextStyle(0.20F, COLOR_WHITE, 0.41F, HAlign.LEFT, 0.57F));

    private static final BrtRow[] BRT_ROWS = {
            brtRow(new Rect(9, 78, 167, 147)),
            brtRow(new Rect(9, 156, 167, 225))
    };

    private static BrtRow brtRow(final Rect card) {

        final float x = 13.0F / card.w();
        return new BrtRow(card, 0.10F, 0.12F,
                new TextStyle(0.21F, COLOR_WHITE, x, HAlign.LEFT, 0.88F),

                new TextStyle(0.21F, COLOR_WHITE, x, HAlign.LEFT, 0.42F),
                new TextStyle(0.16F, COLOR_WHITE, 0, HAlign.LEFT, 0),
                new TextStyle(0.30F, COLOR_WHITE, 0, HAlign.LEFT, 0),
                new TextStyle(0.15F, COLOR_WHITE, 0, HAlign.LEFT, 0));
    }

    public static final Brt BRT = new Brt(
            BRT_CLOCK,

            new Rect(179, 10, 504, 176),

            new Rect(178, 185, 504, 225),
            new TextStyle(0.38F, COLOR_WHITE, 0.5F, HAlign.CENTER, 1.0F),
            BRT_ROWS);

    public static int rowsOf(final boolean brt) {
        return brt ? BRT.rows().length : METRO.rows().length;
    }
}
