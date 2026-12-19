
package dev.js.mtrheadlight.pole;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class PoleNet {

    public static final Identifier ID = new Identifier("mtrlte", "pole_color");

    public static final byte KIND_OPEN = 0;

    public static final byte KIND_SET = 1;

    public static final byte KIND_RESET = 2;

    public static final byte KIND_SYNC = 3;

    public static final byte KIND_COPY = 4;

    private static final int MAX_DISTANCE = 64;

    private static boolean registered;

    private PoleNet() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, ID, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                final byte kind;
                final BlockPos pos;
                final int rgb;
                try {
                    kind = buf.readByte();
                    pos = buf.readBlockPos();
                    rgb = kind == KIND_SET ? buf.readInt() : 0;
                } catch (final Throwable bad) {
                    return;
                }
                context.queue(() -> {
                    if (kind == KIND_SET) {
                        applySet(player, pos, rgb);
                    } else if (kind == KIND_RESET) {
                        applyReset(player, pos);
                    } else if (kind == KIND_COPY) {
                        applyCopy(player, pos);
                    }
                });
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] pole colour channel unavailable", t);
        }
    }

    public static void sendOpen(final ServerPlayerEntity player, final BlockPos pos,
                                final AmtrPoleBottomBlockEntity pole) {
        if (player == null || pos == null || pole == null
                || !NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_OPEN);
        buf.writeBlockPos(pos);
        buf.writeInt(pole.isCustomMode() ? AmtrPoleBottomBlockEntity.MODE_CUSTOM
                : AmtrPoleBottomBlockEntity.MODE_AUTO);
        buf.writeInt(pole.effectiveColor());
        NetworkManager.sendToPlayer(player, ID, buf);
    }

    public static void sendSync(final World world, final BlockPos pos, final int mode, final int rgb) {
        if (!(world instanceof ServerWorld serverWorld) || pos == null) {
            return;
        }
        for (final ServerPlayerEntity player : dev.js.mtrheadlight.platform.Net.tracking(serverWorld, pos)) {
            if (NetworkManager.canPlayerReceive(player, ID)) {
                NetworkManager.sendToPlayer(player, ID, syncPacket(pos, mode, rgb));
            }
        }
    }

    public static PacketByteBuf syncPacket(final BlockPos pos, final int mode, final int rgb) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SYNC);
        buf.writeBlockPos(pos);
        buf.writeInt(mode);
        buf.writeInt(rgb & 0xFFFFFF);
        return buf;
    }

    public static PacketByteBuf setPacket(final BlockPos pos, final int rgb) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SET);
        buf.writeBlockPos(pos);
        buf.writeInt(rgb & 0xFFFFFF);
        return buf;
    }

    public static PacketByteBuf resetPacket(final BlockPos pos) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_RESET);
        buf.writeBlockPos(pos);
        return buf;
    }

    public static PacketByteBuf copyPacket(final BlockPos pos) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_COPY);
        buf.writeBlockPos(pos);
        return buf;
    }

    private static void applySet(final ServerPlayerEntity player, final BlockPos pos, final int rgb) {
        final AmtrPoleBottomBlockEntity pole = resolve(player, pos);
        if (pole == null) {
            return;
        }
        pole.setCustomColor(rgb & 0xFFFFFF);
        LteLog.LOGGER.debug("[lte] pole at {} coloured #{}", pos,
                String.format("%06X", Integer.valueOf(rgb & 0xFFFFFF)));
    }

    private static void applyReset(final ServerPlayerEntity player, final BlockPos pos) {
        final AmtrPoleBottomBlockEntity pole = resolve(player, pos);
        if (pole == null) {
            return;
        }
        pole.resetToStationColor();
    }

    private static void applyCopy(final ServerPlayerEntity player, final BlockPos pos) {
        final AmtrPoleBottomBlockEntity pole = resolve(player, pos);
        if (pole == null) {
            return;
        }
        final ItemStack held = player.getMainHandStack();
        if (!(held.getItem() instanceof AmtrPoleBottomItem)) {
            return;
        }
        PoleItemData.write(held, pole.isCustomMode(), pole.customColor());
        player.currentScreenHandler.sendContentUpdates();
        player.playerScreenHandler.sendContentUpdates();
        player.sendMessage(Text.translatable("message.mtrlte.amtr_pole.copied",
                pole.isCustomMode()
                        ? "#" + String.format("%06X", Integer.valueOf(pole.customColor()))
                        : Text.translatable("message.mtrlte.amtr_pole.auto").getString()), true);
        LteLog.LOGGER.debug("[lte] pole at {} copied to {}'s hand", pos, player.getName().getString());
    }

    private static AmtrPoleBottomBlockEntity resolve(final ServerPlayerEntity player, final BlockPos pos) {
        if (player == null || pos == null) {
            return null;
        }
        final World world = player.getWorld();
        if (world == null || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
            return null;
        }
        if (player.getBlockPos().getSquaredDistance(pos) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            return null;
        }
        if (!(world.getBlockState(pos).getBlock() instanceof AmtrPoleBottomBlock)) {
            return null;
        }
        return world.getBlockEntity(pos) instanceof AmtrPoleBottomBlockEntity pole ? pole : null;
    }
}
