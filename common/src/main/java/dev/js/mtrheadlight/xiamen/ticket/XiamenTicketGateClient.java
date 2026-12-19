
package dev.js.mtrheadlight.xiamen.ticket;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;

public final class XiamenTicketGateClient {

    private XiamenTicketGateClient() {
    }

    public static void register() {
        try {
            BlockEntityRendererRegistry.register(XiamenTicketGates.entityType(), XiamenTicketGateRenderer::new);
            LteLog.LOGGER.info("[lte] ticket gate renderer registered: {} ({} gates + {} side shells, rawmodels)",
                    XiamenTicketGateRenderer.class.getSimpleName(), XiamenTicketGates.gates().size(),
                    XiamenTicketGates.sides().size());
        } catch (Throwable t) {
            LteLog.LOGGER.error("[lte] could not register the ticket gate renderer", t);
        }
    }
}
