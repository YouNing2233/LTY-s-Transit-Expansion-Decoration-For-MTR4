package dev.js.mtrheadlight.security;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class SecurityObjects {

    public static final String NAMESPACE = "mtrlte";

    public static final Identifier LIQUID_SCANNER_ID = new Identifier(NAMESPACE, "liquid_scanner");

    private static LiquidScannerBlock liquidScanner;
    private static Item liquidScannerItem;
    private static BlockEntityType<LiquidScannerBlockEntity> liquidScannerEntityType;
    private static boolean registered;

    private SecurityObjects() {
    }

    public static LiquidScannerBlock liquidScanner() {
        return liquidScanner;
    }

    public static Item liquidScannerItem() {
        return liquidScannerItem;
    }

    public static BlockEntityType<LiquidScannerBlockEntity> liquidScannerEntityType() {
        return liquidScannerEntityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        liquidScanner = Registry.register(Registries.BLOCK, LIQUID_SCANNER_ID, new LiquidScannerBlock());

        liquidScannerItem = Registry.register(Registries.ITEM, LIQUID_SCANNER_ID,
                new LiquidScannerItem(liquidScanner, new Item.Settings()));

        liquidScannerEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, LIQUID_SCANNER_ID,
                FabricBlockEntityTypeBuilder.create(LiquidScannerBlockEntity::new, liquidScanner).build());

        LiquidScannerNet.register();

        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                            XiamenObjects.GENERIC_DECOR_TAB_ID))
                    .register(entries -> entries.add(liquidScannerItem));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] liquid scanner could not be added to the generic decor tab", t);
        }

        LteLog.LOGGER.info("[lte] security: {}", LIQUID_SCANNER_ID);
    }
}
