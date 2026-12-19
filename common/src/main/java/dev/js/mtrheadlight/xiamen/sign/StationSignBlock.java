
package dev.js.mtrheadlight.xiamen.sign;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;

public class StationSignBlock extends HorizontalFacingBlock {

    @Override
    protected MapCodec<? extends StationSignBlock> getCodec() {
        return createCodec(settings -> new StationSignBlock(settings, this.wallMounted));
    }

    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    private final boolean wallMounted;

    private final VoxelShape[] shapes = new VoxelShape[4];

    public StationSignBlock(final AbstractBlock.Settings settings, final boolean wallMounted) {
        super(settings);
        this.wallMounted = wallMounted;
        if (wallMounted) {

            this.minX = 5.4D;
            this.maxX = 10.6D;
            this.minZ = 0.0D;
            this.maxZ = 16.0D;
        } else {

            this.minX = 0.0D;
            this.maxX = 16.0D;
            this.minZ = 5.4D;
            this.maxZ = 10.6D;
        }
        this.shapes[0] = rotatedBox(0);
        this.shapes[1] = rotatedBox(90);
        this.shapes[2] = rotatedBox(180);
        this.shapes[3] = rotatedBox(270);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    public boolean isWallMounted() {
        return this.wallMounted;
    }

    private VoxelShape box(final double x1, final double x2, final double z1, final double z2) {
        return Block.createCuboidShape(x1, 0.0D, z1, x2, 16.0D, z2);
    }

    private VoxelShape rotatedBox(final int yRotation) {
        switch (((yRotation % 360) + 360) % 360) {
            case 90:
                return box(16.0D - this.maxZ, 16.0D - this.minZ, this.minX, this.maxX);
            case 180:
                return box(16.0D - this.maxX, 16.0D - this.minX, 16.0D - this.maxZ, 16.0D - this.minZ);
            case 270:
                return box(this.minZ, this.maxZ, 16.0D - this.maxX, 16.0D - this.minX);
            case 0:
            default:
                return box(this.minX, this.maxX, this.minZ, this.maxZ);
        }
    }

    public static int blockRotation(final Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }

    private VoxelShape shapeFor(final Direction facing) {
        return this.shapes[blockRotation(facing) / 90];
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

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        if (!this.wallMounted) {

            return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }
        final Direction side = ctx.getSide();

        final Direction wall = side.getAxis().isHorizontal()
                ? side.getOpposite()
                : ctx.getHorizontalPlayerFacing().getOpposite();
        return getDefaultState().with(FACING, wall);
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final WorldView world, final BlockPos pos) {
        return true;
    }
}
