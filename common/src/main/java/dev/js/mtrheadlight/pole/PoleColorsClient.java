package dev.js.mtrheadlight.pole;

import net.minecraft.util.math.BlockPos;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Route;
import org.mtr.core.data.Station;
import org.mtr.mod.client.MinecraftClientData;

final class PoleColorsClient {

    private PoleColorsClient() {
    }

    static int resolveLine(final BlockPos pos) {
        if (pos == null) {
            return 0;
        }
        final Station station = PoleColors.findStation(pos);
        if (station == null) {
            return 0;
        }
        return routeColor(station);
    }

    static int resolve(final BlockPos pos) {
        if (pos == null) {
            return 0;
        }
        final Station station = PoleColors.findStation(pos);
        if (station == null) {
            return 0;
        }
        final int stationRgb = station.getColor() & 0xFFFFFF;
        if (stationRgb != 0) {
            return stationRgb;
        }
        return routeColor(station);
    }

    private static int routeColor(final Station station) {
        int best = 0;
        try {
            for (final Platform platform : station.savedRails.toArray(new Platform[0])) {
                if (platform == null) {
                    continue;
                }
                for (final int color : platform.routeColors.toIntArray()) {
                    final int rgb = color & 0xFFFFFF;
                    if (rgb != 0 && (best == 0 || rgb < best)) {
                        best = rgb;
                    }
                }
                if (best == 0) {
                    for (final Route route : platform.routes.toArray(new Route[0])) {
                        if (route == null) {
                            continue;
                        }
                        final int rgb = route.getColor() & 0xFFFFFF;
                        if (rgb != 0 && (best == 0 || rgb < best)) {
                            best = rgb;
                        }
                    }
                }
            }
        } catch (final Throwable ignored) {

        }
        return best;
    }
}
