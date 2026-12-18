
package dev.js.mtrheadlight.xiamen.dep;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public class DepPoleBlockEntity extends BlockEntity {

    public DepPoleBlockEntity(final BlockPos pos, final BlockState state) {
        super(DepPoleObjects.entityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }
}
