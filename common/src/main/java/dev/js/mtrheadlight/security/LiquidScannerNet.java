package dev.js.mtrheadlight.security;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class LiquidScannerNet {

    public static final Identifier ID = new Identifier("mtrlte", "liquid_scanner_cfg");

    public static final byte KIND_OPEN = 0;

    private static final byte KIND_SAVE = 1;

    private static final int MAX_DISTANCE = 64;

    private static final int MAX_ENTRIES = 512;

    private static boolean registered;

    private LiquidScannerNet() {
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
                final BlockPos pos;
                final List<Identifier> ids = new ArrayList<>();
                try {
                    if (buf.readByte() != KIND_SAVE) {
                        return;
                    }
                    pos = buf.readBlockPos();
                    final int n = Math.min(buf.readVarInt(), MAX_ENTRIES);
                    for (int i = 0; i < n; i++) {
                        final Identifier id = Identifier.tryParse(buf.readString());
                        if (id != null) {
                            ids.add(id);
                        }
                    }
                } catch (Throwable bad) {
                    return;
                }
                context.queue(() -> applySave(player, pos, ids));
            });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] liquid scanner config channel unavailable", t);
        }
    }

    public static void sendOpen(final ServerPlayerEntity player, final BlockPos pos,
                                final LiquidScannerBlockEntity entity) {
        if (player == null || !NetworkManager.canPlayerReceive(player, ID)) {
            return;
        }
        final Set<Identifier> ids = entity == null ? new LinkedHashSet<>() : entity.confiscate();
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_OPEN);
        buf.writeBlockPos(pos);

        buf.writeBoolean(entity != null && entity.isConfigured());
        buf.writeVarInt(ids.size());
        for (final Identifier id : ids) {
            buf.writeString(id.toString());
        }
        NetworkManager.sendToPlayer(player, ID, buf);
    }

    private static void applySave(final ServerPlayerEntity player, final BlockPos pos,
                                  final List<Identifier> ids) {
        if (player == null || pos == null) {
            return;
        }
        final World world = player.getWorld();
        if (world == null || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
            return;
        }
        if (player.getBlockPos().getSquaredDistance(pos) > (double) MAX_DISTANCE * MAX_DISTANCE) {
            return;
        }
        if (!(world.getBlockState(pos).getBlock() instanceof LiquidScannerBlock)) {
            return;
        }
        LiquidScannerBlockEntity entity = world.getBlockEntity(pos) instanceof LiquidScannerBlockEntity be
                ? be : null;
        if (entity == null) {

            entity = new LiquidScannerBlockEntity(pos, world.getBlockState(pos));
            world.addBlockEntity(entity);
        }

        final Set<Identifier> valid = new LinkedHashSet<>();
        for (final Identifier id : ids) {
            if (Registries.POTION.containsId(id) || LiquidScannerBlock.EXTRA_LIQUIDS.contains(id)) {
                valid.add(id);
            }
        }
        entity.setConfiscate(valid);
        final int dropped = ids.size() - valid.size();
        if (dropped > 0) {
            player.sendMessage(Text.translatable("message.mtrlte.liquid_scanner.savedPartial",
                    valid.size(), dropped), false);
        } else {
            player.sendMessage(Text.translatable("message.mtrlte.liquid_scanner.saved", valid.size()), true);
        }
    }

    public static PacketByteBuf savePacket(final BlockPos pos, final Collection<Identifier> ids) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeByte(KIND_SAVE);
        buf.writeBlockPos(pos);
        buf.writeVarInt(ids.size());
        for (final Identifier id : ids) {
            buf.writeString(id.toString());
        }
        return buf;
    }
}
