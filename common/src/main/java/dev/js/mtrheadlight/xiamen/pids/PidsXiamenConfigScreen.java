
package dev.js.mtrheadlight.xiamen.pids;

import java.util.HashSet;
import java.util.Set;

import dev.js.mtrheadlight.LteLog;
import mtr.client.IDrawing;
import mtr.mappings.ScreenMapper;
import mtr.packet.PacketTrainDataGuiClient;
import mtr.screen.PIDSConfigScreen;
import mtr.screen.WidgetBetterCheckbox;
import mtr.screen.WidgetBetterTextField;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class PidsXiamenConfigScreen extends ScreenMapper {

    private static final Identifier OPTIONS_BACKGROUND =
            new Identifier("textures/gui/options_background.png");

    private static final int ROW_H = 20;

    private static final int MAX_COLUMN = 360;
    private static final int FOOTER_H = 34;

    private final BlockPos dataPos;
    private final BlockPos partnerPos;

    private final Set<Long> platformIds = new HashSet<>();

    private final Set<Long> initialPlatforms = new HashSet<>();
    private int displayPage;
    private int initialPage;

    private long[] adCategories = new long[0];

    private String adImage = "";

    private int adCount;

    private WidgetBetterCheckbox selectAll;

    private WidgetBetterCheckbox lineStripBox;
    private ButtonWidget filterButton;
    private ButtonWidget adsButton;

    private ButtonWidget adImageButton;
    private WidgetBetterTextField pageInput;

    private boolean hasStation;

    private int colX;
    private int colW;

    private int stripY;
    private int platformY;
    private int filterY;
    private int noStationY;
    private int pageY;
    private int adsY;

    public PidsXiamenConfigScreen(final BlockPos dataPos, final BlockPos partnerPos) {
        super(tr("gui.mtrlte.pids_xiamen.config_title"));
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
            final Set<Long> live = pids.getPlatformIds();
            if (live != null) {
                this.platformIds.addAll(live);
                this.initialPlatforms.addAll(live);
            }
            this.displayPage = Math.max(0, pids.getDisplayPage());
            this.initialPage = this.displayPage;
            readAds(pids);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not read the block entity for the screen", t);
        }
    }

    private WidgetBetterCheckbox selectAll() {
        if (this.selectAll == null) {
            this.selectAll = new WidgetBetterCheckbox(0, 0, 0, ROW_H,
                    tr("gui.mtr.automatically_detect_nearby_platform"), checked -> {
                        if (checked) {
                            this.platformIds.clear();
                        }
                    });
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
            return mtr.data.RailwayData.getStation(mtr.client.ClientData.STATIONS,
                    mtr.client.ClientData.DATA_CACHE, this.dataPos) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    protected void init() {

        if (this.pageInput != null) {
            this.displayPage = parsePage(this.pageInput.getText(), this.displayPage);
        }

        refreshAds();
        this.colW = Math.min(MAX_COLUMN, this.width - 48);
        this.colX = this.width / 2 - this.colW / 2;

        int y = 66;

        this.stripY = -1;
        if (isLcdBlock()) {
            this.stripY = y;
            this.lineStripBox = new WidgetBetterCheckbox(0, 0, 0, ROW_H,
                    tr("gui.mtrlte.psd_lcd.line_strip"), checked -> PidsXiamenSettings.setLineStrip(checked));
            this.lineStripBox.setChecked(PidsXiamenSettings.lineStrip());
            IDrawing.setPositionAndWidth(this.lineStripBox, this.colX, y, this.colW);
            this.addDrawableChild(this.lineStripBox);
            y += 30;
        }

        this.platformY = y;
        final WidgetBetterCheckbox box = selectAll();
        IDrawing.setPositionAndWidth(box, this.colX, y, this.colW);
        box.setChecked(this.platformIds.isEmpty());
        this.addDrawableChild(box);
        y += 30;

        this.hasStation = hasStation();
        this.filterY = y;
        this.filterButton = PIDSConfigScreen.getPlatformFilterButton(
                this.dataPos, this.selectAll, this.platformIds, this);
        if (this.filterButton != null) {
            IDrawing.setPositionAndWidth(this.filterButton, this.colX, y, this.colW);
            this.filterButton.setMessage(tr("gui.mtrlte.pids_xiamen.pick_platforms"));

            this.filterButton.active = this.hasStation;
            this.addDrawableChild(this.filterButton);
        }
        y += 30;

        this.noStationY = y - 4;
        if (!this.hasStation) {
            y += 16;
        }

        this.pageY = y;
        this.pageInput = new WidgetBetterTextField(
                WidgetBetterTextField.TextFieldFilter.POSITIVE_INTEGER, "1", 3);
        this.pageInput.setText(String.valueOf(this.displayPage + 1));
        IDrawing.setPositionAndWidth(this.pageInput, this.colX + 96, y, 56);
        this.addDrawableChild(this.pageInput);
        y += 30;

        this.adsY = y;
        this.adsButton = ButtonWidget.builder(adsLabel(), b -> openAds())
                .dimensions(this.colX, y, this.colW, ROW_H).build();
        this.addDrawableChild(this.adsButton);
        y += 30;

        this.adImageButton = ButtonWidget.builder(adImageLabel(), b -> openAdImage())
                .dimensions(this.colX, y, this.colW, ROW_H).build();
        this.addDrawableChild(this.adImageButton);
        y += 30;

        final int fy = this.height - FOOTER_H;
        this.addDrawableChild(ButtonWidget.builder(tr("gui.done"), b -> close())
                .dimensions(this.colX, fy, this.colW, ROW_H).build());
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

    private void sendToServer() {
        try {
            if (this.selectAll != null && this.selectAll.isChecked()) {
                this.platformIds.clear();
            }
            final int page = this.pageInput == null
                    ? this.displayPage : parsePage(this.pageInput.getText(), this.displayPage);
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
            PacketTrainDataGuiClient.sendPIDSConfigC2S(this.dataPos, this.partnerPos,
                    messages, hideArrival, this.platformIds, page);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] xiamen pids: could not send the config", t);
        }
    }

    @Override
    public void render(final DrawContext context, final int mouseX, final int mouseY, final float delta) {
        context.drawTexture(OPTIONS_BACKGROUND, 0, 0, 0, 0, this.width, this.height, 32, 32);
        context.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);

        context.drawTextWithShadow(this.textRenderer,
                tr("gui.mtrlte.pids_xiamen.platforms", this.platformIds.size()),
                this.colX, this.platformY - 12, 0xB0B0B0);
        if (!this.hasStation) {
            context.drawTextWithShadow(this.textRenderer,
                    tr("gui.mtrlte.pids_xiamen.no_station"), this.colX, this.noStationY, 0xFF9D9D);
        }
        context.drawTextWithShadow(this.textRenderer, tr("gui.mtrlte.pids_xiamen.display_page"),
                this.colX, this.pageY + 6, 0xFFFFFF);

        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 24, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer,
                tr("gui.mtrlte.pids_xiamen.hint"), this.width / 2, 40, 0x909090);
        context.drawCenteredTextWithShadow(this.textRenderer, tr("hint.author"),
                this.width / 2, this.height - 14, 0xB0B0B0);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        final int page = this.pageInput == null
                ? this.displayPage : parsePage(this.pageInput.getText(), this.displayPage);
        final boolean changed = page != this.initialPage
                || !this.platformIds.equals(this.initialPlatforms);
        if (changed) {
            sendToServer();
        }
        if (this.client != null) {
            this.client.setScreen(null);
        }
    }
}
