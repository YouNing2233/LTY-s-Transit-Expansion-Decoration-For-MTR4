package dev.js.mtrheadlight.forge;

import dev.js.mtrheadlight.LtedClient;
import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.server.LteServerDecor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("mtrlte")
public final class LtedForgeMod {

    public LtedForgeMod() {
        new LteServerDecor().onInitialize();
        RegistryCompat.flush();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientInit.run();
        }
    }

    private static final class ForgeClientInit {

        private static void run() {
            new LtedClient().onInitializeClient();
        }
    }
}
