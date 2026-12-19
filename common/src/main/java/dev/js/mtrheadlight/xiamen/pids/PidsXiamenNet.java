
package dev.js.mtrheadlight.xiamen.pids;

import dev.architectury.networking.NetworkManager;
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

    private static final byte KIND_CONFIG = 4;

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
            NetworkManager.registerReceiver(NetworkManager.Side.C2S, ID, (buf, context) -> {
                final net.minecraft.server.network.ServerPlayerEntity player = (net.minecraft.server.network.ServerPlayerEntity) context.getPlayer();
                final net.minecraft.server.MinecraftServer server = player.getServer();
                try {
                    final byte kind = buf.readByte();
                    if (kind != KIND_AD && kind != KIND_CATEGORIES && kind != KIND_AD_IMAGE
                            && kind != KIND_CONFIG) {
                        return;
                    }
                    if (kind == KIND_CONFIG) {
                        final BlockPos dataPos = buf.readBlockPos();
                        final BlockPos partnerPos = buf.readBlockPos();
                        final int messageCount = Math.max(0, Math.min(buf.readVarInt(), 64));
                        final String[] messages = new String[messageCount];
                        for (int i = 0; i < messageCount; i++) {
                            messages[i] = buf.readString(2048);
                        }
                        final int hideCount = Math.max(0, Math.min(buf.readVarInt(), 64));
                        final boolean[] hideArrival = new boolean[hideCount];
                        for (int i = 0; i < hideCount; i++) {
                            hideArrival[i] = buf.readBoolean();
                        }
                        final int idCount = Math.max(0, Math.min(buf.readVarInt(), 256));
                        final long[] ids = new long[idCount];
                        for (int i = 0; i < idCount; i++) {
                            ids[i] = buf.readLong();
                        }
                        final int page = Math.max(0, buf.readVarInt());
                        context.queue(() -> applyConfig(player, dataPos, partnerPos, messages, hideArrival,
                                ids, page));
                        return;
                    }
                    final BlockPos pos = buf.readBlockPos();
                    if (kind == KIND_AD_IMAGE) {
                        final String image = buf.readString(MAX_AD_IMAGE);

                        context.queue(() -> applyAdImage(player, pos, image));
                        return;
                    }
                    if (kind == KIND_AD) {
                        final int index = buf.readVarInt();

                        context.queue(() -> applyAdIndex(player, pos, index));
                        return;
                    }
                    final int count = buf.readVarInt();
                    final long[] ids = new long[Math.max(0, Math.min(count, 256))];
                    for (int i = 0; i < ids.length; i++) {
                        ids[i] = buf.readLong();
                    }
                    context.queue(() -> applyCategories(player, pos, ids));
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

    private static void applyConfig(final ServerPlayerEntity player, final BlockPos dataPos,
                                    final BlockPos partnerPos, final String[] messages,
                                    final boolean[] hideArrival, final long[] ids, final int page) {
        final org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongAVLTreeSet set =
                new org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongAVLTreeSet();
        if (ids != null) {
            for (final long id : ids) {
                set.add(id);
            }
        }
        for (final BlockPos each : new BlockPos[]{dataPos, partnerPos}) {
            final PidsXiamenBlockEntity pids = reachable(player, each);
            if (pids == null) {
                continue;
            }
            try {
                pids.setData(messages == null ? new String[0] : messages,
                        hideArrival == null ? new boolean[0] : hideArrival, set, Math.max(0, page));
                pids.syncData();
            } catch (Throwable t) {
                LteLog.LOGGER.debug("[lte] xiamen pids: could not apply the config", t);
            }
        }
    }

    private static PidsXiamenBlockEntity reachable(final ServerPlayerEntity player, final BlockPos pos) {
        try {
            if (player == null || pos == null || player.isRemoved()) {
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
        if (!NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_OPEN);
        buf.writeBlockPos(dataPos);
        buf.writeBlockPos(partnerPos == null ? dataPos : partnerPos);
        NetworkManager.sendToPlayer(player, ID, buf);
    }

    private static BlockPos partner(final World world, final BlockPos pos) {
        final net.minecraft.block.BlockState state = world.getBlockState(pos);
        final net.minecraft.state.property.Property<net.minecraft.util.math.Direction> property =
                net.minecraft.block.HorizontalFacingBlock.FACING;
        if (!state.contains(property)) {
            return pos;
        }
        final net.minecraft.util.math.Direction facing = state.get(property);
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
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_AD);
        buf.writeBlockPos(pos);
        buf.writeVarInt(Math.max(0, index));
        return buf;
    }

    public static PacketByteBuf categories(final BlockPos pos, final long[] ids) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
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
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_AD_IMAGE);
        buf.writeBlockPos(pos);
        final String value = image == null ? "" : image;
        buf.writeString(value.length() > MAX_AD_IMAGE ? value.substring(0, MAX_AD_IMAGE) : value);
        return buf;
    }

    public static void sendAdImage(final BlockPos pos, final String image) {
        try {
            if (NetworkManager.canServerReceive(ID)) {
                NetworkManager.sendToServer(ID, adImage(pos, image));
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not send the advertisement image", t);
        }
    }

    public static void sendConfig(final BlockPos dataPos, final BlockPos partnerPos,
                                  final String[] messages, final boolean[] hideArrival,
                                  final long[] platformIds, final int page) {
        try {
            if (!NetworkManager.canServerReceive(ID)) {
                return;
            }
            final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
            buf.writeByte(KIND_CONFIG);
            buf.writeBlockPos(dataPos == null ? BlockPos.ORIGIN : dataPos);
            buf.writeBlockPos(partnerPos == null ? (dataPos == null ? BlockPos.ORIGIN : dataPos) : partnerPos);
            final String[] safeMessages = messages == null ? new String[0] : messages;
            buf.writeVarInt(safeMessages.length);
            for (final String message : safeMessages) {
                final String value = message == null ? "" : message;
                buf.writeString(value.length() > 2048 ? value.substring(0, 2048) : value);
            }
            final boolean[] safeHide = hideArrival == null ? new boolean[0] : hideArrival;
            buf.writeVarInt(safeHide.length);
            for (final boolean hide : safeHide) {
                buf.writeBoolean(hide);
            }
            final long[] safeIds = platformIds == null ? new long[0] : platformIds;
            buf.writeVarInt(safeIds.length);
            for (final long id : safeIds) {
                buf.writeLong(id);
            }
            buf.writeVarInt(Math.max(0, page));
            NetworkManager.sendToServer(ID, buf);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not send the config", t);
        }
    }

    static byte readKind(final PacketByteBuf buf) {
        return buf.readByte();
    }

    static boolean isOpen(final byte kind) {
        return kind == KIND_OPEN;
    }
}
