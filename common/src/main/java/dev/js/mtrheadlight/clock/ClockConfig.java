
package dev.js.mtrheadlight.clock;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

public final class ClockConfig {

    public static final float MIN_LENGTH = 0.1F;

    public static final float MAX_LENGTH = 50.0F;

    public static final float LENGTH_STEP = 0.1F;

    public static final float DEFAULT_FACE_RADIUS = 0.36F;

    public static final float DEFAULT_TICK_RADIUS = 0.33F;

    public static final String DEFAULT_SOUND = "minecraft:block.bell.use";

    public static final double MAX_OFFSET_MINUTES = 1440.0D;

    public enum TimeSource implements StringIdentifiable {

        MC("mc"),

        REAL("real");

        private final String id;

        TimeSource(final String id) {
            this.id = id;
        }

        @Override
        public String asString() {
            return this.id;
        }

        public String labelKey() {
            return "screen.mtrlte.clock.source." + this.id;
        }

        static TimeSource byName(final String name, final TimeSource fallback) {
            for (final TimeSource v : values()) {
                if (v.id.equalsIgnoreCase(name) || v.name().equalsIgnoreCase(name)) {
                    return v;
                }
            }
            return fallback;
        }
    }

    public enum GlowMode implements StringIdentifiable {

        OFF("off"),

        DAY("day"),

        NIGHT("night"),

        ALWAYS("always");

        private final String id;

        GlowMode(final String id) {
            this.id = id;
        }

        @Override
        public String asString() {
            return this.id;
        }

        public String labelKey() {
            return "screen.mtrlte.clock.glow." + this.id;
        }

        static GlowMode byName(final String name, final GlowMode fallback) {
            for (final GlowMode v : values()) {
                if (v.id.equalsIgnoreCase(name) || v.name().equalsIgnoreCase(name)) {
                    return v;
                }
            }
            return fallback;
        }
    }

    public enum TickStyle implements StringIdentifiable {
        NONE("none"),

        BAR("bar"),

        DOT("dot"),

        SQUARE("square"),

        TRIANGLE("triangle"),

        ARABIC("arabic"),

        ROMAN("roman");

        private final String id;

        TickStyle(final String id) {
            this.id = id;
        }

        @Override
        public String asString() {
            return this.id;
        }

        public String labelKey() {
            return "screen.mtrlte.clock.tick." + this.id;
        }

        public boolean isNumeral() {
            return this == ARABIC || this == ROMAN;
        }

        static TickStyle byName(final String name, final TickStyle fallback) {
            for (final TickStyle v : values()) {
                if (v.id.equalsIgnoreCase(name) || v.name().equalsIgnoreCase(name)) {
                    return v;
                }
            }
            return fallback;
        }
    }

    public enum ChimeMode implements StringIdentifiable {

        SINGLE("single"),

        HOURLY("hourly");

        private final String id;

        ChimeMode(final String id) {
            this.id = id;
        }

        @Override
        public String asString() {
            return this.id;
        }

        public String labelKey() {
            return "screen.mtrlte.clock.chime." + this.id;
        }

        static ChimeMode byName(final String name, final ChimeMode fallback) {
            for (final ChimeMode v : values()) {
                if (v.id.equalsIgnoreCase(name) || v.name().equalsIgnoreCase(name)) {
                    return v;
                }
            }
            return fallback;
        }
    }

    public TimeSource timeSource = TimeSource.MC;

    public GlowMode glow = GlowMode.OFF;

    public float hourLength = 0.20F;

    public float minuteLength = 0.28F;

    public float secondLength = 0.33F;

    public float faceRadius = DEFAULT_FACE_RADIUS;

    public float tickRadius = DEFAULT_TICK_RADIUS;

    public boolean showFace = true;

    public boolean showTicks = true;

    public boolean showHour = true;

    public boolean showMinute = true;

    public boolean showSecond = true;

    public boolean showHub = true;

    public int faceColor = 0xF2EAD8;

    public int hourColor = 0x1B1B1B;

    public int minuteColor = 0x1B1B1B;

    public int secondColor = 0xC0392B;

    public int hubColor = 0x1B1B1B;

    public int tickColor = 0x2A2A2A;

    public boolean chime = false;

    public String chimeSound = DEFAULT_SOUND;

    public ChimeMode chimeMode = ChimeMode.SINGLE;

    public TickStyle tickStyle = TickStyle.BAR;

    public boolean redstone = false;

    public double offsetMinutes = 0.0D;

    public ClockConfig() {
    }

    public ClockConfig copy() {
        final ClockConfig out = new ClockConfig();
        out.timeSource = this.timeSource;
        out.glow = this.glow;
        out.hourLength = this.hourLength;
        out.minuteLength = this.minuteLength;
        out.secondLength = this.secondLength;
        out.faceRadius = this.faceRadius;
        out.tickRadius = this.tickRadius;
        out.showFace = this.showFace;
        out.showTicks = this.showTicks;
        out.showHour = this.showHour;
        out.showMinute = this.showMinute;
        out.showSecond = this.showSecond;
        out.showHub = this.showHub;
        out.faceColor = this.faceColor;
        out.hourColor = this.hourColor;
        out.minuteColor = this.minuteColor;
        out.secondColor = this.secondColor;
        out.hubColor = this.hubColor;
        out.tickColor = this.tickColor;
        out.chime = this.chime;
        out.chimeSound = this.chimeSound;
        out.chimeMode = this.chimeMode;
        out.tickStyle = this.tickStyle;
        out.redstone = this.redstone;
        out.offsetMinutes = this.offsetMinutes;
        return out;
    }

    public void clamp() {
        if (this.timeSource == null) {
            this.timeSource = TimeSource.MC;
        }
        if (this.glow == null) {
            this.glow = GlowMode.OFF;
        }
        if (this.chimeMode == null) {
            this.chimeMode = ChimeMode.SINGLE;
        }
        if (this.tickStyle == null) {
            this.tickStyle = TickStyle.BAR;
        }
        this.hourLength = snapLength(this.hourLength, 0.20F);
        this.minuteLength = snapLength(this.minuteLength, 0.28F);
        this.secondLength = snapLength(this.secondLength, 0.33F);
        this.faceRadius = snapLength(this.faceRadius, DEFAULT_FACE_RADIUS);
        this.tickRadius = snapLength(this.tickRadius, DEFAULT_TICK_RADIUS);
        this.faceColor &= 0xFFFFFF;
        this.hourColor &= 0xFFFFFF;
        this.minuteColor &= 0xFFFFFF;
        this.secondColor &= 0xFFFFFF;
        this.hubColor &= 0xFFFFFF;
        this.tickColor &= 0xFFFFFF;
        this.chimeSound = normalizeSound(this.chimeSound);
        this.offsetMinutes = Math.max(-MAX_OFFSET_MINUTES, Math.min(MAX_OFFSET_MINUTES, this.offsetMinutes));
        if (Double.isNaN(this.offsetMinutes)) {
            this.offsetMinutes = 0.0D;
        }
    }

    public static float snapLength(final float value, final float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        float v = Math.max(MIN_LENGTH, Math.min(MAX_LENGTH, value));
        v = Math.round(v / LENGTH_STEP) * LENGTH_STEP;
        return Math.max(MIN_LENGTH, Math.min(MAX_LENGTH, v));
    }

    public static String normalizeSound(final String raw) {
        if (raw == null || raw.isEmpty()) {
            return DEFAULT_SOUND;
        }
        final Identifier id = Identifier.tryParse(raw.trim().toLowerCase(java.util.Locale.ROOT));
        return id == null ? DEFAULT_SOUND : id.toString();
    }

    public void writeNbt(final NbtCompound nbt) {
        nbt.putString("timeSource", this.timeSource.asString());
        nbt.putString("glow", this.glow.asString());
        nbt.putFloat("hourLen", this.hourLength);
        nbt.putFloat("minuteLen", this.minuteLength);
        nbt.putFloat("secondLen", this.secondLength);
        nbt.putFloat("faceRadius", this.faceRadius);
        nbt.putFloat("tickRadius", this.tickRadius);
        nbt.putBoolean("showFace", this.showFace);
        nbt.putBoolean("showTicks", this.showTicks);
        nbt.putBoolean("showHour", this.showHour);
        nbt.putBoolean("showMinute", this.showMinute);
        nbt.putBoolean("showSecond", this.showSecond);
        nbt.putBoolean("showHub", this.showHub);
        nbt.putInt("faceColor", this.faceColor);
        nbt.putInt("hourColor", this.hourColor);
        nbt.putInt("minuteColor", this.minuteColor);
        nbt.putInt("secondColor", this.secondColor);
        nbt.putInt("hubColor", this.hubColor);
        nbt.putInt("tickColor", this.tickColor);
        nbt.putBoolean("chime", this.chime);
        nbt.putString("chimeSound", this.chimeSound);
        nbt.putString("chimeMode", this.chimeMode.asString());
        nbt.putString("tickStyle", this.tickStyle.asString());
        nbt.putBoolean("redstone", this.redstone);
        nbt.putDouble("offsetMinutes", this.offsetMinutes);
    }

    public void readNbt(final NbtCompound nbt) {
        final ClockConfig fallback = new ClockConfig();
        this.timeSource = nbt.contains("timeSource")
                ? TimeSource.byName(nbt.getString("timeSource"), fallback.timeSource) : fallback.timeSource;
        this.glow = nbt.contains("glow")
                ? GlowMode.byName(nbt.getString("glow"), fallback.glow) : fallback.glow;
        this.hourLength = nbt.contains("hourLen") ? nbt.getFloat("hourLen") : fallback.hourLength;
        this.minuteLength = nbt.contains("minuteLen") ? nbt.getFloat("minuteLen") : fallback.minuteLength;
        this.secondLength = nbt.contains("secondLen") ? nbt.getFloat("secondLen") : fallback.secondLength;

        final float legacyFace = 1.08F * Math.max(this.hourLength, Math.max(this.minuteLength, this.secondLength));
        this.faceRadius = nbt.contains("faceRadius") ? nbt.getFloat("faceRadius") : legacyFace;
        this.tickRadius = nbt.contains("tickRadius") ? nbt.getFloat("tickRadius") : legacyFace * 0.92F;
        this.showFace = !nbt.contains("showFace") || nbt.getBoolean("showFace");
        this.showTicks = !nbt.contains("showTicks") || nbt.getBoolean("showTicks");
        this.showHour = !nbt.contains("showHour") || nbt.getBoolean("showHour");
        this.showMinute = !nbt.contains("showMinute") || nbt.getBoolean("showMinute");
        this.showSecond = !nbt.contains("showSecond") || nbt.getBoolean("showSecond");
        this.showHub = !nbt.contains("showHub") || nbt.getBoolean("showHub");
        this.faceColor = nbt.contains("faceColor") ? nbt.getInt("faceColor") : fallback.faceColor;
        this.hourColor = nbt.contains("hourColor") ? nbt.getInt("hourColor") : fallback.hourColor;
        this.minuteColor = nbt.contains("minuteColor") ? nbt.getInt("minuteColor") : fallback.minuteColor;
        this.secondColor = nbt.contains("secondColor") ? nbt.getInt("secondColor") : fallback.secondColor;
        this.hubColor = nbt.contains("hubColor") ? nbt.getInt("hubColor") : fallback.hubColor;
        this.tickColor = nbt.contains("tickColor") ? nbt.getInt("tickColor") : fallback.tickColor;
        this.chime = nbt.contains("chime") ? nbt.getBoolean("chime") : fallback.chime;
        this.chimeSound = nbt.contains("chimeSound") ? nbt.getString("chimeSound") : fallback.chimeSound;
        this.chimeMode = nbt.contains("chimeMode")
                ? ChimeMode.byName(nbt.getString("chimeMode"), fallback.chimeMode) : fallback.chimeMode;
        this.tickStyle = nbt.contains("tickStyle")
                ? TickStyle.byName(nbt.getString("tickStyle"), fallback.tickStyle) : fallback.tickStyle;
        this.redstone = nbt.contains("redstone") ? nbt.getBoolean("redstone") : fallback.redstone;
        this.offsetMinutes = nbt.contains("offsetMinutes") ? nbt.getDouble("offsetMinutes") : fallback.offsetMinutes;
        this.clamp();
    }

    public void writeBuf(final PacketByteBuf buf) {
        buf.writeString(this.timeSource.asString());
        buf.writeString(this.glow.asString());
        buf.writeFloat(this.hourLength);
        buf.writeFloat(this.minuteLength);
        buf.writeFloat(this.secondLength);
        buf.writeFloat(this.faceRadius);
        buf.writeFloat(this.tickRadius);
        buf.writeBoolean(this.showFace);
        buf.writeBoolean(this.showHour);
        buf.writeBoolean(this.showMinute);
        buf.writeBoolean(this.showSecond);
        buf.writeBoolean(this.showHub);
        buf.writeBoolean(this.showTicks);
        buf.writeInt(this.faceColor);
        buf.writeInt(this.hourColor);
        buf.writeInt(this.minuteColor);
        buf.writeInt(this.secondColor);
        buf.writeInt(this.hubColor);
        buf.writeInt(this.tickColor);
        buf.writeBoolean(this.chime);
        buf.writeString(this.chimeSound);
        buf.writeString(this.chimeMode.asString());
        buf.writeString(this.tickStyle.asString());
        buf.writeBoolean(this.redstone);
        buf.writeDouble(this.offsetMinutes);
    }

    public static ClockConfig readBuf(final PacketByteBuf buf) {
        final ClockConfig cfg = new ClockConfig();
        cfg.timeSource = TimeSource.byName(buf.readString(16), cfg.timeSource);
        cfg.glow = GlowMode.byName(buf.readString(16), cfg.glow);
        cfg.hourLength = buf.readFloat();
        cfg.minuteLength = buf.readFloat();
        cfg.secondLength = buf.readFloat();
        cfg.faceRadius = buf.readFloat();
        cfg.tickRadius = buf.readFloat();
        cfg.showFace = buf.readBoolean();
        cfg.showHour = buf.readBoolean();
        cfg.showMinute = buf.readBoolean();
        cfg.showSecond = buf.readBoolean();
        cfg.showHub = buf.readBoolean();
        cfg.showTicks = buf.readBoolean();
        cfg.faceColor = buf.readInt();
        cfg.hourColor = buf.readInt();
        cfg.minuteColor = buf.readInt();
        cfg.secondColor = buf.readInt();
        cfg.hubColor = buf.readInt();
        cfg.tickColor = buf.readInt();
        cfg.chime = buf.readBoolean();
        cfg.chimeSound = buf.readString(128);
        cfg.chimeMode = ChimeMode.byName(buf.readString(16), cfg.chimeMode);
        cfg.tickStyle = TickStyle.byName(buf.readString(16), cfg.tickStyle);
        cfg.redstone = buf.readBoolean();
        cfg.offsetMinutes = buf.readDouble();
        cfg.clamp();
        return cfg;
    }
}
