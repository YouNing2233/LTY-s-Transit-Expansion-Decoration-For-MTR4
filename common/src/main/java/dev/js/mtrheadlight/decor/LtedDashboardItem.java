package dev.js.mtrheadlight.decor;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

public final class LtedDashboardItem extends Item {

    private static final String SCREEN_CLASS = "dev.js.mtrheadlight.decor.LtedDashboardScreen";

    public LtedDashboardItem(final Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(final World world, final PlayerEntity user, final Hand hand) {
        final ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient) {
            return TypedActionResult.pass(stack);
        }
        open();
        return TypedActionResult.success(stack);
    }

    public static boolean open() {
        try {
            Class.forName(SCREEN_CLASS).getMethod("open").invoke(null);
            return true;
        } catch (Throwable t) {

            dev.js.mtrheadlight.LteLog.LOGGER.warn(
                    "[lte] lted dashboard item: could not open the dashboard", t);
            return false;
        }
    }

    @Override
    public void appendTooltip(final ItemStack stack, final World world,
                              final List<Text> tooltip, final TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.mtrlte.lted_dashboard.hint").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.mtrlte.lted_dashboard.client_only").formatted(Formatting.DARK_GRAY));
    }
}
