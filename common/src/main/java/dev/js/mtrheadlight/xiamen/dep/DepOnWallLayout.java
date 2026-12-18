
package dev.js.mtrheadlight.xiamen.dep;

public final class DepOnWallLayout {

    private DepOnWallLayout() {
    }

    public static final float SCREEN_WIDTH = 96.0F;

    public static final float SCREEN_HEIGHT = 64.0F;

    public static final float SCREEN_SCALE_DIVISOR = 128.0F;

    public static final float SCREEN_CENTER_X = 8.0F / 16.0F;
    public static final float SCREEN_CENTER_Y = 8.0F / 16.0F;
    public static final float SCREEN_CENTER_Z = 11.96F / 16.0F;

    public static final float UV_LEFT = 3.0F / 16.0F;
    public static final float UV_RIGHT = 6.0F / 16.0F;
    public static final float UV_TOP = 0.0F / 16.0F;
    public static final float UV_BOTTOM = 2.0F / 16.0F;

    public static final float TEXT_LAYER_Z = -1.5F;

    public static final int FULL_LIGHT = 15728880;

    public static final int COLOR_COUNTDOWN = 0xFF00E676;

    public static final int COLOR_OVERDUE = 0xFFFF0000;

    public static final float LED_DIGIT_ASPECT = 0.50F;

    public static final float LED_SEG_THICKNESS = 0.13F;

    public static final float LED_DIGIT_GAP = 0.08F;

    public static final float LED_COLON_WIDTH = 0.18F;

    public static final float LED_INSET_Y = 5.0F;

    public static final float LED_MAX_HEIGHT = SCREEN_HEIGHT - LED_INSET_Y * 2.0F;

    public static final float INSET_X = 4.0F;

    public static final float TEXT_MAX_WIDTH = SCREEN_WIDTH - INSET_X * 2.0F;
}
