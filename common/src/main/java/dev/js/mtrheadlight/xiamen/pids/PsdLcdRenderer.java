
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.client.RenderDistance;
import mtr.client.ClientData;
import mtr.data.RailwayData;
import mtr.data.Route;
import mtr.data.ScheduleEntry;
import mtr.data.Station;
import mtr.data.TrainClient;
import mtr.mappings.BlockEntityRendererMapper;
import mtr.render.MoreRenderLayers;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class PsdLcdRenderer extends BlockEntityRendererMapper<PsdLcdBlockEntity> {

    private static final int AD_ROTATE_TICKS = 200;

    private static final float TICKER_LIFT_PX = 0.032F;

    private static final java.util.Map<String, AdRotation> ROTATIONS = new java.util.HashMap<>();

    private static final class AdRotation {

        Object setRef;

        int count;

        int slot;

        long passStart;

        long passEnd;
    }

    private static final Identifier SOLID_TEXTURE = new Identifier("mtrlte", "textures/block/white.png");

    private static final RenderLayer SOLID_LAYER = RenderLayer.getEntitySolid(SOLID_TEXTURE);

    private boolean warned;

    private static boolean carsWarned;
    private long lastSweep;

    private static final long CONTENT_TTL_MS = 150L;

    private record CachedContent(Content content, long at, int page) {
    }

    private final java.util.Map<Long, CachedContent> contentCache = new java.util.HashMap<>();

    private record ChainInfo(BlockPos anchor, PsdLcdLayout.Face face, java.util.List<BlockPos> chain,
                             boolean[] cuts, float extent, BlockState state, long at) {
    }

    private static final long CHAIN_TTL_MS = 400L;

    private final java.util.Map<Long, ChainInfo> chainCache = new java.util.HashMap<>();

    public PsdLcdRenderer(final BlockEntityRendererFactory.Context context) {
        super(context.getRenderDispatcher());
    }

    @Override
    public boolean isInRenderDistance(final PsdLcdBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    @Override
    public boolean rendersOutsideBoundingBox(final PsdLcdBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 64;
    }

    @Override
    public void render(final PsdLcdBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        try {
            renderSafe(entity, matrices, vertexConsumers);
        } catch (final Throwable t) {
            if (!this.warned) {
                this.warned = true;
                LteLog.LOGGER.error("[lte] psd lcd render failed", t);
            }
        }
    }

    private void renderSafe(final PsdLcdBlockEntity entity, final MatrixStack matrices,
                            final VertexConsumerProvider vertexConsumers) {
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        this.sweep(world);
        final BlockPos pos = entity.getPos();
        final ChainInfo info = this.chainInfo(world, pos);
        if (info == null) {
            return;
        }
        final BlockPos anchor = info.anchor;
        final PsdLcdLayout.Face face = info.face;
        final java.util.List<BlockPos> chain = info.chain;
        final boolean[] cuts = info.cuts;
        final float extent = info.extent;

        final int bitmapW = PsdLcdLayout.bitmapWidthFor(extent);

        final int bitmapH = PsdLcdLayout.bitmapHeight(anyCut(cuts));

        final Content content = contentCached(entity, world, anchor, extent, bitmapW, bitmapH);
        final String shapeKey = shapeKey(cuts);
        final String key = world.getRegistryKey().getValue() + "|" + shapeKey + "|" + bitmapW + "x" + bitmapH
                + "|" + Integer.toHexString(content.hash().hashCode());
        final PsdLcdTextures.Entry texture = PsdLcdTextures.acquire(key, bitmapW, bitmapH);
        if (texture == null) {
            return;
        }

        if (!content.hash().equals(texture.hash) && PsdLcdTextures.mayPaint(key, 500L)) {
            final BufferedImage image = PsdLcdPainter.paint(content.content(), PsdLcdAssets.get(),
                    null, bitmapW, bitmapH);
            texture.hash = content.hash();
            PsdLcdTextures.upload(texture, image);

            PsdLcdTextures.invalidateTicker(key);
        }

        final float[] normal = PsdLcdLayout.screenNormal(face);
        final Matrix4f matrix = matrices.peek().getPositionMatrix();
        final Matrix3f normalMatrix = matrices.peek().getNormalMatrix();

        final VertexConsumerProvider.Immediate immediate;
        final boolean flush;
        if (vertexConsumers instanceof VertexConsumerProvider.Immediate direct) {
            immediate = direct;
            flush = false;
        } else {
            immediate = net.minecraft.client.MinecraftClient.getInstance()
                    .getBufferBuilders().getEntityVertexConsumers();
            flush = true;
        }

        matrices.push();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        try {
            final VertexConsumer vc = immediate.getBuffer(MoreRenderLayers.getLight(texture.id, false));

            for (int i = 0; i < cuts.length; i++) {
                final float start = i * 16.0F;
                final float end = start + 16.0F;
                final float[][] quad = PsdLcdLayout.windowQuad(face, start, end, cuts[i]);
                final float u0 = start / extent;
                final float u1 = end / extent;
                vertex(vc, matrix, normalMatrix, quad[0][0], quad[0][1], quad[0][2], u0, 0.0F, normal);
                vertex(vc, matrix, normalMatrix, quad[1][0], quad[1][1], quad[1][2], u0, 1.0F, normal);
                vertex(vc, matrix, normalMatrix, quad[2][0], quad[2][1], quad[2][2], u1, 1.0F, normal);
                vertex(vc, matrix, normalMatrix, quad[3][0], quad[3][1], quad[3][2], u1, 0.0F, normal);
            }

            drawAdvertisement(content.ad(),
                    Math.max(0L, (world.getTime() - content.adPassStart()) * 50L),
                    cuts, extent, bitmapW, bitmapH, face,
                    matrix, normalMatrix, normal, immediate);

            drawTicker(content, cuts, extent, bitmapW, bitmapH, key, face,
                    matrix, normalMatrix, normal, immediate);

            if (PidsXiamenSettings.lineStrip()) {
                drawStrip(entity, world, matrix, normalMatrix, normal, face, cuts, chain, immediate);
            }
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.enableCull();
            matrices.pop();
            if (flush) {
                immediate.draw();
            }
        }
    }

    private static boolean[] cutsOf(final World world, final java.util.List<BlockPos> chain,
                                    final BlockState anchorState) {
        final boolean[] cuts = new boolean[chain.size()];
        for (int i = 0; i < chain.size(); i++) {
            final BlockState each = i == 0 ? anchorState : world.getBlockState(chain.get(i));
            cuts[i] = PsdLcdBlock.isCut(each);
        }
        return cuts;
    }

    private static boolean anyCut(final boolean[] cuts) {
        for (final boolean cut : cuts) {
            if (cut) {
                return true;
            }
        }
        return false;
    }

    private static String shapeKey(final boolean[] cuts) {
        final StringBuilder out = new StringBuilder(cuts.length);
        for (final boolean cut : cuts) {
            out.append(cut ? '1' : '0');
        }
        return out.toString();
    }

    private static PsdLcdLayout.Face faceOf(final Direction facing) {
        if (facing == null) {
            return PsdLcdLayout.Face.NORTH;
        }
        return switch (facing) {
            case SOUTH -> PsdLcdLayout.Face.SOUTH;
            case EAST -> PsdLcdLayout.Face.EAST;
            case WEST -> PsdLcdLayout.Face.WEST;
            default -> PsdLcdLayout.Face.NORTH;
        };
    }

    private void sweep(final World world) {
        final long now = System.currentTimeMillis();
        if (now - this.lastSweep > 5_000L) {
            this.lastSweep = now;
            PsdLcdTextures.sweep();
            sweepRotations(world);
        }
    }

    private static void sweepRotations(final World world) {
        if (world == null) {
            return;
        }
        final String prefix = world.getRegistryKey().getValue() + "|";
        synchronized (ROTATIONS) {
            if (ROTATIONS.size() <= 512) {
                return;
            }
            ROTATIONS.keySet().removeIf(key -> key == null || !key.startsWith(prefix));
        }
    }

    private static void vertex(final VertexConsumer vc, final Matrix4f m, final Matrix3f n,
                               final float x, final float y, final float z,
                               final float u, final float v, final float[] normal) {
        vc.vertex(m, x, y, z)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(PidsXiamenLayout.FULL_LIGHT)
                .normal(n, normal[0], normal[1], normal[2])
                .next();
    }

    private static void drawStrip(final PsdLcdBlockEntity entity, final World world, final Matrix4f matrix,
                                  final Matrix3f normalMatrix, final float[] normal,
                                  final PsdLcdLayout.Face face, final boolean[] cuts,
                                  final java.util.List<BlockPos> chain,
                                  final VertexConsumerProvider.Immediate immediate) {
        final long platformId;
        try {
            platformId = entity.getPlatformId(ClientData.PLATFORMS, ClientData.DATA_CACHE);
        } catch (final Throwable t) {

            return;
        }
        final int[] colors = PsdLcdStrip.colors(platformId);

        final VertexConsumer vc = immediate.getBuffer(SOLID_LAYER);

        for (int i = 0; i < cuts.length; i++) {
            final int cellLight = WorldRenderer.getLightmapCoordinates(world, chain.get(i));
            final float start = i * 16.0F;
            final float end = start + 16.0F;
            for (int c = 0; c < colors.length; c++) {
                final float v0 = 1.0F - (float) (c + 1) / colors.length;
                final float v1 = 1.0F - (float) c / colors.length;
                stripQuad(vc, matrix, normalMatrix, normal, cellLight,
                        PsdLcdLayout.stripQuad(face, start, end, cuts[i], v0, v1), colors[c]);
            }
        }
    }

    private static void stripQuad(final VertexConsumer vc, final Matrix4f m, final Matrix3f n,
                                  final float[] normal, final int light,
                                  final float[][] quad, final int argb) {
        final int r = (argb >> 16) & 0xFF;
        final int g = (argb >> 8) & 0xFF;
        final int b = argb & 0xFF;
        final int a = (argb >>> 24) & 0xFF;
        for (final float[] p : quad) {
            vc.vertex(m, p[0], p[1], p[2])
                    .color(r, g, b, a)
                    .texture(0.0F, 0.0F)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(light)
                    .normal(n, normal[0], normal[1], normal[2])
                    .next();
        }
    }

    private static void drawAdvertisement(final PidsXiamenAds.Ad ad, final long elapsedMs,
                                          final boolean[] cuts,
                                          final float extent, final int bitmapW, final int bitmapH,
                                          final PsdLcdLayout.Face face, final Matrix4f matrix,
                                          final Matrix3f normalMatrix, final float[] normal,
                                          final VertexConsumerProvider.Immediate immediate) {
        if (ad == null || ad.image() == null || bitmapW < 2 || bitmapH < 2) {
            return;
        }
        final float[] rect = PsdLcdPainter.adRect(bitmapW, bitmapH);
        if (rect[2] < 1.0F || rect[3] < 1.0F) {
            return;
        }
        final float fx0 = rect[0] / bitmapW;
        final float fx1 = (rect[0] + rect[2]) / bitmapW;
        final float fy0 = rect[1] / bitmapH;
        final float fy1 = (rect[1] + rect[3]) / bitmapH;
        if (fx1 - fx0 < 1.0E-4F || fy1 - fy0 < 1.0E-4F) {
            return;
        }
        final Identifier texture = AdAnimations.frameOf(ad.image(), elapsedMs);
        final VertexConsumer vc = immediate.getBuffer(MoreRenderLayers.getLight(texture, false));
        final int segments = Math.max(1, cuts.length);
        for (int i = 0; i < segments; i++) {
            final float cell0 = (float) i / segments;
            final float cell1 = (float) (i + 1) / segments;
            final float a = Math.max(fx0, cell0);
            final float b = Math.min(fx1, cell1);
            if (b - a < 1.0E-5F) {
                continue;
            }

            final float[][] quad = PsdLcdLayout.bandQuad(face, extent, a, b, fy0, fy1,
                    i < cuts.length && cuts[i], TICKER_LIFT_PX);
            final float u0 = (a - fx0) / (fx1 - fx0);
            final float u1 = (b - fx0) / (fx1 - fx0);
            vertex(vc, matrix, normalMatrix, quad[0][0], quad[0][1], quad[0][2], u0, 0.0F, normal);
            vertex(vc, matrix, normalMatrix, quad[1][0], quad[1][1], quad[1][2], u0, 1.0F, normal);
            vertex(vc, matrix, normalMatrix, quad[2][0], quad[2][1], quad[2][2], u1, 1.0F, normal);
            vertex(vc, matrix, normalMatrix, quad[3][0], quad[3][1], quad[3][2], u1, 0.0F, normal);
        }
    }

    private static void drawTicker(final Content content, final boolean[] cuts, final float extent,
                                   final int bitmapW, final int bitmapH, final String key,
                                   final PsdLcdLayout.Face face, final Matrix4f matrix,
                                   final Matrix3f normalMatrix, final float[] normal,
                                   final VertexConsumerProvider.Immediate immediate) {
        if (content.tickerPhase() < 0.0F || bitmapW < 2 || bitmapH < 2) {
            return;
        }
        final PsdLcdPainter.Content c = content.content();
        final PsdLcdPainter.Assets assets = PsdLcdAssets.get();
        final int sw = PsdLcdPainter.tickerStripWidth(bitmapW, bitmapH);
        final int sh = PsdLcdPainter.tickerStripHeight(bitmapW, bitmapH);
        if (sw < 4 || sh < 4) {
            return;
        }
        final PsdLcdTextures.Entry strip = PsdLcdTextures.acquire(key + "|ticker", sw, sh);
        if (strip == null) {
            return;
        }

        final boolean stat = content.tickerStatic();
        final int phasePx = stat ? 0
                : Math.round(content.tickerPhase()
                * PsdLcdPainter.tickerScrollSpanPx(c, assets, bitmapW, bitmapH));
        if (phasePx != strip.lastPhasePx) {
            strip.lastPhasePx = phasePx;
            PsdLcdTextures.upload(strip,
                    PsdLcdPainter.paintTickerStrip(c, assets, bitmapW, bitmapH, content.tickerPhase(), stat));
        }

        final float[] inner = PsdLcdPainter.tickerInner(bitmapW, bitmapH);
        final float fx0 = inner[0] / bitmapW;
        final float fx1 = inner[2] / bitmapW;
        final float fy0 = inner[1] / bitmapH;
        final float fy1 = inner[3] / bitmapH;
        if (fx1 - fx0 < 1.0E-4F || fy1 - fy0 < 1.0E-4F) {
            return;
        }
        final VertexConsumer vc = immediate.getBuffer(MoreRenderLayers.getLight(strip.id, true));
        final int segments = Math.max(1, cuts.length);
        for (int i = 0; i < segments; i++) {
            final float cell0 = (float) i / segments;
            final float cell1 = (float) (i + 1) / segments;
            final float a = Math.max(fx0, cell0);
            final float b = Math.min(fx1, cell1);
            if (b - a < 1.0E-5F) {
                continue;
            }
            final float[][] quad = PsdLcdLayout.bandQuad(face, extent, a, b, fy0, fy1,
                    i < cuts.length && cuts[i], TICKER_LIFT_PX);
            final float u0 = (a - fx0) / (fx1 - fx0);
            final float u1 = (b - fx0) / (fx1 - fx0);
            vertex(vc, matrix, normalMatrix, quad[0][0], quad[0][1], quad[0][2], u0, 0.0F, normal);
            vertex(vc, matrix, normalMatrix, quad[1][0], quad[1][1], quad[1][2], u0, 1.0F, normal);
            vertex(vc, matrix, normalMatrix, quad[2][0], quad[2][1], quad[2][2], u1, 1.0F, normal);
            vertex(vc, matrix, normalMatrix, quad[3][0], quad[3][1], quad[3][2], u1, 0.0F, normal);
        }
    }

    private record Content(PsdLcdPainter.Content content, PidsXiamenAds.Ad ad, String hash,
                           float tickerPhase, int tickerSpanTicks, boolean tickerStatic,
                           long adPassStart) {
    }

    private record AdSlot(PidsXiamenAds.Ad ad, long passStart, long passEnd) {
    }

    private ChainInfo chainInfo(final World world, final BlockPos pos) {
        final long id = pos.asLong();
        final long now = net.minecraft.util.Util.getMeasuringTimeMs();
        final BlockState state = world.getBlockState(pos);
        final ChainInfo hit = this.chainCache.get(id);
        if (hit != null && hit.state == state && now - hit.at <= CHAIN_TTL_MS) {
            return hit.anchor.equals(pos) ? hit : null;
        }
        if (!(state.getBlock() instanceof PsdLcdBlock)) {
            return null;
        }
        final BlockPos anchor = PsdLcdBlock.anchorOf(world, pos);
        if (this.chainCache.size() > 256) {
            this.chainCache.clear();
        }
        if (!anchor.equals(pos)) {
            this.chainCache.put(id, new ChainInfo(anchor, null, java.util.List.of(),
                    new boolean[0], 0.0F, state, now));
            return null;
        }
        final Direction facing = state.get(PsdLcdBlock.FACING);
        final java.util.List<BlockPos> chain = PsdLcdBlock.run(world, anchor);
        final boolean[] cuts = cutsOf(world, chain, state);
        final ChainInfo fresh = new ChainInfo(anchor, faceOf(facing), chain, cuts,
                Math.max(1, chain.size()) * 16.0F, state, now);
        this.chainCache.put(id, fresh);
        return fresh;
    }

    private Content contentCached(final PsdLcdBlockEntity entity, final World world, final BlockPos anchor,
                                  final float spanPx, final int bitmapW, final int bitmapH) {
        final long id = anchor.asLong();
        final int page = Math.max(0, entity.getDisplayPage());
        final long now = net.minecraft.util.Util.getMeasuringTimeMs();
        final CachedContent hit = this.contentCache.get(id);
        if (hit != null && hit.page == page && now - hit.at <= CONTENT_TTL_MS) {
            return hit.content;
        }
        final Content fresh = contentOf(entity, world, anchor, spanPx, bitmapW, bitmapH);
        if (this.contentCache.size() > 64) {
            this.contentCache.clear();
        }
        this.contentCache.put(id, new CachedContent(fresh, now, page));
        return fresh;
    }

    private static Content contentOf(final PsdLcdBlockEntity entity, final World world, final BlockPos pos,
                                     final float spanPx, final int bitmapW, final int bitmapH) {
        final List<ScheduleEntry> schedules = PidsXiamenRenderer.schedulesFor(entity, pos);
        final int page = Math.max(0, entity.getDisplayPage());

        final LocalDate date = PidsXiamenRenderer.dateNow(world);
        final String dateText = date.toString();
        final String weekdayZh = "星期" + "一二三四五六日".charAt(date.getDayOfWeek().getValue() - 1);
        final String weekdayEn = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        final String clock = PidsXiamenRenderer.formatTime(world);

        final ScheduleEntry first = entryAt(schedules, page * 2);
        final ScheduleEntry second = entryAt(schedules, page * 2 + 1);
        final Route route = first == null ? null
                : ClientData.DATA_CACHE.routeIdMap.get(first.routeId);
        final Route route2 = second == null ? null
                : ClientData.DATA_CACHE.routeIdMap.get(second.routeId);

        final String[] dest1 = first == null || route == null
                ? new String[]{"", ""} : PidsXiamenRenderer.destinations(route, first);
        final String[] dest2 = second == null || route2 == null
                ? new String[]{"", ""} : PidsXiamenRenderer.destinations(route2, second);

        final PidsXiamenRenderer.Countdown count1 = first == null
                ? new PidsXiamenRenderer.Countdown("", "") : PidsXiamenRenderer.countdown(first, true);
        final PidsXiamenRenderer.Countdown count2 = second == null
                ? new PidsXiamenRenderer.Countdown("", "") : PidsXiamenRenderer.countdown(second, true);

        final String unitZh = unitOf(count1, true);
        final String unitEn = unitOf(count1, false);
        final String unitZh2 = unitOf(count2, true);
        final String unitEn2 = unitOf(count2, false);

        final String lineZh;
        final String lineEn;
        final int lineColor;
        if (route == null) {

            lineZh = "";
            lineEn = "";
            lineColor = 0;
        } else {
            final String raw = PidsXiamenRenderer.firstPart(route.name);
            lineZh = raw;
            final String digits = raw.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                lineEn = Text.translatable("gui.mtrlte.psd_lcd.line_en", digits).getString();
            } else {
                final int bar = route.name.indexOf('|');
                lineEn = bar < 0 ? "" : route.name.substring(bar + 1).trim();
            }
            lineColor = (route.color & 0xFFFFFF) == 0 ? 0xFF2B36C8 : (0xFF000000 | (route.color & 0xFFFFFF));
        }

        String stationZh = "";
        String stationEn = "";
        Station station = null;
        try {
            station = RailwayData.getStation(ClientData.STATIONS, ClientData.DATA_CACHE, pos);
            if (station != null) {
                final String[] parts = station.name.split("\\|", -1);
                stationZh = parts.length > 0 ? parts[0].trim() : "";
                stationEn = parts.length > 1 ? parts[1].trim() : "";
            }
        } catch (final Throwable ignored) {

        }

        final int cars = consistOf(station, first == null ? 0L : first.routeId);
        final List<String> carNumbers = new java.util.ArrayList<>(cars);
        for (int i = 1; i <= cars; i++) {
            carNumbers.add(String.valueOf(i));
        }

        final AdSlot slot = adOf(entity, world, bitmapW, bitmapH);
        final String ticker = slot.ad == null || slot.ad.text() == null ? "" : slot.ad.text().getString();

        final PsdLcdPainter.Content content = new PsdLcdPainter.Content(
                dateText, weekdayZh, weekdayEn, clock,
                Text.translatable("gui.mtrlte.pids.bound_for_label").getString(),
                Text.translatable("gui.mtrlte.pids.bound_for_sub").getString(),
                dest1[0], dest1[1], count1.number(),
                Text.translatable("gui.mtrlte.psd_lcd.next_train_label").getString(),
                Text.translatable("gui.mtrlte.pids.next_train_sub").getString(),
                dest2[0], dest2[1], count2.number(),
                unitZh, unitEn,
                unitZh2, unitEn2,
                lineZh, lineEn, lineColor,
                stationZh, stationEn,
                carNumbers,
                Text.translatable("gui.mtrlte.psd_lcd.consist_note").getString(),
                ticker,
                Text.translatable("gui.mtrlte.psd_lcd.place_ad").getString());

        final PsdLcdPainter.Assets assets = PsdLcdAssets.get();
        final float fontPx = PsdLcdPainter.tickerFontPx(bitmapW, bitmapH);
        final float textW = PsdLcdPainter.tickerTextWidth(content, assets, bitmapW, bitmapH);
        final float innerW = PsdLcdPainter.tickerInner(bitmapW, bitmapH)[2]
                - PsdLcdPainter.tickerInner(bitmapW, bitmapH)[0];
        final boolean tickerStatic = textW > 0.0F && textW <= innerW;
        final float spanPxOfText = innerW + textW;
        final int holdTicks = Math.max(1, Math.round(PidsXiamenTicker.HOLD_SECONDS * 20.0F));
        final int spanTicks;
        if (textW <= 0.0F) {
            spanTicks = 0;
        } else if (tickerStatic) {
            spanTicks = holdTicks;
        } else {
            spanTicks = Math.max(1, Math.round(spanPxOfText / PidsXiamenTicker.pxPerTick(fontPx)));
        }
        final float phase;
        if (spanTicks <= 0) {

            phase = -1.0F;
        } else if (tickerStatic) {

            phase = 0.0F;
        } else if (slot.passEnd > slot.passStart) {

            final long now = world.getTime();

            final long elapsed = Math.max(0L, now - slot.passStart);
            phase = (float) (Math.floorMod(elapsed, (long) spanTicks) / (double) spanTicks);
        } else {

            final long now = world.getTime();
            phase = (float) (Math.floorMod(now, (long) spanTicks) / (double) spanTicks);
        }

        final String adKey = slot.ad == null || slot.ad.image() == null ? "-" : slot.ad.image().toString();
        return new Content(content, slot.ad,
                content + "|" + Math.round(spanPx) + "|" + adKey, phase, spanTicks, tickerStatic,
                slot.passStart);
    }

    private static AdSlot adOf(final PsdLcdBlockEntity entity, final World world,
                               final int bitmapW, final int bitmapH) {
        try {
            if (!PidsXiamenSettings.advertisements()) {
                return new AdSlot(null, 0L, 0L);
            }

            final List<PidsXiamenAds.Ad> ads = PidsXiamenSettings.applyAdOverride(entity.getAds(), entity.hasOwnAdSelection());
            if (ads == null || ads.isEmpty()) {
                return new AdSlot(null, 0L, 0L);
            }
            final String key = rotationKey(entity, world);
            if (ads.size() <= 1 || key == null) {

                if (key != null) {
                    synchronized (ROTATIONS) {
                        ROTATIONS.remove(key);
                    }
                }
                return new AdSlot(ads.get(Math.floorMod(entity.getAdvertisementIndex(), ads.size())),
                        0L, 0L);
            }
            final long now = world.getTime();
            synchronized (ROTATIONS) {
                AdRotation state = ROTATIONS.get(key);
                if (state == null || state.setRef == null || !state.setRef.equals(ads)
                        || state.count != ads.size()) {
                    state = new AdRotation();
                    state.setRef = new java.util.ArrayList<>(ads);
                    state.count = ads.size();
                    state.slot = Math.floorMod(entity.getAdvertisementIndex(), state.count);
                    state.passStart = now;
                    state.passEnd = now + Math.max(1, passTicks(ads.get(state.slot), bitmapW, bitmapH));
                    ROTATIONS.put(key, state);
                } else {

                    state.passEnd = state.passStart
                            + Math.max(1, passTicks(ads.get(state.slot), bitmapW, bitmapH));
                    if (now >= state.passEnd) {
                        state.slot = (state.slot + 1) % state.count;
                        state.passStart = now;
                        state.passEnd = now
                                + Math.max(1, passTicks(ads.get(state.slot), bitmapW, bitmapH));
                    }
                }
                return new AdSlot(ads.get(state.slot), state.passStart, state.passEnd);
            }
        } catch (final Throwable ignored) {
            return new AdSlot(null, 0L, 0L);
        }
    }

    private static String rotationKey(final PsdLcdBlockEntity entity, final World world) {
        if (entity == null) {
            return null;
        }
        try {
            return (world == null ? "?" : world.getRegistryKey().getValue().toString())
                    + "|" + PsdLcdBlock.anchorOf(world, entity.getPos()).asLong();
        } catch (final Throwable ignored) {
            return null;
        }
    }

    private static int passTicks(final PidsXiamenAds.Ad ad, final int bitmapW, final int bitmapH) {
        try {

            final int tickerTicks = tickerTicksOf(ad, bitmapW, bitmapH);
            final long gifMs = ad == null ? 0L : AdAnimations.durationMs(ad.image());
            final int gifTicks = gifMs <= 0L ? 0 : (int) ((gifMs + 49L) / 50L);

            return gifTicks > 0 ? gifTicks : tickerTicks;
        } catch (final Throwable ignored) {
            return AD_ROTATE_TICKS;
        }
    }

    private static int tickerTicksOf(final PidsXiamenAds.Ad ad, final int bitmapW, final int bitmapH) {
        try {
            if (ad == null || ad.text() == null || ad.text().getString().isBlank()) {
                return AD_ROTATE_TICKS;
            }
            final PsdLcdPainter.Assets assets = PsdLcdAssets.get();
            final float textW = PsdLcdPainter.tickerTextWidthFor(ad.text().getString(), assets,
                    bitmapW, bitmapH);
            final float innerW = PsdLcdPainter.tickerInner(bitmapW, bitmapH)[2]
                    - PsdLcdPainter.tickerInner(bitmapW, bitmapH)[0];
            if (textW <= 0.0F) {

                return AD_ROTATE_TICKS;
            }
            if (textW <= innerW) {

                return Math.max(1, Math.round(PidsXiamenTicker.HOLD_SECONDS * 20.0F));
            }
            final float pxPerTick = PidsXiamenTicker.pxPerTick(
                    PsdLcdPainter.tickerFontPx(bitmapW, bitmapH));
            final int ticks = Math.round((innerW + textW) / Math.max(0.01F, pxPerTick));
            return ticks > 0 ? ticks : AD_ROTATE_TICKS;
        } catch (final Throwable ignored) {
            return AD_ROTATE_TICKS;
        }
    }

    private static int consistOf(final Station station, final long routeId) {
        try {
            int atStationAny = 0;
            int onRouteAny = 0;
            for (final TrainClient train : ClientData.TRAINS) {
                if (train == null || train.trainCars <= 0) {
                    continue;
                }
                final Route route = train.getThisRoute();
                final boolean onRoute = routeId > 0L && route != null && route.id == routeId;
                if (onRoute && train.trainCars > onRouteAny) {
                    onRouteAny = train.trainCars;
                }
                if (!sameStation(train.getThisStation(), station)) {
                    continue;
                }
                if (onRoute) {
                    return train.trainCars;
                }
                atStationAny = Math.max(atStationAny, train.trainCars);
            }
            if (atStationAny > 0) {
                return atStationAny;
            }
            if (onRouteAny > 0) {
                return onRouteAny;
            }
        } catch (final Throwable t) {

        }
        if (!carsWarned) {
            carsWarned = true;
            LteLog.LOGGER.warn("[lte] psd lcd: no live train at this platform, "
                    + "leaving the consist row blank");
        }
        return 0;
    }

    private static boolean sameStation(final Station a, final Station b) {
        return a != null && b != null && a.id == b.id;
    }

    private static String unitOf(final PidsXiamenRenderer.Countdown countdown, final boolean chinese) {
        if (countdown == null || countdown.number() == null || countdown.number().isEmpty()) {
            return "";
        }
        final String unit = unitOf(countdown.unit(), chinese);
        if (!unit.isEmpty()) {
            return unit;
        }
        if (!countdown.number().codePoints().allMatch(Character::isDigit)) {

            return "";
        }
        return Text.translatable(chinese
                ? "gui.mtrlte.pids.minute" : "gui.mtrlte.psd_lcd.min_en").getString();
    }

    private static String unitOf(final String zhUnit, final boolean chinese) {
        if (zhUnit == null || zhUnit.isEmpty()) {
            return "";
        }
        final String minute = Text.translatable("gui.mtrlte.pids.minute").getString();
        final String second = Text.translatable("gui.mtrlte.pids.second").getString();
        if (zhUnit.equals(minute)) {
            return chinese ? zhUnit : Text.translatable("gui.mtrlte.psd_lcd.min_en").getString();
        }
        if (zhUnit.equals(second)) {
            return chinese ? zhUnit : Text.translatable("gui.mtrlte.psd_lcd.sec_en").getString();
        }
        return chinese ? zhUnit : "";
    }

    private static ScheduleEntry entryAt(final List<ScheduleEntry> schedules, final int index) {
        return index >= 0 && index < schedules.size() ? schedules.get(index) : null;
    }
}
