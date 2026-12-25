package dev.js.mtrheadlight.dashboard;

import net.minecraft.client.MinecraftClient;

public final class DashboardClientGate {

    private DashboardClientGate() {
    }

    public static boolean canOpen() {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) {
            return true;
        }
        return DashboardRules.canOpenClient(client.player, client.isInSingleplayer());
    }
}
