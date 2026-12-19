
package dev.js.mtrheadlight.clock;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
            ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, sender) -> {
                final byte kind;
                final ClockGlobalConfig cfg;
                try {
                    kind = buf.readByte();
                    cfg = kind == KIND_SAVE ? ClockGlobalConfig.readBuf(buf) : null;
                } catch (Throwable bad) {
                    return;
                }
                server.execute(() -> {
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
            ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
                try {
                    send(handler.player, server);
                } catch (Throwable ignored) {

                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] could not hook the clock global join sync", t);
        }
    }

    public static PacketByteBuf snapshotPacket(final ClockGlobalConfig cfg) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_SNAPSHOT);
        cfg.writeBuf(buf);
        return buf;
    }

    public static void send(final ServerPlayerEntity player, final MinecraftServer server) {
        if (player == null || !ServerPlayNetworking.canSend(player, ID)) {
            return;
        }
        ServerPlayNetworking.send(player, ID, snapshotPacket(ClockGlobalState.get(server).get()));
    }

    public static void broadcast(final MinecraftServer server, final ClockGlobalConfig cfg) {
        if (server == null || cfg == null) {
            return;
        }
        final ClockGlobalConfig copy = cfg.copy();
        for (final ServerPlayerEntity player : PlayerLookup.all(server)) {
            if (ServerPlayNetworking.canSend(player, ID)) {
                ServerPlayNetworking.send(player, ID, snapshotPacket(copy));
            }
        }
    }

    public static PacketByteBuf savePacket(final ClockGlobalConfig cfg) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_SAVE);
        cfg.writeBuf(buf);
        return buf;
    }

    public static PacketByteBuf previewPacket() {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_PREVIEW);
        return buf;
    }

    private static void applySave(final MinecraftServer server, final ServerPlayerEntity player,
                                  final ClockGlobalConfig cfg) {
        if (server == null || player == null || cfg == null) {
            return;
        }
        if (!player.hasPermissionLevel(MIN_PERMISSION)) {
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
