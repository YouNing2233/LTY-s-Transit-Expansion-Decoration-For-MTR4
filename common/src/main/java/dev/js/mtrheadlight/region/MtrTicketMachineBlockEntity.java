package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

public class MtrTicketMachineBlockEntity extends XiamenTicketMachineBlockEntity {

    public MtrTicketMachineBlockEntity(final BlockPos pos, final BlockState state) {
        super(RegionalMachines.ticketEntityType(), pos, state);
    }
}
