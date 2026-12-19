
package dev.js.mtrheadlight.xiamen.charger;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class ChargerObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier TOP_ID = new Identifier(NAMESPACE, "charger_top");

    public static final Identifier BOTTOM_ID = new Identifier(NAMESPACE, "charger_bottom");

    public static final Identifier BE_ID = new Identifier(NAMESPACE, "charger");

    public static final Identifier POWER_BANK_ID = new Identifier(NAMESPACE, "power_bank");

    public static final Identifier PROJECTILE_ID = new Identifier(NAMESPACE, "power_bank_projectile");

    private static ChargerBlock top;
    private static ChargerBlock bottom;
    private static Item topItem;
    private static Item bottomItem;
    private static PowerBankItem powerBank;
    private static BlockEntityType<ChargerBlockEntity> blockEntityType;
    private static EntityType<PowerBankProjectileEntity> projectileType;
    private static boolean registered;

    private ChargerObjects() {
    }

    public static ChargerBlock top() {
        return top;
    }

    public static ChargerBlock bottom() {
        return bottom;
    }

    public static PowerBankItem powerBankItem() {
        return powerBank;
    }

    public static BlockEntityType<ChargerBlockEntity> blockEntityType() {
        return blockEntityType;
    }

    public static EntityType<PowerBankProjectileEntity> projectileType() {
        return projectileType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        top = RegistryCompat.register(Registries.BLOCK, TOP_ID,
                new ChargerBlock(settings(true), true, "charger_top", "tooltip.mtrlte.charger_top"));
        topItem = RegistryCompat.register(Registries.ITEM, TOP_ID, new BlockItem(top, new Item.Settings()));

        bottom = RegistryCompat.register(Registries.BLOCK, BOTTOM_ID,
                new ChargerBlock(settings(false), false, "charger_bottom", null));
        bottomItem = RegistryCompat.register(Registries.ITEM, BOTTOM_ID, new BlockItem(bottom, new Item.Settings()));

        blockEntityType = RegistryCompat.register(Registries.BLOCK_ENTITY_TYPE, BE_ID,
                BlockEntityType.Builder.create(ChargerBlockEntity::new, top, bottom).build(null));

        powerBank = RegistryCompat.register(Registries.ITEM, POWER_BANK_ID,
                new PowerBankItem(new Item.Settings().maxCount(1)));

        projectileType = RegistryCompat.register(Registries.ENTITY_TYPE, PROJECTILE_ID,
                EntityType.Builder.<PowerBankProjectileEntity>create(PowerBankProjectileEntity::new, SpawnGroup.MISC)
                        .setDimensions(0.25F, 0.25F)
                        .maxTrackingRange(4)
                        .trackingTickInterval(10)
                        .build(PROJECTILE_ID.toString()));

        try {
            CreativeTabs.modify(XiamenObjects.GENERIC_DECOR_TAB_ID, entries -> {
                        entries.add(topItem);
                        entries.add(bottomItem);
                        entries.add(powerBank);
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] power bank charger: could not add the creative tab entries", t);
        }

        LteLog.LOGGER.info("[lte] power bank charger: {} / {} / {} / {}",
                TOP_ID, BOTTOM_ID, POWER_BANK_ID, PROJECTILE_ID);
    }

    private static AbstractBlock.Settings settings(final boolean glowing) {
        final AbstractBlock.Settings settings = AbstractBlock.Settings.create()
                .mapColor(MapColor.YELLOW)
                .requiresTool()
                .strength(2.0F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque();

        return glowing ? settings.luminance(state -> ChargerBlock.TOP_LUMINANCE) : settings;
    }
}
