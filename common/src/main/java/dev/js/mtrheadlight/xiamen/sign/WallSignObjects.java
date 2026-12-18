
package dev.js.mtrheadlight.xiamen.sign;

import java.util.ArrayList;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class WallSignObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public record Entry(String id, String logo, Identifier tab, WallSignBlock block, Item item) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private static BlockEntityType<WallSignBlockEntity> entityType;

    private static boolean registered;

    private WallSignObjects() {
    }

    public static List<WallSignBlock> blocks() {
        final List<WallSignBlock> out = new ArrayList<>(ENTRIES.size());
        for (final Entry entry : ENTRIES) {
            out.add(entry.block());
        }
        return out;
    }

    public static List<Entry> entries() {
        return ENTRIES;
    }

    public static BlockEntityType<WallSignBlockEntity> entityType() {
        return entityType;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        final Entry xiamen = add("wall_sign_xiamen", "xiamen_logo", XiamenObjects.CORE_TAB_ID);
        final Entry jiaomei = add("wall_sign_jiaomei", "jiaomei_logo", XiamenObjects.CORE_TAB_ID);
        final Entry lte = add("wall_sign_lte", "lte_logo", XiamenObjects.GENERIC_DECOR_TAB_ID);
        final Entry fuzhou = add("wall_sign_fuzhou", "fuzhou_logo",
                dev.js.mtrheadlight.region.RegionalTabs.FUZHOU_TAB_ID);
        final Entry shenzhen = add("wall_sign_shenzhen", "shenzhen_logo",
                dev.js.mtrheadlight.region.RegionalTabs.SHENZHEN_TAB_ID);
        final Entry mtrHk = add("wall_sign_mtr_hk", "mtr_hk_logo",
                dev.js.mtrheadlight.region.RegionalTabs.MTR_HK_TAB_ID);
        final Entry shenzhenNew = add("wall_sign_shenzhen_new", "shenzhen_new_logo",
                dev.js.mtrheadlight.region.RegionalTabs.SHENZHEN_TAB_ID);
        final Entry mtrCorp = add("wall_sign_mtr_corp", "mtr_corp_logo",
                dev.js.mtrheadlight.region.RegionalTabs.MTR_HK_TAB_ID);
        final Entry kcr = add("wall_sign_kcr", "kcr_logo",
                dev.js.mtrheadlight.region.RegionalTabs.MTR_HK_TAB_ID);

        try {
            entityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, new Identifier(NAMESPACE, "wall_sign_xiamen"),
                    FabricBlockEntityTypeBuilder.create(WallSignBlockEntity::new,
                            xiamen.block(), jiaomei.block(), lte.block(),
                            fuzhou.block(), shenzhen.block(), mtrHk.block(),
                            shenzhenNew.block(), mtrCorp.block(), kcr.block()).build());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] wall sign: could not register the block entity type", t);
        }

        for (final Entry entry : ENTRIES) {
            try {
                final Identifier tab = entry.tab();
                ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, tab))
                        .register(entries -> entries.add(entry.item()));
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] wall sign: could not add the creative tab entry for {}", entry.id(), t);
            }
        }

        for (final Entry entry : ENTRIES) {
            LteLog.LOGGER.info("[lte] wall sign: {} (logo={}, tab={})", entry.id(), entry.logo(), entry.tab());
        }
    }

    private static Entry add(final String id, final String logo, final Identifier tab) {
        final Identifier identifier = new Identifier(NAMESPACE, id);

        final WallSignBlock block = new WallSignBlock(AbstractBlock.Settings.create()
                .requiresTool()
                .strength(2.0F)
                .nonOpaque(), logo);
        Registry.register(Registries.BLOCK, identifier, block);
        final Item item = Registry.register(Registries.ITEM, identifier,
                new BlockItem(block, new Item.Settings()));
        final Entry entry = new Entry(id, logo, tab, block, item);
        ENTRIES.add(entry);
        return entry;
    }
}
