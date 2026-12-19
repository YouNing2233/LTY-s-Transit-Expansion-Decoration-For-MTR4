package dev.js.mtrheadlight.platform;

import dev.js.mtrheadlight.platform.CreativeTabEntries;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class CreativeTabEntries {

    private final List<ItemStack> stacks;

    CreativeTabEntries(final List<ItemStack> stacks) {
        this.stacks = stacks;
    }

    public void add(final ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            stacks.add(stack);
        }
    }

    public void add(final ItemStack... items) {
        if (items == null) {
            return;
        }
        for (final ItemStack stack : items) {
            add(stack);
        }
    }

    public void add(final ItemConvertible item) {
        if (item != null) {
            add(new ItemStack(item.asItem()));
        }
    }

    public void add(final ItemConvertible... items) {
        if (items == null) {
            return;
        }
        for (final ItemConvertible item : items) {
            add(item);
        }
    }

    public void addAll(final Collection<ItemStack> collection) {
        if (collection == null) {
            return;
        }
        for (final ItemStack stack : collection) {
            add(stack);
        }
    }

    public List<ItemStack> getDisplayStacks() {
        return stacks;
    }

    public boolean isEmpty() {
        return stacks.isEmpty();
    }

    public static List<ItemStack> newList() {
        return new ArrayList<>();
    }
}
