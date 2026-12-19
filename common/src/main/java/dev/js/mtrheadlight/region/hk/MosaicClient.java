
package dev.js.mtrheadlight.region.hk;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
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
            ColorHandlerRegistry.registerBlockColors((state, world, pos, tintIndex) -> {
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
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, MosaicNet.CHANNEL_OPEN, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                        final var pos = buf.readBlockPos();
                        final int[] colors = new int[MosaicTileBlockEntity.TILES];
                        for (int i = 0; i < colors.length; i++) {
                            colors[i] = buf.readInt();
                        }
                        context.queue(() -> MinecraftClient.getInstance().setScreen(
                                new MosaicScreen(pos, colors)));
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic panel unavailable on the client", t);
        }
    }
}
