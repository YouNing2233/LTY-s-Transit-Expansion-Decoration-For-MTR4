
package dev.js.mtrheadlight.xiamen.psl;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PslNet {

    public static final Identifier CHANNEL_OPEN = new Identifier("mtrlte", "psl_open");
    public static final Identifier CHANNEL_ACTION = new Identifier("mtrlte", "psl_action");
    public static final Identifier CHANNEL_SET_PLATFORM = new Identifier("mtrlte", "psl_set_platform");

    public static final Identifier CHANNEL_DOORS = new Identifier("mtrlte", "psl_doors");

    public static final int ACTION_TOGGLE_ISOLATE = 0;
    public static final int ACTION_OPEN = 1;
    public static final int ACTION_CLOSE = 2;

    private static boolean registered;

    private PslNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, CHANNEL_ACTION, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                        final BlockPos pos = buf.readBlockPos();
                        final int action = buf.readVarInt();
                        context.queue(() -> apply(player, pos, action));
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl action channel unavailable", t);
        }
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, CHANNEL_SET_PLATFORM, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                        final BlockPos pos = buf.readBlockPos();
                        final long platformId = buf.readLong();
                        context.queue(() -> {
                            if (player.getWorld().getBlockEntity(pos) instanceof final PslBlockEntity psl) {
                                psl.setPlatformId(platformId);
                                player.sendMessage(Text.translatable(
                                        "message.mtrlte.psl.platform_set"), true);
                            }
                        });
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl platform channel unavailable", t);
        }
    }

    public static void open(final ServerPlayerEntity player, final BlockPos pos) {
        try {
            final BlockEntity entity = player.getWorld().getBlockEntity(pos);
            if (!(entity instanceof final PslBlockEntity psl)) {
                return;
            }
            final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
            buf.writeBlockPos(pos);
            buf.writeBoolean(psl.isolated());
            buf.writeLong(psl.platformId());
            buf.writeBoolean(psl.desiredOpen());

            final List<long[]> platforms = new ArrayList<>();
            platforms.sort(Comparator.comparing(p0 -> ""));
            buf.writeVarInt(platforms.size());
            NetworkManager.sendToPlayer(player, CHANNEL_OPEN, buf);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl panel could not open at {}", pos, t);
        }
    }

    public static void sendDoors(final net.minecraft.server.world.ServerWorld world,
                                 final java.util.List<BlockPos> doors, final Boolean open) {
        if (doors.isEmpty()) {
            return;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        if (open == null) {
            buf.writeVarInt(0);
        } else {
            buf.writeVarInt(doors.size());
            for (final BlockPos pos : doors) {
                buf.writeBlockPos(pos);
                buf.writeBoolean(open);
            }
        }
        for (final ServerPlayerEntity player : world.getPlayers()) {
            if (player.getWorld() == world) {
                NetworkManager.sendToPlayer(player, CHANNEL_DOORS, buf);
            }
        }
    }

    private static void mirror(final ServerPlayerEntity player, final BlockPos pos,
                               final PslBlockEntity psl) {
        for (final BlockPos peer : PslRegistry.peers(player.getWorld(), psl.platformId(), pos)) {
            if (player.getWorld().getBlockEntity(peer) instanceof final PslBlockEntity other) {
                other.setIsolate(psl.isolated());
                other.setDesiredOpen(psl.desiredOpen());
            }
        }
    }

    private static void apply(final ServerPlayerEntity player, final BlockPos pos, final int action) {

        final net.minecraft.server.MinecraftServer server = player.getServer();
        if (server != null && !dev.js.mtrheadlight.dashboard.DashboardRules.canPsl(server, player)) {
            player.sendMessage(Text.translatable("message.mtrlte.psl.denied"), false);
            return;
        }
        final BlockEntity entity = player.getWorld().getBlockEntity(pos);
        if (!(entity instanceof final PslBlockEntity psl)) {
            return;
        }
        switch (action) {
            case ACTION_TOGGLE_ISOLATE -> {
                final boolean isolated = !psl.isolated();
                psl.setIsolate(isolated);
                if (isolated) {
                    PslDoors.applyIsolation(player.getWorld(), psl.platformId(),
                            psl.desiredOpen(), true);
                } else {
                    PslDoors.clearIsolation(player.getWorld(), psl.platformId());
                }
                mirror(player, pos, psl);
                player.sendMessage(Text.translatable(psl.isolated()
                        ? "message.mtrlte.psl.isolated" : "message.mtrlte.psl.reset"), true);
            }
            case ACTION_OPEN -> {
                if (psl.isolated()) {
                    psl.setDesiredOpen(true);
                    PslDoors.applyIsolation(player.getWorld(), psl.platformId(), true, true);
                    mirror(player, pos, psl);
                }
            }
            case ACTION_CLOSE -> {
                if (psl.isolated()) {
                    psl.setDesiredOpen(false);
                    PslDoors.applyIsolation(player.getWorld(), psl.platformId(), false, true);
                    mirror(player, pos, psl);
                }
            }
            default -> {

            }
        }
    }
}
