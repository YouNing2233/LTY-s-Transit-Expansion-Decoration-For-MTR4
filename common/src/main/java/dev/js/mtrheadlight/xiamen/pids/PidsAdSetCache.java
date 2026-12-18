
package dev.js.mtrheadlight.xiamen.pids;

import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class PidsAdSetCache {

    private static volatile PidsAdSet current;

    private static volatile PidsAdSet resolvedFor;
    private static volatile List<PidsXiamenAds.Ad> resolved;

    private PidsAdSetCache() {
    }

    public static PidsAdSet get() {
        final PidsAdSet set = current;
        return set == null ? new PidsAdSet() : set.copy();
    }

    public static void set(final PidsAdSet set) {
        current = set == null ? null : set.copy();
    }

    public static void clear() {
        current = null;
    }

    public static void save(final PidsAdSet set) {
        final PidsAdSet copy = set == null ? new PidsAdSet() : set.copy();
        current = copy;
        try {
            if (ClientPlayNetworking.canSend(PidsAdSetNet.ID)) {
                ClientPlayNetworking.send(PidsAdSetNet.ID, PidsAdSetNet.savePacket(copy));
            }
        } catch (final Throwable ignored) {

        }
    }

    public static List<PidsXiamenAds.Ad> activeAds() {
        final PidsAdSet set = current;
        if (set == null || !set.enabled()) {
            return null;
        }
        if (set == resolvedFor) {
            return resolved;
        }
        List<PidsXiamenAds.Ad> out;
        try {
            out = set.resolve();
        } catch (final Throwable ignored) {
            out = null;
        }
        resolvedFor = set;
        resolved = out;
        return out;
    }

    public static void invalidate() {
        resolvedFor = null;
        resolved = null;
    }
}
