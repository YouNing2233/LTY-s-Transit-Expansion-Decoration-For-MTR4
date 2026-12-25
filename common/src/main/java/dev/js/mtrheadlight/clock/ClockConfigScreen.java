
package dev.js.mtrheadlight.clock;

import dev.js.mtrheadlight.ColorPickerScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class ClockConfigScreen extends Screen {

    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int MAX_PANEL_W = 380;
    private static final int MAX_ROW_H = 22;
    private static final int MIN_ROW_H = 16;

    private static final int ROWS = 18;

    private static final int TICK_ROW_SLOTS = 1;

    private static final int HEADER_H = 26;

    private static final int FOOTER_H = 38;
    private static final int PAD = 8;

    private static final int RESET_W = 18;

    private static final int GAP = 4;

    private final BlockPos pos;

    private final boolean global;

    private final ClockConfig cfg;

    private boolean enabled;

    private final ClockConfig defaults = new ClockConfig();

    private final List<Identifier> allSounds = new ArrayList<>();

    private final List<Identifier> viewSounds = new ArrayList<>();

    private final List<Swatch> swatches = new ArrayList<>();

    private final List<ButtonWidget> footerButtons = new ArrayList<>();

    private TextFieldWidget offsetField;
    private TextFieldWidget clockField;
    private TextFieldWidget soundField;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    private int bodyTop;
    private int bodyBottom;

    private int rowsTop;

    private int scrollRows;

    private String offsetText;
    private String soundText;

    private int colW;

    private int contentW;
    private int rowH;

    private int rowOffset;
    private int rowCount;

    private int soundScroll;

    private boolean draggingScrollBar;

    private int scrollGrab = -1;

    private ButtonWidget sourceButton;
    private ButtonWidget glowButton;
    private ButtonWidget tickButton;
    private ButtonWidget chimeButton;
    private ButtonWidget chimeModeButton;
    private ButtonWidget redstoneButton;
    private ButtonWidget enabledButton;

    public ClockConfigScreen(final BlockPos pos, final ClockConfig config) {
        super(Text.translatable("screen.mtrlte.clock"));
        this.pos = pos;
        this.global = pos == null;
        this.cfg = config == null ? new ClockConfig() : config.copy();
        this.cfg.clamp();
        this.enabled = false;
        this.allSounds.addAll(Registries.SOUND_EVENT.getIds());
        this.allSounds.sort(Comparator.comparing(Identifier::toString));
        this.refreshSounds();
    }

    public ClockConfigScreen(final BlockPos pos, final ClockGlobalConfig config) {
        super(Text.translatable(pos == null
                ? "screen.mtrlte.clock.globalTitle" : "screen.mtrlte.clock"));
        this.pos = pos;
        this.global = pos == null;
        final ClockGlobalConfig source = config == null ? new ClockGlobalConfig() : config;
        this.cfg = source.config == null ? new ClockConfig() : source.config.copy();
        this.cfg.clamp();
        this.enabled = source.enabled;
        this.allSounds.addAll(Registries.SOUND_EVENT.getIds());
        this.allSounds.sort(Comparator.comparing(Identifier::toString));
        this.refreshSounds();
    }

    @Override
    protected void init() {

        if (this.offsetField != null) {
            this.offsetText = this.offsetField.getText();
        }
        if (this.soundField != null) {
            this.soundText = this.soundField.getText();
        }
        if (this.offsetText == null) {
            this.offsetText = formatOffset(this.cfg.offsetMinutes);
        }
        if (this.soundText == null) {
            this.soundText = this.cfg.chimeSound;
        }

        this.rowOffset = this.global ? 1 : 0;
        this.rowCount = ROWS + this.rowOffset;

        this.panelW = Math.min(MAX_PANEL_W, this.width - 16);

        final int slotCount = this.rowCount + TICK_ROW_SLOTS;
        final int available = Math.max(0, this.height - 4 - HEADER_H - FOOTER_H);
        this.rowH = clamp(available / Math.max(1, slotCount), MIN_ROW_H, MAX_ROW_H);

        final int minPanelH = HEADER_H + FOOTER_H + this.rowH * 2;
        this.panelH = Math.min(this.height - 4,
                Math.max(minPanelH, HEADER_H + slotCount * this.rowH + FOOTER_H));
        this.panelY = Math.max(2, (this.height - this.panelH) / 2);
        this.panelX = (this.width - this.panelW) / 2;
        this.bodyTop = this.panelY + HEADER_H;
        this.bodyBottom = this.panelY + this.panelH - FOOTER_H;

        this.rowsTop = this.bodyTop + TICK_ROW_SLOTS * this.rowH;
        this.scrollRows = clamp(this.scrollRows, 0, this.maxScrollRows());

        this.contentW = this.panelW - 2 * PAD - RESET_W - GAP;
        this.colW = (this.contentW - GAP) / 2;

        this.swatches.clear();
        final int left = this.panelX + PAD;
        final int right = left + this.colW + GAP;
        final int wh = this.rowH - 4;

        this.tickButton = this.pinnedCycle(left, this.panelX + PAD + this.contentW,
                this.bodyTop, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.tick",
                        Text.translatable(this.cfg.tickStyle.labelKey())),
                () -> this.cfg.tickStyle = next(ClockConfig.TickStyle.values(), this.cfg.tickStyle));
        this.resetButtonAt(this.bodyTop, wh, () -> this.cfg.tickStyle = this.defaults.tickStyle);

        if (this.global) {
            this.enabledButton = cycle(left, row(-1), this.contentW, wh,
                    () -> Text.translatable("screen.mtrlte.clock.global.enabled", onOff(this.enabled)),
                    () -> this.enabled = !this.enabled);
            this.resetButton(row(-1), wh, () -> this.enabled = false);
        }

        this.sourceButton = cycle(left, row(0), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.source",
                        Text.translatable(this.cfg.timeSource.labelKey())),
                () -> this.cfg.timeSource = next(ClockConfig.TimeSource.values(), this.cfg.timeSource));
        this.glowButton = cycle(right, row(0), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.glow",
                        Text.translatable(this.cfg.glow.labelKey())),
                () -> this.cfg.glow = next(ClockConfig.GlowMode.values(), this.cfg.glow));
        this.resetButton(row(0), wh, () -> {
            this.cfg.timeSource = this.defaults.timeSource;
            this.cfg.glow = this.defaults.glow;
        });

        this.chimeButton = cycle(left, row(1), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.chime", onOff(this.cfg.chime)),
                () -> this.cfg.chime = !this.cfg.chime);
        this.chimeModeButton = cycle(right, row(1), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.chimeMode",
                        Text.translatable(this.cfg.chimeMode.labelKey())),
                () -> this.cfg.chimeMode = next(ClockConfig.ChimeMode.values(), this.cfg.chimeMode));
        this.resetButton(row(1), wh, () -> {
            this.cfg.chime = this.defaults.chime;
            this.cfg.chimeMode = this.defaults.chimeMode;
        });

        this.redstoneButton = cycle(left, row(2), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.redstone", onOff(this.cfg.redstone)),
                () -> this.cfg.redstone = !this.cfg.redstone);
        this.resetButton(row(2), wh, () -> this.cfg.redstone = this.defaults.redstone);

        this.cycle(left, row(3), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.showFace", onOff(this.cfg.showFace)),
                () -> this.cfg.showFace = !this.cfg.showFace);
        this.cycle(right, row(3), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.showHour", onOff(this.cfg.showHour)),
                () -> this.cfg.showHour = !this.cfg.showHour);
        this.resetButton(row(3), wh, () -> {
            this.cfg.showFace = this.defaults.showFace;
            this.cfg.showHour = this.defaults.showHour;
        });
        this.cycle(left, row(4), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.showMinute", onOff(this.cfg.showMinute)),
                () -> this.cfg.showMinute = !this.cfg.showMinute);
        this.cycle(right, row(4), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.showSecond", onOff(this.cfg.showSecond)),
                () -> this.cfg.showSecond = !this.cfg.showSecond);
        this.resetButton(row(4), wh, () -> {
            this.cfg.showMinute = this.defaults.showMinute;
            this.cfg.showSecond = this.defaults.showSecond;
        });
        this.cycle(left, row(5), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.showHub", onOff(this.cfg.showHub)),
                () -> this.cfg.showHub = !this.cfg.showHub);
        this.cycle(right, row(5), this.colW, wh,
                () -> Text.translatable("screen.mtrlte.clock.row.showTicks", onOff(this.cfg.showTicks)),
                () -> this.cfg.showTicks = !this.cfg.showTicks);
        this.resetButton(row(5), wh, () -> {
            this.cfg.showHub = this.defaults.showHub;
            this.cfg.showTicks = this.defaults.showTicks;
        });

        this.lengthSlider(row(6), wh, "screen.mtrlte.clock.row.hourLen", this.cfg.hourLength,
                0.20F, v -> this.cfg.hourLength = v, () -> this.cfg.hourLength = this.defaults.hourLength);
        this.lengthSlider(row(7), wh, "screen.mtrlte.clock.row.minuteLen", this.cfg.minuteLength,
                0.28F, v -> this.cfg.minuteLength = v, () -> this.cfg.minuteLength = this.defaults.minuteLength);
        this.lengthSlider(row(8), wh, "screen.mtrlte.clock.row.secondLen", this.cfg.secondLength,
                0.33F, v -> this.cfg.secondLength = v, () -> this.cfg.secondLength = this.defaults.secondLength);
        this.lengthSlider(row(9), wh, "screen.mtrlte.clock.row.faceRadius", this.cfg.faceRadius,
                ClockConfig.DEFAULT_FACE_RADIUS, v -> this.cfg.faceRadius = v,
                () -> this.cfg.faceRadius = this.defaults.faceRadius);
        this.lengthSlider(row(10), wh, "screen.mtrlte.clock.row.tickRadius", this.cfg.tickRadius,
                ClockConfig.DEFAULT_TICK_RADIUS, v -> this.cfg.tickRadius = v,
                () -> this.cfg.tickRadius = this.defaults.tickRadius);

        final int applyW = 44;
        final int clockW = Math.max(60, this.contentW / 3);
        final int offsetW = this.contentW - clockW - applyW - 2 * GAP;
        if (this.rowVisible(row(11), wh)) {
            this.offsetField = new TextFieldWidget(this.textRenderer, left, row(11), offsetW, wh,
                    Text.translatable("screen.mtrlte.clock.offset"));
            this.offsetField.setMaxLength(10);
            this.offsetField.setTextPredicate(t -> t.matches("-?[0-9]{0,6}(\\.[0-9]{0,3})?"));
            this.offsetField.setText(this.offsetText);
            this.offsetField.setChangedListener(text -> {
                this.offsetText = text;
                final Double v = parseDouble(text);
                if (v != null) {
                    this.cfg.offsetMinutes = v.doubleValue();
                }
            });
            this.addDrawableChild(this.offsetField);

            this.addDrawableChild(ButtonWidget.builder(Text.translatable("screen.mtrlte.clock.apply"),
                            b -> this.applyClockText())
                    .dimensions(left + offsetW + GAP, row(11), applyW, wh)
                    .build());

            this.clockField = new TextFieldWidget(this.textRenderer, left + offsetW + applyW + 2 * GAP,
                    row(11), clockW, wh, Text.translatable("screen.mtrlte.clock.clockField"));
            this.clockField.setMaxLength(5);
            this.clockField.setTextPredicate(t -> t.matches("[0-9]{0,2}:?[0-9]{0,2}"));
            this.clockField.setPlaceholder(Text.translatable("screen.mtrlte.clock.clockHint"));
            this.addDrawableChild(this.clockField);
        } else {
            this.offsetField = null;
            this.clockField = null;
        }
        this.resetButton(row(11), wh, () -> {
            this.cfg.offsetMinutes = this.defaults.offsetMinutes;
            this.offsetText = formatOffset(this.defaults.offsetMinutes);
            if (this.offsetField != null) {
                this.offsetField.setText(this.offsetText);
            }
        });

        colorCell(left, row(12), wh, "screen.mtrlte.clock.color.face",
                () -> this.cfg.faceColor, v -> this.cfg.faceColor = v);
        colorCell(right, row(12), wh, "screen.mtrlte.clock.color.hour",
                () -> this.cfg.hourColor, v -> this.cfg.hourColor = v);
        this.resetButton(row(12), wh, () -> {
            this.cfg.faceColor = this.defaults.faceColor;
            this.cfg.hourColor = this.defaults.hourColor;
        });
        colorCell(left, row(13), wh, "screen.mtrlte.clock.color.minute",
                () -> this.cfg.minuteColor, v -> this.cfg.minuteColor = v);
        colorCell(right, row(13), wh, "screen.mtrlte.clock.color.second",
                () -> this.cfg.secondColor, v -> this.cfg.secondColor = v);
        this.resetButton(row(13), wh, () -> {
            this.cfg.minuteColor = this.defaults.minuteColor;
            this.cfg.secondColor = this.defaults.secondColor;
        });
        colorCell(left, row(14), wh, "screen.mtrlte.clock.color.hub",
                () -> this.cfg.hubColor, v -> this.cfg.hubColor = v);
        colorCell(right, row(14), wh, "screen.mtrlte.clock.color.tick",
                () -> this.cfg.tickColor, v -> this.cfg.tickColor = v);
        this.resetButton(row(14), wh, () -> {
            this.cfg.hubColor = this.defaults.hubColor;
            this.cfg.tickColor = this.defaults.tickColor;
        });

        final int previewW = 44;
        if (this.rowVisible(row(15), wh)) {
            this.soundField = new TextFieldWidget(this.textRenderer, left, row(15),
                    this.contentW - previewW - GAP, wh,
                    Text.translatable("screen.mtrlte.clock.sound.search"));
            this.soundField.setMaxLength(64);
            this.soundField.setText(this.soundText);
            this.soundField.setChangedListener(text -> {
                this.soundText = text;
                this.soundScroll = 0;
                this.refreshSounds();
            });
            this.addDrawableChild(this.soundField);
            this.addDrawableChild(ButtonWidget.builder(Text.translatable("screen.mtrlte.clock.preview"),
                            b -> this.preview())
                    .dimensions(left + this.contentW - previewW, row(15), previewW, wh)
                    .build());
        } else {
            this.soundField = null;
        }
        this.resetButton(row(15), wh, () -> {
            this.cfg.chimeSound = this.defaults.chimeSound;
            this.soundText = this.defaults.chimeSound;
            if (this.soundField != null) {
                this.soundField.setText(this.soundText);
            }
        });

        this.footerButtons.clear();
        final int by = this.panelY + this.panelH - 24;
        final int right0 = this.panelX + this.panelW - PAD;
        final int bw = Math.max(56, Math.min(80, (this.contentW - 100) / 2));
        final ButtonWidget cancel = ButtonWidget.builder(Text.translatable("btn.cancel"), b -> this.cancelAndClose())
                .dimensions(right0 - bw, by, bw, 20).build();
        final ButtonWidget resetAll = ButtonWidget.builder(Text.translatable("btn.resetAll"), b -> this.resetAll())
                .dimensions(this.panelX + PAD, by, Math.max(70, this.contentW - bw - 2 * GAP), 20)
                .build();
        this.addDrawableChild(cancel);
        this.addDrawableChild(resetAll);
        this.footerButtons.add(resetAll);
        this.footerButtons.add(cancel);

        this.refreshSounds();
    }

    private int row(final int index) {
        return this.rowsTop + (index + this.rowOffset - this.scrollRows) * this.rowH;
    }

    private int visibleRows() {
        return Math.max(1, (this.bodyBottom - this.rowsTop) / Math.max(1, this.rowH));
    }

    private int maxScrollRows() {
        return Math.max(0, this.rowCount - this.visibleRows());
    }

    private boolean rowVisible(final int y, final int h) {
        return y >= this.rowsTop && y + h <= this.bodyBottom;
    }

    private int resetX() {
        return this.panelX + this.panelW - PAD - RESET_W;
    }

    private static int clamp(final int v, final int min, final int max) {
        return Math.max(min, Math.min(max, v));
    }

    private void resetButton(final int y, final int h, final Runnable reset) {
        if (!this.rowVisible(y, h)) {
            return;
        }
        this.resetButtonAt(y, h, reset);
    }

    private void resetButtonAt(final int y, final int h, final Runnable reset) {
        if (y < this.bodyTop || y + h > this.bodyBottom) {
            return;
        }
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("btn.resetOne"), b -> {
            reset.run();
            this.requestRebuild();
        }).dimensions(resetX(), y, RESET_W, h).build());
    }

    private void requestRebuild() {
        if (this.client == null) {
            return;
        }
        this.client.send(() -> {
            if (this.client != null && this.client.currentScreen == this) {
                this.clearAndInit();
            }
        });
    }

    private ButtonWidget cycle(final int x, final int y, final int w, final int h,
                               final java.util.function.Supplier<Text> label, final Runnable advance) {
        if (!this.rowVisible(y, h)) {
            return null;
        }
        final ButtonWidget[] self = new ButtonWidget[1];
        final ButtonWidget button = ButtonWidget.builder(label.get(), b -> {
            advance.run();
            self[0].setMessage(label.get());
        }).dimensions(x, y, w, h).build();
        self[0] = button;
        this.addDrawableChild(button);
        return button;
    }

    private ButtonWidget pinnedCycle(final int x, final int x1, final int y, final int h,
                                     final java.util.function.Supplier<Text> label, final Runnable advance) {
        if (y < this.bodyTop || y + h > this.bodyBottom) {
            return null;
        }
        final ButtonWidget[] self = new ButtonWidget[1];
        final ButtonWidget button = ButtonWidget.builder(label.get(), b -> {
            advance.run();
            self[0].setMessage(label.get());
        }).dimensions(x, y, Math.max(40, x1 - x), h).build();
        self[0] = button;
        this.addDrawableChild(button);
        return button;
    }

    private void lengthSlider(final int y, final int h, final String labelKey, final float initial,
                              final float fallback, final FloatSetter setter, final Runnable reset) {
        if (!this.rowVisible(y, h)) {
            return;
        }
        this.addDrawableChild(new LengthSlider(this.panelX + PAD, y, this.contentW, h, labelKey,
                initial, fallback, setter));
        this.resetButton(y, h, reset);
    }

    private void colorCell(final int x, final int y, final int h, final String key,
                           final IntSupplier current, final IntConsumer setter) {
        if (!this.rowVisible(y, h)) {
            return;
        }
        final int swatchW = 14;
        this.swatches.add(new Swatch(x, y + (h - 10) / 2, current));
        this.addDrawableChild(ButtonWidget.builder(Text.translatable(key),
                        b -> this.openColor(key, current.getAsInt(), setter))
                .dimensions(x + swatchW, y, this.colW - swatchW, h)
                .build());
    }

    private void openColor(final String key, final int rgb, final IntConsumer setter) {
        if (this.client == null) {
            return;
        }
        this.client.setScreen(new ColorPickerScreen(this, Text.translatable(key).getString(), rgb,
                setter::accept));
    }

    private void resetAll() {
        this.cfg.timeSource = this.defaults.timeSource;
        this.cfg.glow = this.defaults.glow;
        this.cfg.hourLength = this.defaults.hourLength;
        this.cfg.minuteLength = this.defaults.minuteLength;
        this.cfg.secondLength = this.defaults.secondLength;
        this.cfg.faceRadius = this.defaults.faceRadius;
        this.cfg.tickRadius = this.defaults.tickRadius;
        this.cfg.showFace = this.defaults.showFace;
        this.cfg.showHour = this.defaults.showHour;
        this.cfg.showMinute = this.defaults.showMinute;
        this.cfg.showSecond = this.defaults.showSecond;
        this.cfg.showHub = this.defaults.showHub;
        this.cfg.faceColor = this.defaults.faceColor;
        this.cfg.hourColor = this.defaults.hourColor;
        this.cfg.minuteColor = this.defaults.minuteColor;
        this.cfg.secondColor = this.defaults.secondColor;
        this.cfg.hubColor = this.defaults.hubColor;
        this.cfg.tickColor = this.defaults.tickColor;
        this.cfg.chime = this.defaults.chime;
        this.cfg.chimeSound = this.defaults.chimeSound;
        this.cfg.chimeMode = this.defaults.chimeMode;
        this.cfg.tickStyle = this.defaults.tickStyle;
        this.cfg.redstone = this.defaults.redstone;
        this.cfg.offsetMinutes = this.defaults.offsetMinutes;
        this.offsetText = formatOffset(this.defaults.offsetMinutes);
        this.soundText = this.defaults.chimeSound;

        if (this.offsetField != null) {
            this.offsetField.setText(this.offsetText);
        }
        if (this.soundField != null) {
            this.soundField.setText(this.soundText);
        }
        this.enabled = false;
        this.requestRebuild();
    }

    private void applyClockText() {
        final String text = this.clockField == null ? "" : this.clockField.getText().trim();
        final String[] parts = text.split(":");
        if (parts.length != 2) {
            return;
        }
        final Integer h = parseInt(parts[0]);
        final Integer m = parseInt(parts[1]);
        if (h == null || m == null || h.intValue() < 0 || h.intValue() > 23
                || m.intValue() < 0 || m.intValue() > 59) {
            return;
        }
        final double target = h.intValue() * 3600.0D + m.intValue() * 60.0D;
        final double now = ClockTime.secondsOfDay(this.client == null ? null : this.client.world,
                this.cfg.timeSource, 0.0D);
        double delta = ClockTime.wrap(target - now);
        if (delta > ClockTime.DAY_SECONDS / 2.0D) {
            delta -= ClockTime.DAY_SECONDS;
        }
        this.cfg.offsetMinutes = delta / 60.0D;
        this.cfg.clamp();
        if (this.offsetField != null) {
            this.offsetField.setText(formatOffset(this.cfg.offsetMinutes));
        }
    }

    private static String formatOffset(final double minutes) {
        return String.format(Locale.ROOT, "%.1f", minutes);
    }

    private static Double parseDouble(final String text) {
        try {
            return Double.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(final String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void refreshSounds() {
        final String q = this.soundField == null ? ""
                : this.soundField.getText().trim().toLowerCase(Locale.ROOT);
        this.viewSounds.clear();
        for (final Identifier id : this.allSounds) {
            if (q.isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(q)) {
                this.viewSounds.add(id);
            }
        }
        this.soundScroll = Math.max(0, Math.min(this.soundScroll, this.maxSoundScroll()));
    }

    private int soundRowH() {
        return Math.max(10, this.rowH / 2);
    }

    private int soundListH() {

        return this.rowH * 2 - 12;
    }

    private int maxSoundScroll() {
        return Math.max(0, this.viewSounds.size() * this.soundRowH() - this.soundListH());
    }

    private void acceptTypedSound() {
        if (this.soundField == null) {
            return;
        }
        final Identifier id = Identifier.tryParse(this.soundField.getText().trim());
        if (id != null && Registries.SOUND_EVENT.containsId(id)) {
            this.cfg.chimeSound = id.toString();
        }
    }

    @Override
    public void close() {
        this.acceptTypedSound();
        this.cfg.clamp();
        if (this.global) {

            ClockClient.sendGlobalSave(new ClockGlobalConfig(this.cfg, this.enabled));
        } else if (this.pos != null) {
            ClockClient.sendSave(this.pos, this.cfg);
        }
        super.close();
    }

    private void cancelAndClose() {
        super.close();
    }

    private void preview() {
        this.acceptTypedSound();
        this.cfg.clamp();
        if (this.global) {

            ClockClient.sendGlobalSave(new ClockGlobalConfig(this.cfg, this.enabled));
            ClockClient.sendGlobalPreview();
        } else {
            ClockClient.sendSave(this.pos, this.cfg);
            ClockClient.sendPreview(this.pos);
        }
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xC0101010);

        context.fill(this.panelX, this.panelY, this.panelX + this.panelW,
                this.panelY + this.panelH, 0xE0121212);
        context.drawBorder(this.panelX, this.panelY, this.panelW, this.panelH, 0xFF666666);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2,
                this.panelY + 8, 0xFFFFFF);

        context.enableScissor(this.panelX + 1, this.bodyTop, this.panelX + this.panelW - 1,
                Math.max(this.bodyTop, this.bodyBottom));
        super.render(context, mouseX, mouseY, delta);

        for (final Swatch s : this.swatches) {
            if (s.y + 10 < this.bodyTop || s.y > this.bodyBottom) {
                continue;
            }
            context.fill(s.x, s.y, s.x + 10, s.y + 10, 0xFF000000 | (s.color.getAsInt() & 0xFFFFFF));
            context.drawBorder(s.x, s.y, 10, 10, 0xFF000000);
        }

        this.drawSoundList(context, mouseX, mouseY);
        context.disableScissor();

        this.drawScrollBar(context);
        this.drawFooter(context, mouseX, mouseY, delta);
    }

    private void drawFooter(final DrawContext context, final int mouseX, final int mouseY,
                            final float delta) {
        final int top = this.panelY + this.panelH - FOOTER_H;
        final int bottom = this.panelY + this.panelH;
        context.fill(this.panelX + 1, top, this.panelX + this.panelW - 1, bottom - 1, 0xF0121212);

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.mtrlte.clock.sound.current", this.cfg.chimeSound),
                this.width / 2, top + 4, 0xFFAAAAAA);
        for (final ButtonWidget button : this.footerButtons) {
            button.render(context, mouseX, mouseY, delta);
        }
    }

    private void drawScrollBar(final DrawContext context) {
        final int max = this.maxScrollRows();
        if (max <= 0) {
            return;
        }
        final int x = this.panelX + this.panelW - 8;
        final int top = this.rowsTop;
        final int h = this.bodyBottom - this.rowsTop;
        if (h <= 0) {
            return;
        }
        final int total = this.rowCount;
        final int barH = this.scrollThumbH();
        final int barY = top + (h - barH) * this.scrollRows / max;
        context.fill(x, top, x + 5, top + h, 0x40FFFFFF);
        context.fill(x, barY, x + 5, barY + barH, 0xFFBFBFBF);
    }

    private int scrollThumbH() {
        final int h = this.bodyBottom - this.rowsTop;
        return Math.max(12, (int) ((long) h * this.visibleRows() / Math.max(1, this.rowCount)));
    }

    private boolean hitScrollBar(final double mx, final double my) {
        final int x = this.panelX + this.panelW - 8;
        return this.maxScrollRows() > 0 && mx >= x - 2 && mx < x + 7
                && my >= this.rowsTop && my < this.bodyBottom;
    }

    private void applyScrollFromMouse(final double my, final int grab) {
        final int h = this.bodyBottom - this.rowsTop;
        final int thumb = this.scrollThumbH();
        final int track = Math.max(1, h - thumb);
        final double py = grab < 0 ? my - this.rowsTop - thumb / 2.0 : my - grab - this.rowsTop;
        final int r = (int) Math.round(Math.max(0, Math.min(track, py)) * this.maxScrollRows() / (double) track);
        if (r != this.scrollRows) {
            this.scrollRows = clamp(r, 0, this.maxScrollRows());
            this.requestRebuild();
        }
    }

    private int soundListTop() {
        return row(16);
    }

    private int soundListHeight() {
        return Math.max(0, Math.min(this.soundListH(), this.bodyBottom - this.soundListTop()));
    }

    private void drawSoundList(final DrawContext context, final int mouseX, final int mouseY) {
        final int x = this.panelX + PAD;
        final int y = this.soundListTop();
        final int w = this.contentW;
        final int h = this.soundListHeight();
        final int rh = this.soundRowH();
        if (h <= 0 || y >= this.bodyBottom) {
            return;
        }

        context.fill(x, y, x + w, y + h, 0x60000000);
        context.drawBorder(x, y, w, h, 0xFF3A3A3A);

        context.enableScissor(x, y, x + w, y + h);
        int ry = y - this.soundScroll;
        for (final Identifier id : this.viewSounds) {
            if (ry + rh > y && ry < y + h) {
                final boolean hovered = mouseX >= x && mouseX < x + w
                        && mouseY >= Math.max(y, ry) && mouseY < Math.min(y + h, ry + rh);
                final boolean selected = id.toString().equals(this.cfg.chimeSound);
                if (hovered) {
                    context.fill(x, ry, x + w, ry + rh, 0x30FFFFFF);
                }
                if (selected) {
                    context.fill(x, ry, x + 2, ry + rh, 0xFF38C24E);
                }
                context.drawTextWithShadow(this.textRenderer, Text.literal(id.toString()),
                        x + 6, ry + (rh - 8) / 2, selected ? 0xFFFFFF : 0xFFAAAAAA);
            }
            ry += rh;
        }
        context.disableScissor();

        if (this.viewSounds.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("screen.mtrlte.clock.sound.empty"), x + w / 2,
                    y + h / 2 - 4, 0xFFAAAAAA);
        }
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button == 0 && this.hitScrollBar(mouseX, mouseY)) {
            final int h = this.bodyBottom - this.rowsTop;
            final int thumb = this.scrollThumbH();
            final int thumbY = this.rowsTop + (h - thumb) * this.scrollRows / Math.max(1, this.maxScrollRows());
            this.scrollGrab = (mouseY >= thumbY && mouseY < thumbY + thumb) ? (int) (mouseY - thumbY) : -1;
            this.draggingScrollBar = true;
            this.applyScrollFromMouse(mouseY, this.scrollGrab);
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }
        final int x = this.panelX + PAD;
        final int y = this.soundListTop();
        final int w = this.contentW;
        final int h = this.soundListHeight();
        if (h > 0 && mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h) {
            final int index = (int) ((mouseY - y + this.soundScroll) / this.soundRowH());
            if (index >= 0 && index < this.viewSounds.size()) {
                this.cfg.chimeSound = this.viewSounds.get(index).toString();
                this.soundText = this.cfg.chimeSound;
                if (this.soundField != null) {
                    this.soundField.setText(this.cfg.chimeSound);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(final double mouseX, final double mouseY, final int button, final double deltaX, final double deltaY) {
        if (this.draggingScrollBar) {
            this.applyScrollFromMouse(mouseY, this.scrollGrab);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
        if (this.draggingScrollBar) {
            this.draggingScrollBar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontalAmount, final double verticalAmount) {
        final double amount = verticalAmount;
        final int max = this.maxSoundScroll();
        final int x = this.panelX + PAD;
        final int y = this.soundListTop();
        if (max > 0 && mouseX >= x && mouseX < x + this.contentW
                && mouseY >= y && mouseY < y + this.soundListHeight()) {
            this.soundScroll = (int) Math.max(0, Math.min(max,
                    this.soundScroll - amount * this.soundRowH() * 3));
            return true;
        }

        if (this.maxScrollRows() > 0 && mouseX >= this.panelX && mouseX < this.panelX + this.panelW
                && mouseY >= this.bodyTop && mouseY < this.bodyBottom) {
            final int before = this.scrollRows;
            final int step = amount > 0 ? -1 : 1;
            this.scrollRows = clamp(this.scrollRows + step, 0, this.maxScrollRows());
            if (this.scrollRows != before) {
                this.requestRebuild();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static Text onOff(final boolean value) {
        return Text.translatable(value ? "screen.mtrlte.clock.on" : "screen.mtrlte.clock.off");
    }

    private static <E> E next(final E[] values, final E current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) {
                return values[(i + 1) % values.length];
            }
        }
        return values[0];
    }

    private static final class Swatch {
        final int x;
        final int y;
        final IntSupplier color;

        Swatch(final int x, final int y, final IntSupplier color) {
            this.x = x;
            this.y = y;
            this.color = color;
        }
    }

    private static final class LengthSlider extends SliderWidget {

        private final String labelKey;
        private final float fallback;
        private final FloatSetter setter;

        LengthSlider(final int x, final int y, final int w, final int h, final String labelKey,
                     final float initial, final float fallback, final FloatSetter setter) {
            super(x, y, w, h,
                    Text.translatable(labelKey, String.format(Locale.ROOT, "%.1f",
                            ClockConfig.snapLength(initial, fallback))),
                    toSlider(ClockConfig.snapLength(initial, fallback)));
            this.labelKey = labelKey;
            this.fallback = fallback;
            this.setter = setter;
        }

        static double toSlider(final float length) {
            return Math.log(length / ClockConfig.MIN_LENGTH)
                    / Math.log(ClockConfig.MAX_LENGTH / ClockConfig.MIN_LENGTH);
        }

        float length() {
            return ClockConfig.snapLength(
                    (float) (ClockConfig.MIN_LENGTH * Math.pow(
                            ClockConfig.MAX_LENGTH / ClockConfig.MIN_LENGTH, this.value)), this.fallback);
        }

        @Override
        protected void updateMessage() {
            if (this.labelKey == null) {
                return;
            }
            this.setMessage(Text.translatable(this.labelKey,
                    String.format(Locale.ROOT, "%.1f", this.length())));
        }

        @Override
        protected void applyValue() {
            if (this.setter != null) {
                this.setter.set(this.length());
            }
        }
    }

    private interface FloatSetter {
        void set(float value);
    }
}
