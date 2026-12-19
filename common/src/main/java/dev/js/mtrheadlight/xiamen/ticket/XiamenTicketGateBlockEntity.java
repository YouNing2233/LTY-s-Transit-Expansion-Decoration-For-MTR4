
package dev.js.mtrheadlight.xiamen.ticket;

import net.minecraft.block.Blocks;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.mapper.BlockEntityExtension;

public class XiamenTicketGateBlockEntity extends BlockEntityExtension {

    public XiamenTicketGateBlockEntity(final net.minecraft.util.math.BlockPos pos, final net.minecraft.block.BlockState state) {
        this(new BlockPos(pos), new BlockState(state == null ? Blocks.AIR.getDefaultState() : state));
    }

    public XiamenTicketGateBlockEntity(final BlockPos pos, final BlockState state) {
        super(new BlockEntityType<>(XiamenTicketGates.entityType()), pos, state);
    }
}
