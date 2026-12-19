package dev.js.mtrheadlight.bind;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongAVLTreeSet;
import org.mtr.mod.block.BlockArrivalProjectorBase;
import org.mtr.mod.block.BlockPIDSBase;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class MtrTiles {

    private static final String PROJECTOR = "org.mtr.mod.block.BlockArrivalProjectorBase$BlockEntityArrivalProjectorBase";

    private static final int PUSH_RADIUS = 64;

    private static final double PUSH_RADIUS_SQ = (double) PUSH_RADIUS * PUSH_RADIUS;

    private MtrTiles() {
    }

    public static boolean isProjector(final Object tile) {
        if (tile == null) {
            return false;
        }
        return tile instanceof BlockArrivalProjectorBase.BlockEntityArrivalProjectorBase
                || hasSupertype(tile.getClass(), PROJECTOR);
    }

    public static boolean isPids(final Object tile) {
        if (tile == null) {
            return false;
        }
        return tile instanceof BlockPIDSBase.BlockEntityBase || hasSupertype(tile.getClass(), "org.mtr.mod.block.BlockPIDSBase$BlockEntityBase");
    }

    private static boolean hasSupertype(final Class<?> type, final String name) {
        for (Class<?> cursor = type; cursor != null; cursor = cursor.getSuperclass()) {
            if (cursor.getName().equals(name)) {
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

    private static Set<Long> toIds(final Object tile) {
        try {
            if (!(tile instanceof BlockPIDSBase.BlockEntityBase entity)) {
                return Collections.emptySet();
            }
            final LongAVLTreeSet raw = entity.getPlatformIds();
            if (raw == null) {
                return Collections.emptySet();
            }
            final Set<Long> out = new LinkedHashSet<>();
            for (final long id : raw.toLongArray()) {
                out.add(Long.valueOf(id));
            }
            return out;
        } catch (Throwable t) {
            return Collections.emptySet();
        }
    }

    private static LongAVLTreeSet toSet(final Collection<Long> ids) {
        final LongAVLTreeSet set = new LongAVLTreeSet();
        if (ids != null) {
            for (final Long id : ids) {
                if (id != null) {
                    set.add(id.longValue());
                }
            }
        }
        return set;
    }

    public static Set<Long> projectorPlatformIds(final Object tile) {
        return toIds(tile);
    }

    public static boolean projectorSetPlatforms(final Object tile, final Collection<Long> ids) {
        if (!isProjector(tile)) {
            LteLog.LOGGER.info("[lte] projector setData: tile={} is not a projector -> skip", describe(tile));
            return false;
        }
        try {
            if (!(tile instanceof BlockPIDSBase.BlockEntityBase entity)) {
                return false;
            }
            final int max = entity.maxArrivals;
            final String[] messages = new String[max];
            final boolean[] hideArrival = new boolean[max];
            for (int i = 0; i < max; i++) {
                messages[i] = entity.getMessage(i);
                hideArrival[i] = entity.getHideArrival(i);
            }
            final int page = entity.getDisplayPage();
            entity.setData(messages, hideArrival, toSet(ids), page);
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

    public static Set<Long> pidsPlatformIds(final Object tile) {
        return toIds(tile);
    }

    public static String[] pidsMessages(final Object tile) {
        try {
            if (!(tile instanceof BlockPIDSBase.BlockEntityBase entity)) {
                return new String[0];
            }
            final String[] out = new String[entity.maxArrivals];
            for (int i = 0; i < out.length; i++) {
                out[i] = entity.getMessage(i);
            }
            return out;
        } catch (Throwable t) {
            return new String[0];
        }
    }

    public static boolean pidsSetPlatforms(final Object tile, final Collection<Long> ids) {
        if (!isPids(tile)) {
            LteLog.LOGGER.info("[lte] pids setData: tile={} is not a PIDS -> skip", describe(tile));
            return false;
        }
        try {
            if (!(tile instanceof BlockPIDSBase.BlockEntityBase entity)) {
                return false;
            }
            final int max = entity.maxArrivals;
            final String[] messages = new String[max];
            final boolean[] hideArrival = new boolean[max];
            for (int i = 0; i < max; i++) {
                messages[i] = entity.getMessage(i);
                hideArrival[i] = entity.getHideArrival(i);
            }
            final int page = entity.getDisplayPage();
            entity.setData(messages, hideArrival, toSet(ids), page);
            LteLog.LOGGER.info("[lte] pids setData: tile={} wrote {} ids={} page={}",
                    describe(tile), Integer.valueOf(ids.size()), ids, Integer.valueOf(page));
            return true;
        } catch (Throwable t) {
            final Throwable cause = t.getCause() == null ? t : t.getCause();
            LteLog.LOGGER.info("[lte] pids setData: failed: {}: {}",
                    cause.getClass().getName(), cause.getMessage());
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
        return pidsSetPlatforms(tile, Collections.singletonList(Long.valueOf(platformId)));
    }
}
