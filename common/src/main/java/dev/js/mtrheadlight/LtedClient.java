
package dev.js.mtrheadlight;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import dev.js.mtrheadlight.decor.DecorClient;
import dev.js.mtrheadlight.decor.DecorConfig;
import dev.js.mtrheadlight.decor.LtedDashboardScreen;
import dev.js.mtrheadlight.logo.LogoClient;
import dev.js.mtrheadlight.pole.PoleClient;
import dev.js.mtrheadlight.railing.RailingGlassClient;
import dev.js.mtrheadlight.railing.RopeFenceClient;
import dev.js.mtrheadlight.region.RegionalLogosClient;
import dev.js.mtrheadlight.security.SecurityClient;
import dev.js.mtrheadlight.xiamen.XiamenClient;
import dev.js.mtrheadlight.xiamen.charger.ChargerClient;
import dev.js.mtrheadlight.xiamen.dep.DepOnWallClient;
import dev.js.mtrheadlight.xiamen.drinks.DrinksMachineClient;
import dev.js.mtrheadlight.xiamen.fangsu.FangsuPsdClient;
import dev.js.mtrheadlight.xiamen.machine.XiamenMachinesClient;
import dev.js.mtrheadlight.xiamen.pids.PidsXiamenClient;
import dev.js.mtrheadlight.xiamen.pids.PsdLcdClient;
import dev.js.mtrheadlight.xiamen.sign.WallSignClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class LtedClient {

    private static KeyBinding openDashboardKey;

    private static boolean PENDING_CLEAR;

    public void onInitializeClient() {

        DecorConfig.load();

        try {
            openDashboardKey = new KeyBinding("key.mtrlte.open_dashboard", InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_K, "key.categories.mtrlte");
            KeyMappingRegistry.register(openDashboardKey);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] could not register the dashboard key binding", t);
        }

        Commands.register();

        dev.js.mtrheadlight.dashboard.DashboardClient.register();

        new XiamenClient().onInitializeClient();
        new RegionalLogosClient().onInitializeClient();
        new dev.js.mtrheadlight.region.fuzhou.FuzhouMachinesClient().onInitializeClient();
        dev.js.mtrheadlight.region.hk.MosaicClient.init();
        dev.js.mtrheadlight.xiamen.psl.PslObjects.registerClient();
        dev.js.mtrheadlight.xiamen.esb.XiamenEsbObjects.registerClient();
        dev.js.mtrheadlight.xiamen.exit.ExitSignObjects.registerClient();
        dev.architectury.registry.client.rendering.BlockEntityRendererRegistry.register(
                dev.js.mtrheadlight.region.hk.HkDestinationLights.entityType(),
                context -> new dev.js.mtrheadlight.region.hk.HkDestinationLightRenderer());
        new WallSignClient().onInitializeClient();
        new RailingGlassClient().onInitializeClient();
        RopeFenceClient.register();
        new DecorClient().onInitializeClient();
        new PoleClient().onInitializeClient();
        new PidsXiamenClient().onInitializeClient();
        new PsdLcdClient().onInitializeClient();
        new DepOnWallClient().onInitializeClient();
        new LogoClient().onInitializeClient();
        new XiamenMachinesClient().onInitializeClient();
        new ChargerClient().onInitializeClient();
        new DrinksMachineClient().onInitializeClient();
        new SecurityClient().onInitializeClient();
        new FangsuPsdClient().onInitializeClient();

        ClientPlayerEvent.CLIENT_PLAYER_QUIT
                .register(client -> PENDING_CLEAR = true);
        ClientTickEvent.CLIENT_POST
                .register(client -> {
                    while (openDashboardKey != null && openDashboardKey.wasPressed()) {
                        if (client.currentScreen == null) {
                            LtedDashboardScreen.open();
                        }
                    }
                    if (PENDING_CLEAR) {
                        PENDING_CLEAR = false;
                        dev.js.mtrheadlight.region.fuzhou.FuzhouLedTextures.clear();
                        dev.js.mtrheadlight.xiamen.pids.PsdLcdTextures.clear();
                        dev.js.mtrheadlight.xiamen.pids.PidsXiamenConsistTextures.clear();
                        dev.js.mtrheadlight.region.hk.DestinationColors.clear();
                        dev.js.mtrheadlight.region.hk.HkDestinationLightRenderer.clear();
                        dev.js.mtrheadlight.bind.PidsStationResolver.resetCaches();
                    }
                    dev.js.mtrheadlight.region.fuzhou.FuzhouLedTextures.sweep();
                    dev.js.mtrheadlight.xiamen.pids.PsdLcdTextures.sweep();
                    dev.js.mtrheadlight.xiamen.pids.PidsXiamenConsistTextures.sweep();
                });

        dev.js.mtrheadlight.platform.RegistryCompat.flush();
    }
}
