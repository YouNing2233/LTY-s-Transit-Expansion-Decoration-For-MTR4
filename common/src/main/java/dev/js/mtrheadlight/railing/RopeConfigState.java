package dev.js.mtrheadlight.railing;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

public final class RopeConfigState extends PersistentState {

    public static final String ID = "mtrlte_rope_fence_configs";

    private final Map<UUID, RopeConfig> perPlayer = new ConcurrentHashMap<>();

    public RopeConfigState() {
    }

    public RopeConfigState(final NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        for (final String key : nbt.getKeys()) {
            try {
                final UUID id = UUID.fromString(key);
                this.perPlayer.put(id, RopeConfig.readNbt(nbt.getCompound(key)));
            } catch (final Throwable ignored) {

            }
        }
    }

    public static RopeConfigState get(final MinecraftServer server) {
        if (server == null) {
            return new RopeConfigState();
        }
        final ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return new RopeConfigState();
        }
        return overworld.getPersistentStateManager()
                .getOrCreate(new PersistentState.Type<>(RopeConfigState::new, RopeConfigState::new, DataFixTypes.LEVEL), ID);
    }

    public RopeConfig get(final UUID player) {
        if (player == null) {
            return new RopeConfig();
        }
        final RopeConfig cfg = this.perPlayer.get(player);
        return cfg == null ? new RopeConfig() : cfg.copy();
    }

    public void set(final UUID player, final RopeConfig cfg) {
        if (player == null || cfg == null) {
            return;
        }
        final RopeConfig copy = cfg.copy();
        copy.clamp();
        this.perPlayer.put(player, copy);
        this.markDirty();

    }

    public double maxSag() {
        double best = 0.0D;
        for (final RopeConfig cfg : this.perPlayer.values()) {
            if (cfg != null && Double.isFinite(cfg.sag) && cfg.sag > best) {
                best = cfg.sag;
            }
        }
        return best;
    }

    @Override
    public NbtCompound writeNbt(final NbtCompound nbt) {
        for (final Map.Entry<UUID, RopeConfig> entry : this.perPlayer.entrySet()) {
            final NbtCompound child = new NbtCompound();
            entry.getValue().writeNbt(child);
            nbt.put(entry.getKey().toString(), child);
        }
        return nbt;
    }
}
