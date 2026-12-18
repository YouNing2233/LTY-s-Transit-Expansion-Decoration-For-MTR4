package dev.js.mtrheadlight;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.js.mtrheadlight.decor.LtedDashboardScreen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            try {
                return new LtedDashboardScreen(parent);
            } catch (Throwable t) {

                dev.js.mtrheadlight.LteLog.LOGGER.warn("[lte] could not build the LTED dashboard screen", t);
                return parent;
            }
        };
    }
}
