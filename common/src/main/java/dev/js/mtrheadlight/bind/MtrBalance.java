package dev.js.mtrheadlight.bind;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public final class MtrBalance {

    private MtrBalance() {
    }

    public static int get(final World world, final PlayerEntity player) {
        if (world == null || player == null) {
            return 0;
        }
        try {
            return org.mtr.mod.data.TicketSystem.getBalance(
                    new org.mtr.mapping.holder.World(world),
                    new org.mtr.mapping.holder.PlayerEntity(player));
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean set(final World world, final PlayerEntity player, final int balance) {
        if (world == null || player == null) {
            return false;
        }
        try {
            final int current = get(world, player);
            if (current != balance) {
                org.mtr.mod.data.TicketSystem.addBalance(
                        new org.mtr.mapping.holder.World(world),
                        new org.mtr.mapping.holder.PlayerEntity(player),
                        balance - current);
            }
            return get(world, player) == balance;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int add(final World world, final PlayerEntity player, final int delta) {
        final int before = get(world, player);
        final int after = before + delta;
        return set(world, player, after) ? after : before;
    }
}
