package dev.js.mtrheadlight.security;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionUtil;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class LiquidScannerConfigScreen extends Screen {

    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int ROW_H = 16;

    private static final int BAR_W = 4;

    private final BlockPos pos;

    private final List<Identifier> all = new ArrayList<>();

    private final List<Identifier> view = new ArrayList<>();

    private final Set<Identifier> selected = new LinkedHashSet<>();

    private TextFieldWidget search;
    private int scroll;
    private boolean draggingScrollBar;
    private int scrollGrab = -1;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int listX;
    private int listTop;
    private int listW;
    private int listH;

    public LiquidScannerConfigScreen(final BlockPos pos, final boolean configured,
                                     final Set<Identifier> ids) {
        super(Text.translatable("screen.mtrlte.liquid_scanner"));
        this.pos = pos;
        this.all.addAll(sortedPotions());
        this.selected.addAll(configured ? ids : defaults());
        this.refresh();
    }

    public static List<Identifier> listLiquids() {
        return sortedPotions();
    }

    public static Text liquidName(final Identifier id) {
        return nameOf(id);
    }

    public static int liquidDotColor(final Identifier id) {
        return liquidColor(id);
    }

    private static List<Identifier> sortedPotions() {
        final List<Identifier> out = new ArrayList<>(Registries.POTION.getIds());
        out.addAll(LiquidScannerBlock.EXTRA_LIQUIDS);
        out.sort(Comparator.<Identifier, String>comparing(id -> nameOf(id).getString(),
                String.CASE_INSENSITIVE_ORDER).thenComparing(Identifier::toString));
        return out;
    }

    public static Set<Identifier> defaults() {
        final Set<Identifier> out = new LinkedHashSet<>();
        for (final Identifier id : Registries.POTION.getIds()) {
            final Potion potion = Registries.POTION.get(id);
            if (potion == null) {
                continue;
            }
            for (final StatusEffectInstance effect : potion.getEffects()) {
                if (effect.getEffectType().getCategory() == StatusEffectCategory.HARMFUL) {
                    out.add(id);
                    break;
                }
            }
        }
        out.add(LiquidScannerBlock.LIQUID_LAVA);
        return out;
    }

    private static Text nameOf(final Identifier id) {
        if (LiquidScannerBlock.EXTRA_LIQUIDS.contains(id)) {
            return Text.translatable("screen.mtrlte.liquid." + id.getPath().substring("liquid/".length()));
        }
        final Potion potion = Registries.POTION.get(id);
        if (potion != null) {
            final String key = potion.finishTranslationKey("item.minecraft.potion.effect.");
            if (key != null && I18n.hasTranslation(key)) {
                return Text.translatable(key);
            }
        }
        return Text.literal(id.getPath());
    }

    private static int liquidColor(final Identifier id) {
        if (id.equals(LiquidScannerBlock.LIQUID_LAVA)) {
            return 0xFF6A00;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_WATER)) {
            return 0x3F76E4;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_MILK)) {
            return 0xF2F2F2;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_HONEY)) {
            return 0xE8A200;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_COD)) {
            return 0xB98A50;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_SALMON)) {
            return 0xC46A5A;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_PUFFERFISH)) {
            return 0xD8C24A;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_TROPICAL_FISH)) {
            return 0xE0559C;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_AXOLOTL)) {
            return 0xE88BB4;
        }
        if (id.equals(LiquidScannerBlock.LIQUID_TADPOLE)) {
            return 0x6F7C4A;
        }
        return 0;
    }

    private void refresh() {
        final String q = this.search == null ? ""
                : this.search.getText().trim().toLowerCase(Locale.ROOT);
        this.view.clear();
        for (final Identifier id : this.all) {
            if (q.isEmpty()
                    || id.toString().toLowerCase(Locale.ROOT).contains(q)
                    || nameOf(id).getString().toLowerCase(Locale.ROOT).contains(q)) {
                this.view.add(id);
            }
        }
        this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll()));
    }

    private int maxScroll() {
        return Math.max(0, this.view.size() * ROW_H - this.listH);
    }

    @Override
    protected void init() {
        this.panelW = Math.min(320, this.width - 40);
        this.panelH = Math.min(224, this.height - 40);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        this.search = new TextFieldWidget(this.textRenderer, this.panelX + 10, this.panelY + 26,
                this.panelW - 20, 18, Text.translatable("screen.mtrlte.liquid_scanner.search"));
        this.search.setMaxLength(48);
        this.search.setChangedListener(text -> this.refresh());
        this.addDrawableChild(this.search);

        this.listX = this.panelX + 10;
        this.listTop = this.panelY + 50;
        this.listW = this.panelW - 20;

        this.listH = this.panelH - 50 - 48;

        final int by = this.panelY + this.panelH - 26;
        final int gap = 6;
        final int bw = (this.listW - gap * 2) / 3;
        addButton(this.listX, by, bw, 20, "screen.mtrlte.liquid_scanner.defaultButton",
                b -> {
                    this.selected.clear();
                    this.selected.addAll(defaults());
                });
        addButton(this.listX + (bw + gap), by, bw, 20, "screen.mtrlte.liquid_scanner.clearButton",
                b -> this.selected.clear());
        addButton(this.listX + (bw + gap) * 2, by, bw, 20, "btn.cancel", b -> this.cancelAndClose());

        this.refresh();
    }

    private void addButton(final int x, final int y, final int w, final int h, final String key,
                           final ButtonWidget.PressAction action) {
        this.addDrawableChild(ButtonWidget.builder(Text.translatable(key), action)
                .dimensions(x, y, w, h).build());
    }

    @Override
    public void close() {
        this.saveAndClose();
    }

    private void cancelAndClose() {
        super.close();
    }

    private void saveAndClose() {
        SecurityClient.sendSave(this.pos, this.selected);
        super.close();
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY,
                       final float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xC0101010);

        context.fill(this.panelX, this.panelY, this.panelX + this.panelW,
                this.panelY + this.panelH, 0xE0121212);
        context.drawBorder(this.panelX, this.panelY, this.panelW, this.panelH, 0xFF666666);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title,
                this.width / 2, this.panelY + 8, 0xFFFFFF);

        super.render(context, mouseX, mouseY, delta);

        context.enableScissor(this.listX, this.listTop, this.listX + this.listW,
                this.listTop + this.listH);
        int y = this.listTop - this.scroll;
        for (final Identifier id : this.view) {
            if (y + ROW_H > this.listTop && y < this.listTop + this.listH) {
                this.drawRow(context, id, y, mouseX, mouseY);
            }
            y += ROW_H;
        }
        context.disableScissor();

        if (this.view.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("screen.mtrlte.liquid_scanner.empty"),
                    this.width / 2, this.listTop + 8, 0xFFAAAAAA);
        }
        this.drawScrollBar(context);

        final Text hint = Text.translatable("screen.mtrlte.liquid_scanner.hint", this.selected.size());
        context.drawCenteredTextWithShadow(this.textRenderer, hint, this.width / 2,
                this.panelY + this.panelH - 42, 0xFFAAAAAA);
    }

    private void drawRow(final DrawContext context, final Identifier id, final int y,
                         final int mouseX, final int mouseY) {
        final boolean hovered = mouseX >= this.listX && mouseX < this.listX + this.listW
                && mouseY >= y && mouseY < y + ROW_H;
        if (hovered) {
            context.fill(this.listX, y, this.listX + this.listW, y + ROW_H, 0x30FFFFFF);
        }
        final boolean on = this.selected.contains(id);

        final int bx = this.listX + 3;
        final int by = y + 3;
        context.fill(bx, by, bx + 10, by + 10, 0xFF1A1A1A);
        context.drawBorder(bx, by, 10, 10, 0xFF9A9A9A);
        if (on) {
            context.fill(bx + 2, by + 2, bx + 8, by + 8, 0xFF38C24E);
            context.drawBorder(bx + 2, by + 2, 6, 6, 0xFFD8FFDD);
        }

        context.drawTextWithShadow(this.textRenderer, nameOf(id), bx + 16, y + 4,
                on ? 0xFFFFFF : 0xFFAAAAAA);

        final Potion potion = Registries.POTION.get(id);
        final int dotX = this.listX + this.listW - 14;
        final int extraColor = liquidColor(id);
        if (extraColor != 0) {

            context.fill(dotX, y + 5, dotX + 8, y + 13, 0xFF000000 | extraColor);
            context.drawBorder(dotX, y + 5, 8, 8, 0x60FFFFFF);
        } else if (potion != null) {
            context.fill(dotX, y + 5, dotX + 8, y + 13,
                    0xFF000000 | (PotionUtil.getColor(potion) & 0xFFFFFF));
            context.drawBorder(dotX, y + 5, 8, 8, 0x60FFFFFF);
        }
    }

    private void drawScrollBar(final DrawContext context) {
        final int max = this.maxScroll();
        if (max <= 0) {
            return;
        }
        final int x = this.listX + this.listW - BAR_W;
        context.fill(x, this.listTop, x + BAR_W, this.listTop + this.listH, 0x40FFFFFF);
        final int barH = this.scrollThumbH();
        final int barY = this.listTop + (this.listH - barH) * this.scroll / max;
        context.fill(x, barY, x + BAR_W, barY + barH, 0xFFBFBFBF);
    }

    private int scrollThumbH() {
        return Math.max(16, this.listH * this.listH / Math.max(1, this.view.size() * ROW_H));
    }

    private boolean hitScrollBar(final double mx, final double my) {
        final int x = this.listX + this.listW - BAR_W;
        return this.maxScroll() > 0 && mx >= x - 2 && mx < this.listX + this.listW + 2
                && my >= this.listTop && my < this.listTop + this.listH;
    }

    private void applyScrollFromMouse(final double my, final int grab) {
        final int thumb = this.scrollThumbH();
        final int track = Math.max(1, this.listH - thumb);
        final double py = grab < 0 ? my - this.listTop - thumb / 2.0 : my - grab - this.listTop;
        this.scroll = (int) Math.round(Math.max(0, Math.min(track, py)) * this.maxScroll() / (double) track);
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (button == 0 && this.hitScrollBar(mouseX, mouseY)) {
            final int thumb = this.scrollThumbH();
            final int thumbY = this.listTop + (this.listH - thumb) * this.scroll / Math.max(1, this.maxScroll());
            this.scrollGrab = (mouseY >= thumbY && mouseY < thumbY + thumb) ? (int) (mouseY - thumbY) : -1;
            this.draggingScrollBar = true;
            this.applyScrollFromMouse(mouseY, this.scrollGrab);
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && mouseX >= this.listX && mouseX < this.listX + this.listW
                && mouseY >= this.listTop && mouseY < this.listTop + this.listH) {
            final int index = (int) ((mouseY - this.listTop + this.scroll) / ROW_H);
            if (index >= 0 && index < this.view.size()) {
                final Identifier id = this.view.get(index);
                if (!this.selected.remove(id)) {
                    this.selected.add(id);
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
        final int max = this.maxScroll();
        if (max > 0) {
            this.scroll = (int) Math.max(0, Math.min(max, this.scroll - amount * ROW_H * 2));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
