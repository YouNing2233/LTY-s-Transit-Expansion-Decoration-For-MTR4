
package dev.js.mtrheadlight.xiamen.sign;

import mtr.block.BlockStationNameBase;
import mtr.block.IBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public class WallSignBlockEntity extends BlockStationNameBase.TileEntityStationNameBase {

    public WallSignBlockEntity(final BlockPos pos, final BlockState state) {
        super(WallSignObjects.entityType(), pos, state, 0.0F, 0.00625F, false);
    }

    @Override
    public int getColor(final BlockState state) {
        final int color = IBlock.getStatePropertySafe(state, BlockStationNameBase.COLOR);
        return switch (color) {
            case 1 -> 0xFFAAAAAA;
            case 2 -> 0xFF000000;
            default -> 0xFFFFFFFF;
        };
    }
}
