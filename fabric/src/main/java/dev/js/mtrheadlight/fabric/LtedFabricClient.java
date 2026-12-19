package dev.js.mtrheadlight.fabric;

import dev.js.mtrheadlight.LtedClient;
import net.fabricmc.api.ClientModInitializer;

public final class LtedFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        new LtedClient().onInitializeClient();
    }
}
