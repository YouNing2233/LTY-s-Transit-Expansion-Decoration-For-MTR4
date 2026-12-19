package dev.js.mtrheadlight.platform;

import dev.js.mtrheadlight.platform.CreativeTabEntries;
import dev.architectury.registry.CreativeTabRegistry;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class CreativeTabs {

    private static final Map<Identifier, Tab> TABS = new LinkedHashMap<>();

    private static final class Tab {

        private final Identifier id;

        private final List<ItemStack> stacks = new ArrayList<>();

        private ItemGroup group;

        private Tab(final Identifier id) {
            this.id = id;
        }
    }

    private CreativeTabs() {
    }

    public static ItemGroup create(final Identifier id, final Text title, final Supplier<ItemStack> icon) {
        if (id == null) {
            return null;
        }
        final Tab tab;
        synchronized (TABS) {
            tab = TABS.computeIfAbsent(id, key -> new Tab(key));
        }
        if (tab.group != null) {
            return tab.group;
        }
        final ItemGroup group = CreativeTabRegistry.create(builder -> {
            builder.displayName(title);
            builder.icon(icon);
            builder.entries((context, output) -> {
                for (final ItemStack stack : tab.stacks) {
                    output.add(stack);
                }
            });
        });
        tab.group = group;
        RegistryCompat.register(Registries.ITEM_GROUP, id, group);
        return group;
    }

    public static ItemGroup get(final Identifier id) {
        if (id == null) {
            return null;
        }
        synchronized (TABS) {
            final Tab tab = TABS.get(id);
            return tab == null ? null : tab.group;
        }
    }

    public static void modify(final Identifier id, final Consumer<CreativeTabEntries> action) {
        if (id == null || action == null) {
            return;
        }
        final Tab tab;
        synchronized (TABS) {
            tab = TABS.computeIfAbsent(id, key -> new Tab(key));
        }
        action.accept(new CreativeTabEntries(tab.stacks));
    }
}
