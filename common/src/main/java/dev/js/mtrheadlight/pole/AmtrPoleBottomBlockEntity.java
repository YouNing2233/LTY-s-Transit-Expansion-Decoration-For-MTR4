
package dev.js.mtrheadlight.pole;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class AmtrPoleBottomBlockEntity extends BlockEntity {

    public static final int MODE_AUTO = 0;

    public static final int MODE_CUSTOM = 1;

    private static final int RESOLVE_RETRY_TICKS = 100;

    private static final String TAG_MODE = "PoleMode";
    private static final String TAG_COLOR = "PoleColor";
    private static final String TAG_STATION = "PoleStation";

    private int mode = MODE_AUTO;

    private int customColor = PoleColors.WHITE;

    private int stationColor;

    private long nextResolveTick;

    public AmtrPoleBottomBlockEntity(final BlockPos pos, final BlockState state) {
        super(PoleBlocks.bottomEntityType(), pos, state);
    }

    public boolean isCustomMode() {
        return this.mode == MODE_CUSTOM;
    }

    public int customColor() {
        return this.customColor & 0xFFFFFF;
    }

    public int cacheOnlyColor() {
        if (this.mode == MODE_CUSTOM) {
            return 0xFF000000 | (this.customColor & 0xFFFFFF);
        }
        return this.stationColor == 0 ? PoleColors.WHITE : (0xFF000000 | (this.stationColor & 0xFFFFFF));
    }

    public int effectiveColor() {
        if (this.mode == MODE_CUSTOM) {
            return 0xFF000000 | (this.customColor & 0xFFFFFF);
        }
        if (this.stationColor == 0) {
            this.resolveStationColor(false);
        }
        return this.stationColor == 0 ? PoleColors.WHITE : (0xFF000000 | (this.stationColor & 0xFFFFFF));
    }

    public static void tick(final World world, final BlockPos pos, final BlockState state,
                            final AmtrPoleBottomBlockEntity pole) {
        if (world == null || world.isClient || pole == null) {
            return;
        }
        if (pole.mode == MODE_AUTO && pole.stationColor == 0) {
            pole.resolveStationColor(false);
        }
    }

    public void setCustomColor(final int rgb) {
        this.mode = MODE_CUSTOM;
        this.customColor = rgb & 0xFFFFFF;
        this.markDirty();
        this.syncToClients();
    }

    public void resetToStationColor() {
        this.mode = MODE_AUTO;
        this.customColor = PoleColors.WHITE;
        this.stationColor = 0;
        this.nextResolveTick = 0L;
        this.markDirty();
        this.ensureStationColor();
        this.syncToClients();
    }

    public void applyFromItem(final ItemStack stack) {
        if (PoleItemData.isCustom(stack)) {
            this.mode = MODE_CUSTOM;
            this.customColor = PoleItemData.color(stack);
        } else {
            this.mode = MODE_AUTO;
            this.customColor = PoleColors.WHITE;
            this.stationColor = 0;
            this.nextResolveTick = 0L;
        }
        this.markDirty();
        this.ensureStationColor();
        this.syncToClients();
    }

    public void applySynced(final int newMode, final int rgb) {
        this.mode = newMode == MODE_CUSTOM ? MODE_CUSTOM : MODE_AUTO;
        if (this.mode == MODE_CUSTOM) {
            this.customColor = rgb & 0xFFFFFF;
        } else {

            this.stationColor = rgb & 0xFFFFFF;
            this.nextResolveTick = 0L;
        }
    }

    public void ensureStationColor() {
        if (this.mode == MODE_AUTO && this.stationColor == 0) {
            this.resolveStationColor(true);
        }
    }

    private void resolveStationColor(final boolean force) {
        final World world = this.world;
        if (world == null) {
            return;
        }
        final long now = world.getTime();
        if (!force && now < this.nextResolveTick) {
            return;
        }
        this.nextResolveTick = now + RESOLVE_RETRY_TICKS;
        final int rgb = PoleColors.resolve(world, this.pos);
        if (rgb == 0) {
            return;
        }
        this.stationColor = rgb & 0xFFFFFF;
        if (!world.isClient) {

            this.markDirty();
            this.syncToClients();
        }
    }

    private void syncToClients() {
        final World world = this.world;
        if (world == null || world.isClient) {
            return;
        }
        try {
            final BlockState state = world.getBlockState(this.pos);
            world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] pole at {} could not refresh listeners", this.pos, t);
        }
        try {

            final int raw = this.mode == MODE_CUSTOM ? (this.customColor & 0xFFFFFF)
                    : (this.stationColor & 0xFFFFFF);
            PoleNet.sendSync(world, this.pos, this.mode, raw);
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] pole at {} could not push its colour", this.pos, t);
        }
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt(TAG_MODE, this.mode);
        nbt.putInt(TAG_COLOR, this.customColor & 0xFFFFFF);
        nbt.putInt(TAG_STATION, this.stationColor & 0xFFFFFF);
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        this.mode = nbt.getInt(TAG_MODE) == MODE_CUSTOM ? MODE_CUSTOM : MODE_AUTO;
        final int color = nbt.getInt(TAG_COLOR);
        this.customColor = color == 0 ? PoleColors.WHITE : (color & 0xFFFFFF);
        this.stationColor = nbt.getInt(TAG_STATION) & 0xFFFFFF;
        this.nextResolveTick = 0L;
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
