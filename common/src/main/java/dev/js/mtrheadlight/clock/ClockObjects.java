
package dev.js.mtrheadlight.clock;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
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

        clock = Registry.register(Registries.BLOCK, CLOCK_ID, new ClockBlock());
        clockItem = Registry.register(Registries.ITEM, CLOCK_ID, new ClockItem(clock, new Item.Settings()));
        entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, CLOCK_ID,
                FabricBlockEntityTypeBuilder.create(ClockBlockEntity::new, clock).build());

        ClockNet.register();

        ClockGlobalNet.register();

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                            XiamenObjects.GENERIC_DECOR_TAB_ID))
                    .register(entries -> entries.add(clockItem));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] clock could not be added to the generic decor tab", t);
        }

        LteLog.LOGGER.info("[lte] clock: {}", CLOCK_ID);
    }
}
