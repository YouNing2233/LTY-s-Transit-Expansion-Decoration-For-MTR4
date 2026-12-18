
package dev.js.mtrheadlight.xiamen.machine;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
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

public final class XiamenMachines {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier TICKET_ID = new Identifier(NAMESPACE, "ticket_machine_xiamen");

    public static final Identifier BALANCE_ID = new Identifier(NAMESPACE, "balance_machine_xiamen");

    public static final Identifier BALANCE_ENTITY_ID = new Identifier(NAMESPACE, "balance_machine");

    private static XiamenTicketMachineBlock ticket;
    private static XiamenBalanceMachineBlock balance;
    private static BlockEntityType<XiamenBalanceMachineBlockEntity> balanceEntityType;
    private static Item ticketItem;
    private static Item balanceItem;
    private static boolean registered;

    private XiamenMachines() {
    }

    public static XiamenTicketMachineBlock ticket() {
        return ticket;
    }

    public static XiamenBalanceMachineBlock balance() {
        return balance;
    }

    public static BlockEntityType<XiamenBalanceMachineBlockEntity> balanceEntityType() {
        return balanceEntityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        dev.js.mtrheadlight.machine.MachineConfigNet.register();

        ticket = Registry.register(Registries.BLOCK, TICKET_ID, new XiamenTicketMachineBlock(settings()));
        ticketItem = Registry.register(Registries.ITEM, TICKET_ID, new BlockItem(ticket, new Item.Settings()));

        balance = Registry.register(Registries.BLOCK, BALANCE_ID, new XiamenBalanceMachineBlock(settings()));
        balanceItem = Registry.register(Registries.ITEM, BALANCE_ID, new BlockItem(balance, new Item.Settings()));

        balanceEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, BALANCE_ENTITY_ID,
                FabricBlockEntityTypeBuilder.create(XiamenBalanceMachineBlockEntity::new, balance).build());

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                    .register(entries -> {
                        entries.add(ticketItem);
                        entries.add(balanceItem);
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] ticket machines: could not add the creative tab entries", t);
        }

        LteLog.LOGGER.info("[lte] ticket machines: {} (default ui={}) / {}",
                TICKET_ID, XiamenTicketMachineBlock.defaultUi(), BALANCE_ID);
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
