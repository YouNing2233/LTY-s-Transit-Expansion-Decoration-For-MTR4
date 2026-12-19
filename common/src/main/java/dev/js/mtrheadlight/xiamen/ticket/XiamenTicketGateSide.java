
package dev.js.mtrheadlight.xiamen.ticket;

import org.mtr.mod.block.IBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class XiamenTicketGateSide extends Block implements BlockEntityProvider {

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    private static final double CABINET_X1 = 12.0D;

    private static final double OUTLINE_TOP = 17.0D;

    private static final double COLLISION_TOP = 24.0D;

    private final String rawModel;

    public XiamenTicketGateSide(final Settings settings, final String rawModel) {
        super(settings);
        this.rawModel = rawModel;

        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    public String rawModel() {
        return this.rawModel;
    }

    public static Direction mainOf(final Direction sideFacing) {
        return sideFacing.rotateYClockwise();
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext context) {

        return this.getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new XiamenTicketGateBlockEntity(pos, state);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return IBlock.getVoxelShapeByDirection(CABINET_X1, 0.0D, 0.0D, 16.0D, OUTLINE_TOP, 16.0D,
                org.mtr.mapping.holder.Direction.convert(state.get(FACING))).data;
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return IBlock.getVoxelShapeByDirection(CABINET_X1, 0.0D, 0.0D, 16.0D, COLLISION_TOP, 16.0D,
                org.mtr.mapping.holder.Direction.convert(state.get(FACING))).data;
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }
}
