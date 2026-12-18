package dev.js.mtrheadlight;

import net.minecraft.client.MinecraftClient;

public final class McCompat {
    private McCompat() {
    }

    public static int viewDistanceChunks() {
        try {
            return MinecraftClient.getInstance().options.getViewDistance().getValue();
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
