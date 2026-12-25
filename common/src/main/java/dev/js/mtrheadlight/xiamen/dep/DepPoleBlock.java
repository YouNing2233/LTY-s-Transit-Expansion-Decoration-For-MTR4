
package dev.js.mtrheadlight.xiamen.dep;

import dev.js.mtrheadlight.rawmodel.RawModelJson;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

public class DepPoleBlock extends Block implements BlockEntityProvider {

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    private static final float[] FALLBACK_BOX = {0.0F, 0.0F, 0.0F, 16.0F, 16.0F, 16.0F};

    private final VoxelShape[] outlines = new VoxelShape[4];

    private final VoxelShape[] bodyOutlines = new VoxelShape[4];

    public DepPoleBlock() {

        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(0.8F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque());
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));

        final float[] bounds = RawModelJson.bounds(RawModelJson.id(DepPoleObjects.MODEL));
        final float[] box = bounds == null ? FALLBACK_BOX : bounds;
        for (int i = 0; i < this.outlines.length; i++) {
            this.outlines[i] = rotatedBox(box, i);
            this.bodyOutlines[i] = bodyOutline(box, i);
        }
    }

    private static VoxelShape bodyOutline(final float[] b, final int depQuarterTurns) {
        final float pivotX = 0.5F;
        final float pivotZ = 7.15F / 16.0F;
        final org.joml.Quaternionf q1 = net.minecraft.util.math.RotationAxis.NEGATIVE_Y
                .rotationDegrees(depQuarterTurns * 90.0F);
        final org.joml.Quaternionf q2 = net.minecraft.util.math.RotationAxis.POSITIVE_Y
                .rotationDegrees(90.0F);
        final double x1 = b[0] / 16.0D;
        final double x2 = b[3] / 16.0D;
        final double z1 = b[2] / 16.0D;
        final double z2 = b[5] / 16.0D;
        double minX = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (int c = 0; c < 4; c++) {
            final org.joml.Vector3f p = new org.joml.Vector3f(
                    (float) ((c == 0 || c == 2 ? x1 : x2) + 0.5D), 0.0F,
                    (float) ((c < 2 ? z1 : z2) + 0.5D));
            p.rotate(q1);
            p.x -= 0.5F;
            p.z -= 0.5F;
            p.x += pivotX;
            p.z += pivotZ;
            p.rotate(q2);
            p.x -= pivotX;
            p.z -= pivotZ;
            minX = Math.min(minX, p.x);
            minZ = Math.min(minZ, p.z);
            maxX = Math.max(maxX, p.x);
            maxZ = Math.max(maxZ, p.z);
        }
        return Block.createCuboidShape(minX * 16.0D, b[1], minZ * 16.0D,
                maxX * 16.0D, b[4], maxZ * 16.0D);
    }

    private static VoxelShape rotatedBox(final float[] b, final int quarterTurns) {
        double x1 = b[0];
        double y1 = b[1];
        double z1 = b[2];
        double x2 = b[3];
        double y2 = b[4];
        double z2 = b[5];
        for (int i = 0; i < (quarterTurns & 3); i++) {
            final double nx1 = 16.0D - z2;
            final double nx2 = 16.0D - z1;
            z1 = x1;
            z2 = x2;
            x1 = nx1;
            x2 = nx2;
        }
        return Block.createCuboidShape(x1, y1, z1, x2, y2, z2);
    }

    public static int blockRotation(final Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            case NORTH, UP, DOWN -> 0;
        };
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        final BlockState below = world.getBlockState(pos.down());
        if (below.getBlock() instanceof DepOnRoofBlock && below.contains(DepOnRoofBlock.FACING)) {
            return this.bodyOutlines[blockRotation(below.get(DepOnRoofBlock.FACING)) / 90];
        }
        return this.outlines[blockRotation(state.get(FACING)) / 90];
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return VoxelShapes.empty();
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final net.minecraft.world.WorldView world,
                              final BlockPos pos) {
        return true;
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new DepPoleBlockEntity(pos, state == null ? getDefaultState() : state);
    }
}
