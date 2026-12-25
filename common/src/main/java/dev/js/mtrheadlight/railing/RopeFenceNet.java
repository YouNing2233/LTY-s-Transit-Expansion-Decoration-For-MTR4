
package dev.js.mtrheadlight.railing;

import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class RopeFenceNet {

    public static final Identifier ID = new Identifier("mtrlte", "rope_fence_config");

    public static final byte KIND_OPEN = 0;

    public static final byte KIND_SNAPSHOT = 1;

    public static final byte KIND_SAVE = 2;

    private static boolean registered;

    private RopeFenceNet() {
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
                final byte kind;
                final RopeConfig cfg;
                try {
                    kind = buf.readByte();
                    cfg = kind == KIND_SAVE ? RopeConfig.readBuf(buf) : null;
                } catch (final Throwable bad) {
                    return;
                }
                context.queue(() -> {
                    if (kind == KIND_SAVE && cfg != null) {
                        applySave(server, player, cfg);
                    }
                });
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence config channel unavailable", t);
        }

        try {
            PlayerEvent.PLAYER_JOIN.register(player -> {
                try {
                    sendSnapshot(player, player.getServer());
                } catch (final Throwable ignored) {

                }
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] could not hook the rope fence config join sync", t);
        }
    }

    public static void open(final ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        try {
            final MinecraftServer server = player.getServer();
            final RopeConfig cfg = RopeConfigState.get(server).get(player.getUuid());
            send(player, KIND_OPEN, cfg);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence config panel could not open for {}", player.getName().getString(), t);
        }
    }

    public static void sendSnapshot(final ServerPlayerEntity player, final MinecraftServer server) {
        if (player == null) {
            return;
        }
        send(player, KIND_SNAPSHOT, RopeConfigState.get(server).get(player.getUuid()));
    }

    private static void send(final ServerPlayerEntity player, final byte kind, final RopeConfig cfg) {
        if (player == null || !NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(kind);
        (cfg == null ? new RopeConfig() : cfg).writeBuf(buf);
        NetworkManager.sendToPlayer(player, ID, buf);
    }

    public static PacketByteBuf savePacket(final RopeConfig cfg) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SAVE);
        (cfg == null ? new RopeConfig() : cfg).writeBuf(buf);
        return buf;
    }

    private static void applySave(final MinecraftServer server, final ServerPlayerEntity player,
                                  final RopeConfig cfg) {
        if (server == null || player == null || cfg == null) {
            return;
        }
        final RopeConfig copy = cfg.copy();
        copy.clamp();

        if (!copy.iconUrl.isEmpty() && !RopeConfig.isHttpUrl(copy.iconUrl)) {
            copy.iconUrl = "";
        }
        RopeConfigState.get(server).set(player.getUuid(), copy);
        send(player, KIND_SNAPSHOT, copy);
    }
}
