
package dev.js.mtrheadlight.pole;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.ColorPickerScreen;
import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class PoleClient implements net.fabricmc.api.ClientModInitializer {

    private static final String LABEL_KEY = "gui.mtrlte.amtr_pole.color";

    private static boolean registered;

    @Override
    public void onInitializeClient() {
        register();
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        PoleTint.register();
        registerRenderer();
        registerReceiver();
    }

    private static boolean rendererDone;

   public static void ensureRenderer() {
      if (!rendererDone) {
         registerRenderer();
      }
   }

   private static void registerRenderer() {

        try {
            final BlockEntityType<AmtrPoleBottomBlockEntity> type = PoleBlocks.bottomEntityType();
            if (type == null) {
                return;
            }
            BlockEntityRendererRegistry.register(type, PoleRawRenderer::new);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] pole renderer unavailable", t);
        }
    }

    private static void registerReceiver() {
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, PoleNet.ID, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                final byte kind;
                final BlockPos pos;
                final int mode;
                final int rgb;
                try {
                    kind = buf.readByte();
                    pos = buf.readBlockPos();
                    if (kind == PoleNet.KIND_OPEN || kind == PoleNet.KIND_SYNC) {
                        mode = buf.readInt();
                        rgb = buf.readInt();
                    } else {
                        return;
                    }
                } catch (final Throwable bad) {
                    return;
                }

                context.queue(() -> {
                    if (kind == PoleNet.KIND_OPEN) {
                        openPicker(client, pos, rgb);
                    } else {
                        applySynced(client, pos, mode, rgb);
                    }
                });
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] pole colour channel (client side) unavailable", t);
        }
    }

    private static void openPicker(final MinecraftClient client, final BlockPos pos, final int initial) {
        if (client == null || pos == null) {
            return;
        }
        final Screen parent = client.currentScreen;
        client.setScreen(new ColorPickerScreen(parent, Text.translatable(LABEL_KEY).getString(),
                initial & 0xFFFFFF, rgb -> sendSet(pos, rgb)));
    }

    private static void applySynced(final MinecraftClient client, final BlockPos pos,
                                    final int mode, final int rgb) {
        final World world = client == null ? null : client.world;
        if (world == null || pos == null) {
            return;
        }
        if (world.getBlockEntity(pos) instanceof AmtrPoleBottomBlockEntity pole) {
            pole.applySynced(mode, rgb);
        } else {

            LteLog.LOGGER.debug("[lte] pole sync for {} arrived but there is no block entity yet", pos);
        }
    }

    public static void sendSet(final BlockPos pos, final int rgb) {
        try {
            if (!NetworkManager.canServerReceive(PoleNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(PoleNet.ID, PoleNet.setPacket(pos, rgb));
        } catch (final Throwable ignored) {

        }
    }

    public static void sendReset(final BlockPos pos) {
        try {
            if (!NetworkManager.canServerReceive(PoleNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(PoleNet.ID, PoleNet.resetPacket(pos));
        } catch (final Throwable ignored) {

        }
    }

    public static void sendCopy(final BlockPos pos) {
        try {
            if (!NetworkManager.canServerReceive(PoleNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(PoleNet.ID, PoleNet.copyPacket(pos));
        } catch (final Throwable ignored) {

        }
    }

    public static boolean tryCopyProperties(final MinecraftClient client) {
        if (client == null || client.player == null || client.world == null) {
            return false;
        }
        if (!Screen.hasControlDown()) {
            return false;
        }
        final HitResult target = client.crosshairTarget;
        if (!(target instanceof BlockHitResult hit) || target.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        final BlockPos pos = hit.getBlockPos();
        if (!(client.world.getBlockEntity(pos) instanceof AmtrPoleBottomBlockEntity)) {
            return false;
        }
        final ItemStack held = client.player.getMainHandStack();
        if (held.isEmpty() || !(held.getItem() instanceof AmtrPoleBottomItem)) {
            return false;
        }
        sendCopy(pos);
        return true;
    }
}
