package dev.js.mtrheadlight.pole;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.mtr.core.data.Position;
import org.mtr.core.data.Station;
import org.mtr.mod.client.MinecraftClientData;

public final class PoleColors {

    public static final int WHITE = 0xFFFFFFFF;

    public static final int SCAN_RADIUS = 24;

    private static boolean loggedFailure;

    private PoleColors() {
    }

    public static int resolve(final World world, final BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        try {
            if (world.isClient) {
                return PoleColorsClient.resolve(pos);
            }
            return 0;
        } catch (final Throwable t) {
            if (!loggedFailure) {
                loggedFailure = true;
                LteLog.LOGGER.warn("[lte] pole: could not resolve the station colour at {}", pos, t);
            }
            return 0;
        }
    }

    public static int resolveLine(final World world, final BlockPos pos) {
        if (world == null || pos == null) {
            return 0;
        }
        try {
            if (world.isClient) {
                return PoleColorsClient.resolveLine(pos);
            }
            return 0;
        } catch (final Throwable t) {
            return 0;
        }
    }

    public static Station findStation(final BlockPos pos) {
        if (pos == null) {
            return null;
        }
        try {
            final MinecraftClientData data = MinecraftClientData.getInstance();
            if (data == null) {
                return null;
            }
            final Position position = new Position(pos.getX(), pos.getY(), pos.getZ());
            for (final Station station : data.stations.toArray(new Station[0])) {
                if (station != null && station.inArea(position)) {
                    return station;
                }
            }
            Station best = null;
            double bestDistance = Double.MAX_VALUE;
            for (final Station station : data.stations.toArray(new Station[0])) {
                if (station == null) {
                    continue;
                }
                final Position center = station.getCenter();
                if (center == null) {
                    continue;
                }
                if (Math.abs(center.getX() - pos.getX()) > SCAN_RADIUS
                        || Math.abs(center.getY() - pos.getY()) > SCAN_RADIUS
                        || Math.abs(center.getZ() - pos.getZ()) > SCAN_RADIUS) {
                    continue;
                }
                final double dx = center.getX() - pos.getX();
                final double dy = center.getY() - pos.getY();
                final double dz = center.getZ() - pos.getZ();
                final double distance = dx * dx + dy * dy + dz * dz;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = station;
                }
            }
            return best;
        } catch (final Throwable ignored) {
            return null;
        }
    }
}
