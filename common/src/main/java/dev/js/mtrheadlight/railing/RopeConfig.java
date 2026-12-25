package dev.js.mtrheadlight.railing;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;

public final class RopeConfig {

    public static final double MAX_SIZE = 50.0D;

    public static final double MIN_SIZE = 0.05D;

    public static final double MAX_SPACING = 50.0D;

    public static final double MAX_SAG = 10.0D;

    public static final double DEFAULT_SPACING = 0.5D;

    public static final int MAX_URL_LENGTH = 2048;

    public static final int MAX_ICON_LENGTH = 256;

    private static final String TAG_COLOR = "Color";
    private static final String TAG_ICON = "Icon";
    private static final String TAG_ICON_URL = "IconUrl";
    private static final String TAG_ICON_W = "IconWidth";
    private static final String TAG_ICON_H = "IconHeight";
    private static final String TAG_LOCK = "LockAspect";
    private static final String TAG_SPACING = "Spacing";
    private static final String TAG_SAG = "Sag";

    public int color = 0x000000;

    public String icon = "";

    public String iconUrl = "";

    public double iconWidth = 0.1D;

    public double iconHeight = 0.1D;

    public boolean lockAspect = true;

    public double spacing = DEFAULT_SPACING;

    public double sag = 0.0D;

    public RopeConfig() {
    }

    public RopeConfig copy() {
        final RopeConfig out = new RopeConfig();
        out.color = this.color;
        out.icon = this.icon;
        out.iconUrl = this.iconUrl;
        out.iconWidth = this.iconWidth;
        out.iconHeight = this.iconHeight;
        out.lockAspect = this.lockAspect;
        out.spacing = this.spacing;
        out.sag = this.sag;
        out.clamp();
        return out;
    }

    public void clamp() {
        this.color &= 0xFFFFFF;
        if (this.icon == null) {
            this.icon = "";
        }
        if (this.icon.length() > MAX_ICON_LENGTH) {
            this.icon = this.icon.substring(0, MAX_ICON_LENGTH);
        }
        this.iconUrl = sanitizeUrl(this.iconUrl);
        this.iconWidth = clampFinite(this.iconWidth, 0.1D, MIN_SIZE, MAX_SIZE);
        this.iconHeight = clampFinite(this.iconHeight, 0.1D, MIN_SIZE, MAX_SIZE);
        this.spacing = clampFinite(this.spacing, DEFAULT_SPACING, 0.0D, MAX_SPACING);
        this.sag = clampFinite(this.sag, 0.0D, 0.0D, MAX_SAG);
    }

    private static double clampFinite(final double value, final double fallback,
                                      final double min, final double max) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static boolean isHttpUrl(final String value) {
        if (value == null) {
            return false;
        }
        final String s = value.trim();
        return s.regionMatches(true, 0, "http://", 0, 7) || s.regionMatches(true, 0, "https://", 0, 8);
    }

    private static String sanitizeUrl(final String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.length() > MAX_URL_LENGTH) {
            s = s.substring(0, MAX_URL_LENGTH);
        }
        if (!isHttpUrl(s)) {
            return "";
        }
        for (int i = 0; i < s.length(); i++) {
            final char c = s.charAt(i);
            if (c <= 0x20 || c == 0x7F) {
                return "";
            }
        }
        return s;
    }

    public void writeNbt(final NbtCompound nbt) {
        nbt.putInt(TAG_COLOR, this.color & 0xFFFFFF);
        nbt.putString(TAG_ICON, this.icon == null ? "" : this.icon);
        nbt.putString(TAG_ICON_URL, this.iconUrl == null ? "" : this.iconUrl);
        nbt.putDouble(TAG_ICON_W, this.iconWidth);
        nbt.putDouble(TAG_ICON_H, this.iconHeight);
        nbt.putBoolean(TAG_LOCK, this.lockAspect);
        nbt.putDouble(TAG_SPACING, this.spacing);
        nbt.putDouble(TAG_SAG, this.sag);
    }

    public static RopeConfig readNbt(final NbtCompound nbt) {
        final RopeConfig out = new RopeConfig();
        if (nbt == null) {
            return out;
        }
        if (nbt.contains(TAG_COLOR)) {
            out.color = nbt.getInt(TAG_COLOR) & 0xFFFFFF;
        }
        if (nbt.contains(TAG_ICON)) {
            out.icon = nbt.getString(TAG_ICON);
        }
        if (nbt.contains(TAG_ICON_URL)) {
            out.iconUrl = nbt.getString(TAG_ICON_URL);
        }
        if (nbt.contains(TAG_ICON_W)) {
            out.iconWidth = nbt.getDouble(TAG_ICON_W);
        } else if (nbt.contains(TAG_ICON_W, 5)) {
            out.iconWidth = nbt.getFloat(TAG_ICON_W);
        }
        if (nbt.contains(TAG_ICON_H)) {
            out.iconHeight = nbt.getDouble(TAG_ICON_H);
        } else if (nbt.contains(TAG_ICON_H, 5)) {
            out.iconHeight = nbt.getFloat(TAG_ICON_H);
        }
        if (nbt.contains(TAG_LOCK)) {
            out.lockAspect = nbt.getBoolean(TAG_LOCK);
        }
        if (nbt.contains(TAG_SPACING)) {
            out.spacing = nbt.getDouble(TAG_SPACING);
        } else if (nbt.contains(TAG_SPACING, 5)) {
            out.spacing = nbt.getFloat(TAG_SPACING);
        }
        if (nbt.contains(TAG_SAG)) {
            out.sag = nbt.getDouble(TAG_SAG);
        } else if (nbt.contains(TAG_SAG, 5)) {
            out.sag = nbt.getFloat(TAG_SAG);
        }
        out.clamp();
        return out;
    }

    public void writeBuf(final PacketByteBuf buf) {
        buf.writeInt(this.color & 0xFFFFFF);
        buf.writeString(this.icon == null ? "" : this.icon, MAX_ICON_LENGTH);
        buf.writeString(this.iconUrl == null ? "" : this.iconUrl, MAX_URL_LENGTH);
        buf.writeDouble(this.iconWidth);
        buf.writeDouble(this.iconHeight);
        buf.writeBoolean(this.lockAspect);
        buf.writeDouble(this.spacing);
        buf.writeDouble(this.sag);
    }

    public static RopeConfig readBuf(final PacketByteBuf buf) {
        final RopeConfig out = new RopeConfig();
        out.color = buf.readInt() & 0xFFFFFF;
        out.icon = buf.readString(MAX_ICON_LENGTH);
        out.iconUrl = buf.readString(MAX_URL_LENGTH);
        out.iconWidth = buf.readDouble();
        out.iconHeight = buf.readDouble();
        out.lockAspect = buf.readBoolean();
        out.spacing = buf.readDouble();
        out.sag = buf.readDouble();
        out.clamp();
        return out;
    }
}
