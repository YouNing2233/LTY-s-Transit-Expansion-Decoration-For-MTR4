
package dev.js.mtrheadlight.security;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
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
                BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getCutout());
            }
        } catch (Throwable ignored) {

        }

        try {
            ClientPlayNetworking.registerGlobalReceiver(LiquidScannerNet.ID,
                    (client, handler, buf, sender) -> {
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

                        client.execute(() -> client.setScreen(
                                new LiquidScannerConfigScreen(pos, configured, ids)));
                    });
        } catch (Throwable ignored) {

        }
    }

    public static void sendSave(final BlockPos pos, final Collection<Identifier> ids) {
        try {
            if (!ClientPlayNetworking.canSend(LiquidScannerNet.ID)) {
                return;
            }
            ClientPlayNetworking.send(LiquidScannerNet.ID, LiquidScannerNet.savePacket(pos, ids));
        } catch (Throwable ignored) {

        }
    }
}
