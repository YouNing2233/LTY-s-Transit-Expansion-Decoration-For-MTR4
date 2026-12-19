
package dev.js.mtrheadlight.bind;

import java.util.ArrayList;
import java.util.List;

import org.mtr.core.data.Route;
import org.mtr.core.data.SimplifiedRoute;
import org.mtr.core.data.SimplifiedRoutePlatform;
import org.mtr.mod.client.MinecraftClientData;

public final class Mtr4Routes {

    private Mtr4Routes() {
    }

    public static final class ColorNameTuple {

        public final int color;

        public final String name;

        public ColorNameTuple(final int color, final String name) {
            this.color = color;
            this.name = name;
        }
    }

    public static final class StationDetails {

        public final String stationName;

        public final long stationId;

        public final long platformId;

        public final List<ColorNameTuple> interchangeRoutes;

        public StationDetails(final String stationName, final long stationId, final long platformId,
                              final List<ColorNameTuple> interchangeRoutes) {
            this.stationName = stationName == null ? "" : stationName;
            this.stationId = stationId;
            this.platformId = platformId;
            this.interchangeRoutes = interchangeRoutes;
        }
    }

    public static final class PlatformRouteDetails {

        public final String routeName;

        public final int routeColor;

        public final Route.CircularState circularState;

        public final int currentStationIndex;

        public final List<StationDetails> stationDetails;

        public final long routeId;

        public PlatformRouteDetails(final String routeName, final int routeColor,
                                    final Route.CircularState circularState, final int currentStationIndex,
                                    final List<StationDetails> stationDetails, final long routeId) {
            this.routeName = routeName == null ? "" : routeName;
            this.routeColor = routeColor;
            this.circularState = circularState == null ? Route.CircularState.NONE : circularState;
            this.currentStationIndex = currentStationIndex;
            this.stationDetails = stationDetails;
            this.routeId = routeId;
        }
    }

    public static List<PlatformRouteDetails> forPlatform(final long platformId) {
        final List<PlatformRouteDetails> out = new ArrayList<>();
        if (platformId == 0L) {
            return out;
        }
        try {
            final MinecraftClientData data = Mtr4Client.data();
            if (data == null) {
                return out;
            }
            for (final SimplifiedRoute route : data.simplifiedRoutes) {
                if (route == null) {
                    continue;
                }
                final int index = route.getPlatformIndex(platformId);
                if (index < 0) {
                    continue;
                }
                final List<StationDetails> stations = new ArrayList<>();
                for (final SimplifiedRoutePlatform platform : route.getPlatforms()) {
                    if (platform == null) {
                        continue;
                    }
                    final List<ColorNameTuple> interchanges = new ArrayList<>();
                    try {
                        platform.forEach((color, names) -> names.forEach(name ->
                                interchanges.add(new ColorNameTuple(color, name))));
                    } catch (Throwable ignored) {

                    }
                    stations.add(new StationDetails(platform.getStationName(), platform.getStationId(),
                            platform.getPlatformId(), interchanges));
                }
                out.add(new PlatformRouteDetails(route.getName(), route.getColor(), route.getCircularState(),
                        index, stations, route.getId()));
            }
        } catch (Throwable ignored) {

        }
        return out;
    }
}
