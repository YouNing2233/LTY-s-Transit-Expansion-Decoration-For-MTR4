
package dev.js.mtrheadlight.xiamen.dep;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class DepOnRoofObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final String ID = "dep_on_roof";

    public static final Identifier IDENTIFIER = new Identifier(NAMESPACE, ID);

    private static DepOnRoofBlock block;
    private static Item item;
    private static BlockEntityType<DepOnRoofBlockEntity> entityType;
    private static boolean registered;

    private DepOnRoofObjects() {
    }

    public static DepOnRoofBlock block() {
        return block;
    }

    public static Item item() {
        return item;
    }

    public static BlockEntityType<DepOnRoofBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        block = RegistryCompat.register(Registries.BLOCK, IDENTIFIER, new DepOnRoofBlock());
        item = RegistryCompat.register(Registries.ITEM, IDENTIFIER, new BlockItem(block, new Item.Settings()));

        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, IDENTIFIER,
                BlockEntityType.Builder.create(DepOnRoofBlockEntity::new, block).build(null));

        try {
            CreativeTabs.modify(XiamenObjects.GENERIC_DECOR_TAB_ID, entries -> entries.add(item));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] dep on roof: could not add the creative tab entry", t);
        }

        LteLog.LOGGER.info("[lte] dep on roof: block={} be={}", IDENTIFIER, IDENTIFIER);
    }
}
