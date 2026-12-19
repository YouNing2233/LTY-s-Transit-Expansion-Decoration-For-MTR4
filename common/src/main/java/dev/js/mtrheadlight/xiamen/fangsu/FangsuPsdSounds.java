
package dev.js.mtrheadlight.xiamen.fangsu;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.LteLog;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class FangsuPsdSounds {

    public static final Identifier BRT_DOOR_ID =
            new Identifier(FangsuPsdBlocks.NAMESPACE, "brt_door");

    public static SoundEvent BRT_DOOR;

    private static boolean registered;

    private FangsuPsdSounds() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        BRT_DOOR = RegistryCompat.register(Registries.SOUND_EVENT, BRT_DOOR_ID, SoundEvent.of(BRT_DOOR_ID));

        LteLog.LOGGER.info("[lte] fangsu psd door sound: {}", BRT_DOOR_ID);
    }
}
