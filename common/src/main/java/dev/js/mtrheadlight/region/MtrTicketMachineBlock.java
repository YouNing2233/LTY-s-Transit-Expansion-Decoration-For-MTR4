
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

    public static final String DEFAULT_SCREEN_TEXT =
            "[售票/八達通增值|Tickets/Octopus Add Value]"
            + "[可使用八達通、二維碼或感應式卡乘車|You can travel using Octopus,QR code or Contractless Bank Card]";

    @Override
    public boolean hasLedScreen() {
        return true;
    }

    @Override
    public String defaultScreenText() {
        return DEFAULT_SCREEN_TEXT;
    }

    @Override
    public int defaultDisplayMode() {
        return dev.js.mtrheadlight.machine.MachineConfig.DISPLAY_FANCY;
    }

    @Override
    public int defaultTextColor() {
        return 0xFFFFFF;
    }

    @Override
    public net.minecraft.block.entity.BlockEntity createBlockEntity(
            final net.minecraft.util.math.BlockPos pos,
            final net.minecraft.block.BlockState state) {
        return new MtrTicketMachineBlockEntity(pos, state);
    }
}
