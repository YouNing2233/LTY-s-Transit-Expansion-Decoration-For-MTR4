
package dev.js.mtrheadlight.xiamen.dep;

import mtr.mappings.BlockEntityMapper;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public class DepOnWallBlockEntity extends BlockEntityMapper implements DepCountdown.Holder {

    private DepOnWallLock depLock;

    public DepOnWallBlockEntity(final BlockPos pos, final BlockState state) {
        super(DepOnWallObjects.entityType(), pos, state);
    }

    @Override
    public DepOnWallLock depLock() {
        return depLock;
    }

    @Override
    public void setDepLock(final DepOnWallLock lock) {
        this.depLock = lock;
    }
}
