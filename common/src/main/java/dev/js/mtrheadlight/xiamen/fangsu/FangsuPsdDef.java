
package dev.js.mtrheadlight.xiamen.fangsu;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.Identifier;

public record FangsuPsdDef(String id, String nameZh, String nameEn, Identifier model, boolean flipV, Kind kind,
                           String staticGroup, List<Motion> motions, List<double[]> closeBoxes) {

    public enum Kind {

        END_DOOR,

        SCREENDOOR
    }

    public record Motion(String group, float[] pivot, float angle, float step) {

        public boolean rotating() {
            return this.angle != 0.0F;
        }
    }

    public static final String DIR = "fangsu_psd/";

    private static final String[] DUANMEN = {"brtduanmen", "mtrduanmen", "drlduanmen",
            "shlowduanmen", "shhighduanmen"};

    private static final String[] SCREENDOOR = {"low", "high"};

    private static String[] duanmenName(final String file) {
        return switch (file) {
            case "brtduanmen" -> new String[] {"厦门BRT高屏蔽门端门", "Xiamen BRT high PSD end door"};
            case "mtrduanmen" -> new String[] {"MTR低屏蔽门端门", "MTR low PSD end door"};
            case "drlduanmen" -> new String[] {"MTR迪士尼线屏蔽门端门", "MTR Disneyland Resort Line PSD end door"};
            case "shlowduanmen" -> new String[] {"上海地铁电动栏杆端门", "Shanghai Metro electric barrier end door"};
            case "shhighduanmen" -> new String[] {"上海地铁屏蔽门端门", "Shanghai Metro PSD end door"};
            default -> new String[] {file, file};
        };
    }

    public static List<FangsuPsdDef> load() {
        final List<FangsuPsdDef> out = new ArrayList<>(14);
        for (final String file : DUANMEN) {
            try {
                loadDuanmen(file, out);
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] fangsu psd: could not read {}{}.json ({})", DIR, file, t.toString());
            }
        }
        for (final String file : SCREENDOOR) {
            try {
                loadScreendoor(file, out);
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] fangsu psd: could not read {}screendoor/xiamen/{}.json ({})",
                        DIR, file, t.toString());
            }
        }
        return out;
    }

    private static void loadDuanmen(final String file, final List<FangsuPsdDef> out) {
        final JsonObject root = read(DIR + "duanmen/" + file + ".json");
        final String[] names = duanmenName(file);
        for (final JsonElement element : root.getAsJsonArray("content")) {
            final JsonObject entry = element.getAsJsonObject();
            final String rawId = entry.get("id").getAsString();
            final boolean right = rawId.endsWith("_right");
            final JsonObject sub = entry.getAsJsonObject("subModels");
            final String mainGroup = sub.get("main").getAsString();
            final String doorGroup = sub.get("door").getAsString();

            final float[] doorPos = floats(entry.getAsJsonArray("doorPos"));

            final float[] pivot = {doorPos[0] * 16.0F + 8.0F, doorPos[1] * 16.0F, doorPos[2] * 16.0F + 8.0F};

            final float angle = entry.get("doorAngle").getAsFloat() * (float) (Math.PI / 2.0);
            final List<double[]> close =
                    boxes(entry.getAsJsonObject("shape").getAsJsonArray("close"));

            out.add(new FangsuPsdDef(
                    "fangsu_psd_" + rawId,
                    names[0] + (right ? "（右）" : "（左）"),
                    names[1] + (right ? " (right)" : " (left)"),
                    new Identifier(entry.get("model").getAsString()),
                    !entry.has("flipV") || entry.get("flipV").getAsBoolean(),
                    Kind.END_DOOR,
                    mainGroup,
                    List.of(new Motion(doorGroup, pivot, angle, 0.0F)),
                    close));
        }
    }

    private static void loadScreendoor(final String file, final List<FangsuPsdDef> out) {
        final JsonObject root = read(DIR + "screendoor/xiamen/" + file + ".json");
        final Identifier model = new Identifier(root.get("model").getAsString());
        final boolean flipV = !root.has("flipV") || root.get("flipV").getAsBoolean();
        final JsonObject doors = root.getAsJsonObject("door");
        final String label = file.equals("low") ? "低" : "高";
        final String labelEn = file.equals("low") ? "low" : "high";

        for (final String side : new String[] {"left", "right"}) {
            final List<Motion> motions = new ArrayList<>(2);
            final List<double[]> close = new ArrayList<>(2);
            for (final JsonElement entryElement : doors.getAsJsonArray(side)) {
                final JsonObject entry = entryElement.getAsJsonObject();
                if (!entry.has("doors")) {
                    continue;
                }
                for (final JsonElement doorElement : entry.getAsJsonArray("doors")) {
                    final JsonObject door = doorElement.getAsJsonObject();

                    motions.add(new Motion(door.get("subModel").getAsString(), new float[] {8.0F, 0.0F, 8.0F},
                            0.0F, -door.get("step").getAsFloat()));
                    close.addAll(boxes(door.getAsJsonArray("shape")));
                }
            }
            if (motions.isEmpty()) {
                continue;
            }
            out.add(new FangsuPsdDef(
                    "fangsu_psd_screendoor_" + file + "_" + side,
                    "厦门BRT" + label + "屏蔽门（" + (side.equals("left") ? "左" : "右") + "）",
                    "Xiamen BRT " + labelEn + " PSD"
                            + (side.equals("left") ? " (left)" : " (right)"),
                    model, flipV, Kind.SCREENDOOR, null, List.copyOf(motions), List.copyOf(close)));
        }
    }

    static JsonObject read(final String path) {
        final String resource = "/assets/mtrlte/" + path;
        try (InputStream in = FangsuPsdDef.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException(resource + " is missing");
            }
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e.toString(), e);
        }
    }

    private static float[] floats(final JsonArray array) {
        final float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsFloat();
        }
        return out;
    }

    static List<double[]> boxes(final JsonArray array) {
        final List<double[]> out = new ArrayList<>(array.size());
        for (final JsonElement element : array) {
            final JsonArray box = element.getAsJsonArray();
            final double[] values = new double[6];
            for (int i = 0; i < 6; i++) {
                values[i] = box.get(i).getAsDouble();
            }

            out.add(new double[] {
                    Math.min(values[0], values[3]), Math.min(values[1], values[4]), Math.min(values[2], values[5]),
                    Math.max(values[0], values[3]), Math.max(values[1], values[4]), Math.max(values[2], values[5])});
        }
        return out;
    }
}
