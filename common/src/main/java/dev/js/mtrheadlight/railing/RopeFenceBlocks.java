
package dev.js.mtrheadlight.railing;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class RopeFenceBlocks {

    public static final String NAMESPACE = "mtrlte";

    public static final String ID = "rope_fence";

    public static final String SEGMENT_ID = "rope_segment";

    public static final Identifier IDENTIFIER = new Identifier(NAMESPACE, ID);

    public static final Identifier SEGMENT_IDENTIFIER = new Identifier(NAMESPACE, SEGMENT_ID);

    private static RopeFenceBlock block;
    private static Item item;
    private static BlockEntityType<RopeFenceBlockEntity> entityType;
    private static RopeSegmentBlock segmentBlock;
    private static BlockEntityType<RopeSegmentBlockEntity> segmentEntityType;
    private static boolean registered;

    private RopeFenceBlocks() {
    }

    public static RopeFenceBlock block() {
        return block;
    }

    public static Item item() {
        return item;
    }

    public static BlockEntityType<RopeFenceBlockEntity> entityType() {
        return entityType;
    }

    public static RopeSegmentBlock segmentBlock() {
        return segmentBlock;
    }

    public static BlockEntityType<RopeSegmentBlockEntity> segmentEntityType() {
        return segmentEntityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        try {
            TickEvent.SERVER_POST.register(server -> RopeSegmentManager.tick());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence: could not register the segment tick hook", t);
        }

        try {
            LifecycleEvent.SERVER_STOPPED.register(server -> RopeSegmentManager.clearAll());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence: could not register the server stop hook", t);
        }

        try {
            BlockEvent.BREAK.register((level, pos, state, player, xp) ->
                    state.getBlock() instanceof RopeSegmentBlock ? EventResult.interruptFalse() : EventResult.pass());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence: could not register the segment break guard", t);
        }

        block = RegistryCompat.register(Registries.BLOCK, IDENTIFIER, new RopeFenceBlock());
        item = RegistryCompat.register(Registries.ITEM, IDENTIFIER, new BlockItem(block, new Item.Settings()));

        entityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, IDENTIFIER,
                BlockEntityType.Builder.create(RopeFenceBlockEntity::new, block).build(null));

        segmentBlock = RegistryCompat.register(Registries.BLOCK, SEGMENT_IDENTIFIER, new RopeSegmentBlock());
        segmentEntityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, SEGMENT_IDENTIFIER,
                BlockEntityType.Builder.create(RopeSegmentBlockEntity::new, segmentBlock).build(null));

        try {
            CreativeTabs.modify(XiamenObjects.GENERIC_DECOR_TAB_ID, entries -> entries.add(item));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence: could not add the creative tab entry", t);
        }

        try {
            RopeFenceNet.register();
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] rope fence: could not register the config channel", t);
        }

        LteLog.LOGGER.info("[lte] rope fence: block={} be={} segment={} (8 rotations, 45° steps)",
                IDENTIFIER, IDENTIFIER, SEGMENT_IDENTIFIER);
    }
}
