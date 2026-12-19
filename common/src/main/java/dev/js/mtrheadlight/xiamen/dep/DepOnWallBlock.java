
package dev.js.mtrheadlight.xiamen.dep;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

public class DepOnWallBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends DepOnWallBlock> getCodec() {
        return createCodec(settings -> new DepOnWallBlock());
    }

    private static final double MIN_X = 1.0D;
    private static final double MAX_X = 15.0D;
    private static final double MIN_Y = 3.0D;
    private static final double MAX_Y = 13.0D;
    private static final double MIN_Z = 12.0D;
    private static final double MAX_Z = 16.0D;

    private static final VoxelShape SHAPE_NORTH = rotatedBox(0);
    private static final VoxelShape SHAPE_EAST = rotatedBox(90);
    private static final VoxelShape SHAPE_SOUTH = rotatedBox(180);
    private static final VoxelShape SHAPE_WEST = rotatedBox(270);

    public DepOnWallBlock() {

        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(1.2F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque());
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    private static VoxelShape box(final double x1, final double x2, final double z1, final double z2) {
        return Block.createCuboidShape(x1, MIN_Y, z1, x2, MAX_Y, z2);
    }

    private static VoxelShape rotatedBox(final int yRotation) {
        switch (((yRotation % 360) + 360) % 360) {
            case 90:

                return box(16.0D - MAX_Z, 16.0D - MIN_Z, MIN_X, MAX_X);
            case 180:
                return box(16.0D - MAX_X, 16.0D - MIN_X, 16.0D - MAX_Z, 16.0D - MIN_Z);
            case 270:
                return box(MIN_Z, MAX_Z, 16.0D - MAX_X, 16.0D - MIN_X);
            case 0:
            default:
                return box(MIN_X, MAX_X, MIN_Z, MAX_Z);
        }
    }

    public static int blockRotation(final Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;

            case NORTH, UP, DOWN -> 0;
        };
    }

    private static VoxelShape shapeFor(final Direction facing) {
        return switch (facing) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case NORTH, UP, DOWN -> SHAPE_NORTH;
        };
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    public static BlockPos supportPos(final BlockPos pos, final Direction facing) {
        return pos.offset(facing.getOpposite());
    }

    private static boolean hasSupport(final BlockState state, final WorldView world, final BlockPos pos) {
        final Direction facing = state.get(FACING);
        final BlockPos support = supportPos(pos, facing);
        return world.getBlockState(support).isSideSolidFullSquare(world, support, facing);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final Direction side = ctx.getSide();
        final Direction facing = side.getAxis().isHorizontal()
                ? side
                : ctx.getHorizontalPlayerFacing().getOpposite();

        return getDefaultState().with(FACING, facing);
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final WorldView world, final BlockPos pos) {
        return true;
    }

    @Override
    public BlockState getStateForNeighborUpdate(final BlockState state, final Direction direction,
                                                final BlockState neighborState, final WorldAccess world,
                                                final BlockPos pos, final BlockPos neighborPos) {
        if (direction == state.get(FACING).getOpposite() && !canPlaceAt(state, world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {

        return new DepOnWallBlockEntity(pos, state == null ? getDefaultState() : state);
    }
}
