
package dev.js.mtrheadlight.clock;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ClockClient {

    private static boolean registered;

    private ClockClient() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        try {
            if (ClockObjects.entityType() != null) {
                BlockEntityRendererRegistry.register(ClockObjects.entityType(), ClockRenderer::new);
                LteLog.LOGGER.info("[lte] clock renderer registered ({}-block render distance)",
                        Integer.valueOf(ClockRenderer.RENDER_DISTANCE));
            }
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the clock renderer", t);
        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, ClockNet.ID, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                final byte kind;
                final BlockPos pos;
                final ClockConfig cfg;
                try {
                    kind = buf.readByte();
                    pos = buf.readBlockPos();
                    cfg = kind == ClockNet.KIND_OPEN || kind == ClockNet.KIND_SYNC
                            ? ClockConfig.readBuf(buf) : null;
                } catch (Throwable bad) {
                    return;
                }

                context.queue(() -> {
                    if (kind == ClockNet.KIND_OPEN) {
                        client.setScreen(new ClockConfigScreen(pos, cfg));
                    } else if (kind == ClockNet.KIND_SYNC) {
                        applySynced(client, pos, cfg);
                    }
                });
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] clock config channel (client side) unavailable", t);
        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, ClockGlobalNet.ID, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                final ClockGlobalConfig cfg;
                try {
                    if (buf.readByte() != ClockGlobalNet.KIND_SNAPSHOT) {
                        return;
                    }
                    cfg = ClockGlobalConfig.readBuf(buf);
                } catch (Throwable bad) {
                    return;
                }
                context.queue(() -> ClockGlobalCache.set(cfg));
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] clock global channel (client side) unavailable", t);
        }

        try {
            ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(client -> ClockGlobalCache.clear());
        } catch (Throwable ignored) {

        }
    }

    private static void applySynced(final MinecraftClient client, final BlockPos pos,
                                    final ClockConfig cfg) {
        final World world = client.world;
        if (world == null || pos == null || cfg == null) {
            return;
        }
        if (world.getBlockEntity(pos) instanceof ClockBlockEntity entity) {
            entity.applyClientConfig(cfg);
            LteLog.LOGGER.debug("[lte] clock cfg synced at {}: face=#{}", pos,
                    Integer.toHexString(cfg.faceColor));
        }
    }

    public static void sendSave(final BlockPos pos, final ClockConfig cfg) {
        try {
            if (!NetworkManager.canServerReceive(ClockNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(ClockNet.ID, ClockNet.savePacket(pos, cfg));
        } catch (Throwable ignored) {

        }
    }

    public static void sendPreview(final BlockPos pos) {
        try {
            if (!NetworkManager.canServerReceive(ClockNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(ClockNet.ID, ClockNet.previewPacket(pos));
        } catch (Throwable ignored) {

        }
    }

    public static void sendGlobalSave(final ClockGlobalConfig cfg) {
        try {
            if (!NetworkManager.canServerReceive(ClockGlobalNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(ClockGlobalNet.ID, ClockGlobalNet.savePacket(cfg));
        } catch (Throwable ignored) {

        }
    }

    public static void sendGlobalPreview() {
        try {
            if (!NetworkManager.canServerReceive(ClockGlobalNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(ClockGlobalNet.ID, ClockGlobalNet.previewPacket());
        } catch (Throwable ignored) {

        }
    }

    public static void openGlobalScreen(final MinecraftClient client) {
        if (client == null) {
            return;
        }
        final ClockGlobalConfig cfg = ClockGlobalCache.get();
        client.setScreen(new ClockConfigScreen(null, cfg));
    }
}
