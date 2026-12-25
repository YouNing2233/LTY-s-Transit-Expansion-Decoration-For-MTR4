package dev.js.mtrheadlight;

import dev.js.mtrheadlight.decor.DecorConfig;
import dev.js.mtrheadlight.ui.LtedUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

public final class ColorPickerScreen extends Screen {

    static MutableText tr(final String key, final Object... args) {
        return Text.translatable(key, args);
    }

    private static final int PAD = 12;

    private static final int SV_MAX = 120;
    private static final int SV_MIN = 48;
    private static final int HUE_W = 60;
    private static final int HUE_GAP = 8;
    private static final int COL_GAP = 14;
    private static final int COL_W = 90;
    private static final int LABEL_W = 18;
    private static final int FIELD_W = 66;
    private static final int FIELD_H = 16;
    private static final int PREVIEW_H = 16;
    private static final int BTN_H = 20;
    private static final int BTN_W = 70;
    private static final int RESET_W = 60;

    private static final int TITLE_H = 26;

    private static final int ERR_H = 10;

    private static final int FIXED_W = PAD + HUE_GAP + HUE_W + COL_GAP + COL_W + PAD;

    private static final int FIXED_H = TITLE_H + 10 + PREVIEW_H + 6 + ERR_H + 8 + 10 + BTN_H + 12;

    private static final int SOURCE_H = 42;

    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_BLACK = 0xFF000000;
    private static final int COLOR_RED = 0xFFFF5555;

    private enum Drag {
        NONE, SV, HUE
    }

    private final Screen parentScreen;
    private final IntConsumer onDone;

    private final int initialRgb;

    public interface AppearanceDone {
        void accept(int source, int rgb, long stationId, int stationColor, long lineId, int lineColor);
    }

    private final boolean hasSourceRow;
    private final int initialSource;
    private int stationRgb;
    private int lineRgb;
    private long stationId;
    private long lineId;
    private long initialStationId;
    private long initialLineId;
    private final AppearanceDone onDoneWithSource;
    private final List<ButtonWidget> sourceButtons = new ArrayList<>();
    private int source;
    private int customRgb;
    private int sourceLabelY;
    private int selected;

    private float hue;
    private float sat;
    private float bright;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int svX;
    private int svY;
    private int svW;
    private int svH;
    private int hueX;
    private int hueY;
    private int colX;
    private int hexY;
    private int redY;
    private int greenY;
    private int blueY;
    private int resetX;
    private int resetY;
    private int previewX;
    private int previewY;
    private int previewW;
    private int errorY;
    private int buttonY;

    private TextFieldWidget hexField;
    private TextFieldWidget redField;
    private TextFieldWidget greenField;
    private TextFieldWidget blueField;

    private boolean hexInvalid;

    private boolean rgbInvalid;

    private boolean syncing;
    private Drag dragging = Drag.NONE;

    public ColorPickerScreen(final Screen parentScreen, final String label, final int initialRgb,
                             final IntConsumer onDone) {
        super(tr("color.title", label));
        this.parentScreen = parentScreen;
        this.onDone = onDone;
        this.initialRgb = initialRgb & 0xFFFFFF;
        this.selected = this.initialRgb;
        this.hasSourceRow = false;
        this.initialSource = 2;
        this.source = 2;
        this.customRgb = this.initialRgb;
        this.stationRgb = this.initialRgb;
        this.lineRgb = this.initialRgb;
        this.stationId = 0L;
        this.lineId = 0L;
        this.initialStationId = 0L;
        this.initialLineId = 0L;
        this.onDoneWithSource = null;
        syncHsvFromRgb(this.selected);
    }

    public ColorPickerScreen(final Screen parentScreen, final String label, final int initialRgb,
                             final int initialSource, final int stationRgb, final int lineRgb,
                             final long stationId, final long lineId,
                             final AppearanceDone onDone) {
        super(tr("color.title", label));
        this.parentScreen = parentScreen;
        this.onDone = null;
        this.hasSourceRow = true;
        this.initialSource = clampInt(initialSource, 0, 2);
        this.source = this.initialSource;
        this.stationRgb = stationRgb & 0xFFFFFF;
        this.lineRgb = lineRgb & 0xFFFFFF;
        this.stationId = stationId;
        this.lineId = lineId;
        this.initialStationId = stationId;
        this.initialLineId = lineId;
        this.onDoneWithSource = onDone;
        this.customRgb = initialRgb & 0xFFFFFF;
        final int shown = this.initialSource == 0 ? this.stationRgb
                : this.initialSource == 1 ? this.lineRgb : this.customRgb;
        this.initialRgb = shown;
        this.selected = shown;
        syncHsvFromRgb(this.selected);
    }

    private static int clampInt(final int value, final int min, final int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp01(final float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private void syncHsvFromRgb(final int rgb) {
        final float[] hsb = Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
        this.hue = hsb[0];
        this.sat = hsb[1];
        this.bright = hsb[2];
    }

    private int rgbFromHsv() {
        return Color.HSBtoRGB(this.hue, this.sat, this.bright) & 0xFFFFFF;
    }

    @Override
    protected void init() {

        final int srcH = this.hasSourceRow ? SOURCE_H : 0;
        this.svW = clampInt(this.width - 16 - FIXED_W, 60, SV_MAX);
        this.svH = clampInt(this.height - FIXED_H - srcH, SV_MIN, SV_MAX);
        this.panelW = FIXED_W + this.svW;
        this.panelH = TITLE_H + srcH + this.svH + 10 + PREVIEW_H + 6 + ERR_H + 8;
        final int blockH = this.panelH + 10 + BTN_H;
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = Math.max(4, (this.height - blockH) / 2);

        final int contentTop = this.panelY + TITLE_H + srcH;
        this.svX = this.panelX + PAD;
        this.svY = contentTop;
        this.hueX = this.svX + this.svW + HUE_GAP;
        this.hueY = contentTop;
        this.colX = this.hueX + HUE_W + COL_GAP;

        this.hexY = contentTop + 1;
        this.redY = contentTop + 24;
        this.greenY = contentTop + 42;
        this.blueY = contentTop + 60;
        this.resetX = this.colX + (LABEL_W + FIELD_W - RESET_W) / 2;
        this.resetY = contentTop + 82;

        this.previewX = this.svX;
        this.previewY = contentTop + this.svH + 10;
        this.previewW = this.svW + HUE_GAP + HUE_W;
        this.errorY = this.previewY + PREVIEW_H + 4;
        this.buttonY = this.panelY + this.panelH + 10;

        this.hexField = new TextFieldWidget(this.textRenderer, this.colX + LABEL_W, this.hexY,
                FIELD_W, FIELD_H, tr("color.hex"));
        this.hexField.setMaxLength(7);
        this.hexField.setTextPredicate(text -> text.matches("#?[0-9a-fA-F]{0,6}"));
        this.hexField.setText(DecorConfig.formatColor(this.selected));
        this.hexField.setChangedListener(this::onHexChanged);
        addDrawableChild(this.hexField);

        this.redField = makeChannelField(this.redY, (this.selected >> 16) & 0xFF);
        this.greenField = makeChannelField(this.greenY, (this.selected >> 8) & 0xFF);
        this.blueField = makeChannelField(this.blueY, this.selected & 0xFF);

        addDrawableChild(ButtonWidget.builder(tr("color.reset"), button -> resetToInitial())
                .dimensions(this.resetX, this.resetY, RESET_W, BTN_H).build());

        this.sourceButtons.clear();
        this.sourceLabelY = this.panelY + TITLE_H + 1;
        if (this.hasSourceRow) {
            final int total = this.panelW - PAD * 2;
            final int bw = Math.max(40, (total - 16) / 3);
            final int by = this.panelY + TITLE_H + 13;
            final String[] keys = {"color.source.station", "color.source.line", "color.source.custom"};
            for (int i = 0; i < 3; i++) {
                final int value = i;
                final ButtonWidget button = ButtonWidget.builder(tr(keys[i]), b -> selectSource(value))
                        .dimensions(this.panelX + PAD + i * (bw + 8), by, bw, BTN_H).build();
                this.sourceButtons.add(button);
                this.addDrawableChild(button);
            }
        }

        final int bx = (this.width - BTN_W) / 2;
        addDrawableChild(ButtonWidget.builder(tr("btn.cancel"), button -> this.close())
                .dimensions(bx, this.buttonY, BTN_W, BTN_H).build());
        refreshSourceButtons();
    }

    private void selectSource(final int value) {
        if (!this.hasSourceRow) {
            this.source = clampInt(value, 0, 2);
            applySelected(value == 0 ? this.stationRgb : value == 1 ? this.lineRgb : this.customRgb);
            refreshSourceButtons();
            return;
        }
        if (value == 0 || value == 1) {
            final boolean station = value == 0;
            if (this.client != null) {
                this.client.setScreen(new ColorTargetSelectScreen(this, station,
                        station ? this.stationId : this.lineId, (id, color) -> {
                            if (station) {
                                this.stationId = id;
                                this.stationRgb = color & 0xFFFFFF;
                            } else {
                                this.lineId = id;
                                this.lineRgb = color & 0xFFFFFF;
                            }
                            this.source = value;
                            applySelected(color);
                            refreshSourceButtons();
                        }));
            }
            return;
        }
        this.source = 2;
        applySelected(this.customRgb);
        refreshSourceButtons();
    }

    private void applySelected(final int rgb) {
        this.selected = rgb & 0xFFFFFF;
        this.hexInvalid = false;
        this.rgbInvalid = false;
        syncHsvFromRgb(this.selected);
        pushFields(true, true);
    }

    private void markCustom() {
        if (!this.hasSourceRow) {
            return;
        }
        this.customRgb = this.selected & 0xFFFFFF;
        if (this.source != 2) {
            this.source = 2;
            refreshSourceButtons();
        }
    }

    private void refreshSourceButtons() {
        final String[] keys = {"color.source.station", "color.source.line", "color.source.custom"};
        for (int i = 0; i < this.sourceButtons.size(); i++) {
            this.sourceButtons.get(i).setMessage(
                    Text.literal(this.source == i ? "▶ " : "").append(tr(keys[i])));
        }
    }

    private TextFieldWidget makeChannelField(final int y, final int value) {
        final TextFieldWidget field = new TextFieldWidget(this.textRenderer, this.colX + LABEL_W, y,
                FIELD_W, FIELD_H, Text.literal("RGB"));
        field.setMaxLength(3);
        field.setTextPredicate(text -> text.matches("[0-9]{0,3}"));
        field.setText(Integer.toString(value));
        field.setChangedListener(text -> onRgbChanged());
        addDrawableChild(field);
        return field;
    }

    static Integer parseHex(final String text) {
        if (text == null) {
            return null;
        }
        String s = text.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 6) {
            return null;
        }
        try {
            return Integer.valueOf(Integer.parseInt(s, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseChannel(final String text) {
        if (text == null) {
            return -1;
        }
        final String s = text.trim();
        if (s.isEmpty() || s.length() > 3) {
            return -1;
        }
        try {
            final int value = Integer.parseInt(s);
            return value >= 0 && value <= 255 ? value : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private int rgbFromFields() {
        final int r = parseChannel(this.redField == null ? null : this.redField.getText());
        final int g = parseChannel(this.greenField == null ? null : this.greenField.getText());
        final int b = parseChannel(this.blueField == null ? null : this.blueField.getText());
        if (r < 0 || g < 0 || b < 0) {
            return -1;
        }
        return (r << 16) | (g << 8) | b;
    }

    private void pushFields(final boolean hex, final boolean rgb) {
        this.syncing = true;
        try {
            if (hex && this.hexField != null) {
                this.hexField.setText(DecorConfig.formatColor(this.selected));
            }
            if (rgb && this.redField != null) {
                this.redField.setText(Integer.toString((this.selected >> 16) & 0xFF));
                this.greenField.setText(Integer.toString((this.selected >> 8) & 0xFF));
                this.blueField.setText(Integer.toString(this.selected & 0xFF));
            }
        } finally {
            this.syncing = false;
        }
    }

    private void onHexChanged(final String text) {
        if (this.syncing) {
            return;
        }
        final Integer rgb = parseHex(text);
        if (rgb != null) {
            this.selected = rgb.intValue();
            this.hexInvalid = false;
            this.rgbInvalid = false;
            syncHsvFromRgb(this.selected);
            pushFields(false, true);
            markCustom();
        } else {

            this.hexInvalid = text != null && text.length() >= 7;
        }
    }

    private void onRgbChanged() {
        if (this.syncing) {
            return;
        }
        final int rgb = rgbFromFields();
        if (rgb >= 0) {
            this.selected = rgb;
            this.hexInvalid = false;
            this.rgbInvalid = false;
            syncHsvFromRgb(this.selected);
            pushFields(true, false);
            markCustom();
        } else {

            this.rgbInvalid = isChannelOutOfRange(this.redField) || isChannelOutOfRange(this.greenField)
                    || isChannelOutOfRange(this.blueField);
        }
    }

    private static boolean isChannelOutOfRange(final TextFieldWidget field) {
        if (field == null) {
            return false;
        }
        final String s = field.getText().trim();
        if (s.isEmpty()) {
            return false;
        }
        return parseChannel(s) < 0;
    }

    private boolean applyFocused() {
        if (this.hexField != null && this.hexField.isFocused()) {
            final Integer rgb = parseHex(this.hexField.getText());
            if (rgb == null) {
                this.hexInvalid = true;
                return false;
            }
            this.selected = rgb.intValue();
            this.hexInvalid = false;
            this.rgbInvalid = false;
            syncHsvFromRgb(this.selected);
            pushFields(true, true);
            return true;
        }
        final int rgb = rgbFromFields();
        if (rgb < 0) {
            this.rgbInvalid = true;
            return false;
        }
        this.selected = rgb;
        this.hexInvalid = false;
        this.rgbInvalid = false;
        syncHsvFromRgb(this.selected);
        pushFields(true, true);
        return true;
    }

    private void complete() {
        if (this.hasSourceRow) {
            if (this.source == 0) {
                this.selected = this.stationRgb;
            } else if (this.source == 1) {
                this.selected = this.lineRgb;
            } else {
                final Integer hexRgb = this.hexField == null ? null : parseHex(this.hexField.getText());
                final int rgb = rgbFromFields();
                this.hexInvalid = hexRgb == null;
                this.rgbInvalid = rgb < 0;
                if (this.hexInvalid || this.rgbInvalid) {
                    return;
                }
                this.selected = this.hexField.isFocused() && hexRgb != null ? hexRgb.intValue() : rgb;
            }
            if (this.onDoneWithSource != null) {
                this.onDoneWithSource.accept(this.source, this.selected & 0xFFFFFF,
                        this.stationId, this.stationRgb, this.lineId, this.lineRgb);
            }
            this.close();
            return;
        }
        final Integer hexRgb = this.hexField == null ? null : parseHex(this.hexField.getText());
        final int rgb = rgbFromFields();
        this.hexInvalid = hexRgb == null;
        this.rgbInvalid = rgb < 0;
        if (this.hexInvalid || this.rgbInvalid) {
            return;
        }
        this.selected = this.hexField.isFocused() && hexRgb != null ? hexRgb.intValue() : rgb;
        if (this.onDone != null) {
            this.onDone.accept(this.selected & 0xFFFFFF);
        }
        this.close();
    }

    private void resetToInitial() {
        this.selected = this.initialRgb;
        if (this.hasSourceRow) {
            this.source = this.initialSource;
            refreshSourceButtons();
            this.selected = this.source == 0 ? this.stationRgb
                    : this.source == 1 ? this.lineRgb : this.customRgb;
        }
        this.hexInvalid = false;
        this.rgbInvalid = false;
        syncHsvFromRgb(this.selected);
        pushFields(true, true);
    }

    private void updateFromSv(final double mouseX, final double mouseY) {
        this.sat = clamp01((float)((mouseX - this.svX) / Math.max(1, this.svW - 1)));
        this.bright = 1.0F - clamp01((float)((mouseY - this.svY) / Math.max(1, this.svH - 1)));
        this.selected = rgbFromHsv();
        this.hexInvalid = false;
        this.rgbInvalid = false;
        pushFields(true, true);
        markCustom();
    }

    private void updateFromHue(final double mouseY) {
        this.hue = clamp01((float)((mouseY - this.hueY) / Math.max(1, this.svH - 1)));
        this.selected = rgbFromHsv();
        this.hexInvalid = false;
        this.rgbInvalid = false;
        pushFields(true, true);
        markCustom();
    }

    private static boolean inRect(final double x, final double y, final int rx, final int ry,
                                  final int rw, final int rh) {
        return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button == 0 && this.svW > 0) {
            if (inRect(mouseX, mouseY, this.svX, this.svY, this.svW, this.svH)) {
                this.dragging = Drag.SV;
                updateFromSv(mouseX, mouseY);
                return true;
            }
            if (inRect(mouseX, mouseY, this.hueX, this.hueY, HUE_W, this.svH)) {
                this.dragging = Drag.HUE;
                updateFromHue(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(final double mouseX, final double mouseY, final int button,
                                final double deltaX, final double deltaY) {
        if (this.dragging == Drag.SV) {
            updateFromSv(mouseX, mouseY);
            return true;
        }
        if (this.dragging == Drag.HUE) {
            updateFromHue(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
        if (this.dragging != Drag.NONE) {
            this.dragging = Drag.NONE;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(final int keyCode, final int scanCode, final int modifiers) {

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.complete();
            return true;
        }
        final boolean enter = keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER;
        if (enter && (this.hexField != null && this.hexField.isFocused()
                || this.redField != null && this.redField.isFocused()
                || this.greenField != null && this.greenField.isFocused()
                || this.blueField != null && this.blueField.isFocused())) {
            applyFocused();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawCentered(final DrawContext context, final Text text, final int cx,
                              final int y, final int color) {
        context.drawCenteredTextWithShadow(this.textRenderer, text, cx, y, color);
    }

    private static int luminance(final int rgb) {
        return (((rgb >> 16) & 0xFF) * 299 + ((rgb >> 8) & 0xFF) * 587 + (rgb & 0xFF) * 114) / 1000;
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {

        LtedUi.overlay(context, this.width, this.height);
        LtedUi.panel(context, this.panelX, this.panelY, this.panelW, this.panelH);
        drawCentered(context, this.title, this.panelX + this.panelW / 2, this.panelY + 8, COLOR_WHITE);
        LtedUi.divider(context, this.panelX + 8, this.panelY + TITLE_H - 6, this.panelW - 16);
        if (this.hasSourceRow) {
            context.drawTextWithShadow(this.textRenderer, tr("color.source"),
                    this.panelX + PAD, this.sourceLabelY, COLOR_WHITE);
        }

        for (int x = 0; x < this.svW; x++) {
            final float s = this.svW <= 1 ? 0.0F : (float)x / (float)(this.svW - 1);
            final int top = 0xFF000000 | (Color.HSBtoRGB(this.hue, s, 1.0F) & 0xFFFFFF);
            context.fillGradient(this.svX + x, this.svY, this.svX + x + 1, this.svY + this.svH,
                    top, COLOR_BLACK);
        }

        for (int i = 0; i < 6; i++) {
            final int y0 = this.hueY + this.svH * i / 6;
            final int y1 = this.hueY + this.svH * (i + 1) / 6;
            final int c0 = 0xFF000000 | (Color.HSBtoRGB(i / 6.0F, 1.0F, 1.0F) & 0xFFFFFF);
            final int c1 = 0xFF000000 | (Color.HSBtoRGB((i + 1) / 6.0F, 1.0F, 1.0F) & 0xFFFFFF);
            context.fillGradient(this.hueX, y0, this.hueX + HUE_W, y1, c0, c1);
        }

        final int svMx = this.svX + Math.round(this.sat * (this.svW - 1));
        final int svMy = this.svY + Math.round((1.0F - this.bright) * (this.svH - 1));
        context.fill(svMx - 3, svMy - 3, svMx + 4, svMy + 4, COLOR_BLACK);
        context.fill(svMx - 2, svMy - 2, svMx + 3, svMy + 3, COLOR_WHITE);

        final int hy = this.hueY + Math.round(this.hue * (this.svH - 1));
        context.fill(this.hueX, hy - 2, this.hueX + HUE_W, hy + 3, COLOR_BLACK);
        context.fill(this.hueX, hy, this.hueX + HUE_W, hy + 1, COLOR_WHITE);

        final int rgb = this.selected & 0xFFFFFF;
        context.fill(this.previewX - 1, this.previewY - 1, this.previewX + this.previewW + 1,
                this.previewY + PREVIEW_H + 1, COLOR_BLACK);
        context.fill(this.previewX, this.previewY, this.previewX + this.previewW,
                this.previewY + PREVIEW_H, 0xFF000000 | rgb);
        drawCentered(context, Text.literal(DecorConfig.formatColor(rgb)),
                this.previewX + this.previewW / 2, this.previewY + (PREVIEW_H - 8) / 2,
                luminance(rgb) > 140 ? 0xFF101010 : 0xFFFFFFFF);

        final int labelDy = (FIELD_H - 8) / 2;
        context.drawTextWithShadow(this.textRenderer, tr("color.hex"),
                this.colX, this.hexY + labelDy, COLOR_WHITE);
        context.drawTextWithShadow(this.textRenderer, tr("color.red"),
                this.colX, this.redY + labelDy, COLOR_WHITE);
        context.drawTextWithShadow(this.textRenderer, tr("color.green"),
                this.colX, this.greenY + labelDy, COLOR_WHITE);
        context.drawTextWithShadow(this.textRenderer, tr("color.blue"),
                this.colX, this.blueY + labelDy, COLOR_WHITE);

        super.render(context, mouseX, mouseY, delta);

        if (this.hexInvalid) {
            drawCentered(context, tr("color.hexInvalid"),
                    this.panelX + this.panelW / 2, this.errorY, COLOR_RED);
        } else if (this.rgbInvalid) {
            drawCentered(context, tr("color.rgbInvalid"),
                    this.panelX + this.panelW / 2, this.errorY, COLOR_RED);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parentScreen);
        }
    }
}
