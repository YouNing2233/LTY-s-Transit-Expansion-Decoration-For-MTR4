
package dev.js.mtrheadlight.xiamen.pids;

import mtr.block.BlockPoleCheckBase;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;

public class PidsXiamenPoleBlock extends BlockPoleCheckBase {

    private static final VoxelShape COLLISION = Block.createCuboidShape(7.5, 0.0, 7.5, 8.5, 16.0, 8.5);

    private static final VoxelShape OUTLINE = Block.createCuboidShape(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public PidsXiamenPoleBlock(final AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {

        return OUTLINE;
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return COLLISION;
    }

    @Override
    protected boolean isBlock(final Block block) {
        return block instanceof PidsXiamenBlock || block instanceof PidsXiamenPoleBlock;
    }

    @Override
    protected Text getTooltipBlockText() {
        return Text.translatable("block.mtrlte.pids_xiamen_pole");
    }

    @Override
    public void appendTooltip(final net.minecraft.item.ItemStack stack,
                              final net.minecraft.world.BlockView world,
                              final java.util.List<Text> tooltip,
                              final net.minecraft.client.item.TooltipContext context) {

    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(HorizontalFacingBlock.FACING);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        return getDefaultState().with(HorizontalFacingBlock.FACING,
                ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final WorldView world, final BlockPos pos) {
        return true;
    }
}
