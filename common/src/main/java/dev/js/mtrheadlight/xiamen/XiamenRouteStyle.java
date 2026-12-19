package dev.js.mtrheadlight.xiamen;

import java.awt.Color;
import java.util.Locale;

import dev.js.mtrheadlight.bind.Mtr4Client;
import dev.js.mtrheadlight.decor.DecorConfig;
import org.mtr.core.data.Route;
import org.mtr.mod.client.MinecraftClientData;

public final class XiamenRouteStyle {

    public static final int FALLBACK_RGB = 0x808080;

    public static final int NAME_GREY = XiamenStripPainter.NAME_GREY;

    public static final int TEXT_DARK = XiamenStripPainter.TEXT_DARK;

    private XiamenRouteStyle() {
    }

    public static String shortName(final String raw) {
        if (raw == null) {
            return "";
        }
        final int cut = raw.indexOf("||");
        final String head = cut >= 0 ? raw.substring(0, cut) : raw;
        return head.trim();
    }

    public static String lineNumber(final Route route, final String routeName) {
        final String digits = firstDigits(shortName(routeName));
        if (!digits.isEmpty()) {
            return digits;
        }
        if (route != null) {
            final String number = route.getRouteNumber();
            if (number != null) {
                final String trimmed = number.trim();
                if (!trimmed.isEmpty()) {
                    return trimmed;
                }
            }
        }
        return digits;
    }

    private static String firstDigits(final String text) {
        if (text == null) {
            return "";
        }
        int start = -1;
        for (int i = 0; i < text.length(); ) {
            final int cp = text.codePointAt(i);
            final boolean digit = cp >= 48 && cp <= 57;
            if (digit && start < 0) {
                start = i;
            } else if (!digit && start >= 0) {
                return text.substring(start, i);
            }
            i += Character.charCount(cp);
        }
        return start >= 0 ? text.substring(start) : "";
    }

    public static Route findRoute(final long platformId, final String routeName) {
        final String wanted = shortName(routeName);
        try {
            final MinecraftClientData data = Mtr4Client.data();
            if (data == null) {
                return null;
            }
            for (final Route route : data.routes.toArray(new Route[0])) {
                if (route == null || route.getHidden()) {
                    continue;
                }
                final String name = route.getName();
                if (name == null || !wanted.equals(shortName(name))) {
                    continue;
                }
                if (Mtr4Client.routeServesPlatform(route, platformId)) {
                    return route;
                }
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    public static Route findRouteByName(final String routeName) {
        final String wanted = shortName(routeName);
        if (wanted.isEmpty()) {
            return null;
        }
        try {
            final MinecraftClientData data = Mtr4Client.data();
            if (data == null) {
                return null;
            }
            for (final Route route : data.routes.toArray(new Route[0])) {
                if (route == null || route.getHidden()) {
                    continue;
                }
                final String name = route.getName();
                if (name != null && wanted.equals(shortName(name))) {
                    return route;
                }
            }
        } catch (Throwable ignored) {

        }
        return null;
    }

    public static int lineColor(final DecorConfig cfg, final Route route, final String routeName) {
        final Integer override = overrideColor(cfg, route, routeName);
        if (override != null) {
            return override.intValue();
        }
        if (route != null && (route.getColor() & 0xFFFFFF) != 0) {
            return route.getColor() & 0xFFFFFF;
        }
        return FALLBACK_RGB;
    }

    public static Integer overrideColor(final DecorConfig cfg, final Route route, final String routeName) {
        if (cfg == null || cfg.lineColors == null || cfg.lineColors.isEmpty()) {
            return null;
        }
        final String name = shortName(routeName);
        final String number = lineNumber(route, routeName);
        if (route != null) {
            final Integer byId = lookup(cfg, String.valueOf(route.getId()));
            if (byId != null) {
                return byId;
            }
        }
        final Integer byName = lookup(cfg, name);
        if (byName != null) {
            return byName;
        }
        if (!number.isEmpty()) {
            final Integer byNumber = lookup(cfg, number);
            if (byNumber != null) {
                return byNumber;
            }
            final Integer bySuffix = lookup(cfg, number + "号线");
            if (bySuffix != null) {
                return bySuffix;
            }
        }
        return null;
    }

    private static Integer lookup(final DecorConfig cfg, final String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        final String value = cfg.lineColors.get(key);
        if (value == null) {
            return null;
        }
        final int rgb = DecorConfig.parseColor(value, -1);
        return rgb >= 0 ? Integer.valueOf(rgb) : null;
    }

    public static boolean isLight(final int rgb) {
        return XiamenStripPainter.isLight(rgb);
    }

    public static int contrastText(final int rgb) {
        return XiamenStripPainter.contrastText(rgb);
    }

    public static int onWhiteText(final int rgb) {
        return XiamenStripPainter.onWhiteText(rgb);
    }

    public static int currentNameText(final int rgb) {
        return XiamenStripPainter.currentNameText(rgb);
    }

    public static int darken(final int rgb, final double factor) {
        return XiamenStripPainter.darken(rgb, factor);
    }

    public static String doorLightColor(final DecorConfig cfg, final String lineNumber) {
        if (cfg == null) {
            return DecorConfig.DOOR_LIGHT_ORANGE;
        }
        if (lineNumber != null && cfg.doorLightByLine != null && !cfg.doorLightByLine.isEmpty()) {
            final String key = lineNumber.trim();
            String value = cfg.doorLightByLine.get(key);
            if (value == null && !key.isEmpty()) {
                value = cfg.doorLightByLine.get(key + "号线");
            }
            if (value != null) {
                return DecorConfig.normalizeDoorLightColor(value);
            }
            final String lower = key.toLowerCase(Locale.ROOT);
            if (cfg.doorLightByLine.containsKey(lower)) {
                return DecorConfig.normalizeDoorLightColor(cfg.doorLightByLine.get(lower));
            }
        }
        return DecorConfig.normalizeDoorLightColor(cfg.doorLightColor);
    }

    public static Color awt(final int rgb) {
        return new Color(rgb & 0xFFFFFF);
    }
}
