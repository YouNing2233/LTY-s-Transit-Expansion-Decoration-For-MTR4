package dev.js.mtrheadlight;

import dev.js.mtrheadlight.platform.RegistryCompat;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class TabIcons {

    public static final Identifier CORE_ID = new Identifier("mtrlte", "tab_core");

    public static final Identifier FUZHOU_ID = new Identifier("mtrlte", "tab_fuzhou");

    public static final Identifier SHENZHEN_ID = new Identifier("mtrlte", "tab_shenzhen");

    public static final Identifier MTR_HK_ID = new Identifier("mtrlte", "tab_mtr_hk");

    private static Item core;
    private static Item fuzhou;
    private static Item shenzhen;
    private static Item mtrHk;
    private static boolean registered;

    private TabIcons() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        core = RegistryCompat.register(Registries.ITEM, CORE_ID, new Item(new Item.Settings()));
        fuzhou = RegistryCompat.register(Registries.ITEM, FUZHOU_ID, new Item(new Item.Settings()));
        shenzhen = RegistryCompat.register(Registries.ITEM, SHENZHEN_ID, new Item(new Item.Settings()));
        mtrHk = RegistryCompat.register(Registries.ITEM, MTR_HK_ID, new Item(new Item.Settings()));
    }

    public static Item core() {
        register();
        return core;
    }

    public static Item fuzhou() {
        register();
        return fuzhou;
    }

    public static Item shenzhen() {
        register();
        return shenzhen;
    }

    public static Item mtrHk() {
        register();
        return mtrHk;
    }
}
