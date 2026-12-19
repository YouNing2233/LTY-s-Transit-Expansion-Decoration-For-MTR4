
package dev.js.mtrheadlight.region.fuzhou;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class FuzhouMachinesClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        try {
            final var type = FuzhouMachines.entityType();
            if (type != null) {
                BlockEntityRendererRegistry.register(type, FuzhouMachineRenderer::new);
                LteLog.LOGGER.info("[lte] fuzhou machine renderer registered");
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] fuzhou machine renderer unavailable", t);
        }
        dev.js.mtrheadlight.machine.MachineConfigClient.init();
    }

    private static List<Integer> lineColors() {
        final Set<Integer> colors = new LinkedHashSet<>();
        try {
            final org.mtr.mod.client.MinecraftClientData data = dev.js.mtrheadlight.bind.Mtr4Client.data();
            if (data != null) {
                for (final org.mtr.core.data.Route route : data.routes.toArray(new org.mtr.core.data.Route[0])) {
                    final int rgb = route.getColor() & 0xFFFFFF;
                    if (rgb != 0) {
                        colors.add(rgb);
                    }
                    if (colors.size() >= 8) {
                        break;
                    }
                }
            }
        } catch (final Throwable ignored) {

        }
        return new ArrayList<>(colors);
    }
}
