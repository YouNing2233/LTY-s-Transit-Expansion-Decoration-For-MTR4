
package dev.js.mtrheadlight.clock;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

public final class ClockGlobalState extends PersistentState {

    public static final String ID = "mtrlte_clock_global";

    private final ClockGlobalConfig data = new ClockGlobalConfig();

    public ClockGlobalState() {
    }

    public ClockGlobalState(final NbtCompound nbt) {
        final ClockGlobalConfig loaded = ClockGlobalConfig.readNbt(nbt);
        this.data.enabled = loaded.enabled;
        this.data.config = loaded.config;
    }

    public static ClockGlobalState get(final MinecraftServer server) {
        if (server == null) {
            return new ClockGlobalState();
        }
        final ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return new ClockGlobalState();
        }
        return overworld.getPersistentStateManager()
                .getOrCreate(new PersistentState.Type<>(ClockGlobalState::new, ClockGlobalState::new, DataFixTypes.LEVEL), ID);
    }

    public ClockGlobalConfig get() {
        return this.data.copy();
    }

    public boolean enabled() {
        return this.data.enabled;
    }

    public void set(final ClockGlobalConfig cfg) {
        if (cfg == null) {
            return;
        }
        final ClockGlobalConfig copy = cfg.copy();
        copy.clamp();
        this.data.enabled = copy.enabled;
        this.data.config = copy.config;
        this.markDirty();
    }

    public static ClockConfig effectiveOr(final MinecraftServer server, final ClockConfig own) {
        if (server == null) {
            return own;
        }
        final ClockGlobalState state = get(server);
        if (!state.data.enabled) {
            return own;
        }
        return state.data.config.copy();
    }

    @Override
    public NbtCompound writeNbt(final NbtCompound nbt) {
        this.data.writeNbt(nbt);
        return nbt;
    }
}
