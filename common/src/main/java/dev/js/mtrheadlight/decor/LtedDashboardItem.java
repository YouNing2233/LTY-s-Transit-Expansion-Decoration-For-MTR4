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

            if (user instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer
                    && world.getServer() != null
                    && !dev.js.mtrheadlight.dashboard.DashboardRules.canEdit(world.getServer(), serverPlayer)) {
                serverPlayer.sendMessage(Text.translatable("message.mtrlte.dashboard.denied"), false);
                return TypedActionResult.fail(stack);
            }
            return TypedActionResult.pass(stack);
        }

        boolean allowed = true;
        try {
            allowed = Boolean.TRUE.equals(Class.forName("dev.js.mtrheadlight.dashboard.DashboardClientGate")
                    .getMethod("canOpen").invoke(null));
        } catch (final Throwable ignored) {

        }
        if (!allowed) {
            user.sendMessage(Text.translatable("message.mtrlte.dashboard.denied"), false);
            return TypedActionResult.fail(stack);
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
    }
}
