package dev.js.mtrheadlight.decor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.js.mtrheadlight.LteLog;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class DecorConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final String CONFIG_FILE = "mtrlte_decor.json";

    private static final String LEGACY_FILE = "mtrlte.json";

    private static final String[] LEGACY_NAMES = {
        "mtr-external-lights.json", "mtr-headlight.json"
    };

    public static final int CONFIG_VERSION = 1;

    public static final String DOOR_LIGHT_ORANGE = "orange";
    public static final String DOOR_LIGHT_GREEN = "green";
    public static final String DOOR_LIGHT_BLUE = "blue";

    public static final String DOOR_LIGHT_RED = "red";

    private static final int FALLBACK_RGB = 0x808080;

    public int configVersion = CONFIG_VERSION;

    public boolean xiamenRouteStrip = true;

    public boolean routeStripNamesBelow = false;

    public Map<String, String> lineColors = new LinkedHashMap<>();

    public String doorLightColor = DOOR_LIGHT_ORANGE;

    public Map<String, String> doorLightByLine = new LinkedHashMap<>();

    public boolean fangsuDoorSound = true;

    private static volatile DecorConfig live = new DecorConfig();

    private DecorConfig() {
    }

    public static DecorConfig get() {
        return live;
    }

    public static DecorConfig defaults() {
        return new DecorConfig();
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
    }

    public static DecorConfig load() {
        return load(FabricLoader.getInstance().getConfigDir());
    }

    public static DecorConfig load(final Path configDir) {
        final Path path = configDir.resolve(CONFIG_FILE);
        if (Files.isRegularFile(path)) {
            try {
                final String json = Files.readString(path, StandardCharsets.UTF_8);
                final DecorConfig cfg = GSON.fromJson(json, DecorConfig.class);
                if (cfg != null) {
                    cfg.configVersion = CONFIG_VERSION;
                    live = cfg.sanitized();
                    return live;
                }
            } catch (IOException | RuntimeException e) {
                LteLog.LOGGER.warn("[lte] could not read {} - using defaults", path, e);
            }
        }
        final DecorConfig fresh = migrateLegacy(configDir).sanitized();
        live = fresh;
        fresh.save(configDir);
        return fresh;
    }

    private static DecorConfig migrateLegacy(final Path configDir) {
        final JsonObject legacy = readLegacyObject(configDir);
        final DecorConfig cfg = new DecorConfig();
        if (legacy == null) {
            return cfg;
        }
        int migrated = 0;
        final JsonElement strip = legacy.get("xiamenRouteStrip");
        if (strip != null && strip.isJsonPrimitive() && strip.getAsJsonPrimitive().isBoolean()) {
            cfg.xiamenRouteStrip = strip.getAsBoolean();
            migrated++;
        }
        final JsonElement namesBelow = legacy.get("routeStripNamesBelow");
        if (namesBelow != null && namesBelow.isJsonPrimitive() && namesBelow.getAsJsonPrimitive().isBoolean()) {
            cfg.routeStripNamesBelow = namesBelow.getAsBoolean();
            migrated++;
        }
        final JsonElement colors = legacy.get("lineColors");
        if (colors != null && colors.isJsonObject()) {
            for (final Map.Entry<String, JsonElement> e : colors.getAsJsonObject().entrySet()) {
                final JsonElement v = e.getValue();
                if (v != null && v.isJsonPrimitive()) {
                    cfg.lineColors.put(e.getKey(), v.getAsString());
                }
            }
            migrated++;
        }
        final JsonElement doorColor = legacy.get("doorLightColor");
        if (doorColor != null && doorColor.isJsonPrimitive()) {
            cfg.doorLightColor = doorColor.getAsString();
            migrated++;
        }
        final JsonElement doorByLine = legacy.get("doorLightByLine");
        if (doorByLine != null && doorByLine.isJsonObject()) {
            for (final Map.Entry<String, JsonElement> e : doorByLine.getAsJsonObject().entrySet()) {
                final JsonElement v = e.getValue();
                if (v != null && v.isJsonPrimitive()) {
                    cfg.doorLightByLine.put(e.getKey(), v.getAsString());
                }
            }
            migrated++;
        }
        if (migrated > 0) {

            LteLog.LOGGER.info(
                    "[lte] decor config: moved {} legacy key(s) from {} to {} "
                            + "(route strip / line colours / door lights)",
                    Integer.valueOf(migrated), LEGACY_FILE, CONFIG_FILE);
        }
        return cfg;
    }

    private static JsonObject readLegacyObject(final Path dir) {
        final JsonObject primary = readObject(dir.resolve(LEGACY_FILE));
        if (primary != null) {
            return primary;
        }
        for (final String name : LEGACY_NAMES) {
            final JsonObject o = readObject(dir.resolve(name));
            if (o != null) {
                return o;
            }
        }
        return null;
    }

    private static JsonObject readObject(final Path path) {
        try {
            if (!Files.isRegularFile(path)) {
                return null;
            }
            final JsonElement e = GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonElement.class);
            return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {

            return null;
        }
    }

    public void save() {
        save(FabricLoader.getInstance().getConfigDir());
    }

    public void save(final Path configDir) {
        final Path path = configDir.resolve(CONFIG_FILE);
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LteLog.LOGGER.warn("[lte] could not write {}", path, e);
        }
    }

    private DecorConfig sanitized() {
        if (lineColors == null) {
            lineColors = new LinkedHashMap<>();
        }
        if (doorLightByLine == null) {
            doorLightByLine = new LinkedHashMap<>();
        }
        lineColors = sanitizeColorMap(lineColors);
        doorLightByLine = sanitizeDoorLightMap(doorLightByLine);
        doorLightColor = normalizeDoorLightColor(doorLightColor);
        return this;
    }

    public static int parseColor(final String text, final int fallback) {
        if (text == null) {
            return fallback;
        }
        String s = text.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 6) {
            return fallback;
        }
        try {
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static String formatColor(final int rgb) {
        return String.format("#%06X", Integer.valueOf(rgb & 0xFFFFFF));
    }

    public static int fallbackRgb() {
        return FALLBACK_RGB;
    }

    public static String normalizeDoorLightColor(final String raw) {
        if (raw != null) {
            final String s = raw.trim().toLowerCase(Locale.ROOT);
            if (DOOR_LIGHT_GREEN.equals(s)) {
                return DOOR_LIGHT_GREEN;
            }
            if (DOOR_LIGHT_BLUE.equals(s)) {
                return DOOR_LIGHT_BLUE;
            }
            if (DOOR_LIGHT_ORANGE.equals(s)) {
                return DOOR_LIGHT_ORANGE;
            }
        }
        return DOOR_LIGHT_ORANGE;
    }

    private static Map<String, String> sanitizeColorMap(final Map<String, String> raw) {
        final Map<String, String> out = new LinkedHashMap<>();
        if (raw != null) {
            raw.forEach((key, value) -> {
                if (key == null || value == null) {
                    return;
                }
                final String k = key.trim();
                if (k.isEmpty()) {
                    return;
                }
                final int parsed = parseColor(value, -1);
                if (parsed >= 0) {
                    out.put(k, formatColor(parsed));
                }
            });
        }
        return out;
    }

    private static Map<String, String> sanitizeDoorLightMap(final Map<String, String> raw) {
        final Map<String, String> out = new LinkedHashMap<>();
        if (raw != null) {
            raw.forEach((key, value) -> {
                if (key == null || value == null) {
                    return;
                }
                final String k = key.trim();
                if (!k.isEmpty()) {
                    out.put(k, normalizeDoorLightColor(value));
                }
            });
        }
        return out;
    }
}
