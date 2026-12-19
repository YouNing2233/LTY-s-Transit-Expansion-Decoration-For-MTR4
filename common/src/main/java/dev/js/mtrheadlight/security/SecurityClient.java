
package dev.js.mtrheadlight.security;

import dev.architectury.networking.NetworkManager;
import net.fabricmc.api.ClientModInitializer;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

public final class SecurityClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            final LiquidScannerBlock block = SecurityObjects.liquidScanner();
            if (block != null) {
                RenderTypeRegistry.register(RenderLayer.getCutout(), block);
            }
        } catch (Throwable ignored) {

        }

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, LiquidScannerNet.ID, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                        final BlockPos pos;
                        final boolean configured;
                        final Set<Identifier> ids = new LinkedHashSet<>();
                        try {
                            if (buf.readByte() != LiquidScannerNet.KIND_OPEN) {
                                return;
                            }
                            pos = buf.readBlockPos();
                            configured = buf.readBoolean();
                            final int n = Math.min(buf.readVarInt(), 512);
                            for (int i = 0; i < n; i++) {
                                final Identifier id = Identifier.tryParse(buf.readString());
                                if (id != null) {
                                    ids.add(id);
                                }
                            }
                        } catch (Throwable bad) {
                            return;
                        }

                        context.queue(() -> client.setScreen(
                                new LiquidScannerConfigScreen(pos, configured, ids)));
                    });
        } catch (Throwable ignored) {

        }
    }

    public static void sendSave(final BlockPos pos, final Collection<Identifier> ids) {
        try {
            if (!NetworkManager.canServerReceive(LiquidScannerNet.ID)) {
                return;
            }
            NetworkManager.sendToServer(LiquidScannerNet.ID, LiquidScannerNet.savePacket(pos, ids));
        } catch (Throwable ignored) {

        }
    }
}
