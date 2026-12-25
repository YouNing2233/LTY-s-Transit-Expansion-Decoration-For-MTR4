
package dev.js.mtrheadlight.clock;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ClockGlobalNet {

    public static final Identifier ID = new Identifier("mtrlte", "clock_global");

    public static final byte KIND_SNAPSHOT = 0;

    public static final byte KIND_SAVE = 1;

    public static final byte KIND_PREVIEW = 2;

    public static final int MIN_PERMISSION = 2;

    private static boolean registered;

    private ClockGlobalNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, ID, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                final byte kind;
                final ClockGlobalConfig cfg;
                try {
                    kind = buf.readByte();
                    cfg = kind == KIND_SAVE ? ClockGlobalConfig.readBuf(buf) : null;
                } catch (Throwable bad) {
                    return;
                }
                context.queue(() -> {
                    if (kind == KIND_SAVE) {
                        applySave(server, player, cfg);
                    } else if (kind == KIND_PREVIEW) {
                        applyPreview(server, player);
                    }
                });
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] clock global channel unavailable", t);
        }

        try {
            PlayerEvent.PLAYER_JOIN.register(player -> {
                try {
                    send(player, player.getServer());
                } catch (Throwable ignored) {

                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] could not hook the clock global join sync", t);
        }
    }

    public static PacketByteBuf snapshotPacket(final ClockGlobalConfig cfg) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SNAPSHOT);
        cfg.writeBuf(buf);
        return buf;
    }

    public static void send(final ServerPlayerEntity player, final MinecraftServer server) {
        if (player == null || !NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        NetworkManager.sendToPlayer(player, ID, snapshotPacket(ClockGlobalState.get(server).get()));
    }

    public static void broadcast(final MinecraftServer server, final ClockGlobalConfig cfg) {
        if (server == null || cfg == null) {
            return;
        }
        final ClockGlobalConfig copy = cfg.copy();
        for (final ServerPlayerEntity player : dev.js.mtrheadlight.platform.Net.all(server)) {
            if (NetworkManager.canPlayerReceive(player, ID)) {
                NetworkManager.sendToPlayer(player, ID, snapshotPacket(copy));
            }
        }
    }

    public static PacketByteBuf savePacket(final ClockGlobalConfig cfg) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SAVE);
        cfg.writeBuf(buf);
        return buf;
    }

    public static PacketByteBuf previewPacket() {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_PREVIEW);
        return buf;
    }

    private static void applySave(final MinecraftServer server, final ServerPlayerEntity player,
                                  final ClockGlobalConfig cfg) {
        if (server == null || player == null || cfg == null) {
            return;
        }
        if (!player.hasPermissionLevel(MIN_PERMISSION)
                && !dev.js.mtrheadlight.dashboard.DashboardRules.canEdit(server, player)) {
            player.sendMessage(Text.translatable("screen.mtrlte.clock.global.denied"), false);
            LteLog.LOGGER.info("[lte] clock global save refused for {}", player.getName().getString());
            return;
        }
        cfg.clamp();
        ClockGlobalState.get(server).set(cfg);
        broadcast(server, cfg);
        LteLog.LOGGER.debug("[lte] clock global config saved: enabled={} face=#{}",
                Boolean.valueOf(cfg.enabled), Integer.toHexString(cfg.config.faceColor));
    }

    private static void applyPreview(final MinecraftServer server, final ServerPlayerEntity player) {
        if (server == null || player == null) {
            return;
        }
        final ClockGlobalConfig cfg = ClockGlobalState.get(server).get();
        player.getWorld().playSound(null, player.getBlockPos(),
                ClockBlockEntity.soundOf(cfg.config), SoundCategory.BLOCKS, 1.0F, 1.0F);
    }
}
