
package dev.js.mtrheadlight.xiamen.pids;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PidsAdSetNet {

    public static final Identifier ID = new Identifier(PidsXiamenObjects.NAMESPACE, "pids_ad_set");

    public static final byte KIND_SNAPSHOT = 0;

    public static final byte KIND_SAVE = 1;

    public static final int MIN_PERMISSION = 2;

    private static boolean registered;

    private PidsAdSetNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        try {
            ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, sender) -> {
                final byte kind;
                final PidsAdSet set;
                try {
                    kind = buf.readByte();
                    if (kind != KIND_SAVE) {
                        return;
                    }
                    set = PidsAdSet.readBuf(buf);
                } catch (Throwable bad) {
                    return;
                }
                server.execute(() -> applySave(server, player, set));
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids ad set channel unavailable", t);
        }

        try {
            ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
                try {
                    send(handler.player, server);
                } catch (Throwable ignored) {

                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] could not hook the xiamen pids ad set join sync", t);
        }
    }

    public static PacketByteBuf snapshotPacket(final PidsAdSet set) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_SNAPSHOT);
        (set == null ? new PidsAdSet() : set).writeBuf(buf);
        return buf;
    }

    public static void send(final ServerPlayerEntity player, final MinecraftServer server) {
        if (player == null || !ServerPlayNetworking.canSend(player, ID)) {
            return;
        }
        final PidsAdSet set = PidsAdSetState.get(server).get();
        ServerPlayNetworking.send(player, ID, snapshotPacket(set));
    }

    public static void broadcast(final MinecraftServer server, final PidsAdSet set) {
        if (server == null) {
            return;
        }
        final PidsAdSet copy = set == null ? new PidsAdSet() : set.copy();
        for (final ServerPlayerEntity player : PlayerLookup.all(server)) {
            if (ServerPlayNetworking.canSend(player, ID)) {
                ServerPlayNetworking.send(player, ID, snapshotPacket(copy));
            }
        }
    }

    public static PacketByteBuf savePacket(final PidsAdSet set) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_SAVE);
        (set == null ? new PidsAdSet() : set).writeBuf(buf);
        return buf;
    }

    private static void applySave(final MinecraftServer server, final ServerPlayerEntity player,
                                  final PidsAdSet set) {
        if (server == null || player == null || set == null) {
            return;
        }
        final boolean allowed = player.hasPermissionLevel(MIN_PERMISSION)
                || (server != null && !server.isDedicated());
        if (!allowed) {
            player.sendMessage(Text.translatable("screen.mtrlte.pids_ad_set.denied"), false);
            send(player, server);
            LteLog.LOGGER.info("[lte] xiamen pids ad set save refused for {}", player.getName().getString());
            return;
        }
        PidsAdSetState.get(server).set(set);
        broadcast(server, set);
        LteLog.LOGGER.debug("[lte] xiamen pids ad set saved: enabled={} count={}",
                Boolean.valueOf(set.enabled()), Integer.valueOf(set.size()));
    }
}
