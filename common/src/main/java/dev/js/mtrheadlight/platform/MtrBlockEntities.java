package dev.js.mtrheadlight.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class MtrBlockEntities {

    private MtrBlockEntities() {
    }

    public static World world(final BlockEntity entity) {
        return entity.getWorld();
    }

    public static BlockPos pos(final BlockEntity entity) {
        return entity.getPos();
    }

    public static BlockState state(final BlockEntity entity) {
        return entity.getCachedState();
    }
}
