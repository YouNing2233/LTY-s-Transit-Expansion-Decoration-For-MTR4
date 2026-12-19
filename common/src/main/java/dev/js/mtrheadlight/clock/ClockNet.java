
package dev.js.mtrheadlight.clock;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class ClockNet {

    public static final Identifier ID = new Identifier("mtrlte", "clock_cfg");

    public static final byte KIND_OPEN = 0;

    public static final byte KIND_SAVE = 1;

    public static final byte KIND_PREVIEW = 2;

    public static final byte KIND_SYNC = 3;

    private static final int MAX_DISTANCE = 64;

    private static boolean registered;

    private ClockNet() {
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
                final ClockConfig cfg;
                try {
                    kind = buf.readByte();
                    pos = buf.readBlockPos();
                    cfg = kind == KIND_SAVE ? ClockConfig.readBuf(buf) : null;
                } catch (Throwable bad) {
                    return;
                }
                context.queue(() -> {
                    if (kind == KIND_SAVE) {
                        applySave(player, pos, cfg);
                    } else if (kind == KIND_PREVIEW) {
                        applyPreview(player, pos);
                    }
                });
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] clock config channel unavailable", t);
        }
    }

    public static void sendOpen(final ServerPlayerEntity player, final BlockPos pos,
                                final ClockBlockEntity entity) {
        if (player == null || !NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        final ClockConfig cfg = entity == null ? new ClockConfig() : entity.config();
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_OPEN);
        buf.writeBlockPos(pos);
        cfg.writeBuf(buf);
        NetworkManager.sendToPlayer(player, ID, buf);
    }

    public static void sendConfig(final World world, final BlockPos pos, final ClockConfig cfg) {
        if (!(world instanceof ServerWorld serverWorld) || pos == null || cfg == null) {
            return;
        }

        for (final ServerPlayerEntity player : dev.js.mtrheadlight.platform.Net.tracking(serverWorld, pos)) {
            if (NetworkManager.canPlayerReceive(player, ID)) {
                NetworkManager.sendToPlayer(player, ID, syncPacket(pos, cfg));
            }
        }
    }

    public static PacketByteBuf syncPacket(final BlockPos pos, final ClockConfig cfg) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SYNC);
        buf.writeBlockPos(pos);
        cfg.writeBuf(buf);
        return buf;
    }

    public static PacketByteBuf savePacket(final BlockPos pos, final ClockConfig cfg) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SAVE);
        buf.writeBlockPos(pos);
        cfg.writeBuf(buf);
        return buf;
    }

    public static PacketByteBuf previewPacket(final BlockPos pos) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_PREVIEW);
        buf.writeBlockPos(pos);
        return buf;
    }

    private static void applySave(final ServerPlayerEntity player, final BlockPos pos,
                                  final ClockConfig cfg) {
        final ClockBlockEntity entity = resolve(player, pos);
        if (entity == null || cfg == null) {
            return;
        }
        cfg.clamp();

        entity.setConfig(cfg);
        LteLog.LOGGER.debug("[lte] clock cfg saved at {}: face=#{} hourLen={} tick={}",
                pos, Integer.toHexString(cfg.faceColor), Float.valueOf(cfg.hourLength),
                cfg.tickStyle.asString());
    }

    private static void applyPreview(final ServerPlayerEntity player, final BlockPos pos) {
        final ClockBlockEntity entity = resolve(player, pos);
        if (entity == null) {
            return;
        }
        entity.playPreview();
    }

    private static ClockBlockEntity resolve(final ServerPlayerEntity player, final BlockPos pos) {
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
        if (!(world.getBlockState(pos).getBlock() instanceof ClockBlock)) {
            return null;
        }
        if (world.getBlockEntity(pos) instanceof ClockBlockEntity be) {
            return be;
        }

        final ClockBlockEntity created = new ClockBlockEntity(pos, world.getBlockState(pos));
        world.addBlockEntity(created);
        return created;
    }
}
