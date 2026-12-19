package dev.js.mtrheadlight.fabric;

import dev.js.mtrheadlight.server.LteServerDecor;
import net.fabricmc.api.ModInitializer;

public final class LtedFabricMod implements ModInitializer {

    @Override
    public void onInitialize() {
        new LteServerDecor().onInitialize();
    }
}
