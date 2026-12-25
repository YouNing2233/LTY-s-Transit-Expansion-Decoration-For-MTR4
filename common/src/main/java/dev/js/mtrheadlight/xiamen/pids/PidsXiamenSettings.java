
package dev.js.mtrheadlight.xiamen.pids;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import dev.js.mtrheadlight.LteLog;

public final class PidsXiamenSettings {

    private static final String FILE_NAME = "lte_xiamen_pids.json";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static volatile boolean localTime = true;

    private static volatile boolean arriving = true;

    private static volatile boolean advertisements = true;

    private static volatile boolean lineStrip = true;

    private static volatile boolean hideStationSuffix;

    private static volatile int adOverride = 0;

    public static int adOverride() {
        load();
        return adOverride;
    }

    public static void setAdOverride(final int mode) {
        adOverride = Math.max(0, Math.min(2, mode));
        save();
    }

    public static boolean isAdOverridden(final boolean perScreen) {
        load();
        final java.util.List<PidsXiamenAds.Ad> set = PidsAdSetCache.activeAds();
        if (set == null || set.isEmpty()) {
            return false;
        }
        return adOverride == 2 || (adOverride == 1 && !perScreen);
    }

    private static volatile boolean loaded;

    private PidsXiamenSettings() {
    }

    private static Path file() {
        return dev.js.mtrheadlight.platform.LoaderCompat.getConfigDir().resolve(FILE_NAME);
    }

    public static boolean localTime() {
        load();
        return localTime;
    }

    public static boolean arriving() {
        load();
        return arriving;
    }

    public static boolean advertisements() {
        load();
        return advertisements;
    }

    public static void setLocalTime(final boolean on) {
        localTime = on;
        save();
    }

    public static void setArriving(final boolean on) {
        arriving = on;
        save();
    }

    public static void setAdvertisements(final boolean on) {
        advertisements = on;
        save();
    }

    public static boolean lineStrip() {
        load();
        return lineStrip;
    }

    public static void setLineStrip(final boolean on) {
        lineStrip = on;
        save();
    }

    public static boolean hideStationSuffix() {
        load();
        return hideStationSuffix;
    }

    public static void setHideStationSuffix(final boolean on) {
        hideStationSuffix = on;
        save();
    }

    public static java.util.List<PidsXiamenAds.Ad> applyAdOverride(
            final java.util.List<PidsXiamenAds.Ad> own, final boolean perScreen) {
        final java.util.List<PidsXiamenAds.Ad> set = PidsAdSetCache.activeAds();
        final boolean hasSet = set != null && !set.isEmpty();
        if (!hasSet) {
            return own;
        }
        if (adOverride == 2 || (adOverride == 1 && !perScreen)) {
            return set;
        }
        return own;
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            final Path path = file();
            if (!Files.isRegularFile(path)) {
                return;
            }
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                final JsonObject json = GSON.fromJson(reader, JsonObject.class);
                if (json == null) {
                    return;
                }
                localTime = bool(json, "localTime", localTime);
                arriving = bool(json, "arriving", arriving);
                advertisements = bool(json, "advertisements", advertisements);
                lineStrip = bool(json, "lineStrip", lineStrip);
                hideStationSuffix = bool(json, "hideStationSuffix", hideStationSuffix);
                if (json.has("adOverrideMode")) {
                    adOverride = Math.max(0, Math.min(2, json.get("adOverrideMode").getAsInt()));
                } else {
                    adOverride = bool(json, "forceAdSet", false) ? 2 : 0;
                }
            }
            LteLog.LOGGER.info("[lte] xiamen pids settings: localTime={} arriving={} ads={} lineStrip={} hideStationSuffix={}",
                    Boolean.valueOf(localTime), Boolean.valueOf(arriving), Boolean.valueOf(advertisements),
                    Boolean.valueOf(lineStrip), Boolean.valueOf(hideStationSuffix));
        } catch (Throwable t) {

            LteLog.LOGGER.warn("[lte] xiamen pids settings: could not read {}", FILE_NAME, t);
        }
    }

    private static boolean bool(final JsonObject json, final String key, final boolean fallback) {
        try {
            return json.has(key) && json.get(key).isJsonPrimitive()
                    ? json.get(key).getAsBoolean() : fallback;
        } catch (Throwable t) {
            return fallback;
        }
    }

    private static String string(final JsonObject json, final String key, final String fallback) {
        try {
            if (!json.has(key) || json.get(key).isJsonNull()) {
                return fallback;
            }
            final String value = json.get(key).getAsString();
            return value == null || value.isBlank() ? fallback : value;
        } catch (Throwable t) {
            return fallback;
        }
    }

    public static void save() {
        try {
            final Path path = file();
            final Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            final JsonObject json = new JsonObject();
            json.addProperty("localTime", localTime);
            json.addProperty("arriving", arriving);
            json.addProperty("advertisements", advertisements);
            json.addProperty("lineStrip", lineStrip);
            json.addProperty("hideStationSuffix", hideStationSuffix);
            json.addProperty("adOverrideMode", adOverride);
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids settings: could not write {}", FILE_NAME, t);
        }
    }
}
