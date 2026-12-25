
package dev.js.mtrheadlight.region.fuzhou;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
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

public final class FuzhouMachineCopy {

    public static final Identifier CHANNEL_COPY = new Identifier("mtrlte", "fuzhou_machine_copy");

    public static final String TAG_CONFIG = "MachineConfig";

    private static boolean registered;

    private FuzhouMachineCopy() {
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
            LteLog.LOGGER.warn("[lte] fuzhou machine copy channel unavailable", t);
        }
    }

    private static void copyToHeldItem(final ServerPlayerEntity player, final BlockPos pos) {

        FuzhouMachineBlockEntity machine = null;
        for (final BlockPos candidate : neighbours(player.getWorld(), pos)) {
            if (player.getWorld().getBlockEntity(candidate) instanceof final FuzhouMachineBlockEntity found) {
                machine = found;
                break;
            }
        }
        if (machine == null) {
            copyXiamenMachine(player, pos);
            return;
        }

        ItemStack stack = player.getMainHandStack();
        if (!(stack.getItem() instanceof final BlockItem item) || item.getBlock() != FuzhouMachines.block()) {
            stack = new ItemStack(FuzhouMachines.block());
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stack);
        }
        final NbtCompound config = new NbtCompound();
        config.putInt("Mode", machine.mode());
        config.putInt("Source", machine.colorSource());
        config.putInt("Custom", machine.customColor());
        config.putInt("Line", machine.lineColor());
        config.putInt("TextColor", machine.ledTextColor());
        config.putString("Text", machine.ledText());
        config.putBoolean("Scroll", machine.ledScroll());
        config.putInt("Align", machine.ledAlign());
        config.putInt("DisplayMode", machine.ledDisplayMode());
        config.putInt("Fit", machine.ledFitMode());
        stack.getOrCreateNbt().put(TAG_CONFIG, config);
        player.sendMessage(Text.translatable("message.mtrlte.mosaic.copied"), true);
    }

    private static void copyXiamenMachine(final ServerPlayerEntity player, final BlockPos pos) {
        for (final BlockPos candidate : neighbours(player.getWorld(), pos)) {
            final net.minecraft.block.BlockState state = player.getWorld().getBlockState(candidate);
            if (!(state.getBlock() instanceof final dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock block)) {
                continue;
            }
            ItemStack stack = player.getMainHandStack();
            if (!(stack.getItem() instanceof final BlockItem item) || item.getBlock() != block) {
                stack = new ItemStack(block);
                player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stack);
            }
            final NbtCompound config = new NbtCompound();
            config.putInt("Mode", block.uiOf(state).ordinal());
            if (player.getWorld().getBlockEntity(candidate)
                    instanceof final dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlockEntity machine
                    && machine.hasScreen()) {
                config.putString("Text", machine.screenText());
                config.putInt("TextColor", machine.screenTextColor());
                config.putBoolean("Scroll", machine.screenScroll());
                config.putInt("Align", machine.screenAlign());
                config.putInt("DisplayMode", machine.screenDisplayMode());
                config.putInt("Fit", machine.screenFitMode());
            }
            stack.getOrCreateNbt().put(TAG_CONFIG, config);
            player.sendMessage(Text.translatable("message.mtrlte.mosaic.copied"), true);
            return;
        }
    }

    private static java.util.List<BlockPos> neighbours(final net.minecraft.world.BlockView world,
                                                       final BlockPos pos) {
        final net.minecraft.block.Block block = world.getBlockState(pos).getBlock();
        final java.util.List<BlockPos> out = new java.util.ArrayList<>();
        out.add(pos);
        for (final net.minecraft.util.math.Direction direction : net.minecraft.util.math.Direction.values()) {
            final BlockPos next = pos.offset(direction);
            if (world.getBlockState(next).getBlock() == block) {
                out.add(next);
            }
        }
        return out;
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

        final BlockPos hitPos = hit.getBlockPos();
        BlockPos machinePos = null;
        for (final BlockPos candidate : neighbours(client.world, hitPos)) {
            final boolean isFuzhou = client.world.getBlockEntity(candidate) instanceof FuzhouMachineBlockEntity;
            final boolean isXiamen = client.world.getBlockState(candidate).getBlock()
                    instanceof dev.js.mtrheadlight.xiamen.machine.XiamenTicketMachineBlock;
            if (isFuzhou || isXiamen) {
                machinePos = candidate;
                break;
            }
        }
        if (machinePos == null) {
            return false;
        }
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeBlockPos(machinePos);
        NetworkManager.sendToServer(CHANNEL_COPY, buf);
        return true;
    }
}
