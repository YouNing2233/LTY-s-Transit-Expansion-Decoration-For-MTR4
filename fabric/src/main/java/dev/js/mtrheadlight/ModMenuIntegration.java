package dev.js.mtrheadlight;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.js.mtrheadlight.decor.LtedDashboardScreen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            try {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                if (client.player != null
                        && !dev.js.mtrheadlight.dashboard.DashboardRules.canOpenClient(
                                client.player, client.isInSingleplayer())) {
                    client.player.sendMessage(dev.js.mtrheadlight.dashboard.DashboardRules.deniedText(), false);
                    return parent;
                }
                return new LtedDashboardScreen(parent);
            } catch (Throwable t) {
                dev.js.mtrheadlight.LteLog.LOGGER.warn("[lte] could not build the LTED dashboard screen", t);
                return parent;
            }
        };
    }
}
