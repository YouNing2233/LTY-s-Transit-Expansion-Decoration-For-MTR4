package dev.js.mtrheadlight.server;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.decor.DecorConfig;

public final class LteServerDecor {

    public void onInitialize() {

        try {
            DecorConfig.load();
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] decor config unavailable - using defaults", t);
        }

        blockModule("xiamen objects", dev.js.mtrheadlight.xiamen.XiamenObjects::register);

        blockModule("xiamen emergency button", dev.js.mtrheadlight.xiamen.esb.XiamenEsbObjects::register);

        blockModule("xiamen psl", dev.js.mtrheadlight.xiamen.psl.PslObjects::register);
        blockModule("xiamen exit sign", dev.js.mtrheadlight.xiamen.exit.ExitSignObjects::register);

        blockModule("regional tabs", dev.js.mtrheadlight.region.RegionalTabs::register);

        blockModule("regional logo blocks", dev.js.mtrheadlight.region.RegionalLogos::register);
        blockModule("fuzhou ticket machine", dev.js.mtrheadlight.region.fuzhou.FuzhouMachines::register);

        blockModule("hk destination light", dev.js.mtrheadlight.region.hk.HkDestinationLights::register);

        blockModule("hk mosaic tile", dev.js.mtrheadlight.region.hk.HkMosaicTiles::register);

        blockModule("logo blocks", dev.js.mtrheadlight.logo.LogoObjects::register);

        blockModule("wall sign blocks", dev.js.mtrheadlight.xiamen.sign.WallSignObjects::register);

        blockModule("railing wall", dev.js.mtrheadlight.railing.RailingWallBlocks::register);

        blockModule("railing glass", dev.js.mtrheadlight.railing.RailingGlassBlocks::register);

        blockModule("rope fence", dev.js.mtrheadlight.railing.RopeFenceBlocks::register);

        blockModule("decor blocks", dev.js.mtrheadlight.decor.DecorBlocks::register);

        blockModule("amtr pole blocks", dev.js.mtrheadlight.pole.PoleBlocks::register);

        blockModule("rcc platforms", dev.js.mtrheadlight.decor.RccPlatforms::register);

        module("lted dashboard item", dev.js.mtrheadlight.decor.LtedCoreItems::register);

        blockModule("xiamen pids blocks", dev.js.mtrheadlight.xiamen.pids.PidsXiamenObjects::register);

        blockModule("psd lcd block", dev.js.mtrheadlight.xiamen.pids.PsdLcdObjects::register);

        module("xiamen pids channel", dev.js.mtrheadlight.xiamen.pids.PidsXiamenNet::registerServer);

        module("xiamen pids ad set channel", dev.js.mtrheadlight.xiamen.pids.PidsAdSetNet::register);

        module("lted dashboard channel", dev.js.mtrheadlight.dashboard.DashboardNet::register);

        blockModule("dep on wall block", dev.js.mtrheadlight.xiamen.dep.DepOnWallObjects::register);

        blockModule("dep on roof block", dev.js.mtrheadlight.xiamen.dep.DepOnRoofObjects::register);

        blockModule("dep pole block", dev.js.mtrheadlight.xiamen.dep.DepPoleObjects::register);

        blockModule("station sign blocks", dev.js.mtrheadlight.xiamen.sign.StationSignObjects::register);

        module("core tab order", dev.js.mtrheadlight.logo.LogoObjects::pinCoreTabOrder);

        module("regional tab order", dev.js.mtrheadlight.region.RegionalLogos::pinRegionalTabOrder);

        blockModule("xiamen ticket / balance machines",
                dev.js.mtrheadlight.xiamen.machine.XiamenMachines::register);

        blockModule("mtr hk ticket machine",
                dev.js.mtrheadlight.region.RegionalMachines::register);

        blockModule("power bank charger", dev.js.mtrheadlight.xiamen.charger.ChargerObjects::register);

        blockModule("drinks machine", dev.js.mtrheadlight.xiamen.drinks.DrinksMachineObjects::register);

        blockModule("security blocks", dev.js.mtrheadlight.security.SecurityObjects::register);

        blockModule("clock blocks", dev.js.mtrheadlight.clock.ClockObjects::register);

        blockModule("xiamen ticket gates", dev.js.mtrheadlight.xiamen.ticket.XiamenTicketGates::register);

        blockModule("xiamen eyecandy decorations",
                dev.js.mtrheadlight.xiamen.eyecandy.EyecandyBlocks::register);

        blockModule("fangsu psd doors", dev.js.mtrheadlight.xiamen.fangsu.FangsuPsdBlocks::register);

        module("generic decor order", dev.js.mtrheadlight.decor.GenericDecorOrder::pin);

        module("registry flush", dev.js.mtrheadlight.platform.RegistryCompat::flush);
    }

    static void module(final String name, final Runnable body) {
        try {
            body.run();
        } catch (final Throwable t) {
            LteLog.LOGGER.error("[lte] {} registration aborted (the rest of the mod keeps working)", name, t);
        }
    }

    static void blockModule(final String name, final Runnable body) {
        final int blocksBefore = RegistrySelfCheck.countBlocks();
        final int oursBefore = RegistrySelfCheck.countBlocks("mtrlte");
        final int pendingBefore = RegistrySelfCheck.pendingCount();
        try {
            body.run();
        } catch (final Throwable t) {
            final int registered = RegistrySelfCheck.countBlocks("mtrlte") - oursBefore;
            final int leaked = Math.max(0, RegistrySelfCheck.pendingCount() - pendingBefore);
            LteLog.LOGGER.error("[lte] {} registration aborted: {} block(s) registered, {} block(s) created"
                            + " but never registered (blocks total {} -> {}); the rest of the mod keeps working",
                    name, Integer.valueOf(registered), Integer.valueOf(leaked),
                    Integer.valueOf(blocksBefore), Integer.valueOf(RegistrySelfCheck.countBlocks()), t);
            try {
                RegistrySelfCheck.purgePending(name);
            } catch (final Throwable ignored) {

            }
        }
    }
}
