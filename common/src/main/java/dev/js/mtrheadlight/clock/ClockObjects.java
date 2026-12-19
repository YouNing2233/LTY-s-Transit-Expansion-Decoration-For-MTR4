
package dev.js.mtrheadlight.clock;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ClockObjects {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier CLOCK_ID = new Identifier(NAMESPACE, "clock");

    private static ClockBlock clock;
    private static Item clockItem;
    private static BlockEntityType<ClockBlockEntity> entityType;
    private static boolean registered;

    private ClockObjects() {
    }

    public static ClockBlock clock() {
        return clock;
    }

    public static Item clockItem() {
        return clockItem;
    }

    public static BlockEntityType<ClockBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        clock = RegistryCompat.register(Registries.BLOCK, CLOCK_ID, new ClockBlock());
        clockItem = RegistryCompat.register(Registries.ITEM, CLOCK_ID, new ClockItem(clock, new Item.Settings()));
        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, CLOCK_ID,
                BlockEntityType.Builder.create(ClockBlockEntity::new, clock).build(null));

        ClockNet.register();

        ClockGlobalNet.register();

        try {
            CreativeTabs.modify(XiamenObjects.GENERIC_DECOR_TAB_ID, entries -> entries.add(clockItem));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] clock could not be added to the generic decor tab", t);
        }

        LteLog.LOGGER.info("[lte] clock: {}", CLOCK_ID);
    }
}
