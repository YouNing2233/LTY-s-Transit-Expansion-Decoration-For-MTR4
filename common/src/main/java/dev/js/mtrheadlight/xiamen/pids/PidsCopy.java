
package dev.js.mtrheadlight.xiamen.pids;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class PidsCopy {

    public static final Identifier CHANNEL_COPY = new Identifier("mtrlte", "pids_copy");

    public static final String TAG_CATEGORIES = "PidsAdCategories";

    public static final String TAG_AD_IMAGE = "PidsAdImage";

    private static boolean registered;

    private PidsCopy() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, CHANNEL_COPY, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                        final BlockPos pos = buf.readBlockPos();
                        context.queue(() -> copyToHeldItem(player, pos));
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] pids copy channel unavailable", t);
        }
    }

    private static void copyToHeldItem(final ServerPlayerEntity player, final BlockPos pos) {
        for (final BlockPos candidate : candidates(player.getWorld(), pos)) {
            final BlockEntity entity = player.getWorld().getBlockEntity(candidate);
            if (!(entity instanceof final PidsXiamenBlockEntity pids)) {
                continue;
            }
            final BlockState state = player.getWorld().getBlockState(candidate);
            ItemStack stack = player.getMainHandStack();
            if (!(stack.getItem() instanceof final BlockItem item)
                    || item.getBlock() != state.getBlock()) {
                stack = new ItemStack(state.getBlock());
                player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stack);
            }
            final NbtCompound nbt = stack.getOrCreateNbt();
            final String image = pids.getAdImage();
            if (image != null && !image.isBlank()) {

                nbt.putString(TAG_AD_IMAGE, image);
                nbt.remove(TAG_CATEGORIES);
            } else {
                nbt.remove(TAG_AD_IMAGE);
                nbt.putLongArray(TAG_CATEGORIES, pids.getAdCategories());
            }
            player.sendMessage(Text.translatable("message.mtrlte.pids.copied"), true);
            return;
        }
    }

    private static java.util.List<BlockPos> candidates(final net.minecraft.world.BlockView world,
                                                       final BlockPos pos) {
        final java.util.List<BlockPos> out = new java.util.ArrayList<>();
        out.add(pos);
        final var block = world.getBlockState(pos).getBlock();
        for (final Direction direction : Direction.values()) {
            final BlockPos next = pos.offset(direction);
            if (world.getBlockState(next).getBlock() == block) {
                out.add(next);
            }
        }
        return out;
    }

    public static void applyOnPlace(final net.minecraft.world.World world, final BlockPos pos,
                                    final ItemStack stack) {
        final NbtCompound nbt = stack.getNbt();
        if (nbt == null || (!nbt.contains(TAG_CATEGORIES) && !nbt.contains(TAG_AD_IMAGE))) {
            return;
        }
        final String image = nbt.contains(TAG_AD_IMAGE) ? nbt.getString(TAG_AD_IMAGE) : "";
        final long[] ids = nbt.getLongArray(TAG_CATEGORIES);
        for (final BlockPos candidate : candidates(world, pos)) {
            if (world.getBlockEntity(candidate) instanceof final PidsXiamenBlockEntity pids) {
                if (image != null && !image.isBlank()) {
                    pids.setAdImage(image);
                } else {
                    pids.setAdCategories(ids);
                }
                try {
                    pids.syncData();
                } catch (final Throwable t) {
                    LteLog.LOGGER.debug("[lte] pids copy: could not sync", t);
                }
            }
        }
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
        if (!(client.world.getBlockState(hit.getBlockPos()).getBlock() instanceof PidsXiamenBlock)) {
            return false;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeBlockPos(hit.getBlockPos());
        NetworkManager.sendToServer(CHANNEL_COPY, buf);
        return true;
    }
}
