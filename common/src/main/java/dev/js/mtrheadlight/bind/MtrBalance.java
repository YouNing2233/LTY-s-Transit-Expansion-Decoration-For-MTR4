
package dev.js.mtrheadlight.bind;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.ScoreboardPlayerScore;
import net.minecraft.world.World;

public final class MtrBalance {

    private static final String OBJECTIVE = "mtr_balance";

    private MtrBalance() {
    }

    public static int get(final World world, final PlayerEntity player) {
        if (world == null || player == null) {
            return 0;
        }
        try {
            final Scoreboard scoreboard = world.getScoreboard();
            final ScoreboardObjective objective = scoreboard.getNullableObjective(objectiveName());
            if (objective == null) {
                return 0;
            }
            final ScoreboardPlayerScore score =
                    scoreboard.getPlayerScore(player.getGameProfile().getName(), objective);
            return score == null ? 0 : score.getScore();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean set(final World world, final PlayerEntity player, final int balance) {
        if (world == null || player == null) {
            return false;
        }
        try {

            mtr.data.TicketSystem.addObjectivesIfMissing(world);
            final Scoreboard scoreboard = world.getScoreboard();
            final ScoreboardObjective objective = scoreboard.getNullableObjective(objectiveName());
            if (objective == null) {
                return false;
            }
            scoreboard.getPlayerScore(player.getGameProfile().getName(), objective).setScore(balance);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int add(final World world, final PlayerEntity player, final int delta) {
        final int before = get(world, player);
        final int after = before + delta;
        return set(world, player, after) ? after : before;
    }

    private static String objectiveName() {
        try {
            return mtr.data.TicketSystem.BALANCE_OBJECTIVE;
        } catch (Throwable t) {
            return OBJECTIVE;
        }
    }
}
