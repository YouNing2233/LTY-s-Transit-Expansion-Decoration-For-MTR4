package dev.js.mtrheadlight.xiamen.fangsu;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public final class FangsuPsdSoundsClient {

    private static boolean logged;

    private FangsuPsdSoundsClient() {
    }

    public static void play(final BlockPos pos, final int action) {
        if (action != 1 && action != 2) {
            return;
        }
        if (FangsuPsdSounds.BRT_DOOR == null) {
            return;
        }
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getSoundManager() == null) {
            return;
        }
        client.getSoundManager().play(new PositionedSoundInstance(
                FangsuPsdSounds.BRT_DOOR, SoundCategory.BLOCKS, 1.0F, 1.0F,
                Random.create(), pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D));
        if (!logged) {
            logged = true;
            LteLog.LOGGER.info("[lte] fangsu psd door sound: played {} at {}", Integer.valueOf(action), pos);
        }
    }
}
