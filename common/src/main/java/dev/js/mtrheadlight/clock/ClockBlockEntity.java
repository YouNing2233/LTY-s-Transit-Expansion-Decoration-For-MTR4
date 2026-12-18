
package dev.js.mtrheadlight.clock;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ClockBlockEntity extends BlockEntity {

    public static final int CATCHUP_TICKS = 26;

    private static final int CHECK_INTERVAL = 20;

    private static final int STRIKE_GAP = 8;

    private static final String TAG_CONFIG = "Clock";

    private ClockConfig config = new ClockConfig();

    private double dispPrev;

    private double dispNow;

    private boolean initialized;

    private boolean stopped;

    private double gapRemaining;

    private double gapPerTick;

    private int tickCounter;

    private int errorCounter;

    private int lastChimeHour = -1;

    private boolean chimePrimed;

    private int pendingStrikes;

    private long nextStrikeTick;

    public ClockBlockEntity(final BlockPos pos, final BlockState state) {
        super(ClockObjects.entityType(), pos, state);
    }

    public ClockConfig config() {
        return this.config.copy();
    }

    public void setConfig(final ClockConfig cfg) {
        if (cfg == null) {
            return;
        }
        final ClockConfig copy = cfg.copy();
        copy.clamp();
        this.config = copy;
        this.markDirty();
        this.syncToClients();
    }

    public void applyClientConfig(final ClockConfig cfg) {
        if (cfg == null) {
            return;
        }
        final ClockConfig copy = cfg.copy();
        copy.clamp();
        this.config = copy;
    }

    private void syncToClients() {
        final World world = this.world;
        if (world == null || world.isClient) {
            return;
        }
        try {
            final BlockState state = world.getBlockState(this.pos);
            world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] clock at {} could not refresh listeners", this.pos, t);
        }
        try {
            ClockNet.sendConfig(world, this.pos, this.config);
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] clock at {} could not push its config", this.pos, t);
        }
    }

    public ClockConfig effectiveConfig() {
        final World world = this.world;
        if (world == null) {
            return this.config;
        }
        if (world.isClient) {
            return ClockGlobalCache.effectiveOr(this.config);
        }
        return ClockGlobalState.effectiveOr(world.getServer(), this.config);
    }

    public double displaySeconds(final float tickDelta) {
        if (!this.initialized) {

            return ClockTime.displayTarget(this.world, this.effectiveConfig(), tickDelta);
        }
        double delta = this.dispNow - this.dispPrev;

        if (delta < -ClockTime.DAY_SECONDS / 2.0D) {
            delta += ClockTime.DAY_SECONDS;
        } else if (delta > ClockTime.DAY_SECONDS / 2.0D) {
            delta -= ClockTime.DAY_SECONDS;
        }
        return ClockTime.wrap(this.dispNow + delta * tickDelta);
    }

    public boolean isStopped() {
        return this.stopped;
    }

    public static void tick(final World world, final BlockPos pos, final BlockState state,
                            final ClockBlockEntity entity) {
        try {
            entity.tickOnce(world, pos, state);
        } catch (Throwable t) {

            if (entity.errorCounter++ % 200 == 0) {
                LteLog.LOGGER.warn("[lte] clock at {} failed to tick", pos, t);
            }
        }
    }

    private void tickOnce(final World world, final BlockPos pos, final BlockState state) {

        final ClockConfig cfg = this.effectiveConfig();
        final double actual = ClockTime.displayTarget(world, cfg, 0.0D);
        final boolean stop = cfg.redstone && !state.get(ClockBlock.POWERED);

        if (!this.initialized) {
            this.initialized = true;
            this.dispPrev = actual;
            this.dispNow = actual;
        }

        this.dispPrev = this.dispNow;
        if (stop) {

            this.stopped = true;
            this.gapRemaining = 0.0D;
            this.gapPerTick = 0.0D;
        } else {
            if (this.stopped) {

                this.stopped = false;
                final double gap = ClockTime.wrap(actual - this.dispNow);
                this.gapRemaining = gap;
                this.gapPerTick = gap / CATCHUP_TICKS;
            }
            if (this.gapRemaining > 0.0D) {
                this.gapRemaining = Math.max(0.0D, this.gapRemaining - this.gapPerTick);
                this.dispNow = ClockTime.wrap(actual - this.gapRemaining);
            } else {
                this.dispNow = actual;
            }
        }

        if (world.isClient) {
            return;
        }
        this.tickChime(world, pos, stop, cfg);
    }

    private void tickChime(final World world, final BlockPos pos, final boolean stop,
                           final ClockConfig cfg) {
        if (stop) {
            this.pendingStrikes = 0;
            this.nextStrikeTick = 0L;
        }

        if (this.pendingStrikes > 0) {
            if (world.getTime() >= this.nextStrikeTick) {
                world.playSound(null, pos, soundOf(cfg), SoundCategory.BLOCKS, 1.0F, 1.0F);
                this.pendingStrikes--;
                this.nextStrikeTick = world.getTime() + STRIKE_GAP;
            }

        }

        if (++this.tickCounter % CHECK_INTERVAL != 0) {
            return;
        }

        final double display = ClockTime.displayTarget(world, cfg, 0.0D);
        final int minute = ClockTime.minute(display);
        final int hour12 = ClockTime.hour12(display);

        if (!this.chimePrimed) {
            this.chimePrimed = true;
            this.lastChimeHour = minute == 0 ? hour12 : -1;
            return;
        }
        if (minute != 0) {

            this.lastChimeHour = -1;
            return;
        }
        if (!cfg.chime || stop || hour12 == this.lastChimeHour) {
            return;
        }
        this.lastChimeHour = hour12;
        this.pendingStrikes = cfg.chimeMode == ClockConfig.ChimeMode.HOURLY ? hour12 : 1;
        this.nextStrikeTick = world.getTime() + STRIKE_GAP;
        LteLog.LOGGER.debug("[lte] clock at {} chiming {}x at {}:00", pos,
                Integer.valueOf(this.pendingStrikes), Integer.valueOf(ClockTime.hour(display)));
    }

    public SoundEvent soundEvent() {
        return soundOf(this.effectiveConfig());
    }

    public static SoundEvent soundOf(final ClockConfig cfg) {
        final String raw = cfg == null ? ClockConfig.DEFAULT_SOUND : cfg.chimeSound;
        final Identifier id = Identifier.tryParse(raw == null ? ClockConfig.DEFAULT_SOUND : raw);
        if (id != null) {
            final SoundEvent event = Registries.SOUND_EVENT.getOrEmpty(id).orElse(null);
            if (event != null) {
                return event;
            }
        }
        return SoundEvents.BLOCK_BELL_USE;
    }

    public void playPreview() {
        if (this.world == null || this.world.isClient) {
            return;
        }
        this.world.playSound(null, this.pos, this.soundEvent(), SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        final NbtCompound cfg = new NbtCompound();
        this.config.writeNbt(cfg);
        nbt.put(TAG_CONFIG, cfg);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        if (nbt.contains(TAG_CONFIG)) {
            final ClockConfig cfg = new ClockConfig();
            cfg.readNbt(nbt.getCompound(TAG_CONFIG));
            this.config = cfg;
        }
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return this.createNbt();
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
