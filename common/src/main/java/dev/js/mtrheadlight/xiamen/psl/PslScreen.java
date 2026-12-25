
package dev.js.mtrheadlight.xiamen.psl;

import dev.architectury.networking.NetworkManager;
import dev.js.mtrheadlight.ui.LtedUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class PslScreen extends Screen {

    private final BlockPos pos;
    private boolean isolated;
    private long platformId;

    private Boolean openState;
    private final long[] platformIds;
    private final String[] platformNames;

    private ButtonWidget platformButton;
    private ButtonWidget isolateButton;
    private ButtonWidget openButton;
    private ButtonWidget closeButton;

    public PslScreen(final BlockPos pos, final boolean isolated, final long platformId,
                     final boolean desiredOpen, final long[] platformIds,
                     final String[] platformNames) {
        super(Text.literal("屏蔽门控制面板"));
        this.pos = pos;
        this.isolated = isolated;
        this.platformId = platformId;
        this.openState = desiredOpen ? Boolean.TRUE : Boolean.FALSE;
        if (platformIds == null || platformIds.length == 0) {
            final org.mtr.core.data.Platform[] nearby = nearbyPlatforms(pos);
            final long[] ids = new long[nearby.length];
            final String[] names = new String[nearby.length];
            for (int i = 0; i < nearby.length; i++) {
                ids[i] = nearby[i].getId();
                names[i] = nearby[i].getStationName();
            }
            this.platformIds = ids;
            this.platformNames = names;
        } else {
            this.platformIds = platformIds;
            this.platformNames = platformNames == null ? new String[platformIds.length] : platformNames;
        }
    }

    private static org.mtr.core.data.Platform[] nearbyPlatforms(final BlockPos pos) {
        final org.mtr.mod.client.MinecraftClientData data = dev.js.mtrheadlight.bind.Mtr4Client.data();
        if (data == null) {
            return new org.mtr.core.data.Platform[0];
        }
        final org.mtr.core.data.Position here = dev.js.mtrheadlight.bind.Mtr4Client.positionOf(pos);
        final java.util.List<org.mtr.core.data.Platform> list = new java.util.ArrayList<>();
        for (final org.mtr.core.data.Platform platform : data.platforms) {
            if (platform != null && platform.closeTo(here, 64.0D)) {
                list.add(platform);
            }
        }
        list.sort(java.util.Comparator.comparing(p -> p.getStationName() == null ? "" : p.getStationName()));
        return list.toArray(new org.mtr.core.data.Platform[0]);
    }

    @Override
    protected void init() {
        final int left = this.width / 2 - 110;
        int y = this.height / 2 - 60;

        this.platformButton = ButtonWidget.builder(platformLabel(), b ->
                this.client.setScreen(new PslPlatformScreen(this, this.platformIds, this.platformNames,
                        id -> {
                            this.platformId = id;
                            sendSetPlatform(id);
                        }))).dimensions(left, y, 220, 20).build();
        this.addDrawableChild(this.platformButton);
        y += 28;

        this.isolateButton = ButtonWidget.builder(isolateLabel(), b -> {
            this.isolated = !this.isolated;
            send(PslNet.ACTION_TOGGLE_ISOLATE);
            refresh();
        }).dimensions(left, y, 220, 20).build();
        this.addDrawableChild(this.isolateButton);
        y += 28;

        this.openButton = ButtonWidget.builder(Text.literal("开门"), b -> {
            send(PslNet.ACTION_OPEN);
            this.openState = Boolean.TRUE;
            refresh();
        }).dimensions(left, y, 108, 20).build();
        this.addDrawableChild(this.openButton);

        this.closeButton = ButtonWidget.builder(Text.literal("关门"), b -> {
            send(PslNet.ACTION_CLOSE);
            this.openState = Boolean.FALSE;
            refresh();
        }).dimensions(left + 112, y, 108, 20).build();
        this.addDrawableChild(this.closeButton);
        y += 32;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("关闭"), b -> this.close())
                .dimensions(left, y, 220, 20).build());

        refresh();
    }

    private Text platformLabel() {
        if (this.platformId == 0L) {
            return Text.literal("选择站台：未绑定");
        }
        for (int i = 0; i < this.platformIds.length; i++) {
            if (this.platformIds[i] == this.platformId) {
                final String name = this.platformNames[i];
                return Text.literal("选择站台：" + (name == null || name.isEmpty()
                        ? "#" + this.platformId : name));
            }
        }
        return Text.literal("选择站台：#" + this.platformId);
    }

    private Text isolateLabel() {
        return Text.literal("总开关：" + (this.isolated ? "隔离" : "复位"));
    }

    private void refresh() {
        if (this.platformButton != null) {
            this.platformButton.setMessage(platformLabel());
        }
        if (this.isolateButton != null) {
            this.isolateButton.setMessage(isolateLabel());
        }
        final boolean active = this.isolated;

        if (this.openButton != null) {
            this.openButton.active = active && !Boolean.TRUE.equals(this.openState);
        }
        if (this.closeButton != null) {
            this.closeButton.active = active && !Boolean.FALSE.equals(this.openState);
        }
    }

    private void send(final int action) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeBlockPos(this.pos);
        buf.writeVarInt(action);
        NetworkManager.sendToServer(PslNet.CHANNEL_ACTION, buf);
    }

    private void sendSetPlatform(final long id) {
        final PacketByteBuf buf = dev.js.mtrheadlight.platform.Net.buf();
        buf.writeBlockPos(this.pos);
        buf.writeLong(id);
        NetworkManager.sendToServer(PslNet.CHANNEL_SET_PLATFORM, buf);
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        LtedUi.overlay(context, this.width, this.height);
        LtedUi.panel(context, this.width / 2 - 160, this.height / 2 - 100, 320, 200);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2,
                this.height / 2 - 84, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
