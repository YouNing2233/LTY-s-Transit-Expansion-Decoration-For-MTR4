
package dev.js.mtrheadlight.xiamen.machine;

import dev.architectury.event.events.common.TickEvent;
import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class XiamenMachines {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier TICKET_ID = new Identifier(NAMESPACE, "ticket_machine_xiamen");

    public static final Identifier BALANCE_ID = new Identifier(NAMESPACE, "balance_machine_xiamen");

    public static final Identifier BALANCE_ENTITY_ID = new Identifier(NAMESPACE, "balance_machine");

    public static final Identifier TICKET_ENTITY_ID = new Identifier(NAMESPACE, "ticket_machine_xiamen");

    private static XiamenTicketMachineBlock ticket;
    private static XiamenBalanceMachineBlock balance;
    private static BlockEntityType<XiamenTicketMachineBlockEntity> ticketEntityType;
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

    public static BlockEntityType<XiamenTicketMachineBlockEntity> ticketEntityType() {
        return ticketEntityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        dev.js.mtrheadlight.machine.MachineConfigNet.register();

        ticket = RegistryCompat.register(Registries.BLOCK, TICKET_ID, new XiamenTicketMachineBlock(settings()));
        ticketItem = RegistryCompat.register(Registries.ITEM, TICKET_ID, new BlockItem(ticket, new Item.Settings()));

        balance = RegistryCompat.register(Registries.BLOCK, BALANCE_ID, new XiamenBalanceMachineBlock(settings()));
        balanceItem = RegistryCompat.register(Registries.ITEM, BALANCE_ID, new BlockItem(balance, new Item.Settings()));

        balanceEntityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, BALANCE_ENTITY_ID,
                BlockEntityType.Builder.create(XiamenBalanceMachineBlockEntity::new, balance).build(null));

        ticketEntityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, TICKET_ENTITY_ID,
                BlockEntityType.Builder.create(XiamenTicketMachineBlockEntity::new, ticket).build(null));

        try {
            TickEvent.SERVER_POST.register(server -> {
                for (final ServerWorld world : server.getWorlds()) {
                    if (world.getTime() % 40L != 0L) {
                        continue;
                    }
                    for (final ServerPlayerEntity player : world.getPlayers()) {
                        final BlockPos boxMin = player.getBlockPos().add(-16, -4, -16);
                        final BlockPos boxMax = player.getBlockPos().add(16, 12, 16);
                        for (final BlockPos p : BlockPos.iterate(boxMin, boxMax)) {
                            final BlockState s = world.getBlockState(p);
                            if (!(s.getBlock() instanceof final XiamenTicketMachineBlock block)
                                    || !block.hasLedScreen()) {
                                continue;
                            }
                            if (world.getChunk(p).getBlockEntity(p) != null) {
                                continue;
                            }
                            final net.minecraft.block.entity.BlockEntity be = block.createBlockEntity(p, s);
                            if (be != null) {
                                world.addBlockEntity(be);
                                world.updateListeners(p, s, s, 3);
                            }
                        }
                    }
                }
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] ticket machines: could not install the legacy block-entity migration", t);
        }

        try {
            CreativeTabs.modify(XiamenObjects.CORE_TAB_ID, entries -> {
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
