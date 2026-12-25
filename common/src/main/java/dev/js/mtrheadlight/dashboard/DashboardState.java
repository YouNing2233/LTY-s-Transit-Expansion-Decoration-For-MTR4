package dev.js.mtrheadlight.dashboard;

import java.util.UUID;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

public final class DashboardState extends PersistentState {

    public static final String ID = "mtrlte_dashboard";

    private final DashboardSettings data = new DashboardSettings();

    public DashboardState() {
        DashboardCache.setServerMirror(this.data);
    }

    public DashboardState(final NbtCompound nbt) {
        this.data.readNbt(nbt);
        DashboardCache.setServerMirror(this.data);
    }

    public static DashboardState get(final MinecraftServer server) {
        if (server == null) {
            return new DashboardState();
        }
        final ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return new DashboardState();
        }
        return overworld.getPersistentStateManager()
                .getOrCreate(new PersistentState.Type<>(DashboardState::new, DashboardState::new, DataFixTypes.LEVEL), ID);
    }

    public DashboardSettings get() {
        return this.data.copy();
    }

    public void set(final DashboardSettings incoming) {
        this.data.copyEditableFrom(incoming);
        this.markDirty();
        DashboardCache.setServerMirror(this.data);
    }

    public boolean registerKnown(final UUID uuid, final String name) {
        final boolean changed = this.data.registerKnown(uuid, name);
        if (changed) {
            this.markDirty();
            DashboardCache.setServerMirror(this.data);
        }
        return changed;
    }

    public boolean ensureOwner(final MinecraftServer server, final ServerPlayerEntity player) {
        if (this.data.owner() != null || player == null) {
            return false;
        }
        if (!DashboardRules.isOwnerCandidate(server, player)
                && !Boolean.TRUE.equals(this.data.override(DashboardScope.EDIT, player.getUuid()))) {
            return false;
        }
        return this.claimOwner(player.getUuid());
    }

    public boolean claimOwner(final UUID uuid) {
        if (uuid == null || uuid.equals(this.data.owner())) {
            return false;
        }
        this.data.setOwner(uuid);
        this.markDirty();
        DashboardCache.setServerMirror(this.data);
        return true;
    }

    @Override
    public NbtCompound writeNbt(final NbtCompound nbt) {
        this.data.writeNbt(nbt);
        return nbt;
    }
}
