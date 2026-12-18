
package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class RegionalMachines {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier MTR_TICKET_ID = new Identifier(NAMESPACE, "ticket_machine_mtr");

    private static MtrTicketMachineBlock ticket;
    private static Item ticketItem;
    private static boolean registered;

    private RegionalMachines() {
    }

    public static MtrTicketMachineBlock ticket() {
        return ticket;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        ticket = Registry.register(Registries.BLOCK, MTR_TICKET_ID,
                new MtrTicketMachineBlock(settings()));
        ticketItem = Registry.register(Registries.ITEM, MTR_TICKET_ID,
                new BlockItem(ticket, new Item.Settings()));

        try {
            ItemGroupEvents.modifyEntriesEvent(
                            RegistryKey.of(RegistryKeys.ITEM_GROUP, RegionalTabs.MTR_HK_TAB_ID))
                    .register(entries -> entries.add(ticketItem));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] mtr ticket machine: could not add the creative tab entry", t);
        }

        LteLog.LOGGER.info("[lte] mtr ticket machine: {} (default ui={})",
                MTR_TICKET_ID, MtrTicketMachineBlock.defaultUi());
    }

    private static AbstractBlock.Settings settings() {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .requiresTool()
                .strength(2.0F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque();
    }
}
