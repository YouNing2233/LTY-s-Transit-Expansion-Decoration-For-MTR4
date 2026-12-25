package dev.js.mtrheadlight.railing;

import dev.js.mtrheadlight.ColorPickerScreen;
import dev.js.mtrheadlight.ui.LtedUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Locale;

public final class RopeFenceConfigScreen extends Screen {

    private static final int W = 320;
    private static final int H = 288;

    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_GRAY = 0xFFAAAAAA;
    private static final int TEXT_WARN = 0xFFFFAA55;
    private static final int TEXT_OK = 0xFF88DD88;

    private final RopeConfig config;

    private TextFieldWidget widthField;
    private TextFieldWidget heightField;
    private TextFieldWidget spacingField;
    private TextFieldWidget sagField;
    private TextFieldWidget urlField;
    private ButtonWidget lockButton;
    private ButtonWidget clearIconButton;

    private String hint = "";
    private boolean updatingFields = false;

    private String aspectAppliedUrl = "";

    private net.minecraft.client.gui.Element lastFocused;

    public RopeFenceConfigScreen(final RopeConfig config) {
        super(Text.literal("绳索自定义"));
        final RopeConfig copy = config == null ? new RopeConfig() : config.copy();
        copy.clamp();
        this.config = copy;
        this.aspectAppliedUrl = this.config.iconUrl;
    }

    @Override
    protected void init() {
        final int left = this.width / 2 - W / 2;
        final int top = this.height / 2 - H / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("选择颜色…"), b ->
                this.client.setScreen(new ColorPickerScreen(this, "绳索颜色", this.config.color, rgb -> {
                    this.config.color = rgb & 0xFFFFFF;
                    this.client.setScreen(this);
                }))).dimensions(left + 200, top + 26, 110, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("选择图标…"), b ->
                this.client.setScreen(new RopeIconPickScreen(this, picked -> {
                    if (picked == null) {
                        this.config.icon = "";
                        this.config.iconUrl = "";
                        if (this.urlField != null) {
                            rewrite(this.urlField, "");
                        }
                    } else {
                        this.config.icon = picked.toString();
                        this.config.iconUrl = "";
                        if (this.urlField != null) {
                            rewrite(this.urlField, "");
                        }
                        this.aspectAppliedUrl = "";
                        final double aspect = RopeIconCache.pixelAspect(picked);
                        this.config.iconHeight = 0.1D;
                        this.config.iconWidth = clampSize(0.1D * aspect);
                        rewrite(this.heightField, fmt(this.config.iconHeight));
                    }
                    this.hint = "";
                    this.client.setScreen(this);
                }))).dimensions(left + 10, top + 72, 120, 20).build());

        this.clearIconButton = ButtonWidget.builder(Text.literal("清除"), b -> {
            this.config.icon = "";
            this.config.iconUrl = "";
            this.aspectAppliedUrl = "";
            if (this.urlField != null) {
                rewrite(this.urlField, "");
            }
            this.hint = "";
            refreshWidgets();
        }).dimensions(left + 260, top + 72, 50, 20).build();
        this.addDrawableChild(this.clearIconButton);

        this.urlField = new TextFieldWidget(this.textRenderer, left + 62, top + 95, 154, 20,
                Text.literal("图床 URL"));
        this.urlField.setMaxLength(RopeConfig.MAX_URL_LENGTH);
        this.urlField.setPlaceholder(Text.literal("https://…/icon.png 或 .gif"));
        this.urlField.setText(this.config.iconUrl == null ? "" : this.config.iconUrl);
        this.addDrawableChild(this.urlField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("连接图床"), b -> onUrlApply())
                .dimensions(left + 220, top + 95, 90, 20).build());

        this.widthField = new TextFieldWidget(this.textRenderer, left + 32, top + 136, 46, 20,
                Text.literal("宽"));
        this.widthField.setMaxLength(16);
        this.widthField.setText(fmt(this.config.iconWidth));
        this.widthField.setChangedListener(s -> onSizeEdited(true, s));
        this.addDrawableChild(this.widthField);

        this.heightField = new TextFieldWidget(this.textRenderer, left + 106, top + 136, 46, 20,
                Text.literal("高"));
        this.heightField.setMaxLength(16);
        this.heightField.setText(fmt(this.config.iconHeight));
        this.heightField.setChangedListener(s -> onSizeEdited(false, s));
        this.addDrawableChild(this.heightField);

        this.lockButton = ButtonWidget.builder(lockLabel(), b -> {
            this.config.lockAspect = !this.config.lockAspect;
            if (this.config.lockAspect) {

                onSizeEdited(true, fmt(this.config.iconWidth));
            }
            refreshWidgets();
        }).dimensions(left + 164, top + 136, 146, 20).build();
        this.addDrawableChild(this.lockButton);

        this.spacingField = new TextFieldWidget(this.textRenderer, left + 42, top + 164, 50, 20,
                Text.literal("间距"));
        this.spacingField.setMaxLength(16);
        this.spacingField.setText(fmt(this.config.spacing));
        this.spacingField.setChangedListener(this::onSpacingEdited);
        this.addDrawableChild(this.spacingField);

        this.sagField = new TextFieldWidget(this.textRenderer, left + 42, top + 212, 50, 20,
                Text.literal("下垂"));
        this.sagField.setMaxLength(16);
        this.sagField.setText(fmt(this.config.sag));
        this.sagField.setChangedListener(this::onSagEdited);
        this.addDrawableChild(this.sagField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("取消"), b -> this.cancelAndClose())
                .dimensions(left + (W - 145) / 2, top + 256, 145, 20).build());

        if (!this.config.iconUrl.isEmpty()) {
            RopeIconCache.requestUrl(this.config.iconUrl);
        }

        refreshWidgets();
    }

    private Text lockLabel() {
        return Text.literal("锁定比例：" + (this.config.lockAspect ? "开" : "关"));
    }

    private void refreshWidgets() {
        if (this.lockButton != null) {
            this.lockButton.setMessage(lockLabel());
        }
        if (this.clearIconButton != null) {
            this.clearIconButton.active = !this.config.icon.isEmpty() || !this.config.iconUrl.isEmpty();
        }
    }

    private void onUrlApply() {
        final String raw = this.urlField == null ? "" : this.urlField.getText().trim();
        if (raw.isEmpty()) {
            this.config.iconUrl = "";
            this.hint = "已清空网络图床链接";
            refreshWidgets();
            return;
        }
        if (!RopeConfig.isHttpUrl(raw)) {
            this.hint = "只支持 http:// 或 https:// 图片链接（png / jpg / gif）";
            return;
        }
        String url = raw;
        if (url.length() > RopeConfig.MAX_URL_LENGTH) {
            url = url.substring(0, RopeConfig.MAX_URL_LENGTH);
            rewrite(this.urlField, url);
        }
        for (int i = 0; i < url.length(); i++) {
            final char c = url.charAt(i);
            if (c <= 0x20 || c == 0x7F) {
                this.hint = "链接里不能有空格或控制字符";
                return;
            }
        }

        this.config.iconUrl = url;
        this.config.icon = "";
        this.config.iconWidth = 0.1D;
        this.aspectAppliedUrl = "";
        this.hint = "";
        RopeIconCache.requestUrl(url);
        refreshWidgets();
    }

    private void onSizeEdited(final boolean widthEdited, final String raw) {
        if (this.updatingFields) {
            return;
        }
        final double fallback = widthEdited ? this.config.iconWidth : this.config.iconHeight;
        final double parsed = parse(raw, fallback);
        if (!Double.isFinite(parsed)) {
            return;
        }
        double value = parsed;
        if (value < RopeConfig.MIN_SIZE) {

            return;
        }
        double w;
        double h;
        if (widthEdited) {
            w = value;
            h = this.config.iconHeight;
            if (this.config.lockAspect) {
                final double aspect = aspectOfIcon();
                h = w / aspect;
            }
        } else {
            h = value;
            w = this.config.iconWidth;
            if (this.config.lockAspect) {
                final double aspect = aspectOfIcon();
                w = h * aspect;
            }
        }
        this.config.iconWidth = w;
        this.config.iconHeight = h;
        if (widthEdited && this.config.lockAspect) {
            rewrite(this.heightField, fmt(h));
        } else if (!widthEdited && this.config.lockAspect) {
            rewrite(this.widthField, fmt(w));
        }
    }

    private void onSpacingEdited(final String raw) {
        if (this.updatingFields) {
            return;
        }
        final double parsed = parse(raw, this.config.spacing);
        if (!Double.isFinite(parsed)) {
            return;
        }
        final double v = parsed;
        if (v < 0.0D) {

            return;
        }
        this.config.spacing = v;
    }

    private void onSagEdited(final String raw) {
        if (this.updatingFields) {
            return;
        }
        final double parsed = parse(raw, this.config.sag);
        if (!Double.isFinite(parsed)) {
            return;
        }
        final double v = parsed;
        if (v < 0.0D) {
            return;
        }
        this.config.sag = v;
    }

    private void clampAndRewrite() {
        final double ow = this.config.iconWidth;
        final double oh = this.config.iconHeight;
        final double os = this.config.spacing;
        final double og = this.config.sag;
        this.config.clamp();
        rewrite(this.widthField, fmt(this.config.iconWidth));
        rewrite(this.heightField, fmt(this.config.iconHeight));
        rewrite(this.spacingField, fmt(this.config.spacing));
        rewrite(this.sagField, fmt(this.config.sag));
        if (this.config.iconWidth != ow || this.config.iconHeight != oh) {
            this.hint = "宽 / 高上限为 50 格，已自动限制";
        } else if (this.config.spacing != os) {
            this.hint = "间距范围为 0–50 格，已自动限制";
        } else if (this.config.sag != og) {
            this.hint = "下垂范围为 0–10 格，已自动限制";
        }
    }

    @Override
    public void tick() {
        super.tick();
        final var focused = this.getFocused();
        if (focused != this.lastFocused) {
            if (this.lastFocused != null) {
                clampAndRewrite();
            }
            this.lastFocused = focused;
        }
    }

    private void rewrite(final TextFieldWidget field, final String text) {
        if (field == null || text.equals(field.getText())) {
            return;
        }
        this.updatingFields = true;
        final int cursor = field.getCursor();
        field.setText(text);
        field.setCursor(Math.min(cursor, text.length()), false);
        this.updatingFields = false;
    }

    private double aspectOfIcon() {
        final String source = RopeIconCache.sourceOf(this.config);
        if (source.isEmpty()) {
            return 1.0D;
        }
        final double aspect = RopeIconCache.pixelAspect(source);
        return aspect > 0.0D && Double.isFinite(aspect) ? aspect : 1.0D;
    }

    private static double clampSize(final double value) {
        return Math.max(RopeConfig.MIN_SIZE, Math.min(RopeConfig.MAX_SIZE, value));
    }

    private static double parse(final String raw, final double fallback) {
        if (raw == null || raw.isBlank()) {
            return Double.NaN;
        }
        try {
            final double v = Double.parseDouble(raw.trim());
            return Double.isFinite(v) ? v : Double.NaN;
        } catch (final NumberFormatException e) {
            return Double.NaN;
        }
    }

    private static String fmt(final double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6D) {
            return String.format(Locale.ROOT, "%d", (long) Math.rint(value));
        }
        final String s = String.format(Locale.ROOT, "%.2f", value);
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '0') {
            end--;
        }
        if (end > 0 && s.charAt(end - 1) == '.') {
            end--;
        }
        return s.substring(0, end);
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        LtedUi.overlay(context, this.width, this.height);
        final int left = this.width / 2 - W / 2;
        final int top = this.height / 2 - H / 2;
        LtedUi.panel(context, left, top, W, H);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, top + 8, TEXT_WHITE);

        final String url = this.config.iconUrl;
        if (!url.isEmpty() && !url.equals(this.aspectAppliedUrl) && RopeIconCache.urlReady(url)) {
            this.aspectAppliedUrl = url;
            if (this.config.lockAspect) {
                final double aspect = RopeIconCache.pixelAspect(url);
                if (aspect > 0.0D && Double.isFinite(aspect)) {
                    this.config.iconHeight = clampSize(this.config.iconWidth / aspect);
                    rewrite(this.heightField, fmt(this.config.iconHeight));
                }
            }
        }

        context.drawText(this.textRenderer, "颜色", left + 10, top + 31, TEXT_GRAY, false);
        context.fill(left + 39, top + 26, left + 57, top + 44, LtedUi.ARGB_GRAY);
        context.fill(left + 40, top + 27, left + 56, top + 43, 0xFF000000 | this.config.color);
        context.drawText(this.textRenderer, String.format(Locale.ROOT, "#%06X", this.config.color & 0xFFFFFF),
                left + 64, top + 31, TEXT_WHITE, false);

        context.fill(left + 10, top + 52, left + W - 10, top + 53, LtedUi.ARGB_GRAY);

        context.drawText(this.textRenderer, "自定义图标", left + 10, top + 59, TEXT_GRAY, false);
        final String source = RopeIconCache.sourceOf(this.config);
        final String iconName = source.isEmpty() ? "无（仅颜色带）" : RopeIconCache.displayName(source);
        final String trimmed = this.textRenderer.trimToWidth(iconName, 126);
        context.drawText(this.textRenderer, trimmed, left + 134, top + 78,
                source.isEmpty() ? TEXT_GRAY : TEXT_WHITE, false);

        context.drawText(this.textRenderer, "网络图床", left + 10, top + 101, TEXT_GRAY, false);
        if (url.isEmpty()) {
            context.drawText(this.textRenderer, "可填 http(s) 图片链接（png / jpg / gif 含动图）",
                    left + 10, top + 120, 0xFF777777, false);
        } else {
            final String status = RopeIconCache.statusText(url);
            final String shown = status.isEmpty() ? "尚未连接图床" : status;
            final int color = RopeIconCache.urlReady(url) ? TEXT_OK
                    : (shown.startsWith("连接失败") ? TEXT_WARN : TEXT_GRAY);
            context.drawText(this.textRenderer, this.textRenderer.trimToWidth(shown, W - 20),
                    left + 10, top + 120, color, false);
        }

        context.drawText(this.textRenderer, "宽", left + 10, top + 142, TEXT_GRAY, false);
        context.drawText(this.textRenderer, "高", left + 88, top + 142, TEXT_GRAY, false);
        context.drawText(this.textRenderer, "间距", left + 10, top + 170, TEXT_GRAY, false);
        context.drawText(this.textRenderer, "格（两图标之间空白，0–50）", left + 100, top + 170, TEXT_GRAY, false);

        context.fill(left + 10, top + 192, left + W - 10, top + 193, LtedUi.ARGB_GRAY);

        context.drawText(this.textRenderer, "下垂", left + 10, top + 199, TEXT_GRAY, false);
        context.drawText(this.textRenderer, "格（0 = 无下垂，0–10）", left + 100, top + 218, TEXT_GRAY, false);

        if (!this.hint.isEmpty()) {
            context.drawText(this.textRenderer, this.textRenderer.trimToWidth(this.hint, W - 20),
                    left + 10, top + 240, TEXT_WARN, false);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        clampAndRewrite();
        this.config.clamp();
        RopeConfigClient.save(this.config);
        super.close();
    }

    private void cancelAndClose() {
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
