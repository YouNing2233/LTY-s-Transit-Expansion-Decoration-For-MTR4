
package dev.js.mtrheadlight.xiamen.sign;

import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Property;
import org.mtr.mod.block.BlockStationNameBase;
import org.mtr.mod.block.IBlock;

public class WallSignBlockEntity extends BlockStationNameBase.BlockEntityBase {

    public WallSignBlockEntity(final net.minecraft.util.math.BlockPos pos, final net.minecraft.block.BlockState state) {
        this(new BlockPos(pos), new BlockState(state));
    }

    public WallSignBlockEntity(final BlockPos pos, final BlockState state) {
        super(new BlockEntityType<>(WallSignObjects.entityType()), pos, state, 0.0F, 0.00625F, false);
    }

    @Override
    public int getColor(final BlockState state) {
        final int color = IBlock.getStatePropertySafe(state, new Property<>(BlockStationNameBase.COLOR.data));
        return switch (color) {
            case 1 -> 0xFFAAAAAA;
            case 2 -> 0xFF000000;
            default -> 0xFFFFFFFF;
        };
    }
}
