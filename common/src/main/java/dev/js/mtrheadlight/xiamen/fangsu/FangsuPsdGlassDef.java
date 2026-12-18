
package dev.js.mtrheadlight.xiamen.fangsu;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.Identifier;

public record FangsuPsdGlassDef(String id, String nameZh, String nameEn, Identifier model, boolean flipV,
                                List<Form> left, List<Form> right, int defaultLeft, int defaultRight,
                                List<AutoRule> auto) {

    public record Form(String key, String group, List<double[]> shape) {
    }

    public static final String AUTO_KEY = "auto";

    public record AutoRule(List<Condition> conditions, boolean always, String left, String right) {

        public boolean matches(final String leftBlock, final String rightBlock) {
            if (this.always) {
                return true;
            }
            if (this.conditions.isEmpty()) {
                return false;
            }
            for (final Condition condition : this.conditions) {
                final String actual = value(condition.key(), leftBlock, rightBlock);
                if (condition.negate() ? condition.value().equals(actual)
                        : !condition.value().equals(actual)) {
                    return false;
                }
            }
            return true;
        }
    }

    public record Condition(String key, String value, boolean negate) {
    }

    public static final String SCREENDOOR_DOOR = "SCREENDOOR_DOOR";

    public static final String SCREENDOOR_GLASS = "SCREENDOOR_GLASS";

    public static final String NULL = "NULL";

    public static String value(final String key, final String leftBlock, final String rightBlock) {
        return switch (key) {
            case "LEFT_BLOCK" -> leftBlock;
            case "RIGHT_BLOCK" -> rightBlock;

            default -> NULL;
        };
    }

    private static final String[] FILES = {"high"};

    private static final String DEFAULT_KEY = "glass";

    public static String langKey(final String formKey) {
        return "block.mtrlte.fangsu_psd_glass_form." + formKey;
    }

    public Form leftForm(final int index) {
        return at(this.left, index);
    }

    public Form rightForm(final int index) {
        return at(this.right, index);
    }

    public int leftIndexOf(final String key) {
        return indexOf(this.left, key);
    }

    public int rightIndexOf(final String key) {
        return indexOf(this.right, key);
    }

    private static int indexOf(final List<Form> forms, final String key) {
        if (key == null) {
            return -1;
        }
        for (int i = 0; i < forms.size(); i++) {
            if (forms.get(i).key().equals(key)) {
                return i;
            }
        }
        return -1;
    }

    private static Form at(final List<Form> forms, final int index) {
        return forms.get(Math.max(0, Math.min(forms.size() - 1, index)));
    }

    public static List<FangsuPsdGlassDef> load() {
        final List<FangsuPsdGlassDef> out = new ArrayList<>(FILES.length);
        for (final String file : FILES) {
            try {
                final FangsuPsdGlassDef def = loadOne(file);
                if (def != null) {
                    out.add(def);
                }
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] fangsu psd glass: could not read {}screendoor/xiamen/{}.json ({})",
                        FangsuPsdDef.DIR, file, t.toString());
            }
        }
        return out;
    }

    private static FangsuPsdGlassDef loadOne(final String file) {
        final JsonObject root = FangsuPsdDef.read(FangsuPsdDef.DIR + "screendoor/xiamen/" + file + ".json");
        if (!root.has("glass")) {
            return null;
        }
        final JsonObject glass = root.getAsJsonObject("glass");
        final List<Form> left = forms(glass, "left");
        final List<Form> right = forms(glass, "right");
        if (left.isEmpty() || right.isEmpty()) {
            return null;
        }
        final Identifier model = new Identifier(root.get("model").getAsString());
        final boolean flipV = !root.has("flipV") || root.get("flipV").getAsBoolean();
        final String label = file.equals("low") ? "低" : "高";
        final String labelEn = file.equals("low") ? "low" : "high";
        return new FangsuPsdGlassDef(
                "fangsu_psd_screendoor_" + file + "_glass",
                "厦门BRT屏蔽门玻璃",
                "Xiamen BRT PSD glass",
                model, flipV, left, right, defaultOf(left), defaultOf(right), autoRules(glass));
    }

    private static List<AutoRule> autoRules(final JsonObject glass) {
        final List<AutoRule> rules = new ArrayList<>(8);
        if (!glass.has("auto") || !glass.get("auto").isJsonArray()) {
            return List.copyOf(rules);
        }
        for (final JsonElement element : glass.getAsJsonArray("auto")) {
            if (!element.isJsonObject()) {
                continue;
            }
            final JsonObject entry = element.getAsJsonObject();
            if (!entry.has("if")) {
                continue;
            }
            final List<Condition> conditions = new ArrayList<>(2);
            boolean always = false;
            final JsonElement condition = entry.get("if");
            if (condition.isJsonPrimitive()) {
                final String key = condition.getAsString();
                if ("TRUE".equals(key)) {
                    always = true;
                } else if (entry.has("is")) {
                    conditions.add(new Condition(key, entry.get("is").getAsString(), false));
                } else if (entry.has("not")) {
                    conditions.add(new Condition(key, entry.get("not").getAsString(), true));
                } else {

                    always = true;
                }
            } else if (condition.isJsonObject()) {
                for (final Map.Entry<String, JsonElement> test : condition.getAsJsonObject().entrySet()) {
                    if (!test.getValue().isJsonObject()) {
                        continue;
                    }
                    final JsonObject value = test.getValue().getAsJsonObject();
                    if (value.has("is")) {
                        conditions.add(new Condition(test.getKey(), value.get("is").getAsString(), false));
                    } else if (value.has("not")) {
                        conditions.add(new Condition(test.getKey(), value.get("not").getAsString(), true));
                    }
                }
            } else {
                continue;
            }
            rules.add(new AutoRule(List.copyOf(conditions), always,
                    entry.has("left") ? entry.get("left").getAsString() : null,
                    entry.has("right") ? entry.get("right").getAsString() : null));
        }
        return List.copyOf(rules);
    }

    private static List<Form> forms(final JsonObject glass, final String side) {
        final List<Form> forms = new ArrayList<>(4);
        if (!glass.has(side)) {
            return forms;
        }
        for (final JsonElement element : glass.getAsJsonArray(side)) {
            final JsonObject entry = element.getAsJsonObject();

            if (!entry.has("id") || !entry.has("subModel") || !entry.has("shape")) {
                continue;
            }
            forms.add(new Form(entry.get("id").getAsString(), entry.get("subModel").getAsString(),
                    FangsuPsdDef.boxes(entry.getAsJsonArray("shape"))));
        }
        return List.copyOf(forms);
    }

    private static int defaultOf(final List<Form> forms) {
        for (int i = 0; i < forms.size(); i++) {
            if (DEFAULT_KEY.equals(forms.get(i).key())) {
                return i;
            }
        }
        return 0;
    }
}
