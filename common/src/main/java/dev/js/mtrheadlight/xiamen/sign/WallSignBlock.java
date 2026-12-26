
package dev.js.mtrheadlight.xiamen.sign;

import net.minecraft.block.AbstractBlock;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockSettings;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mod.block.BlockStationNameEntrance;

public class WallSignBlock extends BlockStationNameEntrance {

    private final String logo;

    public WallSignBlock(final AbstractBlock.Settings settings, final String logo) {
        super(new BlockSettings(settings));
        this.logo = logo == null ? "xiamen_logo" : logo;
    }

    public String logo() {
        return this.logo;
    }

    @Override
    public boolean canPlaceAt(final net.minecraft.block.BlockState state, final net.minecraft.world.WorldView world,
                              final net.minecraft.util.math.BlockPos pos) {
        return true;
    }

    @Override
    public BlockState getPlacementState2(final ItemPlacementContext ctx) {
        final Direction side = ctx.getSide();
        if (side.getAxis().isHorizontal()) {
            final BlockState parent = super.getPlacementState2(ctx);
            if (parent != null) {
                return parent.with(new org.mtr.mapping.holder.Property<>(FACING.data), side.data);
            }
        }
        final Direction facing = ctx.getPlayerFacing();
        return getDefaultState2().with(new org.mtr.mapping.holder.Property<>(FACING.data), facing.data);
    }

    @Override
    public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
        return new WallSignBlockEntity(pos, state);
    }
}
