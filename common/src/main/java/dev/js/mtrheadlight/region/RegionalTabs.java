
package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.TabIcons;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class RegionalTabs {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier FUZHOU_TAB_ID = new Identifier(NAMESPACE, "fuzhou");

    public static final Identifier SHENZHEN_TAB_ID = new Identifier(NAMESPACE, "shenzhen");

    public static final Identifier MTR_HK_TAB_ID = new Identifier(NAMESPACE, "mtr_hk");

    private static boolean registered;

    private RegionalTabs() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        TabIcons.register();

        register(SHENZHEN_TAB_ID, "itemGroup.mtrlte.shenzhen", TabIcons.shenzhen());
        register(FUZHOU_TAB_ID, "itemGroup.mtrlte.fuzhou", TabIcons.fuzhou());
        register(MTR_HK_TAB_ID, "itemGroup.mtrlte.mtr_hk", TabIcons.mtrHk());

        LteLog.LOGGER.info("[lte] regional tabs: {} / {} / {}",
                SHENZHEN_TAB_ID, FUZHOU_TAB_ID, MTR_HK_TAB_ID);
    }

    private static void register(final Identifier id, final String titleKey,
                                 final net.minecraft.item.Item icon) {
        Registry.register(Registries.ITEM_GROUP, id,
                FabricItemGroup.builder()
                        .displayName(Text.translatable(titleKey))
                        .icon(() -> new ItemStack(icon))
                        .build());
    }
}
