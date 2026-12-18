
package dev.js.mtrheadlight.xiamen.pids;

import java.util.ArrayList;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class PidsXiamenAdImageScreen extends Screen {

    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int LIST_TOP = 40;
    private static final int ROW_H = 20;
    private static final int PITCH = 24;
    private static final int SIDE = 20;
    private static final int PAGER_W = 56;
    private static final int DONE_W = 144;

    private record Row(String image, Text label) {
    }

    private final Screen parent;
    private final BlockPos dataPos;
    private final List<Row> rows = new ArrayList<>();

    private String current = "";

    private int page;
    private int rowsPerPage = 1;
    private int listW;

    public PidsXiamenAdImageScreen(final Screen parent, final BlockPos dataPos) {
        super(tr("screen.mtrlte.pids_ad_image"));
        this.parent = parent;
        this.dataPos = dataPos;
        readCurrent();
        buildRows();
    }

    private static MutableText tr(final String key, final Object... args) {
        return Text.translatable(key, args);
    }

    private void readCurrent() {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null || client.world == null) {
                return;
            }
            if (client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                this.current = pids.getAdImage();
            }
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not read the advertisement image", t);
        }
    }

    private void buildRows() {
        this.rows.clear();
        this.rows.add(new Row("", tr("btn.pids_ad_image.clear")));
        try {
            for (final PidsXiamenAds.Ad ad : PidsXiamenAds.allAds()) {
                if (ad == null || ad.image() == null) {
                    continue;
                }
                final String image = ad.image().toString();
                final Text label = ad.text() == null || ad.text().getString().isBlank()
                        ? Text.literal(image) : ad.text();
                this.rows.add(new Row(image, label));
            }
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not list the advertisements", t);
        }
    }

    @Override
    protected void init() {
        this.listW = Math.max(80, this.width - SIDE * 2);
        final int doneY = this.height - 40;
        final int pagerY = doneY - 28;
        final int listBottom = pagerY - 12;
        this.rowsPerPage = Math.max(1, (listBottom - LIST_TOP) / PITCH);

        final int pages = Math.max(1, (this.rows.size() + this.rowsPerPage - 1) / this.rowsPerPage);
        this.page = Math.max(0, Math.min(this.page, pages - 1));

        final int from = this.page * this.rowsPerPage;
        final int to = Math.min(this.rows.size(), from + this.rowsPerPage);
        int y = LIST_TOP;
        for (int i = from; i < to; i++) {
            final Row row = this.rows.get(i);
            final Text label = row.image().equals(this.current)
                    ? tr("gui.mtrlte.pids_xiamen.ad_override_row_selected", row.label())
                    : row.label();
            this.addDrawableChild(ButtonWidget.builder(label, b -> pick(row.image()))
                    .dimensions(SIDE, y, this.listW, ROW_H).build());
            y += PITCH;
        }

        this.addDrawableChild(ButtonWidget.builder(tr("gui.done"), b -> back())
                .dimensions(this.width / 2 - DONE_W / 2, doneY, DONE_W, ROW_H).build());

        if (pages > 1) {
            final ButtonWidget prev = ButtonWidget.builder(tr("gui.mtrlte.pids_xiamen.page_prev"), b -> turnPage(-1))
                    .dimensions(SIDE, pagerY, PAGER_W, ROW_H).build();
            prev.active = this.page > 0;
            this.addDrawableChild(prev);
            final ButtonWidget next = ButtonWidget.builder(tr("gui.mtrlte.pids_xiamen.page_next"), b -> turnPage(1))
                    .dimensions(this.width - SIDE - PAGER_W, pagerY, PAGER_W, ROW_H).build();
            next.active = this.page < pages - 1;
            this.addDrawableChild(next);
        }
    }

    private void turnPage(final int delta) {
        this.page = Math.max(0, this.page + delta);
        this.clearAndInit();
    }

    private void pick(final String image) {
        this.current = image == null ? "" : image;
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.world != null
                    && client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                pids.setAdImage(this.current);
            }
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not apply the advertisement image locally", t);
        }
        PidsXiamenNet.sendAdImage(this.dataPos, this.current);
        back();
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

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);

        final Text now = this.current.isEmpty()
                ? tr("btn.pids_ad_image.clear") : labelOf(this.current);
        context.drawCenteredTextWithShadow(this.textRenderer,
                tr("gui.mtrlte.pids_xiamen.ad_override_row_selected", now),
                this.width / 2, 24, this.current.isEmpty() ? 0x909090 : 0xB0B0B0);
    }

    private Text labelOf(final String image) {
        for (final Row row : this.rows) {
            if (row.image().equals(image)) {
                return row.label();
            }
        }
        return Text.literal(image);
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
