
package dev.js.mtrheadlight.xiamen.fangsu;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

final class FangsuPsdInteract {

    private FangsuPsdInteract() {
    }

    static boolean isBrush(final ItemStack stack) {
        return matches(stack, safe("brush"));
    }

    static boolean isDriverKey(final ItemStack stack) {
        return matches(stack, safe("driver_key"));
    }

    private static Item safe(final String which) {
        try {
            return which.equals("brush") ? org.mtr.mod.Items.BRUSH.get().data
                    : org.mtr.mod.Items.BASIC_DRIVER_KEY.get().data;
        } catch (Throwable t) {
            return Items.AIR;
        }
    }

    private static boolean matches(final ItemStack stack, final Item wanted) {
        return wanted != null && wanted != Items.AIR && stack != null && !stack.isEmpty()
                && stack.getItem() == wanted;
    }
}
