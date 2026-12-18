
package dev.js.mtrheadlight.region.hk;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public final class MosaicClipboard {

    public static final String TAG_ITEM_COLORS = "MosaicColors";

    private static int[] block = null;
    private static int[] face = null;

    private MosaicClipboard() {
    }

    public static int[] blockData() {
        return block;
    }

    public static int[] faceData() {
        return face;
    }

    public static void setFace(final int[] data) {
        face = data == null ? null : data.clone();
    }

    public static void setBlock(final int[] data) {
        block = data == null ? null : data.clone();
    }

    public static boolean tryCopy(final MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) {
            return false;
        }
        if (!net.minecraft.client.gui.screen.Screen.hasControlDown()) {
            return false;
        }
        final HitResult target = client.crosshairTarget;
        if (!(target instanceof final BlockHitResult hit) || target.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        if (!(client.world.getBlockEntity(hit.getBlockPos()) instanceof final MosaicTileBlockEntity mosaic)) {
            return false;
        }
        final int[] data = new int[MosaicTileBlockEntity.TILES];
        for (int i = 0; i < data.length; i++) {
            data[i] = mosaic.colorOf(i);
        }
        setBlock(data);

        final net.minecraft.network.PacketByteBuf buf =
                net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        buf.writeBlockPos(hit.getBlockPos());
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                MosaicNet.CHANNEL_COPY_ITEM, buf);
        return true;
    }
}
