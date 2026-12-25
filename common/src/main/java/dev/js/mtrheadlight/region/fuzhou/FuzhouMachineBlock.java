
package dev.js.mtrheadlight.region.fuzhou;

import com.mojang.serialization.MapCodec;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class FuzhouMachineBlock extends BlockWithEntity {

    @Override
    protected MapCodec<? extends FuzhouMachineBlock> getCodec() {
        return createCodec(FuzhouMachineBlock::new);
    }

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;

    private static final float[] FALLBACK_BOX = {0.0F, 0.0F, 0.0F, 16.0F, 16.0F, 16.0F};

    private final VoxelShape[] lowerShapes = new VoxelShape[4];
    private final VoxelShape[] upperShapes = new VoxelShape[4];

    public FuzhouMachineBlock(final AbstractBlock.Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(HALF, DoubleBlockHalf.LOWER));

        final float[] lower = boxOf("fuzhou_machine_bottom", 0.0F);
        final float[] upper = boxOf("fuzhou_machine_top", 0.0F);
        for (int i = 0; i < 4; i++) {
            this.lowerShapes[i] = rotatedBox(lower, i);
            this.upperShapes[i] = rotatedBox(upper, i);
        }
    }

    private static float[] boxOf(final String rawModel, final float dy) {
        final float[] b = RawModelJson.bounds(RawModelJson.id(rawModel));
        if (b == null) {
            return FALLBACK_BOX;
        }
        return new float[]{b[0], b[1] + dy, b[2], b[3], b[4] + dy, b[5]};
    }

    public static boolean isUpper(final BlockState state) {
        return state.contains(HALF) && state.get(HALF) == DoubleBlockHalf.UPPER;
    }

    public String rawModel(final BlockState state) {
        return isUpper(state) ? "fuzhou_machine_top" : "fuzhou_machine_bottom";
    }

    public String colorModel(final BlockState state) {
        return isUpper(state) ? "fuzhou_machine_top_color" : "fuzhou_machine_bottom_color";
    }

    @Override
    public BlockRenderType getRenderType(final BlockState state) {
        return BlockRenderType.INVISIBLE;
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {

        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(HALF, DoubleBlockHalf.LOWER);
    }

    @Override
    public void onPlaced(final World world, final BlockPos pos, final BlockState state,
                         @Nullable final LivingEntity placer, final ItemStack itemStack) {
        world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_ALL);
        if (!(world.getBlockEntity(pos.up()) instanceof final FuzhouMachineBlockEntity machine)) {
            return;
        }

        final net.minecraft.nbt.NbtCompound nbt = itemStack.getNbt();
        if (nbt != null && nbt.contains(FuzhouMachineCopy.TAG_CONFIG)) {
            final net.minecraft.nbt.NbtCompound config = nbt.getCompound(FuzhouMachineCopy.TAG_CONFIG);
            final int displayMode = config.contains("DisplayMode") ? config.getInt("DisplayMode")
                    : (config.getBoolean("Scroll")
                            ? dev.js.mtrheadlight.machine.MachineConfig.DISPLAY_SCROLL
                            : dev.js.mtrheadlight.machine.MachineConfig.DISPLAY_FIXED);
            machine.applyConfig(config.getInt("Mode"), config.getInt("Source"),
                    config.getInt("Custom"), config.getInt("Line"),
                    config.contains("TextColor") ? config.getInt("TextColor") : machine.ledTextColor(),
                    config.getString("Text"), displayMode,
                    config.contains("Align") ? config.getInt("Align") : 1,
                    config.contains("Fit") ? config.getInt("Fit") : 0);
            return;
        }

        machine.applyConfig(dev.js.mtrheadlight.xiamen.machine.FangsuTicketUi.loaded()
                        ? FuzhouMachineBlockEntity.MODE_FANGSU
                        : FuzhouMachineBlockEntity.MODE_VANILLA,
                machine.colorSource(), machine.customColor(), machine.lineColor(), machine.ledTextColor(),
                machine.ledText(), machine.ledDisplayMode(), machine.ledAlign(), machine.ledFitMode());
    }

    @Override
    public void onStateReplaced(final BlockState state, final World world, final BlockPos pos,
                                final BlockState newState, final boolean moved) {
        if (!state.isOf(newState.getBlock()) && state.contains(HALF)) {
            final BlockPos other = state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos.up();
            final BlockState otherState = world.getBlockState(other);
            if (otherState.isOf(this)) {
                world.setBlockState(other, net.minecraft.block.Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public ItemStack getPickStack(final WorldView world, final BlockPos pos, final BlockState state) {
        return new ItemStack(FuzhouMachines.item());
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new FuzhouMachineBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        final int index = state.get(FACING).getHorizontal();
        return isUpper(state) ? this.upperShapes[index] : this.lowerShapes[index];
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {

        final BlockPos machinePos = isUpper(state) ? pos : pos.up();

        if (player.getStackInHand(hand).isOf(org.mtr.mod.Items.BRUSH.get().data)) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            if (player instanceof final net.minecraft.server.network.ServerPlayerEntity serverPlayer) {
                dev.js.mtrheadlight.machine.MachineConfigNet.open(serverPlayer, machinePos);
            }
            return ActionResult.SUCCESS;
        }

        final int rawMode = world.getBlockEntity(machinePos) instanceof final FuzhouMachineBlockEntity machine
                ? machine.mode() : FuzhouMachineBlockEntity.MODE_FANGSU;

        final int mode = rawMode == FuzhouMachineBlockEntity.MODE_FANGSU
                && !dev.js.mtrheadlight.xiamen.machine.FangsuTicketUi.loaded()
                ? FuzhouMachineBlockEntity.MODE_VANILLA : rawMode;

        if (mode == FuzhouMachineBlockEntity.MODE_OFF) {
            if (!world.isClient) {
                player.sendMessage(net.minecraft.text.Text.translatable(
                        "message.mtrlte.ticket_machine.powered_off"), true);
            }
            return ActionResult.SUCCESS;
        }

        if (mode == FuzhouMachineBlockEntity.MODE_FANGSU) {
            if (world.isClient) {
                if (dev.js.mtrheadlight.xiamen.machine.FangsuTicketUi.open(
                        net.minecraft.text.Text.translatable("screen.mtrlte.ticket_machine_fuzhou"), pos)) {
                    return ActionResult.SUCCESS;
                }

                player.sendMessage(net.minecraft.text.Text.translatable(
                        "message.mtrlte.ticket_machine.client_missing"), true);
                return ActionResult.SUCCESS;
            }

            if (!dev.js.mtrheadlight.xiamen.machine.FangsuTicketUi.loaded()) {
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
        if (player instanceof final net.minecraft.server.network.ServerPlayerEntity serverPlayer) {
            final int balance = org.mtr.mod.data.TicketSystem.getBalance(
                    new org.mtr.mapping.holder.World(world),
                    new org.mtr.mapping.holder.PlayerEntity(player));
            org.mtr.mod.Init.REGISTRY.sendPacketToClient(
                    new org.mtr.mapping.holder.ServerPlayerEntity(serverPlayer),
                    new org.mtr.mod.packet.PacketOpenTicketMachineScreen(balance));
        }
    }

    @Override
    public void appendTooltip(final ItemStack stack, final net.minecraft.world.BlockView world,
                              final List<Text> tooltip, final TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.mtrlte.fuzhou_ticket_machine").formatted(Formatting.GRAY));
    }

    private static VoxelShape rotatedBox(final float[] b, final int quarterTurns) {
        double x1 = b[0], y1 = b[1], z1 = b[2], x2 = b[3], y2 = b[4], z2 = b[5];
        for (int i = 0; i < quarterTurns; i++) {
            final double nx1 = 16.0D - z2;
            final double nx2 = 16.0D - z1;
            z1 = x1;
            z2 = x2;
            x1 = nx1;
            x2 = nx2;
        }
        return Block.createCuboidShape(x1, y1, z1, x2, y2, z2);
    }
}
