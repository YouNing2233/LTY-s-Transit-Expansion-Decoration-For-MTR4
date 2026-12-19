
package dev.js.mtrheadlight.region.hk;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class MosaicNet {

    public static final Identifier CHANNEL_OPEN = new Identifier("mtrlte", "mosaic_open");
    public static final Identifier CHANNEL_SAVE = new Identifier("mtrlte", "mosaic_save");

    public static final Identifier CHANNEL_COPY_ITEM = new Identifier("mtrlte", "mosaic_copy_item");

    private static boolean registered;

    private MosaicNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, CHANNEL_SAVE, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                        final BlockPos pos = buf.readBlockPos();
                        final int count = Math.min(buf.readVarInt(), MosaicTileBlockEntity.TILES);
                        final int[] indices = new int[count];
                        final int[] rgb = new int[count];
                        for (int i = 0; i < count; i++) {
                            indices[i] = buf.readVarInt();
                            rgb[i] = buf.readInt();
                        }
                        context.queue(() -> {
                            final BlockEntity entity = player.getWorld().getBlockEntity(pos);
                            if (entity instanceof final MosaicTileBlockEntity mosaic) {
                                mosaic.apply(indices, rgb);
                            }
                        });
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic channel unavailable", t);
        }
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, CHANNEL_COPY_ITEM, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                        final BlockPos pos = buf.readBlockPos();
                        context.queue(() -> {
                            if (!(player.getWorld().getBlockEntity(pos) instanceof final MosaicTileBlockEntity mosaic)) {
                                return;
                            }

                            net.minecraft.item.ItemStack stack = player.getMainHandStack();
                            if (!(stack.getItem() instanceof final net.minecraft.item.BlockItem item)
                                    || item.getBlock() != HkMosaicTiles.block()) {
                                stack = new net.minecraft.item.ItemStack(HkMosaicTiles.block());
                                player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stack);
                            }
                            final int[] data = new int[MosaicTileBlockEntity.TILES];
                            for (int i = 0; i < data.length; i++) {
                                data[i] = mosaic.colorOf(i);
                            }
                            stack.getOrCreateNbt().putIntArray(MosaicClipboard.TAG_ITEM_COLORS, data);
                            player.sendMessage(net.minecraft.text.Text.translatable(
                                    "message.mtrlte.mosaic.copied"), true);
                        });
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic channel unavailable", t);
        }
    }

    public static void open(final ServerPlayerEntity player, final BlockPos pos) {
        try {
            final BlockEntity entity = player.getWorld().getBlockEntity(pos);
            if (!(entity instanceof final MosaicTileBlockEntity mosaic)) {
                return;
            }
            final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
            buf.writeBlockPos(pos);
            for (int i = 0; i < MosaicTileBlockEntity.TILES; i++) {
                buf.writeInt(mosaic.colorOf(i));
            }
            NetworkManager.sendToPlayer(player, CHANNEL_OPEN, buf);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] mosaic panel could not open at {}", pos, t);
        }
    }
}
