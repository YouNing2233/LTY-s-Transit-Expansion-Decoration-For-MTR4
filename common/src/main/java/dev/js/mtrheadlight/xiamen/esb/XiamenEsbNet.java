
package dev.js.mtrheadlight.xiamen.esb;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.networking.NetworkManager;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class XiamenEsbNet {

    public static final Identifier CHANNEL = new Identifier("mtrlte", "esb_alert");

    public static final byte KIND_SET = 0;

    public static final byte KIND_CLEAR = 1;

    public static final byte KIND_SYNC = 2;

    public static final byte KIND_TRIGGER = 3;

    private record Alert(RegistryKey<World> dimension, String text) {
    }

    private static final Map<Long, Alert> ALERTS = new LinkedHashMap<>();

    private static final Map<UUID, RegistryKey<World>> PLAYER_DIMENSION = new LinkedHashMap<>();

    private static boolean registered;

    private XiamenEsbNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, CHANNEL, (buf, context) -> {
                final ServerPlayerEntity player = (ServerPlayerEntity) context.getPlayer();
                final byte kind = buf.readByte();
                if (kind != KIND_TRIGGER) {
                    return;
                }
                final net.minecraft.util.math.BlockPos pos = buf.readBlockPos();
                final long platformId = buf.readLong();
                final String stationName = buf.readString(32767);
                final String platformName = buf.readString(32767);
                final String routes = buf.readString(32767);
                context.queue(() -> {
                    if (player != null) {
                        final ServerWorld world = player.getServerWorld();
                        XiamenEsbDispatch.toggle(player, world, pos, platformId, stationName, platformName, routes);
                    }
                });
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] esb trigger channel unavailable", t);
        }
        try {
            PlayerEvent.PLAYER_JOIN.register(player -> {
                try {
                    final MinecraftServer server = player.getServer();
                    PLAYER_DIMENSION.put(player.getUuid(), player.getWorld().getRegistryKey());
                    sendSync(player, server);
                } catch (final Throwable ignored) {

                }
            });
            PlayerEvent.PLAYER_QUIT.register(player -> PLAYER_DIMENSION.remove(player.getUuid()));
            TickEvent.SERVER_POST.register(server -> {
                try {
                    for (final ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                        final RegistryKey<World> dimension = player.getWorld().getRegistryKey();
                        final RegistryKey<World> last = PLAYER_DIMENSION.put(player.getUuid(), dimension);
                        if (!dimension.equals(last)) {
                            sendSync(player, server);
                        }
                    }
                } catch (final Throwable ignored) {

                }
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] could not hook the esb alert join sync", t);
        }
    }

    public static void engaged(final MinecraftServer server, final RegistryKey<World> dimension,
                               final long platformId, final String text) {
        final String value = text == null ? "" : text;
        ALERTS.put(Long.valueOf(platformId), new Alert(dimension, value));
        if (server == null) {
            return;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SET);
        buf.writeLong(platformId);
        buf.writeString(value, 32767);
        broadcast(server, dimension, buf);
    }

    public static void cleared(final MinecraftServer server, final RegistryKey<World> dimension,
                               final long platformId) {
        ALERTS.remove(Long.valueOf(platformId));
        if (server == null) {
            return;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_CLEAR);
        buf.writeLong(platformId);
        broadcast(server, dimension, buf);
    }

    private static void broadcast(final MinecraftServer server, final RegistryKey<World> dimension,
                                  final PacketByteBuf buf) {
        final ServerWorld world = server.getWorld(dimension);
        if (world == null) {
            return;
        }
        for (final ServerPlayerEntity player : world.getPlayers()) {
            if (!player.hasPermissionLevel(2)) {
                continue;
            }
            if (NetworkManager.canPlayerReceive(player, CHANNEL)) {
                NetworkManager.sendToPlayer(player, CHANNEL, buf);
            }
        }
    }

    public static void sendSync(final ServerPlayerEntity player, final MinecraftServer server) {
        if (player == null || server == null || !NetworkManager.canPlayerReceive(player, CHANNEL)) {
            return;
        }
        if (!player.hasPermissionLevel(2)) {
            final PacketByteBuf empty = dev.js.mtrheadlight.platform.Net.buf();
            empty.writeByte(KIND_SYNC);
            empty.writeVarInt(0);
            NetworkManager.sendToPlayer(player, CHANNEL, empty);
            return;
        }

        final RegistryKey<World> playerDimension = player.getWorld().getRegistryKey();
        final List<XiamenEsbState.Engagement> all = new java.util.ArrayList<>(XiamenEsbState.get(server).all());
        final Map<Long, String> entries = new LinkedHashMap<>();
        for (final XiamenEsbState.Engagement engagement : all) {
            final Alert alert = ALERTS.get(Long.valueOf(engagement.platformId));
            String text = alert != null && alert.dimension().equals(engagement.dimension)
                    ? alert.text() : null;
            if (text == null) {
                text = XiamenEsbDispatch.rebuildAlertText(server, engagement);
                ALERTS.put(Long.valueOf(engagement.platformId), new Alert(engagement.dimension, text));
            }
            if (!playerDimension.equals(engagement.dimension)) {
                continue;
            }
            entries.put(Long.valueOf(engagement.platformId), text);
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SYNC);
        buf.writeVarInt(entries.size());
        for (final Map.Entry<Long, String> entry : entries.entrySet()) {
            buf.writeLong(entry.getKey().longValue());
            buf.writeString(entry.getValue() == null ? "" : entry.getValue(), 32767);
        }
        NetworkManager.sendToPlayer(player, CHANNEL, buf);
    }
}
