
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.Font;

import dev.js.mtrheadlight.xiamen.XiamenStripPainter;

public final class PsdLcdTypeface {

    private static Font cachedCjk;
    private static Font cachedLatin;

    private PsdLcdTypeface() {
    }

    public static Font cjk() {
        if (cachedCjk == null) {
            final Font base = XiamenStripPainter.font();
            cachedCjk = base == null ? new Font(Font.SANS_SERIF, Font.BOLD, 100)
                    : base.deriveFont(Font.BOLD, 100.0F);
        }
        return cachedCjk;
    }

    public static Font latin() {
        if (cachedLatin == null) {
            final Font base = XiamenStripPainter.font();
            cachedLatin = base == null ? new Font(Font.SANS_SERIF, Font.PLAIN, 100)
                    : base.deriveFont(Font.PLAIN, 100.0F);
        }
        return cachedLatin;
    }

    public static Font digits() {
        return cjk();
    }

    public static String name(final Font font) {
        if (font == null) {
            return "-";
        }
        return font.getPSName() + "@" + Math.round(font.getSize2D())
                + (font.isBold() ? "/bold" : "/plain");
    }
}
