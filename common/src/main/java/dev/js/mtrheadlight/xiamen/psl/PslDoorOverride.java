
package dev.js.mtrheadlight.xiamen.psl;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PslDoorOverride {

    private static final Map<RegistryKey<World>, Map<Long, Boolean>> OVERRIDES = new ConcurrentHashMap<>();

    private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final Map<Long, float[]> ANIM = new HashMap<>();

    private static final float MOVE_TICKS = 14.0F;

    private PslDoorOverride() {
    }

    private static Map<Long, Boolean> map(final RegistryKey<World> key) {
        return OVERRIDES.computeIfAbsent(key, k -> new ConcurrentHashMap<>());
    }

    public static void put(final World world, final BlockPos pos, final boolean open) {
        if (world == null) {
            return;
        }
        map(world.getRegistryKey()).put(pos.asLong(), open);
    }

    public static void remove(final World world, final BlockPos pos) {
        if (world == null) {
            return;
        }
        final Map<Long, Boolean> m = OVERRIDES.get(world.getRegistryKey());
        if (m != null) {
            m.remove(pos.asLong());
        }
        ANIM.remove(pos.asLong());
    }

    public static Boolean get(final World world, final BlockPos pos) {
        if (world == null) {
            return null;
        }
        final Map<Long, Boolean> m = OVERRIDES.get(world.getRegistryKey());
        return m == null ? null : m.get(pos.asLong());
    }

    public static void clearOverrides(final World world) {
        if (world != null) {
            final Map<Long, Boolean> m = OVERRIDES.get(world.getRegistryKey());
            if (m != null) {
                m.clear();
            }
        }
    }

    public static void clear(final World world) {
        clearOverrides(world);
        ANIM.clear();
    }

    public static void clearAll() {
        OVERRIDES.clear();
        ANIM.clear();
    }

    public static Map<Long, Boolean> entries(final World world) {
        if (world == null) {
            return Map.of();
        }
        final Map<Long, Boolean> m = OVERRIDES.get(world.getRegistryKey());
        return m == null ? Map.of() : new HashMap<>(m);
    }

    public static boolean bypass() {
        return BYPASS.get();
    }

    public static void runBypassed(final Runnable action) {
        BYPASS.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            BYPASS.set(Boolean.FALSE);
        }
    }

    public static boolean isIsolated(final World world, final BlockPos pos) {
        return get(world, pos) != null;
    }

    public static float progress(final World world, final BlockPos pos, final boolean open,
                                 final float tickDelta, final float currentProgress) {
        final long key = pos.asLong();
        final float target = open ? 0.97F : 0.0F;
        final float now = (float) (world.getTime() + tickDelta);

        float[] anim = ANIM.get(key);
        if (anim == null) {
            anim = new float[] {now, currentProgress, target};
            ANIM.put(key, anim);
        } else if (Math.abs(anim[2] - target) > 1.0E-4F) {

            final float t = Math.min(1.0F, Math.max(0.0F, (now - anim[0]) / MOVE_TICKS));
            final float current = anim[1] + (anim[2] - anim[1]) * t;
            anim[0] = now;
            anim[1] = current;
            anim[2] = target;
        }

        final float t = Math.min(1.0F, Math.max(0.0F, (now - anim[0]) / MOVE_TICKS));
        return anim[1] + (anim[2] - anim[1]) * t;
    }
}
