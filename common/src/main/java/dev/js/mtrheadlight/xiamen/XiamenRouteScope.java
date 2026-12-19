
package dev.js.mtrheadlight.xiamen;

import org.mtr.mapping.holder.BlockState;
import org.mtr.mod.block.BlockAPGGlass;
import org.mtr.mod.block.BlockPSDTop;
import org.mtr.mod.block.IBlock;

public final class XiamenRouteScope {

    private static final ThreadLocal<int[]> STATE = ThreadLocal.withInitial(() -> new int[3]);

    private XiamenRouteScope() {
    }

    public static void push(final boolean ours) {
        final int[] state = STATE.get();
        state[0]++;
        if (ours) {
            state[1]++;
        }
    }

    public static void pop() {
        BRAND.remove();
        KIND.remove();
        final int[] state = STATE.get();
        if (state[0] > 0) {
            state[0]--;
        }
        if (state[1] > state[0]) {
            state[1] = state[0];
        }
        if (state[0] == 0) {
            state[1] = 0;
            state[2] = 0;
        }
    }

    private static final ThreadLocal<String> BRAND = new ThreadLocal<>();

    private static volatile String lastBrand;
    private static volatile String lastKind;

    public static void brand(final String brand) {
        BRAND.set(brand);
        lastBrand = brand;
    }

    private static final ThreadLocal<String> KIND = new ThreadLocal<>();

    public static void kind(final String kind) {
        KIND.set(kind);
    }

    public static String kind() {
        final String value = KIND.get();
        return value == null ? lastKind : value;
    }

    public static String brand() {
        final String value = BRAND.get();
        return value == null ? lastBrand : value;
    }

    public static void arrow(final int direction) {
        STATE.get()[2] = direction & 0x3;
    }

    public static int arrowDirection() {
        return STATE.get()[2];
    }

    public static int arrowOf(final BlockState state) {
        if (state == null) {
            return 0;
        }
        return Math.max(IBlock.getStatePropertySafe(state, BlockPSDTop.ARROW_DIRECTION),
                IBlock.getStatePropertySafe(state, BlockAPGGlass.ARROW_DIRECTION));
    }

    public static boolean active() {
        return STATE.get()[1] > 0;
    }

    public static int depth() {
        return STATE.get()[0];
    }

    public static String cacheKeySuffix() {
        if (!active()) {
            return "";
        }

        return "_lte" + STATE.get()[2]
                + "_" + (brand() == null ? "" : brand())
                + "_" + (kind() == null ? "" : kind());
    }
}
