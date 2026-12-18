
package dev.js.mtrheadlight.xiamen.dep;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.util.math.MatrixStack;

public final class DepOnWallOrient {

    private static final String FILE_NAME = "mtrlte-dep-orient.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final Mode DEFAULT = Mode.MIRROR;

    private static final int CONFIG_VERSION = 2;

    public enum Mode {
        NORMAL("normal", "基准（+X = 玩家右手）", 1, 1),
        MIRROR("mirror", "左右翻", -1, 1),
        FLIP_Y("flip", "上下翻", 1, -1),
        ROTATE("rotate", "翻 180°（上下左右都翻）", -1, -1);

        private final String id;
        private final String label;
        private final float scaleX;
        private final float scaleY;

        Mode(final String id, final String label, final int scaleX, final int scaleY) {
            this.id = id;
            this.label = label;
            this.scaleX = scaleX;
            this.scaleY = scaleY;
        }

        public String id() {
            return id;
        }

        public String label() {
            return label;
        }

        void apply(final MatrixStack matrices) {
            if (scaleX < 0 || scaleY < 0) {
                matrices.scale(scaleX, scaleY, 1.0F);
            }
        }

        public Mode next() {
            final Mode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public static Mode byId(final String raw) {
            if (raw == null) {
                return null;
            }
            final String key = raw.trim().toLowerCase(java.util.Locale.ROOT);
            for (final Mode mode : values()) {
                if (mode.id.equals(key) || mode.name().toLowerCase(java.util.Locale.ROOT).equals(key)) {
                    return mode;
                }
            }

            return switch (key) {
                case "none", "off", "base", "normal", "default" -> NORMAL;
                case "x", "h", "horizontal", "mirror_x" -> MIRROR;
                case "y", "v", "vertical", "flip_y", "flipy" -> FLIP_Y;
                case "180", "rot180", "rotate180", "both" -> ROTATE;
                default -> null;
            };
        }
    }

    private static Mode current;

    private DepOnWallOrient() {
    }

    public static Mode mode() {
        if (current == null) {
            current = read();
        }
        return current;
    }

    public static boolean flipped() {
        return mode() != Mode.NORMAL;
    }

    public static void set(final Mode mode) {
        if (mode == null) {
            return;
        }
        current = mode;
        write(mode);
        LteLog.LOGGER.info("[lte] dep orientation = {}", mode.id());
    }

    public static Mode cycle() {
        final Mode next = mode().next();
        set(next);
        return next;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static Mode read() {
        final Path path = path();
        if (!Files.exists(path)) {
            return DEFAULT;
        }
        try {
            final String json = Files.readString(path, StandardCharsets.UTF_8);
            final JsonObject object = JsonParser.parseString(json).getAsJsonObject();
            final int version = object.has("version") ? object.get("version").getAsInt() : 0;
            if (version < CONFIG_VERSION) {

                LteLog.LOGGER.info("[lte] dep orientation: {} is v{} (need v{}), using default {}",
                        path, version, CONFIG_VERSION, DEFAULT.id());
                return DEFAULT;
            }
            final Mode mode = object.has("mode")
                    ? Mode.byId(object.get("mode").getAsString())
                    : null;
            if (mode == null) {
                LteLog.LOGGER.warn("[lte] dep orientation: {} has no usable \"mode\", using {}",
                        path, DEFAULT.id());
                return DEFAULT;
            }
            LteLog.LOGGER.info("[lte] dep orientation loaded: {}", mode.id());
            return mode;
        } catch (IOException | RuntimeException e) {

            LteLog.LOGGER.warn("[lte] dep orientation: could not read {}", path, e);
            return DEFAULT;
        }
    }

    private static void write(final Mode mode) {
        final Path path = path();
        try {
            Files.createDirectories(path.getParent());
            final JsonObject object = new JsonObject();
            object.addProperty("version", CONFIG_VERSION);
            object.addProperty("mode", mode.id());
            object.addProperty("_comment", "mtrlte:dep_on_wall 的读数方向；游戏内用 /mtr_lte dep 切换");
            Files.writeString(path, GSON.toJson(object), StandardCharsets.UTF_8);
        } catch (IOException e) {

            LteLog.LOGGER.warn("[lte] dep orientation: could not write {}", path, e);
        }
    }

    public static String statusLine() {
        final Mode mode = mode();
        return "LTE：倒数器方向 = " + mode.id() + "（" + mode.label() + "）"
                + " — 下一档：" + mode.next().id()
                + "；切换：/mtr_lte dep（依次 normal → mirror → flip → rotate）";
    }
}
