
package dev.js.mtrheadlight.xiamen.charger;

import java.util.List;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class PowerBankItem extends Item {

    public static final String NBT_RENTED_AT = "rentedAt";

    public static final String NBT_OVERDUE_SETTLED = "expiredFine";

    public static final String NBT_DAMAGED = "damaged";

    public static final int GRACE_MINUTES = 5;

    public static final long GRACE_MILLIS = GRACE_MINUTES * 60_000L;

    public static final int PERIOD_MINUTES = 30;

    public static final long PERIOD_MILLIS = PERIOD_MINUTES * 60_000L;

    public static final int FEE_PER_PERIOD = 2;

    public static final int MAX_PERIODS = 48;

    public static final int MAX_FEE = MAX_PERIODS * FEE_PER_PERIOD;

    public static final int OVERDUE_HOURS = 24;

    public static final long OVERDUE_MILLIS = OVERDUE_HOURS * 60L * 60_000L;

    public static final int OVERDUE_FEE = 100;

    public PowerBankItem(final Settings settings) {
        super(settings);
    }

    public static ItemStack rented(final Item item, final long nowMillis) {
        final ItemStack stack = new ItemStack(item);
        stack.getOrCreateNbt().putLong(NBT_RENTED_AT, nowMillis);
        return stack;
    }

    public static boolean isRented(final ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasNbt()
                && stack.getNbt().contains(NBT_RENTED_AT);
    }

    public static long rentedAt(final ItemStack stack) {
        if (!isRented(stack)) {
            return 0L;
        }
        return stack.getNbt().getLong(NBT_RENTED_AT);
    }

    public static long heldMillis(final ItemStack stack, final long nowMillis) {
        if (!isRented(stack)) {
            return 0L;
        }
        return Math.max(0L, nowMillis - rentedAt(stack));
    }

    public static long heldMinutes(final ItemStack stack, final long nowMillis) {
        return heldMillis(stack, nowMillis) / 60000L;
    }

    public static long heldHours(final ItemStack stack, final long nowMillis) {
        return heldMillis(stack, nowMillis) / 3_600_000L;
    }

    public static long billedPeriods(final ItemStack stack, final long nowMillis) {
        final long billable = heldMillis(stack, nowMillis) - GRACE_MILLIS;
        if (billable <= 0L) {
            return 0L;
        }
        final long periods = (billable + PERIOD_MILLIS - 1L) / PERIOD_MILLIS;
        return Math.min(periods, MAX_PERIODS);
    }

    public static int feePerPeriod() {
        return dev.js.mtrheadlight.dashboard.DashboardCache.live().feePerPeriod();
    }

    public static int buyoutFee() {
        return dev.js.mtrheadlight.dashboard.DashboardCache.live().buyoutFee();
    }

    public static int maxFee() {
        return MAX_PERIODS * feePerPeriod();
    }

    public static int fee(final ItemStack stack, final long nowMillis) {
        return (int) Math.min(Integer.MAX_VALUE, billedPeriods(stack, nowMillis) * (long) feePerPeriod());
    }

    public static boolean isOverdue(final ItemStack stack, final long nowMillis) {
        return isRented(stack) && heldMillis(stack, nowMillis) > OVERDUE_MILLIS;
    }

    public static boolean isOverdueSettled(final ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasNbt()
                && stack.getNbt().getBoolean(NBT_OVERDUE_SETTLED);
    }

    public static void markOverdueSettled(final ItemStack stack) {
        stack.getOrCreateNbt().putBoolean(NBT_OVERDUE_SETTLED, true);
    }

    public static boolean isDamaged(final ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.hasNbt()
                && stack.getNbt().getBoolean(NBT_DAMAGED);
    }

    public static void markDamaged(final ItemStack stack) {
        stack.getOrCreateNbt().putBoolean(NBT_DAMAGED, true);
    }

    @Override
    public TypedActionResult<ItemStack> use(final World world, final PlayerEntity user, final Hand hand) {
        final ItemStack stack = user.getStackInHand(hand);

        if (!dev.js.mtrheadlight.dashboard.DashboardCache.live().powerBankThrow()) {
            return TypedActionResult.pass(stack);
        }
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SNOWBALL_THROW,
                SoundCategory.NEUTRAL, 0.5F, 0.4F / (world.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!world.isClient) {
            final PowerBankProjectileEntity projectile = new PowerBankProjectileEntity(world, user);

            final ItemStack thrown = stack.copyWithCount(1);
            PowerBankItem.markDamaged(thrown);
            if (user.getAbilities().creativeMode) {
                PowerBankItem.markDamaged(stack);
            }
            projectile.setItem(thrown);

            projectile.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.5F, 1.0F);
            world.spawnEntity(projectile);
        }
        if (!user.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(final ItemStack stack, @Nullable final World world,
                              final List<Text> tooltip, final TooltipContext context) {
        if (isRented(stack)) {

            tooltip.add(Text.translatable("tooltip.mtrlte.power_bank.held",
                    heldMinutes(stack, System.currentTimeMillis())).formatted(Formatting.AQUA));
        }
        if (isDamaged(stack)) {
            tooltip.add(Text.translatable("tooltip.mtrlte.power_bank.damaged").formatted(Formatting.RED));
        } else if (isOverdueSettled(stack)) {
            tooltip.add(Text.translatable("tooltip.mtrlte.power_bank.owned").formatted(Formatting.GOLD));
        }

        tooltip.add(Text.translatable("tooltip.mtrlte.power_bank.warning").formatted(Formatting.RED));
    }
}
