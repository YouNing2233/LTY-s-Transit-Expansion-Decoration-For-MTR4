
package dev.js.mtrheadlight.xiamen.pids;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import dev.js.mtrheadlight.LteLog;

public final class PidsXiamenNet {

    public static final Identifier ID = new Identifier(PidsXiamenObjects.NAMESPACE, "pids_xiamen");

    private static final byte KIND_OPEN = 0;
    private static final byte KIND_AD = 1;
    private static final byte KIND_CATEGORIES = 2;
    private static final byte KIND_AD_IMAGE = 3;

    private static final int MAX_AD_IMAGE = 256;

    private static boolean registeredServer;

    private PidsXiamenNet() {
    }

    public static void registerServer() {
        if (registeredServer) {
            return;
        }
        registeredServer = true;
        try {
            ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, sender) -> {
                try {
                    final byte kind = buf.readByte();
                    if (kind != KIND_AD && kind != KIND_CATEGORIES && kind != KIND_AD_IMAGE) {
                        return;
                    }
                    final BlockPos pos = buf.readBlockPos();
                    if (kind == KIND_AD_IMAGE) {
                        final String image = buf.readString(MAX_AD_IMAGE);

                        server.execute(() -> applyAdImage(player, pos, image));
                        return;
                    }
                    if (kind == KIND_AD) {
                        final int index = buf.readVarInt();

                        server.execute(() -> applyAdIndex(player, pos, index));
                        return;
                    }
                    final int count = buf.readVarInt();
                    final long[] ids = new long[Math.max(0, Math.min(count, 256))];
                    for (int i = 0; i < ids.length; i++) {
                        ids[i] = buf.readLong();
                    }
                    server.execute(() -> applyCategories(player, pos, ids));
                } catch (Throwable t) {
                    LteLog.LOGGER.warn("[lte] xiamen pids: bad config packet", t);
                }
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not register the server receiver", t);
        }
    }

    private static void applyAdIndex(final ServerPlayerEntity player, final BlockPos pos, final int index) {
        final PidsXiamenBlockEntity pids = reachable(player, pos);
        if (pids == null) {
            return;
        }
        try {
            pids.setAdvertisementIndex(index);
            pids.syncData();
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not apply the advertisement index", t);
        }
    }

    private static void applyCategories(final ServerPlayerEntity player, final BlockPos pos, final long[] ids) {
        final PidsXiamenBlockEntity pids = reachable(player, pos);
        if (pids == null) {
            return;
        }
        try {
            pids.setAdCategories(ids);
            pids.syncData();
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not apply the advertisement categories", t);
        }
    }

    private static void applyAdImage(final ServerPlayerEntity player, final BlockPos pos, final String image) {
        final PidsXiamenBlockEntity pids = reachable(player, pos);
        if (pids == null) {
            return;
        }
        try {
            pids.setAdImage(image);
            pids.syncData();
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not apply the advertisement image", t);
        }
    }

    private static PidsXiamenBlockEntity reachable(final ServerPlayerEntity player, final BlockPos pos) {
        try {
            if (player == null || player.isRemoved()) {
                return null;
            }
            final World world = player.getServerWorld();
            if (world == null) {
                return null;
            }
            final BlockPos dataPos = PidsXiamenBlock.dataPos(world, pos);
            if (!(world.getBlockEntity(dataPos) instanceof PidsXiamenBlockEntity pids)) {
                return null;
            }
            if (player.getBlockPos().getSquaredDistance(dataPos) > 64.0D) {
                return null;
            }
            return pids;
        } catch (Throwable t) {
            return null;
        }
    }

    public static void openScreen(final ServerPlayerEntity player, final World world, final BlockPos pos) {
        if (player == null || world == null) {
            return;
        }
        try {
            final BlockPos partnerPos = partner(world, pos);

            for (final BlockPos each : new BlockPos[]{pos, partnerPos}) {
                if (each != null && world.getBlockEntity(each) instanceof PidsXiamenBlockEntity pids) {
                    pids.syncData();
                }
            }
            final BlockPos dataPos = PidsXiamenBlock.dataPos(world, pos);
            send(player, dataPos, partnerPos == null ? dataPos : partnerPos);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not open the config screen", t);
        }
    }

    public static void openScreenAt(final ServerPlayerEntity player, final World world,
                                    final BlockPos dataPos, final BlockPos partnerPos) {
        if (player == null || world == null || dataPos == null) {
            return;
        }
        try {
            for (final BlockPos each : new BlockPos[]{dataPos, partnerPos}) {
                if (each != null && world.getBlockEntity(each) instanceof PidsXiamenBlockEntity pids) {
                    pids.syncData();
                }
            }
            send(player, dataPos, partnerPos == null ? dataPos : partnerPos);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not open the config screen", t);
        }
    }

    private static void send(final ServerPlayerEntity player, final BlockPos dataPos,
                             final BlockPos partnerPos) {
        if (!ServerPlayNetworking.canSend(player, ID)) {
            return;
        }
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_OPEN);
        buf.writeBlockPos(dataPos);
        buf.writeBlockPos(partnerPos == null ? dataPos : partnerPos);
        ServerPlayNetworking.send(player, ID, buf);
    }

    private static BlockPos partner(final World world, final BlockPos pos) {
        final net.minecraft.util.math.Direction facing = mtr.block.IBlock.getStatePropertySafe(
                world, pos, net.minecraft.block.HorizontalFacingBlock.FACING);
        if (facing == null) {
            return pos;
        }
        final BlockPos other = pos.offset(facing);
        return world.getBlockState(other).getBlock() instanceof PidsXiamenBlock ? other : pos;
    }

    static OpenPacket readOpen(final PacketByteBuf buf) {
        return new OpenPacket(buf.readBlockPos(), buf.readBlockPos());
    }

    record OpenPacket(BlockPos dataPos, BlockPos partnerPos) {
    }

    public static PacketByteBuf ad(final BlockPos pos, final int index) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_AD);
        buf.writeBlockPos(pos);
        buf.writeVarInt(Math.max(0, index));
        return buf;
    }

    public static PacketByteBuf categories(final BlockPos pos, final long[] ids) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_CATEGORIES);
        buf.writeBlockPos(pos);
        final int count = ids == null ? 0 : ids.length;
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeLong(ids[i]);
        }
        return buf;
    }

    public static PacketByteBuf adImage(final BlockPos pos, final String image) {
        final PacketByteBuf buf = PacketByteBufs.create();
        buf.writeByte(KIND_AD_IMAGE);
        buf.writeBlockPos(pos);
        final String value = image == null ? "" : image;
        buf.writeString(value.length() > MAX_AD_IMAGE ? value.substring(0, MAX_AD_IMAGE) : value);
        return buf;
    }

    public static void sendAdImage(final BlockPos pos, final String image) {
        try {
            if (ClientPlayNetworking.canSend(ID)) {
                ClientPlayNetworking.send(ID, adImage(pos, image));
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not send the advertisement image", t);
        }
    }

    static byte readKind(final PacketByteBuf buf) {
        return buf.readByte();
    }

    static boolean isOpen(final byte kind) {
        return kind == KIND_OPEN;
    }
}
