
package dev.js.mtrheadlight.xiamen.pids;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

public final class PidsAdSetState extends PersistentState {

    public static final String ID = "mtrlte_pids_ad_set";

    private final PidsAdSet data = new PidsAdSet();

    public PidsAdSetState() {
    }

    public PidsAdSetState(final NbtCompound nbt) {
        this.data.copyFrom(PidsAdSet.readNbt(nbt));
    }

    public static PidsAdSetState get(final MinecraftServer server) {
        if (server == null) {
            return new PidsAdSetState();
        }
        final ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return new PidsAdSetState();
        }
        return overworld.getPersistentStateManager()
                .getOrCreate(new PersistentState.Type<>(PidsAdSetState::new, PidsAdSetState::new, DataFixTypes.LEVEL), ID);
    }

    public PidsAdSet get() {
        return this.data.copy();
    }

    public void set(final PidsAdSet set) {
        this.data.copyFrom(set);
        this.markDirty();
    }

    @Override
    public NbtCompound writeNbt(final NbtCompound nbt) {
        return this.data.writeNbt(nbt);
    }
}
