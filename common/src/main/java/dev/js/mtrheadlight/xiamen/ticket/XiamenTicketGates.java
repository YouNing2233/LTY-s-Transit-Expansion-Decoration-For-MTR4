
package dev.js.mtrheadlight.xiamen.ticket;

import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class XiamenTicketGates {

    public static final class Side {

        public final Identifier id;

        public final String rawModel;

        private XiamenTicketGateSide block;
        private Item item;

        private Side(final String path, final String rawModel) {
            this.id = new Identifier(XiamenObjects.NAMESPACE, path);
            this.rawModel = rawModel;
        }

        public XiamenTicketGateSide block() {
            return this.block;
        }

        public Item item() {
            return this.item;
        }
    }

    public static final Side XIAMEN_SIDE = new Side("ticket_gate_xiamen_side", "ticket_barrier_side");

    public static final Side BRT_SIDE = new Side("ticket_gate_brt_side", "brt_barrier_side");

    private static final List<Side> SIDES = List.of(XIAMEN_SIDE, BRT_SIDE);

    public static final class Gate {

        public final Identifier id;

        public final boolean entrance;

        public final String model;

        public final String rawModel;

        public final Side side;

        private XiamenTicketGate block;
        private Item item;

        private Gate(final String path, final boolean entrance, final String model, final String rawModel,
                     final Side side) {
            this.id = new Identifier(XiamenObjects.NAMESPACE, path);
            this.entrance = entrance;
            this.model = model;
            this.rawModel = rawModel;
            this.side = side;
        }

        public XiamenTicketGate block() {
            return this.block;
        }

        public Item item() {
            return this.item;
        }
    }

    private static final List<Gate> GATES = List.of(
            new Gate("ticket_gate_xiamen_in", true, "ticket_gate_xiamen", "ticket_barrier", XIAMEN_SIDE),
            new Gate("ticket_gate_xiamen_out", false, "ticket_gate_xiamen", "ticket_barrier", XIAMEN_SIDE),
            new Gate("ticket_gate_brt_in", true, "ticket_gate_brt", "brt_barrier", BRT_SIDE),
            new Gate("ticket_gate_brt_out", false, "ticket_gate_brt", "brt_barrier", BRT_SIDE));

    private static final Identifier ENTITY_ID = new Identifier(XiamenObjects.NAMESPACE, "ticket_gate");

    private static BlockEntityType<XiamenTicketGateBlockEntity> entityType;
    private static boolean registered;

    private XiamenTicketGates() {
    }

    public static List<Gate> gates() {
        return GATES;
    }

    public static List<Side> sides() {
        return SIDES;
    }

    public static BlockEntityType<XiamenTicketGateBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        XiamenTicketGateSounds.register();

        final Block[] blocks = new Block[GATES.size() + SIDES.size()];
        int cursor = 0;
        for (final Gate gate : GATES) {

            gate.block = Registry.register(Registries.BLOCK, gate.id,
                    new XiamenTicketGate(gate.entrance, gate.rawModel));
            blocks[cursor++] = gate.block;

            gate.item = Registry.register(Registries.ITEM, gate.id, new BlockItem(gate.block, new Item.Settings()));
        }
        for (final Side side : SIDES) {

            side.block = Registry.register(Registries.BLOCK, side.id,
                    new XiamenTicketGateSide(Block.Settings.create().strength(2.0F).requiresTool().nonOpaque(),
                            side.rawModel));
            blocks[cursor++] = side.block;
            side.item = Registry.register(Registries.ITEM, side.id, new BlockItem(side.block, new Item.Settings()));
        }

        entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, ENTITY_ID,
                FabricBlockEntityTypeBuilder.create(XiamenTicketGateBlockEntity::new, blocks).build());

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                    .register(entries -> {
                        for (final Gate gate : GATES) {
                            entries.add(gate.item);
                        }
                        for (final Side side : SIDES) {
                            entries.add(side.item);
                        }
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] ticket gates could not be added to the core tab", t);
        }

        for (final Gate gate : GATES) {
            LteLog.LOGGER.info("[lte] ticket gate {} (entrance={}, rawmodel={}_*, side={})",
                    gate.id, gate.entrance, gate.rawModel, gate.side.id);
        }
        for (final Side side : SIDES) {
            LteLog.LOGGER.info("[lte] ticket gate side shell {} (rawmodel={})", side.id, side.rawModel);
        }
    }
}
