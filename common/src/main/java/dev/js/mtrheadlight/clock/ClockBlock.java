
package dev.js.mtrheadlight.clock;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class ClockBlock extends Block implements BlockEntityProvider {

    public static final DirectionProperty FACING = Properties.FACING;

    public static final BooleanProperty POWERED = Properties.POWERED;

    private static final VoxelShape SHAPE_NORTH = Block.createCuboidShape(3.0D, 3.0D, 15.0D, 13.0D, 13.0D, 16.0D);
    private static final VoxelShape SHAPE_SOUTH = Block.createCuboidShape(3.0D, 3.0D, 0.0D, 13.0D, 13.0D, 1.0D);
    private static final VoxelShape SHAPE_WEST = Block.createCuboidShape(15.0D, 3.0D, 3.0D, 16.0D, 13.0D, 13.0D);
    private static final VoxelShape SHAPE_EAST = Block.createCuboidShape(0.0D, 3.0D, 3.0D, 1.0D, 13.0D, 13.0D);
    private static final VoxelShape SHAPE_DOWN = Block.createCuboidShape(3.0D, 15.0D, 3.0D, 13.0D, 16.0D, 13.0D);
    private static final VoxelShape SHAPE_UP = Block.createCuboidShape(3.0D, 0.0D, 3.0D, 13.0D, 1.0D, 13.0D);

    public ClockBlock() {
        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.OFF_WHITE)
                .strength(0.6F)
                .sounds(BlockSoundGroup.WOOD)
                .nonOpaque()

                .dynamicBounds());
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(POWERED, Boolean.FALSE));
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    public static VoxelShape shapeFor(final Direction facing) {
        switch (facing) {
            case SOUTH:
                return SHAPE_SOUTH;
            case WEST:
                return SHAPE_WEST;
            case EAST:
                return SHAPE_EAST;
            case UP:
                return SHAPE_UP;
            case DOWN:
                return SHAPE_DOWN;
            case NORTH:
            default:
                return SHAPE_NORTH;
        }
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return VoxelShapes.empty();
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final net.minecraft.world.WorldView world,
                              final BlockPos pos) {
        return true;
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final Direction facing = ctx.getSide();
        final BlockPos pos = ctx.getBlockPos();
        final boolean powered = ctx.getWorld().isReceivingRedstonePower(pos);
        return getDefaultState().with(FACING, facing).with(POWERED, Boolean.valueOf(powered));
    }

    @Override
    public void neighborUpdate(final BlockState state, final World world, final BlockPos pos,
                               final Block block, final BlockPos sourcePos, final boolean notify) {
        if (world.isClient) {
            return;
        }
        final boolean powered = world.isReceivingRedstonePower(pos);
        if (powered != state.get(POWERED).booleanValue()) {
            world.setBlockState(pos, state.with(POWERED, Boolean.valueOf(powered)), Block.NOTIFY_ALL);
        }
    }

    @Override
    public void onBlockAdded(final BlockState state, final World world, final BlockPos pos,
                             final BlockState oldState, final boolean notify) {
        if (!world.isClient && world.isReceivingRedstonePower(pos) != state.get(POWERED).booleanValue()) {
            world.setBlockState(pos, state.with(POWERED, Boolean.valueOf(!state.get(POWERED).booleanValue())),
                    Block.NOTIFY_ALL);
        }
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new ClockBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final World world, final BlockState state,
                                                                 final BlockEntityType<T> type) {
        if (ClockObjects.entityType() != null && type != ClockObjects.entityType()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<ClockBlockEntity>) ClockBlockEntity::tick;
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        final ItemStack held = player.getStackInHand(hand);
        if (!held.isOf(org.mtr.mod.Items.BRUSH.get().data)) {
            return ActionResult.PASS;
        }
        if (world.isClient || !(player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer)) {
            return ActionResult.SUCCESS;
        }
        ClockNet.sendOpen(serverPlayer, pos,
                world.getBlockEntity(pos) instanceof ClockBlockEntity entity ? entity : null);
        return ActionResult.SUCCESS;
    }
}
