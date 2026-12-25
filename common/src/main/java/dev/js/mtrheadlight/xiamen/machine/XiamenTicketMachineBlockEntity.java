package dev.js.mtrheadlight.xiamen.machine;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.machine.MachineConfig;
import dev.js.mtrheadlight.machine.MachineConfigurable;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

public class XiamenTicketMachineBlockEntity extends BlockEntity implements MachineConfigurable {

    public static final String DEFAULT_SIGN = MachineConfig.DEFAULT_SIGN;

    private static final String TAG_TEXT = "ScreenText";
    private static final String TAG_SCROLL = "ScreenScroll";
    private static final String TAG_ALIGN = "ScreenAlign";
    private static final String TAG_DISPLAY = "ScreenDisplayMode";
    private static final String TAG_FIT = "ScreenFitMode";
    private static final String TAG_TEXT_COLOR = "ScreenTextColor";
    private static final String TAG_CONFIGURED = "Configured";

    private String screenText = DEFAULT_SIGN;
    private int screenDisplayMode = MachineConfig.DISPLAY_FIXED;
    private int screenAlign = MachineConfig.ALIGN_CENTER;
    private int screenFitMode = MachineConfig.FIT_TRUNCATE;
    private int screenTextColor = MachineConfig.DEFAULT_TEXT_COLOR;
    private boolean configured;

    public XiamenTicketMachineBlockEntity(final BlockPos pos, final BlockState state) {
        this(XiamenMachines.ticketEntityType(), pos, state);
    }

    protected XiamenTicketMachineBlockEntity(final net.minecraft.block.entity.BlockEntityType<?> type,
                                             final BlockPos pos, final BlockState state) {
        super(type, pos, state == null ? Blocks.AIR.getDefaultState() : state);
        this.screenText = defaultText();
        this.screenDisplayMode = defaultDisplayMode();
        this.screenTextColor = defaultTextColor();
    }

    private String defaultText() {
        final BlockState state = this.getCachedState();
        return state.getBlock() instanceof final XiamenTicketMachineBlock block
                ? block.defaultScreenText() : DEFAULT_SIGN;
    }

    private int defaultDisplayMode() {
        final BlockState state = this.getCachedState();
        return state.getBlock() instanceof final XiamenTicketMachineBlock block
                ? block.defaultDisplayMode() : MachineConfig.DISPLAY_FIXED;
    }

    private int defaultTextColor() {
        final BlockState state = this.getCachedState();
        return state.getBlock() instanceof final XiamenTicketMachineBlock block
                ? block.defaultTextColor() : MachineConfig.DEFAULT_TEXT_COLOR;
    }

    public int screenTextColor() {
        return this.screenTextColor & 0xFFFFFF;
    }

    public String screenText() {
        return this.screenText;
    }

    public boolean screenScroll() {
        return this.screenDisplayMode == MachineConfig.DISPLAY_SCROLL;
    }

    public int screenDisplayMode() {
        return this.screenDisplayMode;
    }

    public int screenAlign() {
        return this.screenAlign;
    }

    public int screenFitMode() {
        return this.screenFitMode;
    }

    public boolean hasScreen() {
        final BlockState state = this.getCachedState();
        return state.getBlock() instanceof final XiamenTicketMachineBlock machine && machine.hasLedScreen();
    }

    private BlockPos lowerPos() {
        final BlockState state = this.getCachedState();
        if (state.contains(XiamenMachineBlock.HALF)
                && state.get(XiamenMachineBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.UPPER) {
            return this.pos.down();
        }
        return this.pos;
    }

    private BlockPos upperPos() {
        return this.lowerPos().up();
    }

    @Override
    public MachineConfig machineConfig() {
        final BlockState state = this.getWorld() != null ? this.getWorld().getBlockState(this.pos) : this.getCachedState();
        final int mode = state.getBlock() instanceof final XiamenTicketMachineBlock machine
                ? machine.uiOf(state).ordinal() : 0;
        final boolean screen = this.hasScreen();
        return new MachineConfig(mode, 0, 0xFFFFFF, 0xFFFFFF, this.screenTextColor,
                screen ? this.screenText : MachineConfig.DEFAULT_TEXT,
                this.screenDisplayMode, this.screenAlign, this.screenFitMode,
                MachineConfig.CAP_MODE | (screen ? MachineConfig.CAP_LED : 0));
    }

    @Override
    public void applyMachineConfig(final MachineConfig config) {
        final MachineConfig safe = config == null ? this.machineConfig().normalized() : config.normalized();
        final BlockState state = this.getCachedState();
        if (!(state.getBlock() instanceof final XiamenTicketMachineBlock machine)) {
            return;
        }

        final XiamenTicketMachineBlock.TicketUi[] values = XiamenTicketMachineBlock.TicketUi.values();
        final XiamenTicketMachineBlock.TicketUi ui = values[Math.max(0, Math.min(values.length - 1, safe.mode()))];
        final BlockPos lower = this.lowerPos();
        final BlockPos upper = this.upperPos();
        if (this.world != null && !this.world.isClient) {
            for (final BlockPos p : new BlockPos[]{lower, upper}) {
                final BlockState s = this.world.getBlockState(p);
                if (s.getBlock() == state.getBlock() && s.contains(XiamenTicketMachineBlock.UI)) {
                    this.world.setBlockState(p, s.with(XiamenTicketMachineBlock.UI, ui), 3);
                }
            }
        }

        if (machine.hasLedScreen()) {
            this.screenText = safe.text() == null || safe.text().isBlank() ? defaultText() : safe.text();
            this.screenDisplayMode = Math.max(0, Math.min(2, safe.displayMode()));
            this.screenAlign = Math.max(0, Math.min(2, safe.align()));
            this.screenFitMode = Math.max(0, Math.min(2, safe.fitMode()));
            this.screenTextColor = safe.textColor() & 0xFFFFFF;
            final XiamenTicketMachineBlockEntity other = this.world == null ? null
                    : (this.world.getBlockEntity(this.pos.equals(lower) ? upper : lower)
                    instanceof final XiamenTicketMachineBlockEntity found ? found : null);
            if (other != null && other != this) {
                other.screenText = this.screenText;
                other.screenDisplayMode = this.screenDisplayMode;
                other.screenAlign = this.screenAlign;
                other.screenFitMode = this.screenFitMode;
                other.screenTextColor = this.screenTextColor;
                other.configured = true;
                other.markDirty();
                other.sync();
            }
            this.markDirty();
            this.sync();
        }
        this.configured = true;
    }

    @Override
    public boolean machineConfigured() {
        return this.configured;
    }

    @Override
    public void applyMachineMode(final int mode) {
        final BlockState state = this.getCachedState();
        if (!(state.getBlock() instanceof final XiamenTicketMachineBlock machine)) {
            return;
        }
        final XiamenTicketMachineBlock.TicketUi[] values = XiamenTicketMachineBlock.TicketUi.values();
        final XiamenTicketMachineBlock.TicketUi ui = values[Math.max(0, Math.min(values.length - 1, mode))];
        final BlockPos lower = this.lowerPos();
        final BlockPos upper = this.upperPos();
        if (this.world != null && !this.world.isClient) {
            for (final BlockPos p : new BlockPos[]{lower, upper}) {
                final BlockState s = this.world.getBlockState(p);
                if (s.getBlock() == state.getBlock() && s.contains(XiamenTicketMachineBlock.UI)) {
                    this.world.setBlockState(p, s.with(XiamenTicketMachineBlock.UI, ui), 3);
                }
            }
        }
    }

    public void applyCopiedConfig(final NbtCompound config) {
        if (config == null || !this.hasScreen()) {
            return;
        }
        final String text = config.getString("Text");
        this.screenText = text == null || text.isBlank() ? defaultText() : text;
        this.screenDisplayMode = config.contains("DisplayMode") ? config.getInt("DisplayMode")
                : (config.getBoolean("Scroll") ? MachineConfig.DISPLAY_SCROLL : MachineConfig.DISPLAY_FIXED);
        this.screenAlign = config.contains("Align") ? config.getInt("Align") : MachineConfig.ALIGN_CENTER;
        this.screenFitMode = config.contains("Fit") ? config.getInt("Fit") : MachineConfig.FIT_TRUNCATE;
        this.screenTextColor = config.contains("TextColor") ? config.getInt("TextColor") : defaultTextColor();
        if (this.world != null && !this.world.isClient) {
            final XiamenTicketMachineBlockEntity other = this.world.getBlockEntity(
                    this.pos.equals(this.lowerPos()) ? this.upperPos() : this.lowerPos())
                    instanceof final XiamenTicketMachineBlockEntity found ? found : null;
            if (other != null && other != this) {
                other.screenText = this.screenText;
                other.screenDisplayMode = this.screenDisplayMode;
                other.screenAlign = this.screenAlign;
                other.screenFitMode = this.screenFitMode;
                other.screenTextColor = this.screenTextColor;
                other.configured = true;
                other.markDirty();
                other.sync();
            }
            this.markDirty();
            this.sync();
        }
        this.configured = true;
    }

    private void sync() {
        if (this.world == null || this.world.isClient) {
            return;
        }
        try {
            final BlockState state = this.world.getBlockState(this.pos);
            this.world.updateListeners(this.pos, state, state, 3);
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen ticket machine could not refresh listeners", t);
        }
    }

    @Override
    public void readNbt(final NbtCompound nbt) {
        super.readNbt(nbt);
        this.screenText = nbt.contains(TAG_TEXT) ? nbt.getString(TAG_TEXT) : defaultText();
        this.screenDisplayMode = nbt.contains(TAG_DISPLAY) ? nbt.getInt(TAG_DISPLAY)
                : (nbt.contains(TAG_SCROLL)
                        ? (nbt.getBoolean(TAG_SCROLL) ? MachineConfig.DISPLAY_SCROLL : MachineConfig.DISPLAY_FIXED)
                        : defaultDisplayMode());
        this.screenAlign = nbt.contains(TAG_ALIGN) ? nbt.getInt(TAG_ALIGN) : MachineConfig.ALIGN_CENTER;
        this.screenFitMode = nbt.contains(TAG_FIT) ? nbt.getInt(TAG_FIT) : MachineConfig.FIT_TRUNCATE;
        this.screenTextColor = nbt.contains(TAG_TEXT_COLOR) ? nbt.getInt(TAG_TEXT_COLOR) : defaultTextColor();
        this.configured = nbt.getBoolean(TAG_CONFIGURED);
    }

    @Override
    public void writeNbt(final NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putString(TAG_TEXT, this.screenText);
        nbt.putBoolean(TAG_SCROLL, this.screenScroll());
        nbt.putInt(TAG_ALIGN, this.screenAlign);
        nbt.putInt(TAG_DISPLAY, this.screenDisplayMode);
        nbt.putInt(TAG_FIT, this.screenFitMode);
        nbt.putInt(TAG_TEXT_COLOR, this.screenTextColor);
        nbt.putBoolean(TAG_CONFIGURED, this.configured);
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt() {
        return this.createNbt();
    }
}
