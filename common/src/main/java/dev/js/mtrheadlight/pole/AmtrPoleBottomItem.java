
package dev.js.mtrheadlight.pole;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;

public final class AmtrPoleBottomItem extends BlockItem {

    public AmtrPoleBottomItem(final Block block, final Settings settings) {
        super(block, settings);
    }

    @Override
    public ActionResult place(final ItemPlacementContext context) {
        final ActionResult result = super.place(context);
        if (!result.isAccepted() || context.getWorld().isClient) {
            return result;
        }
        if (context.getWorld().getBlockEntity(context.getBlockPos()) instanceof AmtrPoleBottomBlockEntity pole) {
            pole.applyFromItem(context.getStack());
        }
        return result;
    }

    @Override
    public void appendTooltip(final ItemStack stack, @Nullable final World world,
                              final List<Text> tooltip, final TooltipContext context) {
        super.appendTooltip(stack, world, tooltip, context);
        PoleItemData.appendTooltip(stack, tooltip);
    }
}
