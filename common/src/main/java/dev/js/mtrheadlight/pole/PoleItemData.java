
package dev.js.mtrheadlight.pole;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class PoleItemData {

    private static final String TAG_ROOT = "LtedPole";

    private static final String TAG_MODE = "mode";

    private static final String TAG_COLOR = "color";

    private PoleItemData() {
    }

    public static void write(final ItemStack stack, final boolean custom, final int rgb) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        final NbtCompound root = stack.getNbt();
        if (!custom) {
            if (root != null && root.contains(TAG_ROOT)) {
                root.remove(TAG_ROOT);
            }
            return;
        }
        final NbtCompound tag = stack.getOrCreateSubNbt(TAG_ROOT);
        tag.putInt(TAG_MODE, AmtrPoleBottomBlockEntity.MODE_CUSTOM);
        tag.putInt(TAG_COLOR, rgb & 0xFFFFFF);
    }

    public static boolean isCustom(final ItemStack stack) {
        final NbtCompound tag = tag(stack);
        return tag != null && tag.getInt(TAG_MODE) == AmtrPoleBottomBlockEntity.MODE_CUSTOM;
    }

    public static int color(final ItemStack stack) {
        final NbtCompound tag = tag(stack);
        if (tag == null) {
            return PoleColors.WHITE;
        }
        final int rgb = tag.getInt(TAG_COLOR);
        return rgb == 0 ? PoleColors.WHITE : (rgb & 0xFFFFFF);
    }

    public static void appendTooltip(final ItemStack stack, final List<Text> lines) {
        if (!isCustom(stack)) {
            return;
        }
        final int rgb = color(stack);
        lines.add(Text.translatable("tooltip.mtrlte.amtr_pole.custom",
                String.format("#%06X", Integer.valueOf(rgb)))
                .formatted(Formatting.GRAY));
    }

    private static NbtCompound tag(final ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        final NbtCompound root = stack.getNbt();
        return root == null ? null : root.getCompound(TAG_ROOT);
    }
}
