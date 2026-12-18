
package dev.js.mtrheadlight.xiamen.dep;

import mtr.mappings.BlockEntityMapper;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public class DepOnRoofBlockEntity extends BlockEntityMapper implements DepCountdown.Holder {

    private DepOnWallLock depLock;

    public DepOnRoofBlockEntity(final BlockPos pos, final BlockState state) {
        super(DepOnRoofObjects.entityType(), pos, state);
    }

    @Override
    public DepOnWallLock depLock() {
        return depLock;
    }

    @Override
    public void setDepLock(final DepOnWallLock lock) {
        this.depLock = lock;
    }

    @Override
    public DepCountdown.Search search() {
        return DepCountdown.ROOF_SEARCH;
    }
}
