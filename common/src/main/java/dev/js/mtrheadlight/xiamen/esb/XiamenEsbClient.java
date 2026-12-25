
package dev.js.mtrheadlight.xiamen.esb;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.bind.Mtr4Client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.LinkedHashMap;
import java.util.Map;

public final class XiamenEsbClient {

    private static final int COLOR = 0xFF5555;

    private static final int COLOR_RECOVERED = 0xFF55FF55;

    private static final long RECOVERED_MILLIS = 5000L;

    private static long recoveredUntil;

    private static final int BASE_Y_OFFSET = 59;

    private static final int LINE_HEIGHT = 12;

    private static final Map<Long, String> ALERTS = new LinkedHashMap<>();

    private static boolean clientRegistered;

    private XiamenEsbClient() {
    }

    public static void register() {
        if (clientRegistered) {
            return;
        }
        clientRegistered = true;

        try {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, XiamenEsbNet.CHANNEL, (buf, context) -> {
                final byte kind = buf.readByte();
                final long platformId;
                final String text;
                final long[] ids;
                final String[] texts;
                if (kind == XiamenEsbNet.KIND_SET) {
                    platformId = buf.readLong();
                    text = buf.readString(32767);
                    ids = null;
                    texts = null;
                } else if (kind == XiamenEsbNet.KIND_CLEAR) {
                    platformId = buf.readLong();
                    text = null;
                    ids = null;
                    texts = null;
                } else if (kind == XiamenEsbNet.KIND_SYNC) {
                    final int count = buf.readVarInt();
                    ids = new long[count];
                    texts = new String[count];
                    for (int i = 0; i < count; i++) {
                        ids[i] = buf.readLong();
                        texts[i] = buf.readString(32767);
                    }
                    platformId = 0L;
                    text = null;
                } else {
                    return;
                }
                context.queue(() -> apply(kind, platformId, text, ids, texts));
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] esb alert channel unavailable on the client", t);
        }

        try {
            ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(client -> {
                ALERTS.clear();
                recoveredUntil = 0L;
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] esb alert disconnect hook unavailable", t);
        }

        try {
            ClientGuiEvent.RENDER_HUD.register((final DrawContext context, final float tickDelta) ->
                    render(context, tickDelta));
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] esb alert hud renderer unavailable", t);
        }

        try {
            ClientTickEvent.CLIENT_POST.register(client -> {
                if (client.world == null && (!ALERTS.isEmpty() || recoveredUntil != 0L)) {
                    ALERTS.clear();
                    recoveredUntil = 0L;
                }
            });
        } catch (final Throwable t) {
            LteLog.LOGGER.debug("[lte] esb alert tick hook unavailable", t);
        }
    }

    public static void requestTrigger(final BlockPos pos) {
        if (pos == null) {
            return;
        }
        try {
            final long platformId = Mtr4Client.closePlatformId(pos, 6, 6);
            final org.mtr.core.data.Platform platform = Mtr4Client.platformById(platformId);
            final org.mtr.core.data.Station station = Mtr4Client.stationOfPlatform(platformId);
            final String platformName = platform == null || platform.getStationName() == null
                    ? "" : platform.getStationName();
            final String stationName = station != null && station.getName() != null
                    ? station.getName() : platformName;
            String routes = "";
            if (platformId != 0L) {
                final StringBuilder builder = new StringBuilder();
                for (final org.mtr.core.data.Route route : Mtr4Client.routesOfPlatform(platformId)) {
                    final String name = route == null ? null : route.getName();
                    if (name == null || name.isBlank()) {
                        continue;
                    }
                    if (builder.length() > 0) {
                        builder.append("、");
                    }
                    builder.append(name);
                }
                routes = builder.toString();
            }
            if (!NetworkManager.canServerReceive(XiamenEsbNet.CHANNEL)) {
                return;
            }
            final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
            buf.writeByte(XiamenEsbNet.KIND_TRIGGER);
            buf.writeBlockPos(pos);
            buf.writeLong(platformId);
            buf.writeString(stationName, 32767);
            buf.writeString(platformName, 32767);
            buf.writeString(routes, 32767);
            NetworkManager.sendToServer(XiamenEsbNet.CHANNEL, buf);
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] esb trigger could not be sent", t);
        }
    }

    private static void apply(final byte kind, final long platformId, final String text,
                              final long[] ids, final String[] texts) {
        final Long key = Long.valueOf(platformId);
        if (kind == XiamenEsbNet.KIND_SET) {
            ALERTS.put(key, text == null ? "" : text);
        } else if (kind == XiamenEsbNet.KIND_CLEAR) {
            ALERTS.remove(key);
            recoveredUntil = System.currentTimeMillis() + RECOVERED_MILLIS;
        } else if (kind == XiamenEsbNet.KIND_SYNC) {
            ALERTS.clear();
            recoveredUntil = 0L;
            if (ids != null && texts != null) {
                for (int i = 0; i < ids.length && i < texts.length; i++) {
                    ALERTS.put(Long.valueOf(ids[i]), texts[i] == null ? "" : texts[i]);
                }
            }
        }
    }

    private static void render(final DrawContext context, final float tickDelta) {
        final boolean recovered = recoveredUntil != 0L && System.currentTimeMillis() < recoveredUntil;
        if (ALERTS.isEmpty() && !recovered) {
            return;
        }
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options.hudHidden) {
            return;
        }
        final TextRenderer textRenderer = client.textRenderer;
        final int centerX = client.getWindow().getScaledWidth() / 2;

        int y = client.getWindow().getScaledHeight() - BASE_Y_OFFSET;
        for (final String line : ALERTS.values()) {
            if (line != null && !line.isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer, Text.literal(line), centerX, y, COLOR);
            }
            y -= LINE_HEIGHT;
        }
        if (recovered) {
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("已恢复运行"), centerX, y, COLOR_RECOVERED);
        }
    }
}
