
package dev.js.mtrheadlight.xiamen.sz;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.js.mtrheadlight.decor.DecorConfig;
import dev.js.mtrheadlight.xiamen.XiamenRouteStyle;
import dev.js.mtrheadlight.xiamen.XiamenStripPainter;
import dev.js.mtrheadlight.bind.Mtr4Routes;
import org.mtr.core.data.Route;

final class ShenzhenRouteData {

    final String[] names;
    final String[] namesEn;
    final int currentIndex;
    final int lineRgb;
    final XiamenStripPainter.Interchange[] interchanges;

    final String terminalCjk;
    final String terminalEn;
    final String lineNumber;

    final String currentCjk;
    final String currentEn;

    final String prevCjk;
    final String prevEn;
    final String nextCjk;
    final String nextEn;

    private ShenzhenRouteData(final String[] names, final String[] namesEn, final int currentIndex,
                              final int lineRgb, final XiamenStripPainter.Interchange[] interchanges,
                              final String terminalCjk, final String terminalEn, final String lineNumber,
                              final String currentCjk, final String currentEn,
                              final String prevCjk, final String prevEn,
                              final String nextCjk, final String nextEn) {
        this.names = names;
        this.namesEn = namesEn;
        this.currentIndex = currentIndex;
        this.lineRgb = lineRgb;
        this.interchanges = interchanges;
        this.terminalCjk = terminalCjk;
        this.terminalEn = terminalEn;
        this.lineNumber = lineNumber;
        this.currentCjk = currentCjk;
        this.currentEn = currentEn;
        this.prevCjk = prevCjk;
        this.prevEn = prevEn;
        this.nextCjk = nextCjk;
        this.nextEn = nextEn;
    }

    boolean hasRoute() {
        return names != null && names.length >= 2;
    }

    static ShenzhenRouteData load(final long platformId) {
        if (platformId == 0L) {
            return null;
        }
        final DecorConfig cfg = DecorConfig.get();
        if (cfg == null || !cfg.xiamenRouteStrip) {
            return null;
        }
        final List<Mtr4Routes.PlatformRouteDetails> all =
                Mtr4Routes.forPlatform(platformId);
        if (all == null || all.isEmpty()) {
            return null;
        }
        final Mtr4Routes.PlatformRouteDetails primary = primaryDetails(all);
        if (primary == null) {
            return null;
        }
        final List<Mtr4Routes.StationDetails> stations = primary.stationDetails;
        if (stations == null || stations.size() < 2) {
            return null;
        }
        final int count = stations.size();
        final String[] names = new String[count];
        final String[] namesEn = new String[count];
        for (int i = 0; i < count; i++) {
            final Mtr4Routes.StationDetails station = stations.get(i);
            final String raw = station == null || station.stationName == null ? "" : station.stationName;
            names[i] = XiamenStripPainter.cjkPart(raw);
            namesEn[i] = XiamenStripPainter.enPart(raw);
        }
        final Route route = XiamenRouteStyle.findRoute(platformId, primary.routeName);
        final int lineRgb = XiamenRouteStyle.lineColor(cfg, route, primary.routeName);
        final XiamenStripPainter.Interchange[] swaps =
                interchanges(cfg, all, stations, primary.routeName, route);

        final StringBuilder cjk = new StringBuilder();
        final StringBuilder en = new StringBuilder();
        for (final Mtr4Routes.PlatformRouteDetails details : all) {
            if (details == null || details.stationDetails == null || details.stationDetails.isEmpty()) {
                continue;
            }
            final int index = clamp(details.currentStationIndex, details.stationDetails.size());
            final Mtr4Routes.StationDetails station = details.stationDetails.get(index);
            final String raw = station == null || station.stationName == null ? "" : station.stationName;
            final String one = XiamenStripPainter.cjkPart(raw);
            final String oneEn = XiamenStripPainter.enPart(raw);
            if (!one.isEmpty() && cjk.indexOf(one) < 0) {
                if (cjk.length() > 0) {
                    cjk.append('／');
                }
                cjk.append(one);
            }
            if (!oneEn.isEmpty() && en.indexOf(oneEn) < 0) {
                if (en.length() > 0) {
                    en.append(" / ");
                }
                en.append(oneEn);
            }
        }

        final int index = clamp(primary.currentStationIndex, count);
        String prevCjk = "";
        String prevEn = "";
        String nextCjk = "";
        String nextEn = "";
        if (index - 1 >= 0) {
            final Mtr4Routes.StationDetails station = stations.get(index - 1);
            final String raw = station == null || station.stationName == null ? "" : station.stationName;
            prevCjk = XiamenStripPainter.cjkPart(raw);
            prevEn = XiamenStripPainter.enPart(raw);
        }
        if (index + 1 < count) {
            final Mtr4Routes.StationDetails station = stations.get(index + 1);
            final String raw = station == null || station.stationName == null ? "" : station.stationName;
            nextCjk = XiamenStripPainter.cjkPart(raw);
            nextEn = XiamenStripPainter.enPart(raw);
        }

        return new ShenzhenRouteData(names, namesEn, primary.currentStationIndex, lineRgb, swaps,
                names[count - 1], namesEn[count - 1],
                XiamenRouteStyle.lineNumber(route, primary.routeName),
                cjk.toString(), en.toString(), prevCjk, prevEn, nextCjk, nextEn);
    }

    private static int clamp(final int index, final int size) {
        return Math.max(0, Math.min(size - 1, index));
    }

    private static Mtr4Routes.PlatformRouteDetails primaryDetails(
            final List<Mtr4Routes.PlatformRouteDetails> all) {
        for (final Mtr4Routes.PlatformRouteDetails details : all) {
            if (details == null) {
                continue;
            }
            if (details.circularState != Route.CircularState.NONE) {
                continue;
            }
            if (details.stationDetails != null && details.stationDetails.size() >= 2) {
                return details;
            }
        }
        return null;
    }

    private static XiamenStripPainter.Interchange[] interchanges(
            final DecorConfig cfg,
            final List<Mtr4Routes.PlatformRouteDetails> allDetails,
            final List<Mtr4Routes.StationDetails> stations,
            final String routeName,
            final Route route) {
        final Set<Integer> ownColors = new HashSet<>();
        final Set<String> ownNames = new HashSet<>();
        if (allDetails != null) {
            for (final Mtr4Routes.PlatformRouteDetails details : allDetails) {
                if (details == null) {
                    continue;
                }
                ownColors.add(Integer.valueOf(details.routeColor & 0xFFFFFF));
                ownNames.add(XiamenRouteStyle.shortName(details.routeName));
            }
        }
        ownColors.add(Integer.valueOf(XiamenRouteStyle.lineColor(cfg, route, routeName) & 0xFFFFFF));
        ownNames.add(XiamenRouteStyle.shortName(routeName));

        final List<XiamenStripPainter.Interchange> found = new ArrayList<>();
        for (int i = 0; i < stations.size(); i++) {
            final Mtr4Routes.StationDetails station = stations.get(i);
            final List<Mtr4Routes.ColorNameTuple> tuples = station == null
                    ? Collections.<Mtr4Routes.ColorNameTuple>emptyList()
                    : foreignTuples(station.interchangeRoutes, ownColors, ownNames);
            for (final Mtr4Routes.ColorNameTuple tuple : tuples) {
                final Route swapRoute = XiamenRouteStyle.findRouteByName(tuple.name);
                final Integer override = XiamenRouteStyle.overrideColor(cfg, swapRoute, tuple.name);
                final int rgb;
                if (override != null) {
                    rgb = override.intValue();
                } else if ((tuple.color & 0xFFFFFF) != 0) {
                    rgb = tuple.color & 0xFFFFFF;
                } else {
                    rgb = XiamenRouteStyle.lineColor(cfg, swapRoute, tuple.name);
                }

                found.add(XiamenStripPainter.Interchange.ofLine(i, rgb,
                        XiamenRouteStyle.lineNumber(swapRoute, tuple.name), tuple.name));
            }
        }
        return found.isEmpty() ? null : found.toArray(new XiamenStripPainter.Interchange[0]);
    }

    private static List<Mtr4Routes.ColorNameTuple> foreignTuples(
            final Collection<Mtr4Routes.ColorNameTuple> tuples,
            final Set<Integer> ownColors, final Set<String> ownNames) {
        if (tuples == null || tuples.isEmpty()) {
            return Collections.emptyList();
        }
        final List<Mtr4Routes.ColorNameTuple> found = new ArrayList<>();
        for (final Mtr4Routes.ColorNameTuple tuple : tuples) {
            if (tuple == null || tuple.name == null || tuple.name.isEmpty()) {
                continue;
            }
            if (ownColors.contains(Integer.valueOf(tuple.color & 0xFFFFFF))
                    || ownNames.contains(XiamenRouteStyle.shortName(tuple.name))) {
                continue;
            }
            boolean dup = false;
            for (final Mtr4Routes.ColorNameTuple kept : found) {
                if ((kept.color & 0xFFFFFF) == (tuple.color & 0xFFFFFF)
                        && XiamenRouteStyle.shortName(kept.name)
                        .equals(XiamenRouteStyle.shortName(tuple.name))) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                found.add(tuple);
            }
        }
        found.sort((a, b) -> Integer.compare(a.color & 0xFFFFFF, b.color & 0xFFFFFF));
        return found;
    }
}
