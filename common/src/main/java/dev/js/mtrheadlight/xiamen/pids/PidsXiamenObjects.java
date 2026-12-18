
package dev.js.mtrheadlight.xiamen.pids;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class PidsXiamenObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier ENTITY_ID = new Identifier(NAMESPACE, "pids_xiamen");

    public static final String POLE_ID = "pids_xiamen_pole";

    private static PidsXiamenBlock metro;
    private static PidsXiamenBlock brt;
    private static PidsXiamenPoleBlock pole;
    private static Item metroItem;
    private static Item brtItem;
    private static Item poleItem;
    private static BlockEntityType<PidsXiamenBlockEntity> entityType;
    private static boolean registered;

    private PidsXiamenObjects() {
    }

    public static PidsXiamenBlock metro() {
        return metro;
    }

    public static PidsXiamenBlock brt() {
        return brt;
    }

    public static PidsXiamenPoleBlock pole() {
        return pole;
    }

    public static Item metroItem() {
        return metroItem;
    }

    public static Item brtItem() {
        return brtItem;
    }

    public static Item poleItem() {
        return poleItem;
    }

    public static BlockEntityType<PidsXiamenBlockEntity> entityType() {
        return entityType;
    }

    public static PidsXiamenBlock.Kind kindOf(final Block block) {
        return block instanceof PidsXiamenBlock pids ? pids.kind() : null;
    }

    public static void register() {
        PidsCopy.register();
        if (registered) {
            return;
        }
        registered = true;

        metro = register(PidsXiamenBlock.Kind.METRO);
        metroItem = registerItem(PidsXiamenBlock.Kind.METRO, metro);
        brt = register(PidsXiamenBlock.Kind.BRT);
        brtItem = registerItem(PidsXiamenBlock.Kind.BRT, brt);

        pole = Registry.register(Registries.BLOCK, new Identifier(NAMESPACE, POLE_ID),
                new PidsXiamenPoleBlock(AbstractBlock.Settings.create().strength(1.0F)));
        poleItem = Registry.register(Registries.ITEM, new Identifier(NAMESPACE, POLE_ID),
                new BlockItem(pole, new Item.Settings()));

        entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, ENTITY_ID,
                FabricBlockEntityTypeBuilder.create(PidsXiamenBlockEntity::new, metro, brt).build());

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                    .register(entries -> {
                        entries.add(metroItem);
                        entries.add(brtItem);
                        entries.add(poleItem);
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not add the creative tab entries", t);
        }

        LteLog.LOGGER.info("[lte] xiamen pids: metro={} brt={} pole={} be={}",
                new Identifier(NAMESPACE, PidsXiamenBlock.Kind.METRO.id()),
                new Identifier(NAMESPACE, PidsXiamenBlock.Kind.BRT.id()),
                new Identifier(NAMESPACE, POLE_ID),
                ENTITY_ID);
    }

    private static PidsXiamenBlock register(final PidsXiamenBlock.Kind kind) {
        final Identifier id = new Identifier(NAMESPACE, kind.id());
        return Registry.register(Registries.BLOCK, id, new PidsXiamenBlock(kind));
    }

    private static Item registerItem(final PidsXiamenBlock.Kind kind, final PidsXiamenBlock block) {
        final Identifier id = new Identifier(NAMESPACE, kind.id());
        return Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
    }
}
