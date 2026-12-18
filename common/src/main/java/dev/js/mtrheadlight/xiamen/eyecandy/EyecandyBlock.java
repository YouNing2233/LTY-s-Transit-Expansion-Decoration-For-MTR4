
package dev.js.mtrheadlight.xiamen.eyecandy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class EyecandyBlock extends Block implements BlockEntityProvider {

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    private final EyecandyEntry entry;

    private final VoxelShape[] shapes;

    private final boolean collides;

    public EyecandyBlock(final Settings settings, final EyecandyEntry entry,
                         final List<double[]> boxes, final boolean collides) {

        super(entry.glow() > 0 ? settings.luminance(state -> entry.glow()) : settings);
        this.entry = entry;
        this.collides = collides;
        this.shapes = new VoxelShape[4];
        for (int i = 0; i < this.shapes.length; i++) {
            this.shapes[i] = shapeOf(boxes, i * 90);
        }

        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    public EyecandyEntry entry() {
        return this.entry;
    }

    public boolean collides() {
        return this.collides;
    }

    public boolean hasWarningLight() {
        return EyecandyBlocks.isWarningLight(this.entry.key());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final World world, final BlockState state,
                                                                  final BlockEntityType<T> type) {
        if (!hasWarningLight() || (EyecandyBlocks.entityType() != null && type != EyecandyBlocks.entityType())) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<EyecandyBlockEntity>) EyecandyBlockEntity::tick;
    }

    public VoxelShape shape() {
        return this.shapes[0];
    }

    public VoxelShape shapeFor(final BlockState state) {
        return this.shapes[blockRotation(state.get(FACING)) / 90];
    }

    protected VoxelShape shapeFor(final Direction facing) {
        return this.shapes[blockRotation(facing) / 90];
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new EyecandyBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return this.collides ? shapeFor(state) : VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    static VoxelShape shapeOf(final List<double[]> boxes) {
        return shapeOf(boxes, 0);
    }

    static VoxelShape shapeOf(final List<double[]> boxes, final int yRotation) {
        final int steps = (((yRotation % 360) + 360) % 360) / 90;
        final List<VoxelShape> parts = new ArrayList<>(boxes.size());
        for (final double[] b : boxes) {
            final double[] r = rotateBox(b, steps);
            parts.add(Block.createCuboidShape(r[0], r[1], r[2], r[3], r[4], r[5]));
        }
        VoxelShape shape = VoxelShapes.empty();
        for (final VoxelShape part : parts) {
            shape = VoxelShapes.union(shape, part);
        }
        return shape;
    }

    static double[] rotateBox(final double[] box, final int steps) {
        double x1 = box[0];
        double y1 = box[1];
        double z1 = box[2];
        double x2 = box[3];
        double y2 = box[4];
        double z2 = box[5];
        for (int i = 0; i < steps; i++) {
            final double nx1 = 16.0D - z2;
            final double nx2 = 16.0D - z1;
            z1 = x1;
            z2 = x2;
            x1 = nx1;
            x2 = nx2;
        }
        return new double[] {x1, y1, z1, x2, y2, z2};
    }

    public static int blockRotation(final Direction direction) {
        return switch (direction) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;

            case NORTH, UP, DOWN -> 0;
        };
    }
}
