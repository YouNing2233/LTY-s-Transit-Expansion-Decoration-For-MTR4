
package dev.js.mtrheadlight.xiamen.psl;

import dev.js.mtrheadlight.LteLog;
import mtr.data.Platform;
import mtr.data.RailwayData;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class PslBlockEntity extends BlockEntity {

    private static final String TAG_ISOLATE = "Isolate";
    private static final String TAG_PLATFORM = "PlatformId";
    private static final String TAG_DESIRED = "DesiredOpen";

    private boolean isolate;

    private long platformId;

    private boolean desiredOpen;
    private int tickCounter;

    private boolean wasIsolated;

    private boolean notified;

    public PslBlockEntity(final BlockPos pos, final BlockState state) {
        super(PslObjects.entityType(), pos, state);
    }

    public boolean isolated() {
        return this.isolate;
    }

    public long platformId() {
        return this.platformId;
    }

    public void setPlatformId(final long id) {
        this.platformId = id;
        this.markDirty();
        this.sync();
    }

    public boolean desiredOpen() {
        return this.desiredOpen;
    }

    public void setDesiredOpen(final boolean value) {
        this.desiredOpen = value;
        this.markDirty();
    }

    public static void tick(final World world, final BlockPos pos, final BlockState state,
                            final PslBlockEntity entity) {
        if (world.isClient) {
            return;
        }
        PslRegistry.register(world, entity.platformId, pos);
        if (!entity.isolate) {
            if (entity.wasIsolated) {
                entity.wasIsolated = false;
                PslDoors.clearIsolation(world, entity.platformId);
            }
            return;
        }
        if (!entity.notified) {
            entity.notified = true;
            entity.wasIsolated = true;
            PslDoors.applyIsolation(world, entity.platformId, entity.desiredOpen, true);
            return;
        }
        entity.wasIsolated = true;

        if (++entity.tickCounter < 2) {
            return;
        }
        entity.tickCounter = 0;
        PslDoors.applyIsolation(world, entity.platformId, entity.desiredOpen, false);
    }

    public void setIsolate(final boolean value) {
        this.isolate = value;
        this.markDirty();
        this.sync();
    }

    public void bindPlatform(final World world, final BlockPos pos) {
        if (world.isClient) {
            return;
        }
        try {
            final RailwayData data = RailwayData.getInstance(world);
            if (data == null) {
                return;
            }

            long found = 0L;
            try {
                found = RailwayData.getClosePlatformId(data.platforms, data.dataCache, pos, 8, 6, 6);
            } catch (final Throwable ignored) {
                found = 0L;
            }

            if (found == 0L) {
                final Platform platform = RailwayData.getPlatformByPos(data.platforms, pos);
                if (platform != null) {
                    found = platform.id;
                }
            }
            if (found != 0L) {
                this.platformId = found;
                this.markDirty();
                this.sync();
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] psl: could not bind a platform", t);
        }
    }

    private void sync() {
        if (this.world == null || this.world.isClient) {
            return;
        }
        final BlockState state = this.getCachedState();
        this.world.updateListeners(this.pos, state, state, 3);
        this.world.markDirty(this.pos);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        this.isolate = nbt.getBoolean(TAG_ISOLATE);
        this.platformId = nbt.getLong(TAG_PLATFORM);
        this.desiredOpen = nbt.getBoolean(TAG_DESIRED);
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putBoolean(TAG_ISOLATE, this.isolate);
        nbt.putLong(TAG_PLATFORM, this.platformId);
        nbt.putBoolean(TAG_DESIRED, this.desiredOpen);
    }

    @Nullable
    @Override
    public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return this.createNbt();
    }
}
