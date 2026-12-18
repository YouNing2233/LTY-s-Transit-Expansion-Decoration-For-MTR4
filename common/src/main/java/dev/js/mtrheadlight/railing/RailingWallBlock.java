
package dev.js.mtrheadlight.railing;

import java.util.Arrays;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

public class RailingWallBlock extends Block {

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    private final VoxelShape[] shapes = new VoxelShape[4];

    public RailingWallBlock(AbstractBlock.Settings settings, double[][] modelBoxes) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
        final double[][] floorBoxes = stretchToFloor(modelBoxes);
        for (final Direction face : Direction.Type.HORIZONTAL) {
            shapes[face.getHorizontal()] = rotate(floorBoxes, face);
        }
    }

    private static double[][] stretchToFloor(double[][] boxes) {
        final double[][] out = new double[boxes.length][];
        for (int i = 0; i < boxes.length; i++) {
            final double[] b = boxes[i];
            out[i] = new double[]{b[0], 0, b[2], b[3], b[4], b[5]};
        }
        return out;
    }

    private static VoxelShape rotate(double[][] boxes, Direction facing) {
        final VoxelShape[] parts = new VoxelShape[boxes.length];
        for (int i = 0; i < boxes.length; i++) {
            final double[] b = boxes[i];
            final double x1 = b[0], y1 = b[1], z1 = b[2];
            final double x2 = b[3], y2 = b[4], z2 = b[5];
            parts[i] = switch (facing) {

                case NORTH -> Block.createCuboidShape(16 - z2, y1, x1, 16 - z1, y2, x2);

                case EAST -> Block.createCuboidShape(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);

                case SOUTH -> Block.createCuboidShape(z1, y1, 16 - x2, z2, y2, 16 - x1);

                default -> Block.createCuboidShape(x1, y1, z1, x2, y2, z2);
            };
        }
        return parts.length == 1
                ? parts[0]
                : VoxelShapes.union(parts[0], Arrays.copyOfRange(parts, 1, parts.length));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        final Direction side = ctx.getSide();

        final Direction facing = side.getAxis().isHorizontal()
                ? side.getOpposite()
                : ctx.getHorizontalPlayerFacing();
        return getDefaultState().with(FACING, facing);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapes[state.get(FACING).getHorizontal()];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {

        return shapes[state.get(FACING).getHorizontal()];
    }
}
