package dev.js.mtrheadlight.ui;

import net.minecraft.client.gui.DrawContext;

public final class LtedUi {

    public static final int ARGB_OVERLAY = 0xC0101010;

    public static final int ARGB_BACKGROUND = 0xFF121212;

    public static final int ARGB_GRAY = 0xFF666666;

    public static final int ARGB_LIGHT_GRAY = 0xFFAAAAAA;

    public static final int PANEL_WIDTH = 144;
    public static final int LINE_HEIGHT = 10;
    public static final int SQUARE_SIZE = 20;

    private LtedUi() {
    }

    public static void overlay(final DrawContext context, final int width, final int height) {
        context.fill(0, 0, width, height, ARGB_OVERLAY);
    }

    public static void panel(final DrawContext context, final int x, final int y, final int w, final int h) {
        context.fill(x, y, x + w, y + h, ARGB_BACKGROUND);
        context.fill(x, y, x + w, y + 1, ARGB_GRAY);
    }

    public static void divider(final DrawContext context, final int x, final int y, final int w) {
        context.fill(x, y, x + w, y + 1, ARGB_GRAY);
    }
}
