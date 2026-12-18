
package dev.js.mtrheadlight.xiamen.ticket;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public class XiamenTicketGateBlockEntity extends BlockEntity {

    public XiamenTicketGateBlockEntity(final BlockPos pos, final BlockState state) {
        super(XiamenTicketGates.entityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }
}
