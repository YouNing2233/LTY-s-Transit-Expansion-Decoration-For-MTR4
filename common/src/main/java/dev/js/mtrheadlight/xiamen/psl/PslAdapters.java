
package dev.js.mtrheadlight.xiamen.psl;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.lang.reflect.Method;

public final class PslAdapters {

    private static boolean probed;
    private static Class<?> doorInterface;
    private static Class<?> metroInterface;
    private static Method metrodSetOpenState;
    private static final java.util.Map<Class<?>, Object[]> CLASS_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Long, Float> HOST_PROGRESS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Long, Boolean> FANGSU_ISOLATED = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Long, Float> METRO_PROGRESS = new java.util.concurrent.ConcurrentHashMap<>();
    private static Method setDoorTarget;
    private static Method setDoorValue;

    private PslAdapters() {
    }

    private static void probe() {
        if (probed) {
            return;
        }
        probed = true;
        if (!FabricLoader.getInstance().isModLoaded("fangsu")) {
            return;
        }
        try {
            doorInterface = Class.forName("com.fangsu.blockEntities.IPlatformDoor");
            setDoorTarget = doorInterface.getMethod("setDoorTarget", boolean.class);
            setDoorValue = doorInterface.getMethod("setDoorValue", float.class);
        } catch (final Throwable t) {
            LteLog.LOGGER.info("[lte] psl: fangsu door adapter unavailable ({})", t.toString());
            doorInterface = null;
        }
        if (FabricLoader.getInstance().isModLoaded("metropolis")) {
            try {
                metroInterface = Class.forName("team.dovecotmc.metropolis.block.interfaces.IBlockPlatformDoor");
                metrodSetOpenState = metroInterface.getMethod("setOpenState", boolean.class, float.class,
                        World.class, BlockPos.class, net.minecraft.block.BlockState.class);
            } catch (final Throwable t) {
                LteLog.LOGGER.info("[lte] psl: metropolis door adapter unavailable ({})", t.toString());
                metroInterface = null;
            }
        }
    }

    public static boolean isMetropolisDoor(final World world, final BlockPos pos) {
        probe();
        return metroInterface != null && world != null && world.isChunkLoaded(pos)
                && metroInterface.isInstance(world.getBlockState(pos).getBlock());
    }

    public static void applyMetropolis(final World world, final BlockPos pos, final boolean open) {
        if (!isMetropolisDoor(world, pos)) {
            return;
        }
        final long key = pos.asLong();
        final float target = open ? 1.0F : 0.0F;
        final float current = METRO_PROGRESS.getOrDefault(key, open ? 0.0F : 1.0F);
        final float next = open ? Math.min(target, current + 0.25F) : Math.max(target, current - 0.25F);
        METRO_PROGRESS.put(key, next);
        PslDoorOverride.runBypassed(() -> {
            try {
                metrodSetOpenState.invoke(world.getBlockState(pos).getBlock(), open, next,
                        world, pos, world.getBlockState(pos));
            } catch (final Throwable t) {
                LteLog.LOGGER.warn("[lte] psl: could not drive a metropolis door at {}", pos, t);
            }
        });
    }

    private static void setField(final Object target, final String name, final Object value) {
        try {
            final java.lang.reflect.Field field = findField(target.getClass(), name);
            if (field != null) {
                field.setAccessible(true);
                field.set(target, value);
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl: could not set fangsu field {}", name, t);
        }
    }

    private static Object getField(final Object target, final String name) {
        try {
            final java.lang.reflect.Field field = findField(target.getClass(), name);
            if (field != null) {
                field.setAccessible(true);
                return field.get(target);
            }
        } catch (final Throwable ignored) {

        }
        return null;
    }

    private static java.lang.reflect.Field findField(final Class<?> type, final String name) {
        final Object[] cached = CLASS_CACHE.computeIfAbsent(type, t -> new Object[6]);
        final int slot = switch (name) {
            case "isolation" -> 0;
            case "doorTarget" -> 1;
            case "doorValue" -> 2;
            default -> -1;
        };
        if (slot >= 0 && cached[slot] instanceof final java.lang.reflect.Field field) {
            return field;
        }
        final java.lang.reflect.Field found = scanField(type, name);
        if (slot >= 0) {
            cached[slot] = found;
        }
        return found;
    }

    private static java.lang.reflect.Field scanField(final Class<?> type, final String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (final NoSuchFieldException ignored) {

            }
        }
        return null;
    }

    public static void releaseMetropolis(final BlockPos pos) {
        METRO_PROGRESS.remove(pos.asLong());
    }

    public static boolean isFangsuDoor(final BlockEntity entity) {
        probe();
        return doorInterface != null && entity != null && doorInterface.isInstance(entity);
    }

    public static void apply(final World world, final BlockPos pos, final boolean open) {
        final BlockEntity entity = world.getBlockEntity(pos);
        if (!isFangsuDoor(entity)) {
            return;
        }
        if (findField(entity.getClass(), "isolation") == null) {

            final long key = pos.asLong();
            final float target = open ? 1.0F : 0.0F;
            final float current = HOST_PROGRESS.getOrDefault(key, open ? 0.0F : 1.0F);
            final float next = open ? Math.min(target, current + 0.25F) : Math.max(target, current - 0.25F);
            HOST_PROGRESS.put(key, next);
            PslDoorOverride.runBypassed(() -> {
                invoke(entity, setDoorTarget, open);
                invoke(entity, setDoorValue, next);
            });
            return;
        }

        PslDoorOverride.runBypassed(() -> {

            if (!Boolean.TRUE.equals(FANGSU_ISOLATED.get(pos.asLong()))) {
                setField(entity, "isolation", Boolean.TRUE);
                setExtra(entity, "isolation", "true");
                FANGSU_ISOLATED.put(pos.asLong(), Boolean.TRUE);
            }
            setField(entity, "doorTarget", open);
            final Object raw = getField(entity, "doorValue");
            final float from = raw instanceof final Float f ? f : (open ? 0.0F : 1.0F);
            final float next = open ? Math.min(1.0F, from + 0.25F) : Math.max(0.0F, from - 0.25F);
            setField(entity, "doorValue", next);
        });
    }

    public static void release(final World world, final BlockPos pos) {
        final BlockEntity entity = world.getBlockEntity(pos);
        if (!isFangsuDoor(entity)) {
            return;
        }
        PslDoorOverride.runBypassed(() -> {
            setField(entity, "isolation", Boolean.FALSE);
            setExtra(entity, "isolation", "false");
            FANGSU_ISOLATED.remove(pos.asLong());

            call(entity, "setLocalDoorOpenOverride", false);
            callVoid(entity, "resetDoorState");
            HOST_PROGRESS.remove(pos.asLong());

            invoke(entity, setDoorTarget, Boolean.FALSE);
        });
    }

    private static boolean setExtra(final Object target, final String key, final String value) {
        try {
            final java.lang.reflect.Method method = target.getClass()
                    .getMethod("setExtraConfig", String.class, String.class);
            method.invoke(target, key, value);
            return true;
        } catch (final Throwable t) {
            return false;
        }
    }

    private static void callVoid(final Object target, final String name) {
        try {
            target.getClass().getMethod(name).invoke(target);
        } catch (final Throwable ignored) {

        }
    }

    private static boolean call(final Object target, final String name, final boolean value) {
        try {
            final Method method = target.getClass().getMethod(name, boolean.class);
            method.invoke(target, value);
            return true;
        } catch (final Throwable t) {
            return false;
        }
    }

    private static void invoke(final Object target, final Method method, final Object value) {
        if (method == null) {
            return;
        }
        try {
            method.invoke(target, value);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] psl: could not drive a fangsu door", t);
        }
    }
}
