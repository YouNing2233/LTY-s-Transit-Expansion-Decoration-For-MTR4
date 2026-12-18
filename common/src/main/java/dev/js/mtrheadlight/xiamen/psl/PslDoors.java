
package dev.js.mtrheadlight.xiamen.psl;

import dev.js.mtrheadlight.LteLog;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.data.Platform;
import mtr.data.RailwayData;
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
        final String key = world.getRegistryKey().getValue() + "#" + platformId;
        final Cache cached = CACHE.get(key);
        final long now = world.getTime();
        if (cached != null && now - cached.tick < CACHE_TICKS) {
            return cached;
        }
        try {
            final RailwayData data = RailwayData.getInstance(world);
            if (data == null) {
                return EMPTY;
            }
            Platform platform = null;
            for (final Platform candidate : data.platforms) {
                if (candidate.id == platformId) {
                    platform = candidate;
                    break;
                }
            }
            if (platform == null) {
                return EMPTY;
            }
            final BlockPos mid = platform.getMidPos();
            final List<BlockPos> ordered = platform.getOrderedPositions(mid, true);
            int minX = mid.getX();
            int maxX = mid.getX();
            int minY = mid.getY();
            int maxY = mid.getY();
            int minZ = mid.getZ();
            int maxZ = mid.getZ();
            for (final BlockPos pos : ordered) {
                minX = Math.min(minX, pos.getX());
                maxX = Math.max(maxX, pos.getX());
                minY = Math.min(minY, pos.getY());
                maxY = Math.max(maxY, pos.getY());
                minZ = Math.min(minZ, pos.getZ());
                maxZ = Math.max(maxZ, pos.getZ());
            }
            final List<BlockPos> doors = new ArrayList<>();
            final List<BlockPos> thirdParty = new ArrayList<>();

            for (int x = minX - 4; x <= maxX + 4; x++) {
                for (int z = minZ - 4; z <= maxZ + 4; z++) {
                    for (int y = minY; y <= maxY + 4; y++) {
                        final BlockPos pos = new BlockPos(x, y, z);
                        final BlockEntity candidate = world.getBlockEntity(pos);
                        if (candidate instanceof BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase) {
                            doors.add(pos);
                        } else if (PslAdapters.isFangsuDoor(candidate)
                                || PslAdapters.isMetropolisDoor(world, pos)) {

                            doors.add(pos);
                            thirdParty.add(pos);
                        }
                    }
                }
            }
            final Cache result = new Cache(doors, thirdParty, now);
            CACHE.put(key, result);
            return result;
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl: could not collect the platform doors", t);
            return EMPTY;
        }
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
        return entity instanceof BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase;
    }
}
