
package dev.js.mtrheadlight.xiamen.pids;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PidsXiamenAds {

    public static final Identifier CONFIG_ID = new Identifier("mtrlte", "pids_xiamen_ads.json");

    public static final Identifier TIANJIN_CONFIG_ID = new Identifier("tjmetro", "pids_tianjin_ads.json");

    public static final String NAMESPACE = "mtrlte";

    public static final long DEFAULT_CATEGORY = (long) NAMESPACE.hashCode();

    public record Ad(Identifier image, Text text, String url) {
    }

    public record Category(long id, String key, Text name, Text description, int color, List<Ad> ads) {
    }

    private static volatile List<Category> cache;

    private static volatile List<Ad> allAdsCache;

    private static volatile float aspectRatio = 1.82F;

    private PidsXiamenAds() {
    }

    public static float aspectRatio() {
        return aspectRatio;
    }

    public static void invalidate() {
        cache = null;
        allAdsCache = null;
    }

    public static List<Category> categories() {
        List<Category> local = cache;
        if (local != null) {
            return local;
        }
        local = load();
        cache = local;
        return local;
    }

    public static Category category(final long id) {
        for (final Category category : categories()) {
            if (category.id() == id) {
                return category;
            }
        }
        return null;
    }

    public static Category defaultCategory() {
        final List<Category> list = categories();
        if (list.isEmpty()) {
            return null;
        }
        for (final Category category : list) {
            if (category.id() == DEFAULT_CATEGORY) {
                return category;
            }
        }
        return list.get(0);
    }

    public static List<Ad> adsFor(final long[] selected) {
        if (selected == null || selected.length == 0) {
            final Category fallback = defaultCategory();
            return fallback == null ? Collections.emptyList() : fallback.ads();
        }
        final List<Ad> out = new ArrayList<>();
        for (final long id : selected) {
            final Category category = category(id);
            if (category != null) {
                out.addAll(category.ads());
            }
        }
        if (out.isEmpty()) {

            final Category fallback = defaultCategory();
            return fallback == null ? Collections.emptyList() : fallback.ads();
        }
        return Collections.unmodifiableList(out);
    }

    public static List<Ad> ads() {
        return adsFor(null);
    }

    public static List<Ad> allAds() {
        List<Ad> local = allAdsCache;
        if (local != null) {
            return local;
        }
        final List<Ad> out = new ArrayList<>();
        final Set<Identifier> seen = new LinkedHashSet<>();
        for (final Category category : categories()) {
            for (final Ad ad : category.ads()) {
                if (ad.image() == null || !seen.add(ad.image())) {
                    continue;
                }
                out.add(ad);
            }
        }
        local = Collections.unmodifiableList(out);
        allAdsCache = local;
        return local;
    }

    public static Ad adWithImage(final String image) {
        if (image == null || image.isEmpty()) {
            return null;
        }
        for (final Ad ad : allAds()) {
            if (ad.image() != null && ad.image().toString().equals(image)) {
                return ad;
            }
        }
        return null;
    }

    public static int count() {
        return ads().size();
    }

    public static Ad get(final int index) {
        final List<Ad> list = ads();
        if (list.isEmpty()) {
            return null;
        }
        final int i = ((index % list.size()) + list.size()) % list.size();
        return list.get(i);
    }

    private static List<Category> load() {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return fallback();
        }
        final Map<Long, Category> merged = new LinkedHashMap<>();
        int files = 0;
        for (final Identifier id : new Identifier[]{CONFIG_ID, TIANJIN_CONFIG_ID}) {
            try {
                for (final var resource : client.getResourceManager().getAllResources(id)) {
                    files++;
                    try (InputStream in = resource.getInputStream()) {
                        parseInto(merged, JsonParser.parseReader(
                                new InputStreamReader(in, StandardCharsets.UTF_8)));
                    } catch (Throwable t) {
                        LteLog.LOGGER.warn("[lte] xiamen pids ads: bad file inside package ({}){}",
                                resource.getResourcePackName(), t);
                    }
                }
            } catch (Throwable t) {

                LteLog.LOGGER.debug("[lte] could not read {} - skipping", id, t);
            }
        }
        if (merged.isEmpty()) {
            return fallback();
        }
        final List<Category> out = Collections.unmodifiableList(new ArrayList<>(merged.values()));
        LteLog.LOGGER.info("[lte] xiamen pids ads: {} categor(ies) from {} file(s){}",
                out.size(), files, describe(out));
        return out;
    }

    private static String describe(final List<Category> categories) {
        final MinecraftClient client = MinecraftClient.getInstance();
        final StringBuilder out = new StringBuilder();
        for (final Category category : categories) {
            out.append(' ').append(category.key()).append('(').append(category.ads().size()).append(')');
            for (final Ad ad : category.ads()) {
                String state = "?";
                try {
                    if (client != null) {
                        state = client.getResourceManager().getResource(ad.image()).isPresent()
                                ? "ok" : "MISSING";
                    }
                } catch (Throwable ignored) {
                    state = "?";
                }
                out.append(' ').append(ad.image()).append('[').append(state).append(']');
            }
        }
        return out.toString();
    }

    static void parseInto(final Map<Long, Category> out, final JsonElement root) {
        if (root == null || !root.isJsonObject()) {
            return;
        }
        final JsonObject top = root.getAsJsonObject();
        readAspectRatio(top);
        for (final Map.Entry<String, JsonElement> entry : top.entrySet()) {
            final String key = entry.getKey();
            if (key == null || key.isBlank() || key.startsWith("_")) {
                continue;
            }
            final JsonElement sectionElement = entry.getValue();
            if (sectionElement == null || !sectionElement.isJsonObject()) {
                continue;
            }
            final JsonObject section = sectionElement.getAsJsonObject();
            final JsonElement arrayElement = section.get("advertisements");
            if (arrayElement == null || !arrayElement.isJsonArray()) {
                LteLog.LOGGER.warn("[lte] xiamen pids ads: bad category {} in {}: missing advertisement array. Skipping!",
                        key, CONFIG_ID);
                continue;
            }
            final long id = (long) key.hashCode();
            final Category existing = out.get(id);
            final List<Ad> ads = existing == null ? new ArrayList<>() : new ArrayList<>(existing.ads());

            for (final Ad ad : parseAds(key, arrayElement.getAsJsonArray())) {
                boolean seen = false;
                for (final Ad kept : ads) {
                    if (sameAd(kept, ad)) {
                        seen = true;
                        break;
                    }
                }
                if (!seen) {
                    ads.add(ad);
                }
            }
            out.put(id, new Category(id, key,
                    existing == null ? translatable(section, "name", key) : existing.name(),
                    existing == null ? translatable(section, "description", key) : existing.description(),
                    existing == null ? color(section) : existing.color(),
                    Collections.unmodifiableList(ads)));
        }
    }

    private static void readAspectRatio(final JsonObject top) {
        try {
            final JsonElement aspect = top.get("_comment_aspectRatio");
            if (aspect != null && aspect.getAsJsonPrimitive().isNumber()) {
                aspectRatio = aspect.getAsFloat();
            }
        } catch (Throwable ignored) {

        }
    }

    private static List<Ad> parseAds(final String key, final JsonArray array) {
        final List<Ad> out = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            try {
                final JsonElement entryElement = array.get(i);
                if (entryElement == null || !entryElement.isJsonObject()) {
                    continue;
                }
                final JsonObject entry = entryElement.getAsJsonObject();
                final JsonElement imageElement = entry.get("image");
                if (imageElement == null || imageElement.isJsonNull()) {
                    continue;
                }
                final Identifier image = new Identifier(imageElement.getAsString());
                final JsonElement textElement = entry.get("text");
                final Text text = textElement == null || textElement.isJsonNull()
                        ? Text.empty() : Text.translatable(textElement.getAsString());
                final JsonElement urlElement = entry.get("url");
                final String url = urlElement == null || urlElement.isJsonNull()
                        || urlElement.getAsString().isEmpty() ? null : urlElement.getAsString();
                out.add(new Ad(image, text, url));
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] xiamen pids ads: bad advertisement #{} in category {} of {}",
                        i, key, CONFIG_ID);
            }
        }
        return out;
    }

    private static Text translatable(final JsonObject section, final String field, final String fallback) {
        try {
            final JsonElement element = section.get(field);
            if (element != null && element.isJsonPrimitive()) {
                return Text.translatable(element.getAsString());
            }
        } catch (Throwable ignored) {

        }
        return Text.literal(fallback);
    }

    private static int color(final JsonObject section) {
        try {
            final JsonElement element = section.get("color");
            if (element != null && element.isJsonPrimitive()) {
                final String hex = element.getAsString().replace("#", "").trim();
                return 0xFF000000 | (Integer.parseInt(hex, 16) & 0xFFFFFF);
            }
        } catch (Throwable ignored) {

        }
        return 0xFF009845;
    }

    private static boolean sameAd(final Ad a, final Ad b) {
        if (a == null || b == null || a.image() == null || b.image() == null) {
            return a == b;
        }
        if (!a.image().equals(b.image())) {
            return false;
        }
        final String ta = a.text() == null ? "" : a.text().getString();
        final String tb = b.text() == null ? "" : b.text().getString();
        return ta.equals(tb);
    }

    private static List<Category> fallback() {
        final List<Ad> ads = new ArrayList<>(1);
        ads.add(new Ad(new Identifier(NAMESPACE, "advertisements/xiamen_scenery.png"),
                Text.translatable("ticker.mtrlte.ad_welcome"), null));
        final Category only = new Category(DEFAULT_CATEGORY, NAMESPACE,
                Text.translatable("advertisement.mtrlte.name"),
                Text.translatable("advertisement.mtrlte.description"),
                0xFF009845, Collections.unmodifiableList(ads));
        return Collections.singletonList(only);
    }
}
