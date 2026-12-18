
package dev.js.mtrheadlight.logo;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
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

public final class LogoObjects {

    public static final String NAMESPACE = XiamenObjects.NAMESPACE;

    public static final Identifier LTE_ID = new Identifier(NAMESPACE, "lte_logo");

    public static final Identifier JIAOMEI_ID = new Identifier(NAMESPACE, "jiaomei_logo");

    private static LogoBlock lteLogo;
    private static LogoBlock jiaomeiLogo;
    private static Item lteItem;
    private static Item jiaomeiItem;
    private static boolean registered;

    private static final List<Identifier> CORE_TAB_FRONT = List.of(
            XiamenObjects.LOGO_ID,
            JIAOMEI_ID,
            new Identifier(NAMESPACE, "wall_sign_xiamen"),
            new Identifier(NAMESPACE, "wall_sign_jiaomei"),
            new Identifier(NAMESPACE, "station_sign_wall_xiamen"),
            new Identifier(NAMESPACE, "station_sign_pole_xiamen"),
            new Identifier(NAMESPACE, "station_sign_wall_jiaomei"),
            new Identifier(NAMESPACE, "station_sign_pole_jiaomei"));

    private static final List<Identifier> CORE_TAB_TAIL = List.of();

    private LogoObjects() {
    }

    public static LogoBlock lteLogo() {
        return lteLogo;
    }

    public static LogoBlock jiaomeiLogo() {
        return jiaomeiLogo;
    }

    public static Item lteItem() {
        return lteItem;
    }

    public static Item jiaomeiItem() {
        return jiaomeiItem;
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        lteLogo = registerBlock(LTE_ID);
        jiaomeiLogo = registerBlock(JIAOMEI_ID);
        lteItem = registerItem(LTE_ID, lteLogo);
        jiaomeiItem = registerItem(JIAOMEI_ID, jiaomeiLogo);

        try {

            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP,
                            XiamenObjects.GENERIC_DECOR_TAB_ID))
                    .register(entries -> {
                        final List<ItemStack> stacks = entries.getDisplayStacks();
                        stacks.removeIf(s -> s.isOf(lteItem));
                        stacks.add(0, new ItemStack(lteItem));
                    });

            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                    .register(entries -> {
                        final Item xiamenItem = XiamenObjects.logo().asItem();
                        final List<ItemStack> stacks = entries.getDisplayStacks();
                        stacks.removeIf(s -> s.isOf(xiamenItem) || s.isOf(jiaomeiItem));
                        stacks.add(0, new ItemStack(jiaomeiItem));
                        stacks.add(0, new ItemStack(xiamenItem));
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] logo blocks: could not add the creative tab entries", t);
        }

        LteLog.LOGGER.info("[lte] logo blocks: {} / {}", LTE_ID, JIAOMEI_ID);
    }

    public static void pinCoreTabOrder() {
        try {
            ItemGroupEvents.modifyEntriesEvent(RegistryKey.of(RegistryKeys.ITEM_GROUP, XiamenObjects.CORE_TAB_ID))
                    .register(entries -> {
                        final List<ItemStack> stacks = entries.getDisplayStacks();
                        final List<ItemStack> front = new ArrayList<>(CORE_TAB_FRONT.size());
                        for (final Identifier id : CORE_TAB_FRONT) {
                            remember(stacks, id, front);
                        }
                        if (!front.isEmpty()) {
                            stacks.addAll(0, front);
                        }

                        final List<ItemStack> tail = new ArrayList<>(CORE_TAB_TAIL.size());
                        for (final Identifier id : CORE_TAB_TAIL) {
                            remember(stacks, id, tail);
                        }
                        if (!tail.isEmpty()) {
                            stacks.addAll(tail);
                        }
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] core tab order: could not pin the front of the xiamen tab", t);
        }
    }

    private static void remember(final List<ItemStack> stacks, final Identifier id, final List<ItemStack> out) {
        final Item item = Registries.ITEM.get(id);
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

    private static LogoBlock registerBlock(final Identifier id) {
        final LogoBlock block = new LogoBlock(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .requiresTool()
                .hardness(2.0F)
                .luminance(state -> 10));
        return Registry.register(Registries.BLOCK, id, block);
    }

    private static Item registerItem(final Identifier id, final LogoBlock block) {
        return Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
    }
}
