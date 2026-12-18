
package dev.js.mtrheadlight.xiamen.pids;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public class PsdLcdBlockEntity extends PidsXiamenBlockEntity {

    private static final int ARRIVALS = 2;

    public PsdLcdBlockEntity(final BlockPos pos, final BlockState state) {
        super(PsdLcdObjects.entityType(), pos, state, PidsXiamenBlock.Kind.METRO);
    }

    @Override
    public int getMaxArrivals() {
        return ARRIVALS;
    }

    @Override
    public Box getRenderBoundingBox() {
        return new Box(this.pos).expand(24.0D, 4.0D, 24.0D);
    }
}
