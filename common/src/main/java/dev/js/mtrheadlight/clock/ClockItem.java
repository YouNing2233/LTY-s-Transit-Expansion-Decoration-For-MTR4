
package dev.js.mtrheadlight.clock;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

public final class ClockItem extends BlockItem {

    public ClockItem(final ClockBlock block, final Settings settings) {
        super(block, settings);
    }

    @Override
    public void appendTooltip(final ItemStack stack, final World world, final List<Text> tooltip,
                              final TooltipContext context) {
        super.appendTooltip(stack, world, tooltip, context);
        tooltip.add(Text.translatable("tooltip.mtrlte.clock").formatted(Formatting.GRAY));
    }
}
