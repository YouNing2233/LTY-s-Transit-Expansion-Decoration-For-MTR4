package dev.js.mtrheadlight.bind;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class MtrTiles {

    private static final String PROJECTOR = "mtr.block.BlockArrivalProjectorBase$TileEntityArrivalProjectorBase";
    private static final String PIDS = "mtr.data.IPIDS$TileEntityPIDS";

    private static final int PUSH_RADIUS = 64;
    private static final double PUSH_RADIUS_SQ = (double) PUSH_RADIUS * PUSH_RADIUS;

    public record PidsTile(Object tile, BlockPos pos) {
    }

    private MtrTiles() {
    }

    public static boolean isProjector(final Object tile) {
        if (tile == null) {
            return false;
        }

        return hasSupertype(tile.getClass(), PROJECTOR) || hasSupertypeNamed(tile.getClass(), "TileEntityArrivalProjector");
    }

    public static boolean isPids(final Object tile) {
        if (tile == null) {
            return false;
        }

        try {
            if (tile instanceof mtr.data.IPIDS.TileEntityPIDS) {
                return true;
            }
        } catch (Throwable ignored) {

        }

        return hasSupertype(tile.getClass(), PIDS);
    }

    private static boolean hasSupertype(final Class<?> type, final String name) {
        for (Class<?> cursor = type; cursor != null; cursor = cursor.getSuperclass()) {
            if (cursor.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSupertypeNamed(final Class<?> type, final String fragment) {
        for (Class<?> cursor = type; cursor != null; cursor = cursor.getSuperclass()) {
            final String simple = cursor.getSimpleName();
            if (simple != null && simple.contains(fragment)) {
                return true;
            }
        }
        return false;
    }

    public static Object tileAt(final World world, final BlockPos pos) {
        try {
            return world.getBlockEntity(pos);
        } catch (Throwable t) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public static Set<Long> projectorPlatformIds(final Object tile) {
        try {
            final Object value = method(tile, "getPlatformIds").invoke(tile);
            return value instanceof Set ? new LinkedHashSet<>((Set<Long>) value) : Collections.emptySet();
        } catch (Throwable t) {
            return Collections.emptySet();
        }
    }

    public static boolean projectorSetPlatforms(final Object tile, final Collection<Long> ids) {
        if (!isProjector(tile)) {
            LteLog.LOGGER.info("[lte] projector setData: tile={} is not a projector -> skip",
                    describe(tile));
            return false;
        }
        final int page;
        try {
            page = ((Number) method(tile, "getDisplayPage").invoke(tile)).intValue();
        } catch (Throwable t) {
            LteLog.LOGGER.info("[lte] projector setData: getDisplayPage failed: {}", t.toString());
            return false;
        }
        try {
            method(tile, "setData", Set.class, int.class)
                    .invoke(tile, new HashSet<>(ids), Integer.valueOf(page));
            LteLog.LOGGER.info("[lte] projector setData: tile={} wrote {} ids={} page={}",
                    describe(tile), Integer.valueOf(ids.size()), ids, Integer.valueOf(page));
            return true;
        } catch (Throwable t) {
            final Throwable cause = t.getCause() == null ? t : t.getCause();
            LteLog.LOGGER.info("[lte] projector setData: invoke failed: {}: {}",
                    cause.getClass().getName(), cause.getMessage());
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public static Set<Long> pidsPlatformIds(final Object tile) {
        try {
            final Object value = method(tile, "getPlatformIds").invoke(tile);
            return value instanceof Set ? new LinkedHashSet<>((Set<Long>) value) : Collections.emptySet();
        } catch (Throwable t) {
            return Collections.emptySet();
        }
    }

    public static String[] pidsMessages(final Object tile) {
        try {
            final Field field = tile.getClass().getField("messages");
            final Object value = field.get(tile);
            return value instanceof String[] ? ((String[]) value).clone() : new String[0];
        } catch (Throwable t) {
            return new String[0];
        }
    }

    public static boolean pidsSetPlatforms(final Object tile, final Collection<Long> ids) {
        if (!isPids(tile)) {
            LteLog.LOGGER.info("[lte] pids setData: tile={} is not a PIDS -> skip", describe(tile));
            return false;
        }
        String step = "messages";
        try {
            final String[] messages = pidsMessages(tile);
            step = "getMaxArrivals";
            final int max = ((Number) method(tile, "getMaxArrivals").invoke(tile)).intValue();
            final boolean[] hideArrival = new boolean[max];
            step = "getHideArrival";
            final Method hide = method(tile, "getHideArrival", int.class);
            for (int i = 0; i < max; i++) {
                hideArrival[i] = Boolean.TRUE.equals(hide.invoke(tile, Integer.valueOf(i)));
            }
            step = "getDisplayPage";
            final int page = ((Number) method(tile, "getDisplayPage").invoke(tile)).intValue();
            step = "setData";
            method(tile, "setData", String[].class, boolean[].class, Set.class, int.class)
                    .invoke(tile, messages, hideArrival, new HashSet<>(ids), Integer.valueOf(page));
            LteLog.LOGGER.info("[lte] pids setData: tile={} wrote {} ids={} page={}",
                    describe(tile), Integer.valueOf(ids.size()), ids, Integer.valueOf(page));
            return true;
        } catch (Throwable t) {

            final Throwable cause = t.getCause() == null ? t : t.getCause();
            LteLog.LOGGER.info("[lte] pids setData: step={} failed: {}: {}",
                    step, cause.getClass().getName(), cause.getMessage());
            return false;
        }
    }

    public static boolean pushToClients(final ServerWorld world, final Object tile, final BlockPos pos) {
        if (world == null || pos == null || !(tile instanceof BlockEntity entity)) {
            return false;
        }
        try {
            final BlockEntityUpdateS2CPacket packet = BlockEntityUpdateS2CPacket.create(entity);
            final double x = pos.getX() + 0.5D;
            final double y = pos.getY() + 0.5D;
            final double z = pos.getZ() + 0.5D;
            boolean sent = false;
            for (final ServerPlayerEntity player : world.getPlayers()) {
                if (player.squaredDistanceTo(x, y, z) <= PUSH_RADIUS_SQ) {
                    player.networkHandler.sendPacket(packet);
                    sent = true;
                }
            }
            return sent;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void markChunkSaved(final World world, final BlockPos pos) {
        if (world == null || pos == null) {
            return;
        }
        try {
            world.getWorldChunk(pos).setNeedsSaving(true);
        } catch (Throwable ignored) {

        }
    }

    private static Method method(final Object target, final String name, final Class<?>... parameters)
            throws NoSuchMethodException {
        return target.getClass().getMethod(name, parameters);
    }

    public static String describe(final Object tile) {
        if (tile == null) {
            return "null";
        }
        final StringBuilder out = new StringBuilder();
        for (Class<?> cursor = tile.getClass(); cursor != null && cursor != Object.class;
             cursor = cursor.getSuperclass()) {
            if (out.length() > 0) {
                out.append(" <- ");
            }
            out.append(cursor.getName());
        }
        return out.toString();
    }

    public static String join(final Collection<Long> ids) {
        final StringBuilder out = new StringBuilder();
        for (final Long id : ids) {
            if (out.length() > 0) {
                out.append(", ");
            }
            out.append(id);
        }
        return out.toString();
    }

    public static boolean pidsBindSingle(final Object tile, final long platformId) {
        return pidsSetPlatforms(tile, Collections.singletonList(platformId));
    }
}
