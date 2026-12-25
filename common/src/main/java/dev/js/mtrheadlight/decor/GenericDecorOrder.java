package dev.js.mtrheadlight.decor;

import dev.js.mtrheadlight.platform.CreativeTabs;
import java.util.Comparator;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class GenericDecorOrder {

    private static final int BUCKET_DASHBOARD = 0;
    private static final int BUCKET_EYECANDY = 1;
    private static final int BUCKET_WALL_RAILING = 2;
    private static final int BUCKET_CORNER_RAILING = 3;
    private static final int BUCKET_GLASS_RAILING = 4;
    private static final int BUCKET_ROPE_FENCE = 5;
    private static final int BUCKET_OTHER = 6;

    private GenericDecorOrder() {
    }

    public static void pin() {
        try {
            CreativeTabs.modify(XiamenObjects.GENERIC_DECOR_TAB_ID, entries -> {
                        final List<ItemStack> stacks = entries.getDisplayStacks();
                        stacks.sort(Comparator.comparingInt(GenericDecorOrder::bucketOf));
                    });
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] generic decor order: could not reorder the tab", t);
        }
    }

    private static int bucketOf(final ItemStack stack) {
        final Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!XiamenObjects.NAMESPACE.equals(id.getNamespace())) {
            return BUCKET_OTHER;
        }
        final String path = id.getPath();
        if ("lted_dashboard".equals(path)) {
            return BUCKET_DASHBOARD;
        }

        if (path.startsWith("eyecandy_msd_corner_")) {
            return BUCKET_CORNER_RAILING;
        }
        if (path.startsWith("railing_wall_")) {
            return BUCKET_WALL_RAILING;
        }
        if (path.startsWith("railing_glass_")) {
            return BUCKET_GLASS_RAILING;
        }
        if ("rope_fence".equals(path)) {
            return BUCKET_ROPE_FENCE;
        }
        if (path.startsWith("eyecandy_")) {
            return BUCKET_EYECANDY;
        }
        return BUCKET_OTHER;
    }
}
