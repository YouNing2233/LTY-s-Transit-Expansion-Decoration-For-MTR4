
package dev.js.mtrheadlight.machine;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class MachineConfigNet {

    public static final Identifier CHANNEL_OPEN = new Identifier("mtrlte", "machine_config_open");
    public static final Identifier CHANNEL_SAVE = new Identifier("mtrlte", "machine_config_save");

    private static boolean registered;

    private MachineConfigNet() {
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
                        final int mode = buf.readVarInt();
                        final int source = buf.readVarInt();
                        final int custom = buf.readInt();
                        final int line = buf.readInt();
                        final String text = buf.readString(128);
                        final boolean scroll = buf.readBoolean();
                        context.queue(() -> apply(player, pos, new MachineConfig(mode, source, custom,
                                line, text, scroll, 0)));
                    });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] machine config channel unavailable", t);
        }
    }

    public static int capabilitiesOf(final BlockState state) {
        if (state.getBlock() instanceof XiamenTicketMachineBlock) {
            return MachineConfig.CAP_MODE;
        }
        return 0;
    }

    public static void open(final ServerPlayerEntity player, final BlockPos pos) {
        final BlockState state = player.getWorld().getBlockState(pos);
        try {
            final BlockEntity entity = player.getWorld().getBlockEntity(pos);
            final MachineConfig config;
            if (entity instanceof final MachineConfigurable configurable) {
                config = configurable.machineConfig();
            } else if (state.getBlock() instanceof final XiamenTicketMachineBlock machine) {
                config = new MachineConfig(machine.uiOf(state).ordinal(), 0, 0xFFFFFF, 0xFFFFFF,
                        MachineConfig.DEFAULT_TEXT, true, MachineConfig.CAP_MODE);
            } else {
                return;
            }
            final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
            buf.writeBlockPos(pos);
            buf.writeVarInt(config.mode());
            buf.writeVarInt(config.colorSource());
            buf.writeInt(config.custom());
            buf.writeInt(config.line());
            buf.writeString(config.text(), 128);
            buf.writeBoolean(config.scroll());
            buf.writeVarInt(config.caps());
            NetworkManager.sendToPlayer(player, CHANNEL_OPEN, buf);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] machine config panel could not open at {}", pos, t);
        }
    }

    private static void apply(final ServerPlayerEntity player, final BlockPos pos,
                              final MachineConfig config) {
        final BlockState state = player.getWorld().getBlockState(pos);
        final BlockEntity entity = player.getWorld().getBlockEntity(pos);
        if (entity instanceof final MachineConfigurable configurable) {
            configurable.applyMachineConfig(config.normalized());
            return;
        }
        if (state.getBlock() instanceof final XiamenTicketMachineBlock machine) {
            final int mode = config.normalized().mode();
            final XiamenTicketMachineBlock.TicketUi[] values = XiamenTicketMachineBlock.TicketUi.values();
            final BlockState target = state.with(XiamenTicketMachineBlock.UI, values[mode]);
            player.getWorld().setBlockState(pos, target, 3);

            final BlockPos other = pos.up();
            final BlockState otherState = player.getWorld().getBlockState(other);
            if (otherState.getBlock() == state.getBlock() && otherState.contains(XiamenTicketMachineBlock.UI)) {
                player.getWorld().setBlockState(other, otherState.with(XiamenTicketMachineBlock.UI, values[mode]), 3);
            }
        }
    }
}
