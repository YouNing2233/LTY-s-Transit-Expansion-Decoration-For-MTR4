
package dev.js.mtrheadlight.railing;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.ReloadListenerRegistry;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceReloader;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;

public final class RopeFenceClient {

    private static final Identifier RELOAD_ID = new Identifier(RopeFenceBlocks.NAMESPACE, "rope_icons");

    private RopeFenceClient() {
    }

    public static void register() {
        try {
            dev.architectury.registry.client.rendering.BlockEntityRendererRegistry.register(
                    RopeFenceBlocks.entityType(), RopeFenceRenderer::new);
            LteLog.LOGGER.info("[lte] rope fence renderer registered: {}", RopeFenceRenderer.class.getSimpleName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the rope fence renderer", t);
        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, RopeFenceNet.ID, (buf, context) -> {
                final byte kind;
                final RopeConfig cfg;
                try {
                    kind = buf.readByte();
                    cfg = RopeConfig.readBuf(buf);
                } catch (Throwable bad) {
                    return;
                }
                context.queue(() -> {
                    final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                    if (kind == RopeFenceNet.KIND_OPEN) {
                        RopeConfigClient.set(cfg);
                        client.setScreen(new RopeFenceConfigScreen(cfg));
                    } else if (kind == RopeFenceNet.KIND_SNAPSHOT) {
                        RopeConfigClient.set(cfg);
                    }
                });
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence config channel (client side) unavailable", t);
        }

        try {
            ReloadListenerRegistry.register(ResourceType.CLIENT_RESOURCES, new IconsListener(), RELOAD_ID);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope icons: reload listener unavailable", t);
        }

        try {
            ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(client -> RopeConfigClient.clear());
        } catch (Throwable ignored) {

        }
    }

    private static final class IconsListener implements ResourceReloader {

        @Override
        public CompletableFuture<Void> reload(final ResourceReloader.Synchronizer synchronizer,
                                              final ResourceManager manager, final Profiler prepareProfiler,
                                              final Profiler applyProfiler, final Executor prepareExecutor,
                                              final Executor applyExecutor) {
            try {
                RopeIconCache.clear();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] rope icons: could not clear the cache", t);
            }
            final CompletableFuture<Void> prepared = CompletableFuture.completedFuture(null);
            return synchronizer.whenPrepared(prepared).thenCompose(future -> future);
        }
    }
}
