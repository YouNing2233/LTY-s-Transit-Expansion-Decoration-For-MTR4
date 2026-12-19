package dev.js.mtrheadlight.decor;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class LtedDashboardScreen extends Screen {
    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int ROW_H = 20;

    private static final int PITCH = 24;
    private static final int GAP = 8;

    private static final int RESET_W = 20;
    private static final int MIN_COLUMN = 176;
    private static final int MAX_COLUMN = 320;

    private static final int HEADER_H = 16;

    private static final int NOTE_H = 12;

    private static final int CONTENT_TOP = 46;
    private static final int FOOTER_H = 36;

    private final Screen parent;

    private int colX;
    private int colW;

    private int scroll;
    private int contentHeight;

    public LtedDashboardScreen(final Screen parent) {
        super(tr("screen.mtrlte.lted_dashboard"));
        this.parent = parent;
    }

    private static MutableText tr(final String key, final Object... args) {
        return Text.translatable(key, args);
    }

    public static void open() {
        openAsync(null);
    }

    public static void openAsync(final java.util.function.Consumer<String> reporter) {
        final MinecraftClient client = MinecraftClient.getInstance();
        final Runnable task = () -> {
            String failure = null;
            try {
                final Screen parent = client.currentScreen;
                final Screen screen = new LtedDashboardScreen(parent);
                client.setScreen(screen);

                if (client.currentScreen != screen) {
                    failure = "界面被立刻替换掉了（当前："
                            + (client.currentScreen == null ? "无（游戏界面）"
                                    : client.currentScreen.getClass().getSimpleName()) + "）";
                }
            } catch (Throwable t) {
                LteLog.LOGGER.warn("[lte] could not open the LTED dashboard", t);
                failure = summarize(t);
            }
            if (failure != null) {
                LteLog.LOGGER.warn("[lte] LTED dashboard did not stay open: {}", failure);
            }
            if (reporter != null) {
                reporter.accept(failure);
            }
        };
        if (client.isOnThread()) {

            client.send(task);
        } else {

            client.execute(task);
        }
    }

    private static String summarize(final Throwable t) {
        Throwable root = t;
        for (int depth = 0; depth < 8 && root.getCause() != null && root.getCause() != root; depth++) {
            root = root.getCause();
        }
        final StringBuilder sb = new StringBuilder(t.getClass().getSimpleName());
        appendMessage(sb, t.getMessage());
        if (root != t) {
            sb.append(" ← ").append(root.getClass().getSimpleName());
            appendMessage(sb, root.getMessage());
        }
        return sb.length() > 220 ? sb.substring(0, 217) + "…" : sb.toString();
    }

    private static void appendMessage(final StringBuilder sb, final String raw) {
        if (raw == null) {
            return;
        }
        final String first = raw.split("\\R", 2)[0].trim();
        if (!first.isEmpty()) {
            sb.append(": ").append(first.length() > 160 ? first.substring(0, 157) + "…" : first);
        }
    }

    @Override
    protected void init() {
        this.headers.clear();
        this.notes.clear();

        this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.maxScroll)));

        final int maxCol = Math.max(MIN_COLUMN, this.width - 24);
        this.colW = Math.min(MAX_COLUMN, maxCol);
        this.colX = this.width / 2 - this.colW / 2;

        final int viewBottom = this.height - FOOTER_H;
        int y = CONTENT_TOP - this.scroll;

        y = header(y, "screen.mtrlte.lted.sec.display");
        y = actionRow(y, tr("screen.mtrlte.pids_xiamen"), b -> openPidsSettings());
        y = actionRow(y, tr("screen.mtrlte.pids_ad_set"), b -> openAdSet());
        y = note(y, "screen.mtrlte.lted.psd_lcd.none");

        y = header(y, "screen.mtrlte.lted.sec.clock");
        y = actionRow(y, tr("screen.mtrlte.clock.global"), b -> openClockGlobal());

        y = header(y, "screen.mtrlte.lted.sec.device");
        y = note(y, "screen.mtrlte.lted.device.none");

        y = header(y, "screen.mtrlte.lted.sec.other");
        y = toggleRow(y, "screen.mtrlte.lted.strip", cfg -> cfg.xiamenRouteStrip,
                (cfg, v) -> cfg.xiamenRouteStrip = v);
        y = toggleRow(y, "screen.mtrlte.lted.names_below", cfg -> cfg.routeStripNamesBelow,
                (cfg, v) -> cfg.routeStripNamesBelow = v);
        y = doorLightRow(y);

        y = toggleRow(y, "screen.mtrlte.lted.door_sound", cfg -> cfg.fangsuDoorSound,
                (cfg, v) -> cfg.fangsuDoorSound = v);

        this.contentHeight = y - (CONTENT_TOP - this.scroll);

        this.versionY = y + 2;

        final int footerY = this.height - 30;
        this.addDrawableChild(ButtonWidget.builder(tr("gui.done"),
                b -> close()).dimensions(this.colX, footerY, this.colW, ROW_H).build());

        final int visible = (this.height - FOOTER_H) - CONTENT_TOP;
        this.maxScroll = Math.max(0, this.contentHeight + HEADER_H - visible);
        if (this.scroll > this.maxScroll) {
            this.scroll = this.maxScroll;
        }
        if (this.scroll < 0) {
            this.scroll = 0;
        }
    }

    private int maxScroll;
    private int versionY;

    private int header(final int yGuess, final String key) {

        this.headers.add(new Header(yGuess, key));
        return yGuess + HEADER_H;
    }

    private int note(final int yGuess, final String key) {
        this.notes.add(new Note(yGuess, key));
        return yGuess + NOTE_H;
    }

    private boolean inView(final int y) {
        return y + ROW_H > CONTENT_TOP && y < this.height - FOOTER_H;
    }

    private int actionRow(final int yGuess, final Text label, final ButtonWidget.PressAction action) {
        final int w = this.colW - RESET_W - GAP;
        if (inView(yGuess)) {
            this.addDrawableChild(ButtonWidget.builder(label, action)
                    .dimensions(this.colX, yGuess, w, ROW_H).build());
        }
        return yGuess + PITCH;
    }

    private int toggleRow(final int yGuess, final String labelKey,
                          final java.util.function.Function<DecorConfig, Boolean> getter,
                          final BoolSetter setter) {
        if (!inView(yGuess)) {
            return yGuess + PITCH;
        }
        final int w = this.colW - RESET_W - GAP;
        final boolean[] value = {Boolean.TRUE.equals(getter.apply(DecorConfig.get()))};
        final ButtonWidget[] holder = new ButtonWidget[1];
        holder[0] = this.addDrawableChild(ButtonWidget.builder(toggleLabel(labelKey, value[0]), b -> {
            value[0] = !value[0];
            setter.set(DecorConfig.get(), value[0]);
            saveDecor();
            b.setMessage(toggleLabel(labelKey, value[0]));
        }).dimensions(this.colX, yGuess, w, ROW_H).build());
        this.addDrawableChild(ButtonWidget.builder(tr("btn.resetOne"), b -> {
            final DecorConfig def = DecorConfig.defaults();
            final boolean d = Boolean.TRUE.equals(getter.apply(def));
            value[0] = d;
            setter.set(DecorConfig.get(), d);
            saveDecor();
            holder[0].setMessage(toggleLabel(labelKey, d));
        }).dimensions(this.colX + w + GAP, yGuess, RESET_W, ROW_H).tooltip(
                net.minecraft.client.gui.tooltip.Tooltip.of(tr("screen.mtrlte.lted.reset"))).build());
        return yGuess + PITCH;
    }

    private int doorLightRow(final int yGuess) {
        if (!inView(yGuess)) {
            return yGuess + PITCH;
        }
        final int w = this.colW - RESET_W - GAP;
        final ButtonWidget[] holder = new ButtonWidget[1];
        holder[0] = this.addDrawableChild(ButtonWidget.builder(doorLightLabel(), b -> {
            final DecorConfig cfg = DecorConfig.get();
            final String next = switch (DecorConfig.normalizeDoorLightColor(cfg.doorLightColor)) {
                case DecorConfig.DOOR_LIGHT_ORANGE -> DecorConfig.DOOR_LIGHT_GREEN;
                case DecorConfig.DOOR_LIGHT_GREEN -> DecorConfig.DOOR_LIGHT_BLUE;
                default -> DecorConfig.DOOR_LIGHT_ORANGE;
            };
            cfg.doorLightColor = next;
            saveDecor();
            b.setMessage(doorLightLabel());
        }).dimensions(this.colX, yGuess, w, ROW_H).build());
        this.addDrawableChild(ButtonWidget.builder(tr("btn.resetOne"), b -> {
            DecorConfig.get().doorLightColor = DecorConfig.defaults().doorLightColor;
            saveDecor();
            holder[0].setMessage(doorLightLabel());
        }).dimensions(this.colX + w + GAP, yGuess, RESET_W, ROW_H).tooltip(
                net.minecraft.client.gui.tooltip.Tooltip.of(tr("screen.mtrlte.lted.reset"))).build());
        return yGuess + PITCH;
    }

    private Text doorLightLabel() {
        return tr("screen.mtrlte.lted.door_light",
                tr("screen.mtrlte.lted.door_light." + DecorConfig.normalizeDoorLightColor(
                        DecorConfig.get().doorLightColor)));
    }

    private static Text toggleLabel(final String labelKey, final boolean on) {
        return tr("screen.mtrlte.lted.toggle", tr(labelKey), tr(on ? "config.on" : "config.off"));
    }

    private static void saveDecor() {
        try {
            DecorConfig.get().save();
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] could not save the decor config", t);
        }
    }

    private void openPidsSettings() {
        final MinecraftClient client = this.client;
        if (client == null) {
            return;
        }
        client.setScreen(new dev.js.mtrheadlight.xiamen.pids.PidsXiamenSettingsScreen(this));
    }

    private void openAdSet() {
        final MinecraftClient client = this.client;
        if (client == null) {
            return;
        }
        client.setScreen(new dev.js.mtrheadlight.xiamen.pids.PidsXiamenAdSetScreen(this));
    }

    private void openClockGlobal() {
        final MinecraftClient client = this.client;
        if (client == null) {
            return;
        }
        dev.js.mtrheadlight.clock.ClockClient.openGlobalScreen(client);
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        drawVanillaBackground(context);
        super.render(context, mouseX, mouseY, delta);

        drawCentered(context, this.title, this.width / 2, 16, 0xFFFFFF);
        drawCentered(context, this.hint(), this.width / 2, 30, 0xB0B0B0);

        for (final Header h : this.headers) {
            if (h.y < CONTENT_TOP - HEADER_H || h.y > this.height - FOOTER_H) {
                continue;
            }
            context.drawTextWithShadow(this.textRenderer, tr(h.key), this.colX, h.y + 3, 0xFFD080);
        }
        for (final Note n : this.notes) {
            if (n.y < CONTENT_TOP - NOTE_H || n.y > this.height - FOOTER_H) {
                continue;
            }
            context.drawTextWithShadow(this.textRenderer, tr(n.key), this.colX, n.y + 1, 0x909090);
        }
        context.drawTextWithShadow(this.textRenderer, this.versionText(), this.colX, this.versionY, 0x808080);
    }

    private Text hint() {
        if (this.maxScroll <= 0) {
            return tr("screen.mtrlte.lted_dashboard.hint");
        }
        return tr("screen.mtrlte.lted_dashboard.hint.scroll");
    }

    private Text versionText() {
        String version = "?";
        try {
            version = FabricLoader.getInstance().getModContainer("mtrlte")
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        } catch (Throwable ignored) {

        }
        return tr("screen.mtrlte.lted.version", version,
                FabricLoader.getInstance().getModContainer("minecraft")
                        .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
    }

    private void drawVanillaBackground(final DrawContext context) {
        context.drawTexture(OPTIONS_BACKGROUND, 0, 0, 0, 0, this.width, this.height, 32, 32);
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
    }

    private void drawCentered(final DrawContext context, final Text text, final int cx,
                              final int y, final int color) {
        context.drawCenteredTextWithShadow(this.textRenderer, text, cx, y, color);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontalAmount, final double verticalAmount) {
        final double amount = verticalAmount;
        if (this.maxScroll > 0) {
            final int before = this.scroll;
            this.scroll = Math.max(0, Math.min(this.maxScroll,
                    this.scroll - (int) Math.signum(amount) * PITCH));
            if (this.scroll != before) {
                this.clearAndInit();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        final MinecraftClient client = this.client;
        if (client != null) {
            client.setScreen(this.parent);
        }
    }

    private final java.util.List<Header> headers = new java.util.ArrayList<>();
    private final java.util.List<Note> notes = new java.util.ArrayList<>();

    @FunctionalInterface
    private interface BoolSetter {
        void set(DecorConfig cfg, boolean value);
    }

    private record Header(int y, String key) {
    }

    private record Note(int y, String key) {
    }
}
