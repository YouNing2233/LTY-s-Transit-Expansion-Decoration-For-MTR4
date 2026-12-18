
package dev.js.mtrheadlight.xiamen.pids;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleResourceReloadListener;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;

public final class PidsXiamenClient implements ClientModInitializer {

    private static final Identifier RELOAD_ID = new Identifier(PidsXiamenObjects.NAMESPACE, "pids_xiamen_ads");

    @Override
    public void onInitializeClient() {
        try {
            BlockEntityRendererRegistry.register(PidsXiamenObjects.entityType(), PidsXiamenRenderer::new);
            LteLog.LOGGER.info("[lte] xiamen pids renderer registered: {}", PidsXiamenRenderer.class.getName());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the xiamen pids renderer", t);
        }

        try {
            BlockRenderLayerMap.INSTANCE.putBlock(PidsXiamenObjects.metro(), RenderLayer.getCutout());
            BlockRenderLayerMap.INSTANCE.putBlock(PidsXiamenObjects.brt(), RenderLayer.getCutout());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not set the cutout layer for the xiamen pids blocks", t);
        }

        try {
            ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new AdsListener());
        } catch (Throwable t) {

            LteLog.LOGGER.warn("[lte] xiamen pids ads: reload listener unavailable", t);
        }

        try {
            ClientPlayNetworking.registerGlobalReceiver(PidsXiamenNet.ID, (client, handler, buf, sender) -> {
                try {
                    if (!PidsXiamenNet.isOpen(PidsXiamenNet.readKind(buf))) {
                        return;
                    }
                    final PidsXiamenNet.OpenPacket packet = PidsXiamenNet.readOpen(buf);
                    client.execute(() -> client.setScreen(
                            new PidsXiamenConfigScreen(packet.dataPos(), packet.partnerPos())));
                } catch (Throwable t) {
                    LteLog.LOGGER.warn("[lte] xiamen pids: bad open packet", t);
                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not register the client receiver", t);
        }

        try {
            ClientPlayNetworking.registerGlobalReceiver(PidsAdSetNet.ID, (client, handler, buf, sender) -> {
                try {
                    if (buf.readByte() != PidsAdSetNet.KIND_SNAPSHOT) {
                        return;
                    }
                    final PidsAdSet set = PidsAdSet.readBuf(buf);
                    client.execute(() -> PidsAdSetCache.set(set));
                } catch (Throwable t) {
                    LteLog.LOGGER.warn("[lte] xiamen pids ad set: bad snapshot packet", t);
                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids ad set: could not register the client receiver", t);
        }

        try {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT
                    .register((handler, client) -> PidsAdSetCache.clear());
        } catch (Throwable ignored) {

        }
    }

    private static final class AdsListener implements SimpleResourceReloadListener<Void> {

        @Override
        public Identifier getFabricId() {
            return RELOAD_ID;
        }

        @Override
        public CompletableFuture<Void> load(final ResourceManager manager, final Profiler profiler,
                                            final Executor executor) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> apply(final Void data, final ResourceManager manager,
                                             final Profiler profiler, final Executor executor) {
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
            return CompletableFuture.completedFuture(null);
        }
    }
}
