
package dev.js.mtrheadlight.xiamen.psl;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class PslRegistry {

    private static final Map<RegistryKey<World>, Map<Long, Set<BlockPos>>> BY_PLATFORM =
            new ConcurrentHashMap<>();

    private PslRegistry() {
    }

    public static void register(final World world, final long platformId, final BlockPos pos) {
        if (world == null || platformId == 0L) {
            return;
        }
        BY_PLATFORM.computeIfAbsent(world.getRegistryKey(), k -> new ConcurrentHashMap<>())
                .computeIfAbsent(platformId, k -> ConcurrentHashMap.newKeySet())
                .add(pos.toImmutable());
    }

    public static void unregister(final World world, final BlockPos pos) {
        if (world == null) {
            return;
        }
        final Map<Long, Set<BlockPos>> map = BY_PLATFORM.get(world.getRegistryKey());
        if (map == null) {
            return;
        }
        for (final Set<BlockPos> set : map.values()) {
            set.remove(pos);
        }
    }

    public static Set<BlockPos> peers(final World world, final long platformId, final BlockPos except) {
        if (world == null || platformId == 0L) {
            return Set.of();
        }
        final Map<Long, Set<BlockPos>> map = BY_PLATFORM.get(world.getRegistryKey());
        if (map == null) {
            return Set.of();
        }
        final Set<BlockPos> set = map.get(platformId);
        if (set == null) {
            return Set.of();
        }
        final Set<BlockPos> result = ConcurrentHashMap.newKeySet();
        for (final BlockPos pos : set) {
            if (!pos.equals(except)) {
                result.add(pos);
            }
        }
        return result;
    }

    public static void clear() {
        BY_PLATFORM.clear();
    }
}
