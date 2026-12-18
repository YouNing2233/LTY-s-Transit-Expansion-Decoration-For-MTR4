
package dev.js.mtrheadlight.xiamen.eyecandy;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.Identifier;

public record EyecandyEntry(Pack pack, String key, String displayName, Identifier modelId, Identifier texture,
                            boolean flipV, float[] scale, float[] rotation, float[] translation,
                            boolean[] mirror, int glow, Identifier blockId, Identifier bakedModel, int yaw) {

    public enum Pack {

        XIAMEN("/assets/mtrlte/eyecandies/first.json"),

        NANPUTUO("/assets/mtrlte/eyecandies/nanputuo.json");

        private final String descriptor;

        Pack(final String descriptor) {
            this.descriptor = descriptor;
        }

        public String descriptor() {
            return this.descriptor;
        }
    }

    public static List<EyecandyEntry> loadAll(final Pack pack) {
        final List<EyecandyEntry> out = new ArrayList<>();
        try (InputStream in = EyecandyEntry.class.getResourceAsStream(pack.descriptor())) {
            if (in == null) {
                return out;
            }
            final JsonObject root = JsonParser.parseString(
                    new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (final var item : root.entrySet()) {
                final JsonObject json = item.getValue().getAsJsonObject();
                out.add(new EyecandyEntry(
                        pack,
                        item.getKey(),
                        string(json, "name", item.getKey()),
                        modelId(string(json, "model", "")),
                        textureId(string(json, "textureId", "")),
                        bool(json, "flipV", true),
                        triple(json, "scale", 1.0F),
                        triple(json, "rotation", 0.0F),
                        triple(json, "translation", 0.0F),
                        bools(json, "mirror"),
                        glow(json),
                        new Identifier(EyecandyBlocks.NAMESPACE,
                                "eyecandy_" + item.getKey().toLowerCase(Locale.ROOT)),
                        bakedModel(json),
                        intValue(json, "yaw", 0)));
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] eyecandy: could not parse {} ({})", pack.descriptor(), t.toString());
            out.clear();
        }
        return out;
    }

    private static int intValue(final JsonObject json, final String key, final int fallback) {
        final JsonElement element = json.get(key);
        return element == null || element.isJsonNull() ? fallback : element.getAsInt();
    }

    private static Identifier bakedModel(final JsonObject json) {
        final String raw = string(json, "baked", "");
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        return new Identifier(EyecandyBlocks.NAMESPACE, raw);
    }

    private static Identifier modelId(final String raw) {
        return new Identifier(EyecandyBlocks.NAMESPACE, pathOnly(raw));
    }

    private static Identifier textureId(final String raw) {
        String path = pathOnly(raw);
        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return new Identifier(EyecandyBlocks.NAMESPACE, path);
    }

    private static String pathOnly(final String raw) {
        final int colon = raw.indexOf(':');
        return colon < 0 ? raw : raw.substring(colon + 1);
    }

    private static String string(final JsonObject json, final String key, final String fallback) {
        return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : fallback;
    }

    private static boolean bool(final JsonObject json, final String key, final boolean fallback) {
        return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsBoolean() : fallback;
    }

    private static int glow(final JsonObject json) {
        if (!json.has("glow") || json.get("glow").isJsonNull()) {
            return 0;
        }
        try {
            return Math.max(0, Math.min(15, json.get("glow").getAsInt()));
        } catch (final RuntimeException e) {
            return 0;
        }
    }

    private static float[] triple(final JsonObject json, final String key, final float fallback) {
        final float[] out = {fallback, fallback, fallback};
        if (!json.has(key) || !json.get(key).isJsonArray()) {
            return out;
        }
        final JsonArray array = json.getAsJsonArray(key);
        for (int i = 0; i < 3 && i < array.size(); i++) {
            final JsonElement value = array.get(i);
            out[i] = value == null || value.isJsonNull() ? fallback : value.getAsFloat();
        }
        return out;
    }

    private static boolean[] bools(final JsonObject json, final String key) {
        final boolean[] out = {false, false, false};
        if (!json.has(key) || !json.get(key).isJsonArray()) {
            return out;
        }
        final JsonArray array = json.getAsJsonArray(key);
        for (int i = 0; i < 3 && i < array.size(); i++) {
            final JsonElement value = array.get(i);
            out[i] = value != null && !value.isJsonNull() && value.getAsBoolean();
        }
        return out;
    }
}
