
package dev.js.mtrheadlight.xiamen.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class XiamenTicketMachineBlock extends XiamenMachineBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends XiamenTicketMachineBlock> getCodec() {
        return createCodec(XiamenTicketMachineBlock::new);
    }

    public static final EnumProperty<TicketUi> UI = EnumProperty.of("ui", TicketUi.class);

    private static final double[] LOWER_BOX = {0.0D, 16.0D, 0.0D, 16.0D};
    private static final double[] UPPER_BOX = {0.0D, 16.0D, 0.0D, 16.0D};

    public enum TicketUi implements StringIdentifiable {

        FANGSU("fangsu"),

        VANILLA("vanilla"),

        ECO("eco");

        private final String name;

        TicketUi(final String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return this.name;
        }

        public TicketUi next() {
            return switch (this) {
                case FANGSU -> VANILLA;
                case VANILLA -> ECO;
                case ECO -> FANGSU;
            };
        }

        public boolean poweredOff() {
            return this == ECO;
        }
    }

    public XiamenTicketMachineBlock(final AbstractBlock.Settings settings) {

        this(settings, LOWER_BOX, UPPER_BOX, "tooltip.mtrlte.ticket_machine_xiamen");
    }

    protected XiamenTicketMachineBlock(final AbstractBlock.Settings settings,
                                       final double[] lowerBox, final double[] upperBox,
                                       final String tooltipKey) {
        super(settings.luminance(state -> state.contains(UI) && state.get(UI).poweredOff()
                ? 0 : screenGlowOf(state)), lowerBox, upperBox, tooltipKey);
    }

    public static TicketUi defaultUi() {
        return FangsuTicketUi.loaded() ? TicketUi.FANGSU : TicketUi.VANILLA;
    }

    protected String screenTitleKey() {
        return "screen.mtrlte.ticket_machine";
    }

    public boolean hasLedScreen() {
        return true;
    }

    public String defaultScreenText() {
        return dev.js.mtrheadlight.machine.MachineConfig.DEFAULT_SIGN;
    }

    public int defaultTextColor() {
        return dev.js.mtrheadlight.machine.MachineConfig.DEFAULT_TEXT_COLOR;
    }

    public int defaultDisplayMode() {
        return dev.js.mtrheadlight.machine.MachineConfig.DISPLAY_FIXED;
    }

    @Override
    public BlockRenderType getRenderType(final BlockState state) {
        return this.hasLedScreen() ? BlockRenderType.INVISIBLE : super.getRenderType(state);
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new XiamenTicketMachineBlockEntity(pos, state);
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(UI);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final BlockState placed = super.getPlacementState(ctx);
        return placed == null ? null : placed.with(UI, defaultUi());
    }

    public TicketUi uiOf(final BlockState state) {
        final TicketUi ui = state.contains(UI) ? state.get(UI) : TicketUi.VANILLA;

        if (ui == TicketUi.FANGSU && !FangsuTicketUi.loaded()) {
            return TicketUi.VANILLA;
        }
        return ui;
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        final BlockPos base = lowerPos(state, pos);

        if (player.isHolding(org.mtr.mod.Items.BRUSH.get().data)) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            if (player instanceof final net.minecraft.server.network.ServerPlayerEntity serverPlayer) {

                ensureTicketEntities(world, base);
                dev.js.mtrheadlight.machine.MachineConfigNet.open(serverPlayer, pos);
            }
            return ActionResult.SUCCESS;
        }

        if (state.get(UI).poweredOff()) {
            if (!world.isClient) {
                player.sendMessage(Text.translatable("message.mtrlte.ticket_machine.powered_off"), true);
            }
            return ActionResult.SUCCESS;
        }

        if (state.get(UI) == TicketUi.FANGSU && FangsuTicketUi.loaded()) {
            if (world.isClient) {
                if (FangsuTicketUi.open(Text.translatable(screenTitleKey()), base)) {
                    return ActionResult.SUCCESS;
                }

                player.sendMessage(Text.translatable("message.mtrlte.ticket_machine.client_missing"), true);
                return ActionResult.SUCCESS;
            }

            if (!FangsuTicketUi.loaded()) {
                openVanilla(world, player);
            }
            return ActionResult.SUCCESS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        openVanilla(world, player);
        return ActionResult.SUCCESS;
    }

    private static void openVanilla(final World world, final PlayerEntity player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            final int balance = org.mtr.mod.data.TicketSystem.getBalance(
                    new org.mtr.mapping.holder.World(world),
                    new org.mtr.mapping.holder.PlayerEntity(player));
            org.mtr.mod.Init.REGISTRY.sendPacketToClient(
                    new org.mtr.mapping.holder.ServerPlayerEntity(serverPlayer),
                    new org.mtr.mod.packet.PacketOpenTicketMachineScreen(balance));
        }
    }

    private static void setUi(final World world, final BlockPos base, final TicketUi ui) {
        for (final BlockPos p : new BlockPos[]{base, base.up()}) {
            final BlockState s = world.getBlockState(p);
            if (s.getBlock() instanceof XiamenTicketMachineBlock) {
                world.setBlockState(p, s.with(UI, ui), Block.NOTIFY_ALL);
            }
        }
    }

    private static void ensureTicketEntities(final World world, final BlockPos lower) {
        if (world == null || world.isClient) {
            return;
        }
        for (final BlockPos p : new BlockPos[]{lower, lower.up()}) {
            final BlockState s = world.getBlockState(p);
            if (!(s.getBlock() instanceof final XiamenTicketMachineBlock block)
                    || world.getChunk(p).getBlockEntity(p) != null) {
                continue;
            }
            final BlockEntity be = block.createBlockEntity(p, s);
            if (be != null) {
                world.addBlockEntity(be);
                world.updateListeners(p, s, s, 3);
            }
        }
    }
}
