package dev.js.mtrheadlight.decor;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class LtedCoreItems {

    public static final Identifier LTED_DASHBOARD_ID = new Identifier("mtrlte", "lted_dashboard");

    private static LtedDashboardItem dashboard;
    private static boolean registered;

    private LtedCoreItems() {
    }

    public static LtedDashboardItem dashboard() {
        return dashboard;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        dashboard = RegistryCompat.register(Registries.ITEM, LTED_DASHBOARD_ID,
                new LtedDashboardItem(new Item.Settings().maxCount(1)));

        try {
            CreativeTabs.modify(XiamenObjects.GENERIC_DECOR_TAB_ID, entries -> entries.add(dashboard));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] lted dashboard: could not add it to the generic decor tab", t);
        }

        LteLog.LOGGER.info("[lte] lted dashboard item: {} (into {})",
                LTED_DASHBOARD_ID, XiamenObjects.GENERIC_DECOR_TAB_ID);
    }
}
