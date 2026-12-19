
package dev.js.mtrheadlight.region.fuzhou;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.region.RegionalTabs;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class FuzhouMachines {

    public static final String NAMESPACE = "mtrlte";
    public static final Identifier ID = new Identifier(NAMESPACE, "fuzhou_ticket_machine");

    private static boolean registered;

    private static FuzhouMachineBlock block;
    private static Item item;
    private static BlockEntityType<FuzhouMachineBlockEntity> entityType;

    private FuzhouMachines() {
    }

    public static FuzhouMachineBlock block() {
        return block;
    }

    public static Item item() {
        return item;
    }

    public static BlockEntityType<FuzhouMachineBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        block = RegistryCompat.register(Registries.BLOCK, ID, new FuzhouMachineBlock(machineSettings()));
        item = RegistryCompat.register(Registries.ITEM, ID, new BlockItem(block, new Item.Settings()));

        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, ID,
                BlockEntityType.Builder.create(FuzhouMachineBlockEntity::new, block).build(null));

        try {
            CreativeTabs.modify(RegionalTabs.FUZHOU_TAB_ID, entries -> entries.add(item));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] fuzhou machine could not be added to its tab", t);
        }

        dev.js.mtrheadlight.machine.MachineConfigNet.register();
        FuzhouMachineCopy.register();

        LteLog.LOGGER.info("[lte] fuzhou machine: {} (single block, HALF lower/upper)", ID);
    }

    private static AbstractBlock.Settings machineSettings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .requiresTool()
                .strength(2.0F, 6.0F)
                .nonOpaque()

                .luminance(state -> dev.js.mtrheadlight.region.fuzhou.FuzhouMachineBlock.isUpper(state) ? 7 : 6)
                .sounds(BlockSoundGroup.METAL);
    }
}
