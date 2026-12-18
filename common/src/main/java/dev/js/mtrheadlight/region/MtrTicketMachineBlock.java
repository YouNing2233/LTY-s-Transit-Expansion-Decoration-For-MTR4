
package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock;
import net.minecraft.block.AbstractBlock;

public class MtrTicketMachineBlock extends XiamenTicketMachineBlock {

    private static final double[] LOWER_BOX = {0.0D, 16.0D, 0.0D, 15.5D};
    private static final double[] UPPER_BOX = {0.0D, 16.0D, 0.0D, 15.5D};

    public MtrTicketMachineBlock(final AbstractBlock.Settings settings) {
        super(settings, LOWER_BOX, UPPER_BOX, "tooltip.mtrlte.ticket_machine_mtr");
    }

    @Override
    protected String screenTitleKey() {
        return "screen.mtrlte.ticket_machine_mtr";
    }
}
