
package dev.js.mtrheadlight.machine;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MachineConfigClient {

    private static boolean initialised;

    private MachineConfigClient() {
    }

    public static void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, MachineConfigNet.CHANNEL_OPEN, (buf, context) -> {
                final net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
                final BlockPos pos = buf.readBlockPos();
                final int mode = buf.readVarInt();
                final int source = buf.readVarInt();
                final int custom = buf.readInt();
                final int line = buf.readInt();
                final int textColor = buf.readInt();
                final String text = buf.readString(256);
                final int displayMode = buf.readVarInt();
                final int fitMode = buf.readVarInt();
                final int align = buf.readVarInt();
                final int caps = buf.readVarInt();
                final long stationId = buf.readLong();
                final int stationColor = buf.readInt();
                final long lineId = buf.readLong();
                final int kind = buf.readVarInt();
                final boolean configured = buf.readBoolean();
                final MachineConfig config = new MachineConfig(mode, source, custom, line,
                        textColor, text, displayMode, align, fitMode, caps,
                        stationId, stationColor, lineId);
                context.queue(() -> client.setScreen(
                        new MachineConfigScreen(pos, config, kind, configured)));
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] machine config panel unavailable on the client", t);
        }
    }

    private static List<RouteChoice> routeChoices(final BlockPos pos) {
        final Map<Integer, RouteChoice> choices = new LinkedHashMap<>();
        try {
            final long platformId = dev.js.mtrheadlight.bind.Mtr4Client.closePlatformId(pos, 3, 3);
            final org.mtr.core.data.Station station = platformId == 0L ? null
                    : dev.js.mtrheadlight.bind.Mtr4Client.stationOfPlatform(platformId);
            if (station != null) {
                for (final org.mtr.core.data.Route route : dev.js.mtrheadlight.bind.Mtr4Client.routesOfStation(station)) {
                    final int rgb = route.getColor() & 0xFFFFFF;
                    if (rgb != 0) {
                        choices.putIfAbsent(rgb, new RouteChoice(rgb, route.getName()));
                    }
                }
            }
        } catch (final Throwable ignored) {

        }
        if (choices.isEmpty()) {
            try {
                final org.mtr.mod.client.MinecraftClientData data = dev.js.mtrheadlight.bind.Mtr4Client.data();
                if (data != null) {
                    for (final org.mtr.core.data.Route route : data.routes.toArray(new org.mtr.core.data.Route[0])) {
                        final int rgb = route.getColor() & 0xFFFFFF;
                        if (rgb != 0) {
                            choices.putIfAbsent(rgb, new RouteChoice(rgb, route.getName()));
                        }
                    }
                }
            } catch (final Throwable ignored) {

            }
        }
        return new ArrayList<>(choices.values());
    }
}
