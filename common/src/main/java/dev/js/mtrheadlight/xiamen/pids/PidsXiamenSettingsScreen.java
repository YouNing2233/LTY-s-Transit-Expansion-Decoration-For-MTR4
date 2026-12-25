
package dev.js.mtrheadlight.xiamen.pids;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class PidsXiamenSettingsScreen extends Screen {

    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int ROW_H = 20;
    private static final int PITCH = 25;
    private static final int GAP = 8;
    private static final int MAX_COLUMN = 320;

    private static final int ROWS = 5;

    private final Screen parent;

    private int colX;
    private int colW;
    private int listTop;

    public PidsXiamenSettingsScreen(final Screen parent) {
        super(tr("screen.mtrlte.pids_xiamen"));
        this.parent = parent;
    }

    private static MutableText tr(final String key, final Object... args) {
        return Text.translatable(key, args);
    }

    @Override
    protected void init() {
        this.colW = Math.min(MAX_COLUMN, this.width - 48);
        this.colX = this.width / 2 - this.colW / 2;

        final int block = ROWS * PITCH - (PITCH - ROW_H);
        final int centered = (this.height - block) / 2 - 10;
        final int maxTop = this.height - 34 - GAP - block;
        this.listTop = Math.max(58, Math.min(centered, maxTop));

        int y = this.listTop;
        addButton(y, () -> tr(PidsXiamenSettings.localTime() ? "opt.xpids.localTime.on" : "opt.xpids.localTime.off"),
                b -> {
                    PidsXiamenSettings.setLocalTime(!PidsXiamenSettings.localTime());
                    reinit();
                });
        y += PITCH;
        addButton(y, () -> tr(PidsXiamenSettings.arriving() ? "opt.xpids.arriving.on" : "opt.xpids.arriving.off"),
                b -> {
                    PidsXiamenSettings.setArriving(!PidsXiamenSettings.arriving());
                    reinit();
                });
        y += PITCH;
        addButton(y, () -> tr(PidsXiamenSettings.advertisements()
                        ? "opt.xpids.ads.on" : "opt.xpids.ads.off"),
                b -> {
                    PidsXiamenSettings.setAdvertisements(!PidsXiamenSettings.advertisements());
                    reinit();
                });

        y += PITCH;
        addButton(y, () -> tr(PidsXiamenSettings.hideStationSuffix()
                        ? "opt.xpids.stationSuffix.off" : "opt.xpids.stationSuffix.on"),
                b -> {
                    PidsXiamenSettings.setHideStationSuffix(!PidsXiamenSettings.hideStationSuffix());
                    reinit();
                });

        final int fy = this.height - 34;
        this.addDrawableChild(ButtonWidget.builder(tr("btn.back"), b -> back())
                .dimensions(this.colX, fy, this.colW, ROW_H).build());
    }

    private void addButton(final int y, final java.util.function.Supplier<Text> label,
                           final ButtonWidget.PressAction action) {
        this.addDrawableChild(ButtonWidget.builder(label.get(), action)
                .dimensions(this.colX, y, this.colW, ROW_H).build());
    }

    private void reinit() {
        this.clearAndInit();
    }

    private void back() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        context.drawTexture(OPTIONS_BACKGROUND, 0, 0, 0, 0, this.width, this.height, 32, 32);
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 22, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, tr("gui.mtrlte.pids_xiamen.global_hint"),
                this.width / 2, 38, 0xB0B0B0);
        context.drawCenteredTextWithShadow(this.textRenderer, tr("hint.author"),
                this.width / 2, this.height - 14, 0xB0B0B0);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        back();
    }
}
