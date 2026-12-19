
package dev.js.mtrheadlight.xiamen.pids;

import net.minecraft.block.Blocks;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;

public class PsdLcdBlockEntity extends PidsXiamenBlockEntity {

    private static final int ARRIVALS = 2;

    public PsdLcdBlockEntity(final net.minecraft.util.math.BlockPos pos, final net.minecraft.block.BlockState state) {
        this(new BlockPos(pos), new BlockState(state == null ? Blocks.AIR.getDefaultState() : state));
    }

    public PsdLcdBlockEntity(final BlockPos pos, final BlockState state) {
        super(new BlockEntityType<>(PsdLcdObjects.entityType()), pos, state,
                PidsXiamenBlock.Kind.METRO, ARRIVALS);
    }

    @Override
    public int getMaxArrivals() {
        return ARRIVALS;
    }
}
