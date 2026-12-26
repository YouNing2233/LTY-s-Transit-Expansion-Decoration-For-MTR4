
package dev.js.mtrheadlight.region;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.platform.CreativeTabs;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.logo.LogoBlock;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class RegionalLogos {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier FUZHOU_ID = new Identifier(NAMESPACE, "fuzhou_logo");

    public static final Identifier SHENZHEN_ID = new Identifier(NAMESPACE, "shenzhen_logo");

    public static final Identifier SHENZHEN_NEW_ID = new Identifier(NAMESPACE, "shenzhen_new_logo");

    public static final Identifier MTR_HK_ID = new Identifier(NAMESPACE, "mtr_hk_logo");

    public static final Identifier MTR_CORP_ID = new Identifier(NAMESPACE, "mtr_corp_logo");

    public static final Identifier KCR_ID = new Identifier(NAMESPACE, "kcr_logo");

    private static LogoBlock fuzhouLogo;
    private static LogoBlock shenzhenLogo;
    private static LogoBlock shenzhenNewLogo;
    private static LogoBlock mtrHkLogo;
    private static LogoBlock mtrCorpLogo;
    private static LogoBlock kcrLogo;
    private static Item fuzhouItem;
    private static Item shenzhenItem;
    private static Item shenzhenNewItem;
    private static Item mtrHkItem;
    private static Item mtrCorpItem;
    private static Item kcrItem;
    private static boolean registered;

    private static final Map<Identifier, List<Identifier>> TAB_FRONT = Map.of(
            RegionalTabs.FUZHOU_TAB_ID,
            List.of(FUZHOU_ID, new Identifier(NAMESPACE, "wall_sign_fuzhou")),
            RegionalTabs.SHENZHEN_TAB_ID,
            List.of(SHENZHEN_ID, new Identifier(NAMESPACE, "wall_sign_shenzhen"),
                    SHENZHEN_NEW_ID, new Identifier(NAMESPACE, "wall_sign_shenzhen_new")),
            RegionalTabs.MTR_HK_TAB_ID,
            List.of(MTR_HK_ID, new Identifier(NAMESPACE, "wall_sign_mtr_hk"),
                    MTR_CORP_ID, new Identifier(NAMESPACE, "wall_sign_mtr_corp"),
                    KCR_ID, new Identifier(NAMESPACE, "wall_sign_kcr")));

    private RegionalLogos() {
    }

    public static LogoBlock fuzhouLogo() {
        return fuzhouLogo;
    }

    public static LogoBlock shenzhenLogo() {
        return shenzhenLogo;
    }

    public static LogoBlock mtrHkLogo() {
        return mtrHkLogo;
    }

    public static Item fuzhouItem() {
        return fuzhouItem;
    }

    public static Item shenzhenItem() {
        return shenzhenItem;
    }

    public static Item mtrHkItem() {
        return mtrHkItem;
    }

    public static java.util.List<LogoBlock> all() {
        final java.util.List<LogoBlock> out = new ArrayList<>(6);
        for (final LogoBlock block : new LogoBlock[]{fuzhouLogo, shenzhenLogo, shenzhenNewLogo,
                mtrHkLogo, mtrCorpLogo, kcrLogo}) {
            if (block != null) {
                out.add(block);
            }
        }
        return out;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        fuzhouLogo = registerBlock(FUZHOU_ID);
        shenzhenLogo = registerBlock(SHENZHEN_ID);
        shenzhenNewLogo = registerBlock(SHENZHEN_NEW_ID);
        mtrHkLogo = registerBlock(MTR_HK_ID);
        mtrCorpLogo = registerBlock(MTR_CORP_ID);
        kcrLogo = registerBlock(KCR_ID);
        fuzhouItem = registerItem(FUZHOU_ID, fuzhouLogo);
        shenzhenItem = registerItem(SHENZHEN_ID, shenzhenLogo);
        shenzhenNewItem = registerItem(SHENZHEN_NEW_ID, shenzhenNewLogo);
        mtrHkItem = registerItem(MTR_HK_ID, mtrHkLogo);
        mtrCorpItem = registerItem(MTR_CORP_ID, mtrCorpLogo);
        kcrItem = registerItem(KCR_ID, kcrLogo);

        addToTab(RegionalTabs.FUZHOU_TAB_ID, fuzhouItem);
        addToTab(RegionalTabs.SHENZHEN_TAB_ID, shenzhenItem);
        addToTab(RegionalTabs.SHENZHEN_TAB_ID, shenzhenNewItem);
        addToTab(RegionalTabs.MTR_HK_TAB_ID, mtrHkItem);
        addToTab(RegionalTabs.MTR_HK_TAB_ID, mtrCorpItem);
        addToTab(RegionalTabs.MTR_HK_TAB_ID, kcrItem);

        LteLog.LOGGER.info("[lte] regional logos: {} / {} / {}", FUZHOU_ID, SHENZHEN_ID, MTR_HK_ID);
    }

    public static void pinRegionalTabOrder() {
        for (final Map.Entry<Identifier, List<Identifier>> tab : TAB_FRONT.entrySet()) {
            try {
                CreativeTabs.modify(tab.getKey(), entries -> {
                            final List<ItemStack> stacks = entries.getDisplayStacks();
                            final List<ItemStack> front = new ArrayList<>(tab.getValue().size());
                            for (final Identifier id : tab.getValue()) {
                                remember(stacks, id, front);
                            }
                            if (!front.isEmpty()) {
                                stacks.addAll(0, front);
                            }
                        });
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] regional tab order: could not pin {}", tab.getKey(), t);
            }
        }
    }

    private static void remember(final List<ItemStack> stacks, final Identifier id,
                                 final List<ItemStack> out) {
        final Item item = RegistryCompat.get(Registries.ITEM, id);
        if (item == null || item == Items.AIR) {

            return;
        }
        for (final Iterator<ItemStack> it = stacks.iterator(); it.hasNext();) {
            final ItemStack stack = it.next();
            if (stack.isOf(item)) {
                out.add(stack);
                it.remove();
            }
        }
    }

    private static void addToTab(final Identifier tabId, final Item item) {
        try {
            CreativeTabs.modify(tabId, entries -> entries.add(item));
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] regional logos: could not add {} to {}", item, tabId, t);
        }
    }

    private static LogoBlock registerBlock(final Identifier id) {
        final LogoBlock block = new LogoBlock(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .requiresTool()
                .hardness(2.0F)
                .luminance(state -> 10));
        return RegistryCompat.register(Registries.BLOCK, id, block);
    }

    private static Item registerItem(final Identifier id, final LogoBlock block) {
        return RegistryCompat.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
    }
}
