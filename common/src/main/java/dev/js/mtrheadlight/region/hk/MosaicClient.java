
package dev.js.mtrheadlight.region.hk;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

public final class MosaicClient {

    private static boolean initialised;

    private MosaicClient() {
    }

    public static void scheduleRerender(final BlockPos pos) {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }
        client.world.scheduleBlockRenders(pos.getX(), pos.getY(), pos.getZ());
    }

    public static void init() {
        if (initialised) {
            return;
        }
        initialised = true;

        try {
            ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> {
                if (world == null || pos == null) {
                    return -1;
                }
                if (world.getBlockEntity(pos) instanceof final MosaicTileBlockEntity mosaic) {
                    final int rgb = mosaic.colorOf(tintIndex);
                    return rgb == 0 ? -1 : rgb;
                }
                return -1;
            }, HkMosaicTiles.block());
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic colour provider unavailable", t);
        }

        try {
            ClientPlayNetworking.registerGlobalReceiver(MosaicNet.CHANNEL_OPEN,
                    (client, handler, buf, responseSender) -> {
                        final var pos = buf.readBlockPos();
                        final int[] colors = new int[MosaicTileBlockEntity.TILES];
                        for (int i = 0; i < colors.length; i++) {
                            colors[i] = buf.readInt();
                        }
                        client.execute(() -> MinecraftClient.getInstance().setScreen(
                                new MosaicScreen(pos, colors)));
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic panel unavailable on the client", t);
        }
    }
}
