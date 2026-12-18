
package dev.js.mtrheadlight.clock;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;

public final class ClockGlobalConfig {

    private static final String TAG_ENABLED = "Enabled";
    private static final String TAG_CLOCK = "Clock";

    public boolean enabled;

    public ClockConfig config;

    public ClockGlobalConfig() {
        this.enabled = false;
        this.config = new ClockConfig();
    }

    public ClockGlobalConfig(final ClockConfig config, final boolean enabled) {
        this.enabled = enabled;
        this.config = config == null ? new ClockConfig() : config.copy();
    }

    public ClockGlobalConfig copy() {
        return new ClockGlobalConfig(this.config, this.enabled);
    }

    public void clamp() {
        if (this.config == null) {
            this.config = new ClockConfig();
        }
        this.config.clamp();
    }

    public void writeNbt(final NbtCompound nbt) {
        nbt.putBoolean(TAG_ENABLED, this.enabled);
        final NbtCompound clock = new NbtCompound();
        this.config.writeNbt(clock);
        nbt.put(TAG_CLOCK, clock);
    }

    public static ClockGlobalConfig readNbt(final NbtCompound nbt) {
        final ClockGlobalConfig out = new ClockGlobalConfig();
        if (nbt == null) {
            return out;
        }
        out.enabled = nbt.getBoolean(TAG_ENABLED);
        if (nbt.contains(TAG_CLOCK)) {
            out.config.readNbt(nbt.getCompound(TAG_CLOCK));
        }
        out.clamp();
        return out;
    }

    public void writeBuf(final PacketByteBuf buf) {
        buf.writeBoolean(this.enabled);
        this.config.writeBuf(buf);
    }

    public static ClockGlobalConfig readBuf(final PacketByteBuf buf) {
        final ClockGlobalConfig out = new ClockGlobalConfig();
        out.enabled = buf.readBoolean();
        out.config = ClockConfig.readBuf(buf);
        out.clamp();
        return out;
    }
}
