
package dev.js.mtrheadlight.dashboard;

import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class DashboardNet {

    public static final Identifier ID = new Identifier("mtrlte", "dashboard_cfg");

    public static final byte KIND_SNAPSHOT = 0;

    public static final byte KIND_SAVE = 1;

    private static boolean registered;

    private DashboardNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, ID, (buf, context) -> {
                final ServerPlayerEntity player = (ServerPlayerEntity) context.getPlayer();
                final MinecraftServer server = player == null ? null : player.getServer();
                final DashboardSettings incoming;
                try {
                    if (buf.readByte() != KIND_SAVE) {
                        return;
                    }
                    incoming = DashboardSettings.readBuf(buf);
                } catch (final Throwable bad) {
                    return;
                }
                context.queue(() -> applySave(server, player, incoming));
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] dashboard channel unavailable", t);
        }

        try {
            PlayerEvent.PLAYER_JOIN.register(player -> {
                try {
                    final MinecraftServer server = player.getServer();
                    if (server == null) {
                        return;
                    }
                    final DashboardState state = DashboardState.get(server);
                    final boolean ownerChanged = state.ensureOwner(server, player);
                    final boolean changed = state.registerKnown(player.getUuid(), player.getName().getString());
                    if (changed || ownerChanged) {
                        broadcast(server, state);
                    } else {
                        send(player, server);
                    }
                } catch (final Throwable ignored) {

                }
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] could not hook the dashboard join sync", t);
        }
    }

    public static PacketByteBuf snapshotPacket(final DashboardSettings settings) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SNAPSHOT);
        (settings == null ? new DashboardSettings() : settings).writeBuf(buf);
        return buf;
    }

    public static void send(final ServerPlayerEntity player, final MinecraftServer server) {
        if (player == null || !NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        NetworkManager.sendToPlayer(player, ID, snapshotPacket(DashboardState.get(server).get()));
    }

    public static void broadcast(final MinecraftServer server, final DashboardState state) {
        if (server == null || state == null) {
            return;
        }
        for (final ServerPlayerEntity player : dev.js.mtrheadlight.platform.Net.all(server)) {
            if (NetworkManager.canPlayerReceive(player, ID)) {
                NetworkManager.sendToPlayer(player, ID, snapshotPacket(state.get()));
            }
        }
    }

    public static PacketByteBuf savePacket(final DashboardSettings settings) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SAVE);
        (settings == null ? new DashboardSettings() : settings).writeBuf(buf);
        return buf;
    }

    private static void applySave(final MinecraftServer server, final ServerPlayerEntity player,
                                  final DashboardSettings incoming) {
        if (server == null || player == null || incoming == null) {
            return;
        }
        final DashboardState state = DashboardState.get(server);
        state.ensureOwner(server, player);
        if (!DashboardRules.canEdit(server, player)) {
            player.sendMessage(Text.translatable("message.mtrlte.dashboard.denied"), false);
            send(player, server);
            LteLog.LOGGER.info("[lte] dashboard save refused for {}", player.getName().getString());
            return;
        }
        if (state.get().owner() == null) {
            state.claimOwner(player.getUuid());
        }
        state.set(incoming);
        broadcast(server, state);
    }
}
