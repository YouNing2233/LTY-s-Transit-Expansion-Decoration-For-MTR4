
package dev.js.mtrheadlight.xiamen.machine;

import java.util.List;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

public abstract class XiamenMachineBlock extends HorizontalFacingBlock {

    public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;

    private final VoxelShape[] lowerShapes = new VoxelShape[4];
    private final VoxelShape[] upperShapes = new VoxelShape[4];

    private final String tooltipKey;

    protected static final int SCREEN_GLOW_UPPER = 8;

    protected static final int SCREEN_GLOW_LOWER = 6;

    protected static AbstractBlock.Settings screenGlow(final AbstractBlock.Settings settings) {
        return settings.luminance(XiamenMachineBlock::screenGlowOf);
    }

    protected static int screenGlowOf(final BlockState state) {
        return state.contains(HALF) && state.get(HALF) == DoubleBlockHalf.UPPER
                ? SCREEN_GLOW_UPPER : SCREEN_GLOW_LOWER;
    }

    protected XiamenMachineBlock(final AbstractBlock.Settings settings,
                                 final double[] lowerBox, final double[] upperBox,
                                 final String tooltipKey) {
        super(settings);
        for (int i = 0; i < 4; i++) {
            this.lowerShapes[i] = rotatedBox(lowerBox, i * 90);
            this.upperShapes[i] = rotatedBox(upperBox, i * 90);
        }
        this.tooltipKey = tooltipKey;
    }

    private static VoxelShape box(final double x1, final double x2, final double y1, final double y2,
                                  final double z1, final double z2) {
        return Block.createCuboidShape(x1, y1, z1, x2, y2, z2);
    }

    private static VoxelShape rotatedBox(final double[] b, final int yRotation) {
        final double minX = b[0];
        final double maxX = b[1];
        final double minZ = b[2];
        final double maxZ = b[3];
        return switch (((yRotation % 360) + 360) % 360) {
            case 90 -> box(16.0D - maxZ, 16.0D - minZ, 0.0D, 16.0D, minX, maxX);
            case 180 -> box(16.0D - maxX, 16.0D - minX, 0.0D, 16.0D, 16.0D - maxZ, 16.0D - minZ);
            case 270 -> box(minZ, maxZ, 0.0D, 16.0D, 16.0D - maxX, 16.0D - minX);
            default -> box(minX, maxX, 0.0D, 16.0D, minZ, maxZ);
        };
    }

    public static int blockRotation(final Direction facing) {
        return switch (facing) {
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
    }

    private VoxelShape shapeFor(final BlockState state) {
        final int index = blockRotation(state.get(FACING)) / 90;
        return state.get(HALF) == DoubleBlockHalf.UPPER ? this.upperShapes[index] : this.lowerShapes[index];
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);

        builder.add(FACING);
        builder.add(HALF);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final BlockPos pos = ctx.getBlockPos();
        final World world = ctx.getWorld();
        if (pos.getY() >= world.getTopY() - 1) {
            return null;
        }
        if (!world.getBlockState(pos.up()).canReplace(ctx)) {
            return null;
        }
        return getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(HALF, DoubleBlockHalf.LOWER);
    }

    @Override
    public void onPlaced(final World world, final BlockPos pos, final BlockState state,
                         final LivingEntity placer, final ItemStack itemStack) {

        BlockState placed = state;

        final net.minecraft.nbt.NbtCompound nbt = itemStack.getNbt();
        if (nbt != null && nbt.contains(dev.js.mtrheadlight.region.fuzhou.FuzhouMachineCopy.TAG_CONFIG)) {
            final net.minecraft.nbt.NbtCompound config =
                    nbt.getCompound(dev.js.mtrheadlight.region.fuzhou.FuzhouMachineCopy.TAG_CONFIG);
            final int mode = Math.max(0, Math.min(2, config.getInt("Mode")));
            if (state.getBlock() instanceof final dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock machine) {
                final var values = dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock.TicketUi.values();
                placed = state.with(dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock.UI, values[mode]);
                world.setBlockState(pos, placed, Block.NOTIFY_ALL);
            }
        }
        world.setBlockState(pos.up(), placed.with(HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_ALL);

        if (nbt != null && nbt.contains(dev.js.mtrheadlight.region.fuzhou.FuzhouMachineCopy.TAG_CONFIG)
                && world.getBlockEntity(pos.up()) instanceof final XiamenTicketMachineBlockEntity machine) {
            machine.applyCopiedConfig(nbt.getCompound(dev.js.mtrheadlight.region.fuzhou.FuzhouMachineCopy.TAG_CONFIG));
        }
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final WorldView world, final BlockPos pos) {
        if (state.get(HALF) == DoubleBlockHalf.UPPER) {
            return isHalf(world.getBlockState(pos.down()), DoubleBlockHalf.LOWER);
        }
        return pos.getY() < world.getTopY() - 1;
    }

    @Override
    public BlockState getStateForNeighborUpdate(final BlockState state, final Direction direction,
                                                final BlockState neighborState, final WorldAccess world,
                                                final BlockPos pos, final BlockPos neighborPos) {
        if (state.get(HALF) == DoubleBlockHalf.UPPER) {
            if (direction == Direction.DOWN && !isHalf(neighborState, DoubleBlockHalf.LOWER)) {
                return Blocks.AIR.getDefaultState();
            }
        } else if (direction == Direction.UP && !isHalf(neighborState, DoubleBlockHalf.UPPER)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    public BlockState onBreak(final World world, final BlockPos pos, final BlockState state,
                              final PlayerEntity player) {
        if (!world.isClient) {
            final boolean lower = state.get(HALF) == DoubleBlockHalf.LOWER;
            final BlockPos partnerPos = lower ? pos.up() : pos.down();
            if (isHalf(world.getBlockState(partnerPos), lower ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER)) {
                world.setBlockState(partnerPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
            }
            if (player == null || !player.isCreative()) {

                dropStack(world, lower ? pos : partnerPos, new ItemStack(this));
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    private boolean isHalf(final BlockState state, final DoubleBlockHalf half) {
        return state.isOf(this) && state.get(HALF) == half;
    }

    protected static BlockPos lowerPos(final BlockState state, final BlockPos pos) {
        return state.get(HALF) == DoubleBlockHalf.LOWER ? pos : pos.down();
    }

    @Override
    public void appendTooltip(final ItemStack stack, final BlockView world,
                              final List<Text> tooltip, final TooltipContext context) {
        if (this.tooltipKey != null) {
            tooltip.add(Text.translatable(this.tooltipKey).formatted(Formatting.GRAY));
        }
    }
}
