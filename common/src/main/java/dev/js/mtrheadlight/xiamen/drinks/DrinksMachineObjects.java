
package dev.js.mtrheadlight.xiamen.drinks;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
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

public final class DrinksMachineObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier TOP_ID = new Identifier(NAMESPACE, "drinks_machine_top");

    public static final Identifier BOTTOM_ID = new Identifier(NAMESPACE, "drinks_machine_bottom");

    public static final Identifier DOUBLE_TOP_ID = new Identifier(NAMESPACE, "drinks_machine_double_top");

    public static final Identifier DOUBLE_BOTTOM_ID = new Identifier(NAMESPACE, "drinks_machine_double_bottom");

    public static final Identifier BE_ID = new Identifier(NAMESPACE, "drinks_machine");

    private static DrinksMachineBlock top;
    private static DrinksMachineBlock bottom;
    private static DrinksMachineBlock doubleTop;
    private static DrinksMachineBlock doubleBottom;
    private static Item item;
    private static Item doubleItem;
    private static BlockEntityType<DrinksMachineBlockEntity> blockEntityType;
    private static boolean registered;

    private DrinksMachineObjects() {
    }

    public static DrinksMachineBlock top() {
        return top;
    }

    public static DrinksMachineBlock bottom() {
        return bottom;
    }

    public static DrinksMachineBlock doubleTop() {
        return doubleTop;
    }

    public static DrinksMachineBlock doubleBottom() {
        return doubleBottom;
    }

    public static DrinksMachineBlock top(final DrinksMachineBlock.Variant variant) {
        return variant == DrinksMachineBlock.Variant.DOUBLE ? doubleTop : top;
    }

    public static DrinksMachineBlock bottom(final DrinksMachineBlock.Variant variant) {
        return variant == DrinksMachineBlock.Variant.DOUBLE ? doubleBottom : bottom;
    }

    public static Item item() {
        return item;
    }

    public static Item doubleItem() {
        return doubleItem;
    }

    public static BlockEntityType<DrinksMachineBlockEntity> blockEntityType() {
        return blockEntityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        top = Registry.register(Registries.BLOCK, TOP_ID,
                new DrinksMachineBlock(settings(DrinksMachineBlock.TOP_LUMINANCE), true,
                        "tooltip.mtrlte.drinks_machine_top", DrinksMachineBlock.Variant.SINGLE));

        bottom = Registry.register(Registries.BLOCK, BOTTOM_ID,
                new DrinksMachineBlock(settings(DrinksMachineBlock.BOTTOM_LUMINANCE), false,
                        "tooltip.mtrlte.drinks_machine_bottom", DrinksMachineBlock.Variant.SINGLE));
        item = Registry.register(Registries.ITEM, BOTTOM_ID, new BlockItem(bottom, new Item.Settings()));

        doubleTop = Registry.register(Registries.BLOCK, DOUBLE_TOP_ID,
                new DrinksMachineBlock(settings(DrinksMachineBlock.TOP_LUMINANCE), true,
                        "tooltip.mtrlte.drinks_machine_top", DrinksMachineBlock.Variant.DOUBLE));
        doubleBottom = Registry.register(Registries.BLOCK, DOUBLE_BOTTOM_ID,
                new DrinksMachineBlock(settings(DrinksMachineBlock.BOTTOM_LUMINANCE), false,
                        "tooltip.mtrlte.drinks_machine_bottom", DrinksMachineBlock.Variant.DOUBLE));
        doubleItem = Registry.register(Registries.ITEM, DOUBLE_BOTTOM_ID,
                new BlockItem(doubleBottom, new Item.Settings()));

        blockEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, BE_ID,
                FabricBlockEntityTypeBuilder.create(DrinksMachineBlockEntity::new,
                        top, bottom, doubleTop, doubleBottom).build());

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.GENERIC_DECOR_TAB_ID))
                    .register(entries -> {
                        entries.add(item);
                        entries.add(doubleItem);
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] drinks machine: could not add the creative tab entries", t);
        }

        LteLog.LOGGER.info("[lte] drinks machine: single {} / {} (item {}), double {} / {} (item {}), "
                        + "luminance {}/{}, price ${}",
                TOP_ID, BOTTOM_ID, BOTTOM_ID, DOUBLE_TOP_ID, DOUBLE_BOTTOM_ID, DOUBLE_BOTTOM_ID,
                DrinksMachineBlock.TOP_LUMINANCE, DrinksMachineBlock.BOTTOM_LUMINANCE,
                DrinksMachineBlock.PRICE);
    }

    private static AbstractBlock.Settings settings(final int luminance) {
        return AbstractBlock.Settings.create()
                .mapColor(MapColor.RED)
                .requiresTool()
                .strength(2.0F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque()

                .luminance(state -> luminance);
    }
}
