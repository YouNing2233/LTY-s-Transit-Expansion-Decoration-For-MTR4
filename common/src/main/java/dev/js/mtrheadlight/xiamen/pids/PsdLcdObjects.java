
package dev.js.mtrheadlight.xiamen.pids;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class PsdLcdObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier ID = new Identifier(NAMESPACE, PsdLcdBlock.ID);

    private static PsdLcdBlock block;
    private static Item item;
    private static BlockEntityType<PsdLcdBlockEntity> entityType;
    private static boolean registered;

    private PsdLcdObjects() {
    }

    public static PsdLcdBlock block() {
        return block;
    }

    public static Item item() {
        return item;
    }

    public static BlockEntityType<PsdLcdBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        block = RegistryCompat.register(Registries.BLOCK, ID, new PsdLcdBlock(AbstractBlock.Settings.create()
                .requiresTool()
                .strength(1.5F)
                .nonOpaque()));
        item = RegistryCompat.register(Registries.ITEM, ID, new BlockItem(block, new Item.Settings()));

        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, ID,
                BlockEntityType.Builder.create(PsdLcdBlockEntity::new, block).build(null));

        try {
            CreativeTabs.modify(XiamenObjects.CORE_TAB_ID, entries -> entries.add(item));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] psd lcd: could not add the creative tab entry", t);
        }

        LteLog.LOGGER.info("[lte] psd lcd: block={} be={}", ID, ID);
    }
}
