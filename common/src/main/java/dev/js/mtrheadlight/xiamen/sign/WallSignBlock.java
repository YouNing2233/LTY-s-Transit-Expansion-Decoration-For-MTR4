
package dev.js.mtrheadlight.xiamen.sign;

import mtr.block.BlockStationNameEntrance;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class WallSignBlock extends BlockStationNameEntrance {

    @Override
    public boolean canPlaceAt(final BlockState state, final net.minecraft.world.WorldView world,
                              final BlockPos pos) {
        return true;
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final Direction side = ctx.getSide();
        final Direction facing = side.getAxis().isHorizontal()
                ? side.getOpposite()
                : ctx.getHorizontalPlayerFacing().getOpposite();
        return getDefaultState().with(FACING, facing);
    }

    private final String logo;

    public WallSignBlock(final AbstractBlock.Settings settings, final String logo) {
        super(settings);
        this.logo = logo == null ? "xiamen_logo" : logo;
    }

    public String logo() {
        return this.logo;
    }

    @Override
    public BlockEntityMapper createBlockEntity(final BlockPos pos, final BlockState state) {
        return new WallSignBlockEntity(pos, state);
    }
}
