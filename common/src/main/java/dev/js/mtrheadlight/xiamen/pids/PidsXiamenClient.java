
package dev.js.mtrheadlight.xiamen.pids;

import dev.architectury.networking.NetworkManager;
import dev.architectury.event.events.client.ClientPlayerEvent;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.resource.ResourceReloader;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;

public final class PidsXiamenClient {

    private static final Identifier RELOAD_ID = new Identifier(PidsXiamenObjects.NAMESPACE, "pids_xiamen_ads");

    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(PidsXiamenObjects.entityType(), PidsXiamenRenderer::new);
            LteLog.LOGGER.info("[lte] xiamen pids renderer registered: {}", PidsXiamenRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the xiamen pids renderer", t);
        }

        try {
            RenderTypeRegistry.register(RenderLayer.getCutout(), PidsXiamenObjects.metro());
            RenderTypeRegistry.register(RenderLayer.getCutout(), PidsXiamenObjects.brt());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the xiamen pids blocks", t);
        }

        try {
            ReloadListenerRegistry.register(ResourceType.CLIENT_RESOURCES, new AdsListener(), RELOAD_ID);
        } catch (Throwable t) {

            LteLog.LOGGER.warn("[lte] xiamen pids ads: reload listener unavailable", t);
        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, PidsXiamenNet.ID, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                try {
                    if (!PidsXiamenNet.isOpen(PidsXiamenNet.readKind(buf))) {
                        return;
                    }
                    final PidsXiamenNet.OpenPacket packet = PidsXiamenNet.readOpen(buf);
                    context.queue(() -> client.setScreen(
                            new PidsXiamenConfigScreen(packet.dataPos(), packet.partnerPos())));
                } catch (Throwable t) {
                    LteLog.LOGGER.warn("[lte] xiamen pids: bad open packet", t);
                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not register the client receiver", t);
        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, PidsAdSetNet.ID, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                try {
                    if (buf.readByte() != PidsAdSetNet.KIND_SNAPSHOT) {
                        return;
                    }
                    final PidsAdSet set = PidsAdSet.readBuf(buf);
                    context.queue(() -> PidsAdSetCache.set(set));
                } catch (Throwable t) {
                    LteLog.LOGGER.warn("[lte] xiamen pids ad set: bad snapshot packet", t);
                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids ad set: could not register the client receiver", t);
        }

        try {
            ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(client -> PidsAdSetCache.clear());
        } catch (Throwable ignored) {

        }
    }

    private static final class AdsListener implements ResourceReloader {

        @Override
        public CompletableFuture<Void> reload(final ResourceReloader.Synchronizer synchronizer,
                                              final ResourceManager manager, final Profiler prepareProfiler,
                                              final Profiler applyProfiler, final Executor prepareExecutor,
                                              final Executor applyExecutor) {
            try {
                PidsXiamenAds.invalidate();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] xiamen pids ads: could not invalidate the cache", t);
            }
            try {

                PidsXiamenTicker.invalidate();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] xiamen pids ticker: could not invalidate the cache", t);
            }
            try {

                PsdLcdAssets.invalidateAds();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] psd lcd: could not invalidate the ad image cache", t);
            }
            try {

                PidsAdSetCache.invalidate();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] xiamen pids ad set: could not invalidate the resolved cache", t);
            }
            try {

                PidsXiamenConsistTextures.invalidate();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] xiamen pids consist: could not invalidate the overlay", t);
            }
            try {

                AdAnimations.clear();
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] ad gif: could not clear the frame cache", t);
            }
            final CompletableFuture<Void> prepared = CompletableFuture.completedFuture(null);
            return synchronizer.whenPrepared(prepared).thenCompose(future -> future);
        }
    }
}
