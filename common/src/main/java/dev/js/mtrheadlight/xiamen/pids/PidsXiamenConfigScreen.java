
package dev.js.mtrheadlight.xiamen.pids;

import java.util.HashSet;
import java.util.Set;

import dev.js.mtrheadlight.LteLog;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongAVLTreeSet;
import org.mtr.mapping.mapper.CheckboxWidgetExtension;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mapping.mapper.ScreenExtension;
import org.mtr.mapping.mapper.TextFieldWidgetExtension;
import org.mtr.mapping.tool.TextCase;
import org.mtr.mod.client.IDrawing;
import org.mtr.mod.screen.PIDSConfigScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class PidsXiamenConfigScreen extends ScreenExtension {

    private static final int ROW_H = 20;

    private static final int MAX_COLUMN = 260;
    private static final int FOOTER_H = 34;

    private final BlockPos dataPos;
    private final BlockPos partnerPos;

    private final LongAVLTreeSet filterIds = new LongAVLTreeSet();

    private final Set<Long> initialPlatforms = new HashSet<>();
    private int displayPage;
    private int initialPage;

    private long[] adCategories = new long[0];

    private String adImage = "";

    private int adCount;

    private CheckboxWidgetExtension selectAll;

    private CheckboxWidgetExtension lineStripBox;
    private org.mtr.mapping.mapper.ButtonWidgetExtension filterButton;
    private ButtonWidget adsButton;

    private ButtonWidget adImageButton;
    private TextFieldWidgetExtension pageInput;

    private boolean hasStation;

    private int colX;
    private int colW;

    private boolean showHint;

    private int stripY;
    private int platformY;
    private int filterY;
    private int noStationY;
    private int pageY;
    private int adsY;

    public PidsXiamenConfigScreen(final BlockPos dataPos, final BlockPos partnerPos) {
        super(new org.mtr.mapping.holder.MutableText(tr("gui.mtrlte.pids_xiamen.config_title")));
        this.dataPos = dataPos;
        this.partnerPos = partnerPos;
        readEntity();
    }

    private static MutableText tr(final String key, final Object... args) {
        return Text.translatable(key, args);
    }

    private void readEntity() {
        try {
            final var client = net.minecraft.client.MinecraftClient.getInstance();
            if (client.world == null
                    || !(client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids)) {
                return;
            }
            final LongAVLTreeSet live = pids.getPlatformIds();
            if (live != null) {
                this.filterIds.addAll(live);
                for (final long id : live.toLongArray()) {
                    this.initialPlatforms.add(Long.valueOf(id));
                }
            }
            this.displayPage = Math.max(0, pids.getDisplayPage());
            this.initialPage = this.displayPage;
            readAds(pids);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not read the block entity for the screen", t);
        }
    }

    private CheckboxWidgetExtension selectAll() {
        if (this.selectAll == null) {
            this.selectAll = new CheckboxWidgetExtension(0, 0, 0, ROW_H, false, checked -> {
                if (checked) {
                    this.filterIds.clear();
                }
            });
            this.selectAll.setMessage2(new org.mtr.mapping.holder.Text(
                    tr("gui.mtr.automatically_detect_nearby_platform")));
        }
        return this.selectAll;
    }

    private boolean isLcdBlock() {
        try {
            final var client = net.minecraft.client.MinecraftClient.getInstance();
            return client.world != null
                    && client.world.getBlockState(this.dataPos).getBlock() instanceof PsdLcdBlock;
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean hasStation() {
        try {
            return PidsXiamenRenderer.resolveStation(this.dataPos) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    protected void init2() {
        if (this.pageInput != null) {
            this.displayPage = parsePage(this.pageInput.getText2(), this.displayPage);
        }

        refreshAds();
        this.colW = Math.min(MAX_COLUMN, this.width - 48);
        this.colX = this.width / 2 - this.colW / 2;
        this.hasStation = hasStation();
        this.showHint = this.height >= 300;

        final int footerY = this.height - FOOTER_H;
        final int top = this.showHint ? 66 : 46;
        final boolean lcd = isLcdBlock();
        final int extra = this.hasStation ? 0 : 12;
        final int rows = (lcd ? 1 : 0) + 5;
        final int available = footerY - 4 - top - extra;
        final int gap = Math.min(30, Math.max(ROW_H, available / rows));
        int y = top;

        this.stripY = -1;
        if (lcd) {
            this.stripY = y;
            this.lineStripBox = new CheckboxWidgetExtension(0, 0, 0, ROW_H, false,
                    checked -> PidsXiamenSettings.setLineStrip(checked));
            this.lineStripBox.setMessage2(new org.mtr.mapping.holder.Text(
                    tr("gui.mtrlte.psd_lcd.line_strip")));
            this.lineStripBox.setChecked(PidsXiamenSettings.lineStrip());
            IDrawing.setPositionAndWidth(this.lineStripBox, this.colX, y, this.colW);
            this.addDrawableChild(this.lineStripBox);
            y += gap;
        }

        this.platformY = y;
        final CheckboxWidgetExtension box = selectAll();
        IDrawing.setPositionAndWidth(box, this.colX, y, this.colW);
        box.setChecked(this.filterIds.isEmpty());
        this.addDrawableChild(box);
        y += gap;

        this.filterY = y;
        this.filterButton = PIDSConfigScreen.getPlatformFilterButton(
                new org.mtr.mapping.holder.BlockPos(this.dataPos), selectAll(), this.filterIds, this);
        if (this.filterButton != null) {
            IDrawing.setPositionAndWidth(this.filterButton, this.colX, y, this.colW);
            this.filterButton.setMessage2(new org.mtr.mapping.holder.Text(tr("gui.mtrlte.pids_xiamen.pick_platforms")));
            this.filterButton.active = this.hasStation;
            this.addDrawableChild(this.filterButton);
        }
        y += gap;

        this.noStationY = y - 4;
        if (!this.hasStation) {
            y += extra;
        }

        this.pageY = y;
        this.pageInput = new TextFieldWidgetExtension(0, 0, 0, ROW_H, 3, TextCase.DEFAULT, "\\D", "1");
        this.pageInput.setText2(String.valueOf(this.displayPage + 1));
        IDrawing.setPositionAndWidth(this.pageInput, this.colX + 96, y, 56);
        this.addDrawableChild(this.pageInput);
        y += gap;

        this.adsY = y;
        this.adsButton = ButtonWidget.builder(adsLabel(), b -> openAds())
                .dimensions(this.colX, y, this.colW, ROW_H).build();
        this.addDrawableChild(this.adsButton);
        y += gap;

        this.adImageButton = ButtonWidget.builder(adImageLabel(), b -> openAdImage())
                .dimensions(this.colX, y, this.colW, ROW_H).build();
        this.addDrawableChild(this.adImageButton);

        this.addDrawableChild(ButtonWidget.builder(tr("gui.done"), b -> close())
                .dimensions(this.colX, footerY, this.colW, ROW_H).build());
    }

    @Override
    public void tick2() {
        if (this.pageInput != null) {
            this.pageInput.tick2();
        }
    }

    private MutableText adsLabel() {
        return tr("gui.mtrlte.pids_xiamen.pick_ads_count", this.adCategories.length, this.adCount);
    }

    private MutableText adImageLabel() {
        final MutableText base = tr("btn.pids_ad_image");
        if (this.adImage == null || this.adImage.isEmpty()) {
            return base;
        }
        final PidsXiamenAds.Ad ad = PidsXiamenAds.adWithImage(this.adImage);
        final Text name = ad != null && ad.text() != null && !ad.text().getString().isBlank()
                ? ad.text() : Text.literal(this.adImage);
        return base.append(Text.literal(" · ")).append(name);
    }

    private void readAds(final PidsXiamenBlockEntity pids) {
        try {
            this.adCategories = pids.getAdCategories();
            this.adImage = pids.getAdImage();
            this.adCount = pids.getAds().size();
        } catch (Throwable t) {
            this.adCategories = new long[0];
            this.adImage = "";
            this.adCount = 0;
        }
    }

    private void refreshAds() {
        try {
            final var client = net.minecraft.client.MinecraftClient.getInstance();
            if (client != null && client.world != null
                    && client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                readAds(pids);
                if (this.adsButton != null) {
                    this.adsButton.setMessage(adsLabel());
                }
                if (this.adImageButton != null) {
                    this.adImageButton.setMessage(adImageLabel());
                }
            }
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not refresh the advertisement state", t);
        }
    }

    private void openAds() {
        if (this.client == null) {
            return;
        }
        try {
            final var client = net.minecraft.client.MinecraftClient.getInstance();
            if (client.world != null
                    && client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                readAds(pids);
            }
        } catch (Throwable t) {
            LteLog.LOGGER.debug("[lte] xiamen pids: could not refresh the advertisement state", t);
        }
        this.client.setScreen(new PidsXiamenAdsScreen(this.dataPos, this));
    }

    private void openAdImage() {
        if (this.client == null) {
            return;
        }
        refreshAds();
        this.client.setScreen(new PidsXiamenAdImageScreen(this, this.dataPos));
    }

    private static String readMessage(final PidsXiamenBlockEntity pids, final int index) {
        try {
            final String text = pids.getMessage(index);
            return text == null ? "" : text;
        } catch (Throwable t) {
            return "";
        }
    }

    private static boolean readHideArrival(final PidsXiamenBlockEntity pids, final int index) {
        try {
            return pids.getHideArrival(index);
        } catch (Throwable t) {
            return false;
        }
    }

    private static int parsePage(final String text, final int fallback) {
        try {
            return Math.max(0, Integer.parseInt(text.trim()) - 1);
        } catch (Throwable t) {
            return fallback;
        }
    }

    private Set<Long> currentPlatforms() {
        final Set<Long> out = new HashSet<>();
        for (final long id : this.filterIds.toLongArray()) {
            out.add(Long.valueOf(id));
        }
        return out;
    }

    private void sendToServer() {
        try {
            if (this.selectAll != null && this.selectAll.isChecked2()) {
                this.filterIds.clear();
            }
            final int page = this.pageInput == null
                    ? this.displayPage : parsePage(this.pageInput.getText2(), this.displayPage);
            final String[] messages;
            final boolean[] hideArrival;
            final var client = net.minecraft.client.MinecraftClient.getInstance();
            if (client.world != null
                    && client.world.getBlockEntity(this.dataPos) instanceof PidsXiamenBlockEntity pids) {
                final int maxArrivals = Math.max(0, pids.getMaxArrivals());
                final int lines = Math.max(1, pids.getLinesPerArrival());
                messages = new String[maxArrivals * lines];
                for (int i = 0; i < messages.length; i++) {
                    messages[i] = readMessage(pids, i);
                }
                hideArrival = new boolean[maxArrivals];
                for (int i = 0; i < maxArrivals; i++) {
                    hideArrival[i] = readHideArrival(pids, i);
                }
            } else {
                messages = new String[0];
                hideArrival = new boolean[0];
            }
            PidsXiamenNet.sendConfig(this.dataPos, this.partnerPos,
                    messages, hideArrival, this.filterIds.toLongArray(), page);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not send the config", t);
        }
    }

    @Override
    public void render(final GraphicsHolder graphicsHolder, final int mouseX, final int mouseY,
                       final float delta) {
        renderBackground(graphicsHolder);

        final int count = this.selectAll != null && this.selectAll.isChecked2() ? 0 : this.filterIds.size();
        graphicsHolder.drawText(new org.mtr.mapping.holder.MutableText(
                        tr("gui.mtrlte.pids_xiamen.platforms", count)),
                this.colX, this.platformY - 12, 0xFFB0B0B0, false, GraphicsHolder.getDefaultLight());
        if (!this.hasStation) {
            graphicsHolder.drawText(new org.mtr.mapping.holder.MutableText(
                            tr("gui.mtrlte.pids_xiamen.no_station")),
                    this.colX, this.noStationY, 0xFFFF9D9D, false, GraphicsHolder.getDefaultLight());
        }
        graphicsHolder.drawText(new org.mtr.mapping.holder.MutableText(
                        tr("gui.mtrlte.pids_xiamen.display_page")),
                this.colX, this.pageY + 6, 0xFFFFFFFF, false, GraphicsHolder.getDefaultLight());

        super.render(graphicsHolder, mouseX, mouseY, delta);

        graphicsHolder.drawCenteredText(new org.mtr.mapping.holder.MutableText(this.title.copy()),
                this.width / 2, 24, 0xFFFFFFFF);
        if (this.showHint) {
            graphicsHolder.drawCenteredText(new org.mtr.mapping.holder.MutableText(
                            tr("gui.mtrlte.pids_xiamen.hint")),
                    this.width / 2, 40, 0xFF909090);
        }
        graphicsHolder.drawCenteredText(new org.mtr.mapping.holder.MutableText(
                        tr("hint.author")),
                this.width / 2, this.height - 14, 0xFFB0B0B0);
    }

    @Override
    public boolean isPauseScreen2() {
        return false;
    }

    @Override
    public void onClose2() {
        final int page = this.pageInput == null
                ? this.displayPage : parsePage(this.pageInput.getText2(), this.displayPage);
        final boolean changed = page != this.initialPage
                || !currentPlatforms().equals(this.initialPlatforms);
        if (changed) {
            sendToServer();
        }
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }
}
