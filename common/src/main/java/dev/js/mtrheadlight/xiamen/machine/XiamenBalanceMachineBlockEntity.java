
package dev.js.mtrheadlight.xiamen.machine;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public class XiamenBalanceMachineBlockEntity extends BlockEntity {

    public XiamenBalanceMachineBlockEntity(final BlockPos pos, final BlockState state) {
        super(XiamenMachines.balanceEntityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }
}
