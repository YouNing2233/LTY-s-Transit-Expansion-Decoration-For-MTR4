
package dev.js.mtrheadlight.xiamen.pids;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.js.mtrheadlight.LteLog;
import org.mtr.mapping.mapper.CheckboxWidgetExtension;
import org.mtr.mod.client.IDrawing;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class PidsXiamenAdsScreen extends Screen {

    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int LIST_TOP = 20;
    private static final int ROW_H = 20;
    private static final int PITCH = 24;
    private static final int SIDE = 20;

    private static final int BUTTON_W = 144;
    private static final int PAGER_W = 56;

    private final BlockPos dataPos;
    private final Screen parent;

    private final List<PidsXiamenAds.Category> categories = new ArrayList<>();

    private final Set<Long> selected = new LinkedHashSet<>();

    private final List<CheckboxWidgetExtension> boxes = new ArrayList<>();
    private ButtonWidget prevPage;
    private ButtonWidget nextPage;

    private int page;
    private int rowsPerPage = 1;
    private int listW;

    public PidsXiamenAdsScreen(final BlockPos dataPos, final Screen parent) {
        super(tr("gui.mtrlte.pids_xiamen.select_ads"));
        this.dataPos = dataPos;
        this.parent = parent;
        readCategories();
        readSelection();
    }

    private static MutableText tr(final String key, final Object... args) {
        return Text.translatable(key, args);
    }

    private void readCategories() {
        this.categories.clear();
        try {
            this.categories.addAll(PidsXiamenAds.categories());
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not read the advertisement categories", t);
        }
    }

    private void readSelection() {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null || client.world == null) {
                return;
            }
            if (client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                for (final long id : pids.getAdCategories()) {
                    this.selected.add(Long.valueOf(id));
                }
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not read the selected categories", t);
        }
    }

    @Override
    protected void init() {
        this.boxes.clear();

        readCategories();
        this.listW = Math.max(80, this.width - SIDE * 2);

        final int doneY = this.height - 40;
        final int importY = doneY - 28;
        final int listBottom = importY - 16;
        this.rowsPerPage = Math.max(1, (listBottom - LIST_TOP) / PITCH);

        final int pages = Math.max(1, (this.categories.size() + this.rowsPerPage - 1) / this.rowsPerPage);
        this.page = Math.min(this.page, pages - 1);

        final int from = this.page * this.rowsPerPage;
        final int to = Math.min(this.categories.size(), from + this.rowsPerPage);
        int y = LIST_TOP;
        for (int i = from; i < to; i++) {
            final PidsXiamenAds.Category category = this.categories.get(i);
            final Text label = category.name() == null ? Text.literal(category.key()) : category.name();
            final CheckboxWidgetExtension box = new CheckboxWidgetExtension(0, 0, this.listW, ROW_H, false,
                    checked -> {
                        if (checked) {
                            this.selected.add(Long.valueOf(category.id()));
                        } else {
                            this.selected.remove(Long.valueOf(category.id()));
                        }
                    });
            box.setMessage2(new org.mtr.mapping.holder.Text(label.copy()));
            IDrawing.setPositionAndWidth(box, SIDE, y, this.listW);
            box.setChecked(this.selected.contains(Long.valueOf(category.id())));
            try {
                box.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(
                        tr("gui.mtrlte.pids_xiamen.ad_category_tip",
                                category.description() == null ? Text.empty() : category.description(),
                                category.ads().size())));
            } catch (Throwable ignored) {

            }
            this.boxes.add(box);
            this.addDrawableChild(box);
            y += PITCH;
        }

        this.addDrawableChild(ButtonWidget.builder(tr("gui.mtrlte.pids_xiamen.import_pack"),
                        b -> openPackScreen())
                .dimensions(this.width / 2 - BUTTON_W / 2, importY, BUTTON_W, ROW_H).build());

        this.addDrawableChild(ButtonWidget.builder(tr("gui.done"), b -> saveAndClose())
                .dimensions(this.width / 2 - BUTTON_W / 2, doneY, BUTTON_W, ROW_H).build());

        if (pages > 1) {
            this.prevPage = ButtonWidget.builder(tr("gui.mtrlte.pids_xiamen.page_prev"), b -> turnPage(-1))
                    .dimensions(SIDE, importY, PAGER_W, ROW_H).build();
            this.prevPage.active = this.page > 0;
            this.addDrawableChild(this.prevPage);
            this.nextPage = ButtonWidget.builder(tr("gui.mtrlte.pids_xiamen.page_next"), b -> turnPage(1))
                    .dimensions(this.width - SIDE - PAGER_W, importY, PAGER_W, ROW_H).build();
            this.nextPage.active = this.page < pages - 1;
            this.addDrawableChild(this.nextPage);
        }
    }

    private void turnPage(final int delta) {
        this.page = Math.max(0, this.page + delta);
        this.clearAndInit();
    }

    private void openPackScreen() {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        final PidsXiamenAdsScreen self = this;
        try {
            client.setScreen(new PackScreen(client.getResourcePackManager(),
                    manager -> {
                        try {
                            client.options.refreshResourcePacks(manager);
                        } catch (Throwable t) {
                            LteLog.LOGGER.warn("[lte] xiamen pids: could not apply the resource packs", t);
                        }

                        PidsXiamenAds.invalidate();
                        PidsXiamenTicker.invalidate();
                        client.setScreen(self);
                    },
                    client.getResourcePackDir(),
                    Text.translatable("resourcePack.title")));
        } catch (Throwable t) {

            LteLog.LOGGER.warn("[lte] xiamen pids: could not open the resource pack screen", t);
            if (client.player != null) {
                client.player.sendMessage(tr("gui.mtrlte.pids_xiamen.import_pack_failed"), false);
            }
        }
    }

    private long[] selectedIds() {
        final long[] ids = new long[this.selected.size()];
        int i = 0;
        for (final Long id : this.selected) {
            ids[i++] = id.longValue();
        }
        return ids;
    }

    private void apply() {
        final long[] ids = selectedIds();
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.world != null
                    && client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                pids.setAdCategories(ids);
            }
            if (ClientPlayNetworking.canSend(PidsXiamenNet.ID)) {
                ClientPlayNetworking.send(PidsXiamenNet.ID, PidsXiamenNet.categories(this.dataPos, ids));
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not send the advertisement categories", t);
        }
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        context.drawTexture(OPTIONS_BACKGROUND, 0, 0, 0, 0, this.width, this.height, 32, 32);
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);

        if (this.categories.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    tr("gui.mtrlte.pids_xiamen.no_ad_categories"),
                    this.width / 2, this.height / 2 - 20, 0xFF9D9D);
            context.drawCenteredTextWithShadow(this.textRenderer,
                    tr("gui.mtrlte.pids_xiamen.no_ad_categories_hint"),
                    this.width / 2, this.height / 2 - 6, 0x909090);
        }

        super.render(context, mouseX, mouseY, delta);

        final int adCount = countAds();
        context.drawCenteredTextWithShadow(this.textRenderer,
                tr("gui.mtrlte.pids_xiamen.ad_selected", this.selected.size(), adCount),
                this.width / 2, this.height - 80, this.selected.isEmpty() ? 0x909090 : 0xB0B0B0);
        context.drawCenteredTextWithShadow(this.textRenderer, tr("gui.mtrlte.pids_xiamen.ads_source"),
                this.width / 2, this.height - 14, 0x707070);
    }

    private int countAds() {
        try {
            return PidsXiamenAds.adsFor(selectedIds()).size();
        } catch (Throwable t) {
            return 0;
        }
    }

    private void saveAndClose() {
        apply();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
