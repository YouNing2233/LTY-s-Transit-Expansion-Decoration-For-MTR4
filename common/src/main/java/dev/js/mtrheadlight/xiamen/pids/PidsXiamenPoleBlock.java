
package dev.js.mtrheadlight.xiamen.pids;

import java.util.List;

import net.minecraft.block.AbstractBlock;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.ShapeContext;
import org.mtr.mapping.holder.Text;
import org.mtr.mapping.holder.VoxelShape;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mod.block.BlockPoleCheckBase;

public class PidsXiamenPoleBlock extends BlockPoleCheckBase implements DirectionHelper {

    private static final VoxelShape COLLISION = new VoxelShape(net.minecraft.block.Block.createCuboidShape(7.5, 0.0, 7.5, 8.5, 16.0, 8.5));

    private static final VoxelShape OUTLINE = new VoxelShape(net.minecraft.block.Block.createCuboidShape(6.0, 0.0, 6.0, 10.0, 16.0, 10.0));

    public PidsXiamenPoleBlock(final AbstractBlock.Settings settings) {
        super(new BlockSettings(settings));
    }

    @Override
    public VoxelShape getOutlineShape2(final BlockState state, final BlockView world,
                                       final BlockPos pos, final ShapeContext context) {
        return OUTLINE;
    }

    @Override
    public VoxelShape getCollisionShape2(final BlockState state, final BlockView world,
                                         final BlockPos pos, final ShapeContext context) {
        return COLLISION;
    }

    @Override
    protected boolean isBlock(final Block block) {
        return block.data instanceof PidsXiamenBlock || block.data instanceof PidsXiamenPoleBlock;
    }

    @Override
    protected Text getTooltipBlockText() {
        return new Text(net.minecraft.text.Text.translatable("block.mtrlte.pids_xiamen_pole"));
    }

    @Override
    public void addBlockProperties(final List<HolderBase<?>> properties) {
        properties.add(FACING);
    }

    @Override
    public BlockState getPlacementState2(final ItemPlacementContext ctx) {
        return getDefaultState2().with(new Property<>(FACING.data), ctx.getPlayerFacing().getOpposite().data);
    }
}
