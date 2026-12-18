package dev.js.mtrheadlight.client;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public final class RenderDistance {

    private static final int MIN = 64;
    private static final int MAX = 512;

    private RenderDistance() {
    }

    public static int blocks() {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.options == null) {
            return MIN;
        }
        final int chunks = client.options.getViewDistance().getValue();
        return Math.max(MIN, Math.min(MAX, chunks * 16 + 32));
    }

    public static boolean inRange(final BlockEntity entity, final Vec3d cameraPos) {
        final double d = blocks();
        final Vec3d center = Vec3d.ofCenter(entity.getPos());
        return center.squaredDistanceTo(cameraPos) < d * d;
    }
}
