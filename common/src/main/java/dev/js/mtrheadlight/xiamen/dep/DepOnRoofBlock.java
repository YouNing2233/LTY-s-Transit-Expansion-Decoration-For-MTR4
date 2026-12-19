
package dev.js.mtrheadlight.xiamen.dep;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

public class DepOnRoofBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends DepOnRoofBlock> getCodec() {
        return createCodec(settings -> new DepOnRoofBlock());
    }

    static final float MODEL_YAW_DEGREES = -45.0F;

    static final double MODEL_PIVOT_X = 8.0D;
    static final double MODEL_PIVOT_Z = 7.15D;

    static final int NORMAL_OFFSET_DEGREES = 135;

    private static final double[][] FRAME = {

            {1.0D, 0.0D, 5.3D, 15.0D, 1.0D, 9.3D},
            {1.0D, 9.0D, 5.3D, 15.0D, 10.0D, 9.3D},

            {1.0D, 1.0D, 5.3D, 2.0D, 9.0D, 9.3D},
            {14.0D, 1.0D, 5.3D, 15.0D, 9.0D, 9.3D},
    };

    private static final double SLICE = 2.5D;

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        final List<double[]> boxes = frameBoxes();
        for (int i = 0; i < SHAPES.length; i++) {
            SHAPES[i] = shapeOf(boxes, i * 90);
        }
    }

    public DepOnRoofBlock() {

        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(1.2F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque());
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    private static List<double[]> frameBoxes() {
        final List<double[]> out = new ArrayList<>();
        for (final double[] b : FRAME) {
            final double width = b[3] - b[0];
            final int slices = Math.max(1, (int) Math.ceil(width / SLICE));
            for (int i = 0; i < slices; i++) {
                final double x1 = b[0] + width * i / slices;
                final double x2 = b[0] + width * (i + 1) / slices;
                out.add(yawedAabb(x1, b[1], b[2], x2, b[4], b[5]));
            }
        }
        return out;
    }

    private static double[] yawedAabb(final double x1, final double y1, final double z1,
                                      final double x2, final double y2, final double z2) {
        final double rad = Math.toRadians(MODEL_YAW_DEGREES);
        final double cos = Math.cos(rad);
        final double sin = Math.sin(rad);
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (final double x : new double[]{x1, x2}) {
            for (final double z : new double[]{z1, z2}) {
                final double dx = x - MODEL_PIVOT_X;
                final double dz = z - MODEL_PIVOT_Z;
                final double rx = MODEL_PIVOT_X + dx * cos - dz * sin;
                final double rz = MODEL_PIVOT_Z + dx * sin + dz * cos;
                minX = Math.min(minX, rx);
                maxX = Math.max(maxX, rx);
                minZ = Math.min(minZ, rz);
                maxZ = Math.max(maxZ, rz);
            }
        }
        return new double[]{minX, y1, minZ, maxX, y2, maxZ};
    }

    private static VoxelShape shapeOf(final List<double[]> boxes, final int yRotation) {
        final List<VoxelShape> parts = new ArrayList<>(boxes.size());
        for (final double[] b : boxes) {
            double x1 = b[0];
            double x2 = b[3];
            double z1 = b[2];
            double z2 = b[5];
            switch (((yRotation % 360) + 360) % 360) {
                case 90 -> {
                    final double nx1 = 16.0D - z2;
                    final double nx2 = 16.0D - z1;
                    z1 = x1;
                    z2 = x2;
                    x1 = nx1;
                    x2 = nx2;
                }
                case 180 -> {
                    final double nx1 = 16.0D - x2;
                    final double nx2 = 16.0D - x1;
                    final double nz1 = 16.0D - z2;
                    final double nz2 = 16.0D - z1;
                    x1 = nx1;
                    x2 = nx2;
                    z1 = nz1;
                    z2 = nz2;
                }
                case 270 -> {
                    final double nx1 = z1;
                    final double nx2 = z2;
                    z1 = 16.0D - x2;
                    z2 = 16.0D - x1;
                    x1 = nx1;
                    x2 = nx2;
                }
                default -> {

                }
            }
            parts.add(Block.createCuboidShape(x1, b[1], z1, x2, b[4], z2));
        }

        VoxelShape shape = VoxelShapes.empty();
        for (final VoxelShape part : parts) {
            shape = VoxelShapes.union(shape, part);
        }
        return shape;
    }

    public static int blockRotation(final Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;

            case NORTH, UP, DOWN -> 0;
        };
    }

    private static int angleOf(final Direction direction) {
        return blockRotation(direction);
    }

    public static Direction facingForNormal(final Direction wanted) {
        final int wantedAngle = angleOf(wanted);
        int rotation = Math.round((wantedAngle - NORMAL_OFFSET_DEGREES) / 90.0F) * 90;
        rotation = ((rotation % 360) + 360) % 360;
        return switch (rotation) {
            case 90 -> Direction.EAST;
            case 180 -> Direction.SOUTH;
            case 270 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    private static VoxelShape shapeFor(final Direction facing) {
        return SHAPES[blockRotation(facing) / 90];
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

    public static BlockPos supportPos(final BlockPos pos) {
        return pos.up();
    }

    private static boolean hasSupport(final WorldView world, final BlockPos pos) {
        final BlockPos support = supportPos(pos);
        return world.getBlockState(support).isSideSolidFullSquare(world, support, Direction.DOWN);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final Direction facing = facingForNormal(ctx.getHorizontalPlayerFacing().getOpposite());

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
        if (direction == Direction.UP && !canPlaceAt(state, world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {

        return new DepOnRoofBlockEntity(pos, state == null ? getDefaultState() : state);
    }
}
