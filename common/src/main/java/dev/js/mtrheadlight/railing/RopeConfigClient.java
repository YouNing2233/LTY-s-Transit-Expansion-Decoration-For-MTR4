
package dev.js.mtrheadlight.railing;

import dev.architectury.networking.NetworkManager;

public final class RopeConfigClient {

    private static volatile RopeConfig current = new RopeConfig();

    private RopeConfigClient() {
    }

    public static RopeConfig current() {
        return current;
    }

    public static void set(final RopeConfig cfg) {
        final RopeConfig copy = cfg == null ? new RopeConfig() : cfg.copy();
        copy.clamp();
        current = copy;
    }

    public static void clear() {
        current = new RopeConfig();
    }

    public static void save(final RopeConfig cfg) {
        final RopeConfig copy = cfg == null ? new RopeConfig() : cfg.copy();
        copy.clamp();
        current = copy;
        try {
            if (NetworkManager.canServerReceive(RopeFenceNet.ID)) {
                NetworkManager.sendToServer(RopeFenceNet.ID, RopeFenceNet.savePacket(copy));
            }
        } catch (final Throwable ignored) {

        }
    }
}
