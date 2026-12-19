
package dev.js.mtrheadlight.xiamen.ticket;

import dev.js.mtrheadlight.platform.RegistryCompat;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.xiamen.XiamenObjects;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class XiamenTicketGateSounds {

    public static final Identifier CRT_TICKET_ID = new Identifier(XiamenObjects.NAMESPACE, "crt_ticket");

    public static final Identifier CRT_TICKET_ERROR_ID =
            new Identifier(XiamenObjects.NAMESPACE, "crt_ticket_error");

    public static SoundEvent CRT_TICKET;
    public static SoundEvent CRT_TICKET_ERROR;

    private static boolean registered;

    private XiamenTicketGateSounds() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;

        CRT_TICKET = RegistryCompat.register(Registries.SOUND_EVENT, CRT_TICKET_ID, SoundEvent.of(CRT_TICKET_ID));
        CRT_TICKET_ERROR = RegistryCompat.register(Registries.SOUND_EVENT, CRT_TICKET_ERROR_ID,
                SoundEvent.of(CRT_TICKET_ERROR_ID));

        LteLog.LOGGER.info("[lte] ticket gate sounds: {} / {}", CRT_TICKET_ID, CRT_TICKET_ERROR_ID);
    }
}
