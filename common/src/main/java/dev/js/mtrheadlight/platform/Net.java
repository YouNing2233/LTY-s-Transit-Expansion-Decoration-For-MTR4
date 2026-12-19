package dev.js.mtrheadlight.platform;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

public final class Net {

    private static final double TRACKING_RANGE = 128.0D;

    private Net() {
    }

    public static PacketByteBuf buf() {
        return new PacketByteBuf(Unpooled.buffer());
    }

    public static List<ServerPlayerEntity> all(final MinecraftServer server) {
        if (server == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(server.getPlayerManager().getPlayerList());
    }

    public static List<ServerPlayerEntity> tracking(final ServerWorld world, final BlockPos pos) {
        final List<ServerPlayerEntity> players = new ArrayList<>();
        if (world == null || pos == null) {
            return players;
        }
        for (final ServerPlayerEntity player : world.getPlayers()) {
            if (player.squaredDistanceTo(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                    <= TRACKING_RANGE * TRACKING_RANGE) {
                players.add(player);
            }
        }
        return players;
    }
}
