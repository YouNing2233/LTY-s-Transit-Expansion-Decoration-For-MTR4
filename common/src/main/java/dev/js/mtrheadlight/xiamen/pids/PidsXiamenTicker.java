
package dev.js.mtrheadlight.xiamen.pids;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PidsXiamenTicker {

    public static final Identifier CONFIG_ID = new Identifier("mtrlte", "pids_xiamen_ticker.json");

    public static final float DEFAULT_SPEED = 40.0F;

    public static final float DEFAULT_GAP = 48.0F;

    public static final float HOLD_SECONDS = 5.0F;

    public static final float REF_FONT_PX = 14.56F;

    public record Message(String text, int color, float speed) {
    }

    private static volatile List<Message> cache;

    private static volatile float speed = DEFAULT_SPEED;
    private static volatile float gap = DEFAULT_GAP;

    private static volatile List<Message> override;

    private PidsXiamenTicker() {
    }

    public static void invalidate() {
        cache = null;
    }

    public static List<Message> messages() {
        final List<Message> local = override;
        if (local != null) {
            return local;
        }
        List<Message> cached = cache;
        if (cached == null) {
            cached = load();
            cache = cached;
        }
        return cached;
    }

    public static float speed() {
        return speed;
    }

    public static float gap() {
        return gap;
    }

    public static float pxPerSecond(final float speedPxPerSecond, final float fontPx) {
        return Math.max(1.0F, speedPxPerSecond) * Math.max(1.0F, fontPx) / REF_FONT_PX;
    }

    public static float pxPerTick(final float fontPx) {
        return pxPerSecond(speed, fontPx) / 20.0F;
    }

    public static void override(final List<Message> messages) {
        override = messages == null || messages.isEmpty()
                ? null : Collections.unmodifiableList(new ArrayList<>(messages));
    }

    public static void clearOverride() {
        override = null;
    }

    public static void draw(final MatrixStack matrices, final TextRenderer textRenderer,
                            final VertexConsumerProvider.Immediate immediate,
                            final PidsXiamenLayout.Rect bar, final float sizeRatio, final long gameTick) {
        draw(matrices, textRenderer, immediate, bar, sizeRatio, gameTick, null);
    }

    public static void draw(final MatrixStack matrices, final TextRenderer textRenderer,
                            final VertexConsumerProvider.Immediate immediate,
                            final PidsXiamenLayout.Rect bar, final float sizeRatio, final long gameTick,
                            final List<Message> messages) {
        final List<Message> list = messages == null || messages.isEmpty() ? messages() : messages;
        if (list.isEmpty() || bar == null) {
            return;
        }

        final float sizePx = sizePx(bar, sizeRatio);
        final float innerLeft = bar.x0() + PidsXiamenLayout.TICKER_INSET;
        final float innerRight = bar.x1() - PidsXiamenLayout.TICKER_INSET;
        final float innerWidth = innerRight - innerLeft;
        if (innerWidth <= 4.0F) {
            return;
        }

        final float boxTop = bar.cy() - sizePx * 0.5F;

        final int count = list.size();
        final Timing timing = timing(textRenderer, list, sizePx, innerWidth);
        if (timing.cycle() <= 0.0D) {
            return;
        }

        double t = (gameTick / 20.0D) % timing.cycle();
        for (int i = 0; i < count; i++) {
            if (t < timing.scroll()[i]) {
                if (timing.width()[i] <= innerWidth) {

                    PidsXiamenText.drawRun(matrices, textRenderer, immediate,
                            new PidsXiamenText.Segment[]{
                                    new PidsXiamenText.Segment(list.get(i).text(), sizePx, list.get(i).color())
                            },
                            (innerLeft + innerRight) * 0.5F, boxTop, sizePx,
                            PidsXiamenLayout.HAlign.CENTER, 0.0F, innerLeft, innerRight);
                    return;
                }
                final float progress = (float) (t / timing.scroll()[i]);
                final float x = innerRight - progress * (innerWidth + timing.width()[i]);
                PidsXiamenText.drawRun(matrices, textRenderer, immediate,
                        new PidsXiamenText.Segment[]{
                                new PidsXiamenText.Segment(list.get(i).text(), sizePx, list.get(i).color())
                        },
                        x, boxTop, sizePx, PidsXiamenLayout.HAlign.LEFT, 0.0F,
                        innerLeft, innerRight);
                return;
            }
            t -= timing.scroll()[i];
            if (t < timing.idle()[i]) {

                return;
            }
            t -= timing.idle()[i];
        }
    }

    private record Timing(float[] width, float[] scroll, float[] idle, double cycle, double span) {
    }

    private static Timing timing(final TextRenderer textRenderer, final List<Message> list,
                                 final float sizePx, final float innerWidth) {
        final int count = list.size();
        final float[] width = new float[count];
        final float[] scroll = new float[count];
        final float[] idle = new float[count];
        double cycle = 0.0D;
        double span = 0.0D;
        for (int i = 0; i < count; i++) {
            final Message message = list.get(i);
            final float natural = Math.max(1.0F, PidsXiamenText.width(textRenderer, message.text(), sizePx));
            width[i] = natural;

            final float rate = pxPerSecond(message.speed() > 0.0F ? message.speed() : speed, sizePx);

            final boolean fits = natural <= innerWidth;

            scroll[i] = fits ? HOLD_SECONDS : (innerWidth + width[i]) / rate;
            idle[i] = fits ? 0.0F : Math.max(0.0F, gap) / rate;
            cycle += scroll[i] + idle[i];
            span += scroll[i] + (i < count - 1 ? idle[i] : 0.0D);
        }
        return new Timing(width, scroll, idle, cycle, span);
    }

    public static float sizePx(final PidsXiamenLayout.Rect bar, final float sizeRatio) {
        return Math.max(4.0F, bar.h() * sizeRatio);
    }

    public static int scrollSpanTicks(final TextRenderer textRenderer, final List<Message> messages,
                                      final PidsXiamenLayout.Rect bar, final float sizeRatio) {
        if (textRenderer == null || messages == null || messages.isEmpty() || bar == null) {
            return 0;
        }
        final float innerWidth = (bar.x1() - PidsXiamenLayout.TICKER_INSET)
                - (bar.x0() + PidsXiamenLayout.TICKER_INSET);
        if (innerWidth <= 4.0F) {
            return 0;
        }
        final double span = timing(textRenderer, messages, sizePx(bar, sizeRatio), innerWidth).span();
        return span <= 0.0D ? 0 : Math.max(1, (int) Math.round(span * 20.0D));
    }

    private static List<Message> load() {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return Collections.emptyList();
        }
        try {
            final var resource = client.getResourceManager().getResource(CONFIG_ID);
            if (resource.isEmpty()) {

                return Collections.emptyList();
            }
            try (InputStream in = resource.get().getInputStream()) {
                final JsonElement root = JsonParser.parseReader(
                        new InputStreamReader(in, StandardCharsets.UTF_8));
                return parse(root);
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids ticker: could not read {}", CONFIG_ID, t);
            return Collections.emptyList();
        }
    }

    static List<Message> parse(final JsonElement root) {
        final List<Message> out = new ArrayList<>();
        if (root == null || !root.isJsonObject()) {
            return Collections.emptyList();
        }
        final JsonObject top = root.getAsJsonObject();

        try {
            final JsonElement speedElement = top.get("speed");
            if (speedElement != null && speedElement.getAsJsonPrimitive().isNumber()) {
                speed = speedElement.getAsFloat();
            }
            final JsonElement gapElement = top.get("gap");
            if (gapElement != null && gapElement.getAsJsonPrimitive().isNumber()) {
                gap = gapElement.getAsFloat();
            }
        } catch (Throwable ignored) {

        }

        final JsonElement messagesElement = top.get("messages");
        if (messagesElement == null || !messagesElement.isJsonArray()) {
            return Collections.emptyList();
        }
        final JsonArray array = messagesElement.getAsJsonArray();
        for (int i = 0; i < array.size(); i++) {
            try {
                final JsonElement entryElement = array.get(i);
                if (entryElement == null || !entryElement.isJsonObject()) {
                    continue;
                }
                final JsonObject entry = entryElement.getAsJsonObject();
                final JsonElement textElement = entry.get("text");
                if (textElement == null || textElement.isJsonNull()) {
                    continue;
                }
                final String text = resolve(textElement.getAsString());
                if (text.isEmpty()) {
                    continue;
                }
                int color = PidsXiamenLayout.COLOR_WHITE;
                final JsonElement colorElement = entry.get("color");
                if (colorElement != null && !colorElement.isJsonNull()) {
                    color = parseColor(colorElement.getAsString());
                }
                float own = 0.0F;
                final JsonElement speedElement = entry.get("speed");
                if (speedElement != null && speedElement.getAsJsonPrimitive().isNumber()) {
                    own = speedElement.getAsFloat();
                }
                out.add(new Message(text, color, own));
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] xiamen pids ticker: bad message #{} in {}", i, CONFIG_ID);
            }
        }
        return Collections.unmodifiableList(out);
    }

    static String resolve(final String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        try {
            final String translated = Text.translatable(raw).getString();
            return translated == null || translated.isEmpty() ? raw : translated;
        } catch (Throwable t) {
            return raw;
        }
    }

    static int parseColor(final String raw) {
        try {
            final String hex = raw.startsWith("#") ? raw.substring(1) : raw;
            final int rgb = Integer.parseInt(hex, 16);
            return 0xFF000000 | (rgb & 0xFFFFFF);
        } catch (Throwable t) {
            return PidsXiamenLayout.COLOR_WHITE;
        }
    }
}
