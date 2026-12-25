
package dev.js.mtrheadlight.dashboard;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;

public final class DashboardClient {

    private static boolean registered;

    private DashboardClient() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, DashboardNet.ID, (buf, context) -> {
                final DashboardSettings settings;
                try {
                    if (buf.readByte() != DashboardNet.KIND_SNAPSHOT) {
                        return;
                    }
                    settings = DashboardSettings.readBuf(buf);
                } catch (final Throwable t) {
                    LteLog.LOGGER.warn("[lte] dashboard: bad snapshot packet", t);
                    return;
                }
                context.queue(() -> DashboardCache.set(settings));
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] dashboard: could not register the client receiver", t);
        }
        try {
            ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(client -> DashboardCache.clear());
        } catch (final Throwable ignored) {

        }
    }

    public static void save(final DashboardSettings s) {
        final DashboardSettings copy = s == null ? new DashboardSettings() : s.copy();
        DashboardCache.set(copy);
        try {
            if (NetworkManager.canServerReceive(DashboardNet.ID)) {
                NetworkManager.sendToServer(DashboardNet.ID, DashboardNet.savePacket(copy));
            }
        } catch (final Throwable ignored) {

        }
    }
}
