
package dev.js.mtrheadlight.xiamen.fangsu;

import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.Direction;

final class FangsuPsdPlacement {

    private FangsuPsdPlacement() {
    }

    static Direction facingOf(final ItemPlacementContext ctx) {
        return ctx.getHorizontalPlayerFacing();
    }
}
