
package dev.js.mtrheadlight.xiamen.dep;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.mapper.BlockEntityExtension;

public class DepOnRoofBlockEntity extends BlockEntityExtension implements DepCountdown.Holder {

    private DepOnWallLock depLock;

    public DepOnRoofBlockEntity(final BlockPos pos, final BlockState state) {
        super(new BlockEntityType<>(DepOnRoofObjects.entityType()),
                new org.mtr.mapping.holder.BlockPos(pos),
                new org.mtr.mapping.holder.BlockState(state));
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
