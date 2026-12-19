
package dev.js.mtrheadlight.xiamen.psl;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PslDoors {

    private static final Map<String, Cache> CACHE = new HashMap<>();
    private static final long CACHE_TICKS = 600L;

    private PslDoors() {
    }

    private static final Cache EMPTY = new Cache(List.of(), List.of(), 0L);

    private record Cache(List<BlockPos> doors, List<BlockPos> thirdParty, long tick) {
    }

    private static Cache cacheOf(final ServerWorld world, final long platformId) {
        return EMPTY;
    }

    public static int applyIsolation(final World world, final long platformId, final boolean open,
                                     final boolean notify) {
        if (!(world instanceof final ServerWorld serverWorld) || platformId == 0L) {
            return 0;
        }
        final Cache cache = cacheOf(serverWorld, platformId);
        final List<BlockPos> doors = cache.doors();
        for (final BlockPos pos : doors) {
            PslDoorOverride.put(serverWorld, pos, open);
        }
        for (final BlockPos pos : cache.thirdParty()) {
            PslAdapters.apply(serverWorld, pos, open);
            PslAdapters.applyMetropolis(serverWorld, pos, open);
        }
        if (notify && !doors.isEmpty()) {
            PslNet.sendDoors(serverWorld, doors, open);
        }
        return doors.size();
    }

    public static void clearIsolation(final World world, final long platformId) {
        if (!(world instanceof final ServerWorld serverWorld) || platformId == 0L) {
            return;
        }
        final Cache cache = cacheOf(serverWorld, platformId);
        final List<BlockPos> doors = cache.doors();
        for (final BlockPos pos : doors) {
            PslDoorOverride.remove(serverWorld, pos);
            PslAdapters.release(serverWorld, pos);
            PslAdapters.releaseMetropolis(pos);
        }
        PslNet.sendDoors(serverWorld, doors, null);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    public static boolean isDoor(final World world, final BlockPos pos) {
        final BlockEntity entity = world.getBlockEntity(pos);
        return entity instanceof org.mtr.mod.block.BlockPSDAPGDoorBase.BlockEntityBase;
    }
}
