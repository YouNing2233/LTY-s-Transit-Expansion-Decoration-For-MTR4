
package dev.js.mtrheadlight.machine;

public record MachineConfig(int mode, int colorSource, int custom, int line,
                            String text, boolean scroll, int caps) {

    public static final int CAP_MODE = 1;

    public static final int CAP_COLOR = 2;

    public static final int CAP_LED = 4;

    public static final String DEFAULT_TEXT = "正常服务";

    public boolean supports(final int cap) {
        return (this.caps & cap) != 0;
    }

    public MachineConfig with(final int newMode, final int newSource, final int newCustom,
                              final int newLine, final String newText, final boolean newScroll) {
        return new MachineConfig(newMode, newSource, newCustom, newLine, newText, newScroll, this.caps);
    }

    public MachineConfig normalized() {
        final String safeText = this.text == null || this.text.isBlank() ? DEFAULT_TEXT : this.text;
        return with(clamp(this.mode, 0, 2), clamp(this.colorSource, 0, 2),
                this.custom & 0xFFFFFF, this.line & 0xFFFFFF, safeText, this.scroll);
    }

    private static int clamp(final int value, final int min, final int max) {
        return Math.max(min, Math.min(max, value));
    }
}
