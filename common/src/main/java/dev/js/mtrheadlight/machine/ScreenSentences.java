package dev.js.mtrheadlight.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ScreenSentences {

    public static final long FIXED_SLOT_MS = 5_000L;

    public static final long FANCY_ERASE_MS = 900L;
    public static final long FANCY_FADE_MS = 900L;

    public static final long FUZHOU_FANCY_ERASE_MS = 1800L;

    private static final Pattern BRACKETED = Pattern.compile("\\[([^\\]]*)\\]");

    private ScreenSentences() {
    }

    public static List<String> parse(final String raw) {
        final List<String> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return out;
        }
        final Matcher matcher = BRACKETED.matcher(raw);
        while (matcher.find()) {
            final String sentence = matcher.group(1).trim();
            if (!sentence.isEmpty()) {
                out.add(sentence);
            }
        }
        if (out.isEmpty()) {

            final String single = raw.trim();
            if (!single.isEmpty()) {
                out.add(single);
            }
        }
        return out;
    }

    public static int fixedIndex(final int count, final long nowMs) {
        if (count <= 0) {
            return 0;
        }
        return (int) ((nowMs / FIXED_SLOT_MS) % count);
    }

    public static long fixedElapsed(final long nowMs) {
        return Math.floorMod(nowMs, FIXED_SLOT_MS);
    }

    public static float fancyAlpha(final long elapsed) {
        if (elapsed >= FANCY_FADE_MS) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, elapsed / (float) FANCY_FADE_MS));
    }

    public static float fancyVisibleTop(final long elapsed) {
        return fancyVisibleTop(elapsed, FANCY_ERASE_MS);
    }

    public static float fancyVisibleTop(final long elapsed, final long eraseMs) {
        final long start = FIXED_SLOT_MS - eraseMs;
        if (elapsed <= start) {
            return 1.0F;
        }
        final float p = Math.max(0.0F, Math.min(1.0F, (elapsed - start) / (float) eraseMs));
        return 1.0F - p;
    }

    public static long fancyEraseStart(final long eraseMs) {
        return FIXED_SLOT_MS - eraseMs;
    }
}
