
package dev.js.mtrheadlight.xiamen.pids;

import dev.js.mtrheadlight.platform.MtrBlockEntities;

import dev.js.mtrheadlight.client.RenderDistance;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import dev.js.mtrheadlight.LteLog;
import dev.js.mtrheadlight.bind.Mtr4Client;
import dev.js.mtrheadlight.bind.PidsStationResolver;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import org.mtr.core.data.Platform;
import org.mtr.core.data.Route;
import org.mtr.core.data.Station;
import org.mtr.core.operation.ArrivalResponse;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongAVLTreeSet;
import org.mtr.libraries.it.unimi.dsi.fastutil.longs.LongArrayList;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.ArrivalsCacheClient;
import org.mtr.mod.render.MoreRenderLayers;

public class PidsXiamenRenderer implements BlockEntityRenderer<PidsXiamenBlockEntity> {

    @Override
    public boolean isInRenderDistance(final PidsXiamenBlockEntity entity, final net.minecraft.util.math.Vec3d cameraPos) {
        return RenderDistance.inRange(entity, cameraPos);
    }

    private static final LocalDate EPOCH = LocalDate.of(2024, 1, 1);

    private static boolean warned;
    private static boolean warnedDouble;
    private static long countedTick = -1L;

    private static final Map<BlockPos, Integer> DRAWN_THIS_TICK = new HashMap<>();

    private static final Set<PidsXiamenBlock.Kind> AD_LOGGED =
            java.util.EnumSet.noneOf(PidsXiamenBlock.Kind.class);

    private record Line(PidsXiamenText.Segment[] segments, float height,
                        float x, PidsXiamenLayout.HAlign align, float maxWidth) {
    }

    public PidsXiamenRenderer(final BlockEntityRendererFactory.Context context) {
    }

    static RenderLayer lightLayer(final Identifier id, final boolean emissive) {
        return MoreRenderLayers.getLight(new org.mtr.mapping.holder.Identifier(id), emissive).data;
    }

    @Override
    public void render(final PidsXiamenBlockEntity entity, final float tickDelta, final MatrixStack matrices,
                       final VertexConsumerProvider vertexConsumers, final int light, final int overlay) {
        try {
            renderSafe(entity, matrices, vertexConsumers);
        } catch (Throwable t) {

            if (!warned) {
                warned = true;
                LteLog.LOGGER.error("[lte] xiamen pids render failed", t);
            }
        }
    }

    private void renderSafe(final PidsXiamenBlockEntity entity, final MatrixStack matrices,
                            final VertexConsumerProvider vertexConsumers) {
        final World world = MtrBlockEntities.world(entity);
        if (world == null) {
            return;
        }
        final BlockPos pos = MtrBlockEntities.pos(entity);
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof PidsXiamenBlock block)) {
            return;
        }
        if (!PidsXiamenBlock.canStoreData(world, pos)) {
            return;
        }
        final Direction facing = IBlockFacing.of(world, pos);
        if (facing == null) {
            return;
        }
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }

        final VertexConsumerProvider.Immediate textConsumers;
        final boolean flushText;
        if (vertexConsumers instanceof VertexConsumerProvider.Immediate immediate) {
            textConsumers = immediate;
            flushText = false;
        } else {
            textConsumers = client.getBufferBuilders().getEntityVertexConsumers();
            flushText = true;
        }

        final PidsXiamenBlock.Kind kind = block.kind();
        final boolean partner = world.getBlockState(pos.offset(facing)).getBlock() instanceof PidsXiamenBlock;

        final List<ArrivalEntry> schedules = schedulesFor(entity, pos);
        final long gameTick = countTick();

        final List<PidsXiamenAds.Ad> ads = PidsXiamenSettings.applyAdOverride(entity.getAds(), entity.hasOwnAdSelection());

        final int cars = kind == PidsXiamenBlock.Kind.METRO
                ? consistOf(schedules.isEmpty() ? null : schedules.get(0))
                : 0;
        final Screen screen = new Screen(kind, schedules, entity.getDisplayPage(),
                slideOf(client.textRenderer, kind, gameTick, entity.getAdvertisementIndex(), ads),
                gameTick, formatTime(world), formatIsoDate(world), formatBrtDate(world), cars);

        countDraw(pos, kind, facing, partner);

        PidsXiamenConsistTextures.sweep();

        try {

            renderFace(matrices, vertexConsumers, textConsumers, kind, client.textRenderer,
                    facing, 0, 0, screen);

            if (partner) {
                renderFace(matrices, vertexConsumers, textConsumers, kind, client.textRenderer,
                        facing.getOpposite(), facing.getOffsetX(), facing.getOffsetZ(), screen);
            }
        } finally {
            if (flushText) {
                textConsumers.draw();
            }
        }
    }

    private void renderFace(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                            final VertexConsumerProvider.Immediate textConsumers,
                            final PidsXiamenBlock.Kind kind, final TextRenderer textRenderer,
                            final Direction screenFacing, final float cellDx, final float cellDz,
                            final Screen screen) {
        matrices.push();
        try {
            applyScreenTransform(matrices, screenFacing, cellDx, cellDz);

            step("base", () -> drawQuad(matrices,
                    vertexConsumers.getBuffer(lightLayer(kind.screenTexture(), false)),
                    0.0F, 0.0F, PidsXiamenLayout.SCREEN_WIDTH, PidsXiamenLayout.SCREEN_HEIGHT));

            step("consist", () -> renderConsist(matrices, vertexConsumers, screen));

            matrices.translate(0.0F, 0.0F, PidsXiamenLayout.TEXT_LAYER_Z);

            step("ad", () -> {
                final Slide slide = screen.slide();
                if (slide.ad() == null) {
                    return;
                }
                matrices.push();
                try {
                    matrices.translate(0.0F, 0.0F, PidsXiamenLayout.AD_LAYER_Z);
                    drawAdvertisement(matrices, vertexConsumers, kind, slide);
                } finally {
                    matrices.pop();
                }
            });

            step("clock", () -> renderClock(matrices, textRenderer, textConsumers, kind, screen));

            step("rows", () -> renderArrivals(matrices, textRenderer, textConsumers, kind, screen));

            step("consistText", () -> renderConsistText(matrices, textRenderer, textConsumers, screen));

            step("ticker", () -> {
                final PidsXiamenLayout.Rect bar = tickerOf(kind);
                final float sizeRatio = tickerTextOf(kind).sizeRatio();
                final Slide slide = screen.slide();
                final List<PidsXiamenTicker.Message> caption = captionOf(slide.ad());

                final long tickerTick = slide.ad() == null ? screen.gameTick() : slide.tick();
                PidsXiamenTicker.draw(matrices, textRenderer, textConsumers, bar, sizeRatio,
                        tickerTick, caption);
            });
        } finally {
            matrices.pop();
        }
    }

    private static void applyScreenTransform(final MatrixStack matrices, final Direction screenFacing,
                                             final float cellDx, final float cellDz) {
        final Direction outward = screenFacing.rotateYClockwise();
        matrices.translate(
                0.5F + cellDx
                        + outward.getOffsetX() * PidsXiamenLayout.ANCHOR_OUT
                        - screenFacing.getOffsetX() * PidsXiamenLayout.ANCHOR_ALONG,
                PidsXiamenLayout.ANCHOR_Y,
                0.5F + cellDz
                        + outward.getOffsetZ() * PidsXiamenLayout.ANCHOR_OUT
                        - screenFacing.getOffsetZ() * PidsXiamenLayout.ANCHOR_ALONG);

        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F - screenFacing.asRotation()));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0F));

        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(PidsXiamenLayout.SCREEN_TILT_X));
        final float inverse = 1.0F / PidsXiamenLayout.SCREEN_SCALE_DIVISOR;
        matrices.scale(inverse, inverse, inverse);
    }

    private static void drawQuad(final MatrixStack matrices, final VertexConsumer buffer,
                                 final float x, final float y, final float width, final float height) {
        final MatrixStack.Entry entry = matrices.peek();
        final Matrix4f position = entry.getPositionMatrix();
        final Matrix3f normal = entry.getNormalMatrix();
        vertex(buffer, position, normal, x, y, 0.0F, 0.0F);
        vertex(buffer, position, normal, x, y + height, 0.0F, 1.0F);
        vertex(buffer, position, normal, x + width, y + height, 1.0F, 1.0F);
        vertex(buffer, position, normal, x + width, y, 1.0F, 0.0F);
    }

    private static void vertex(final VertexConsumer buffer, final Matrix4f position, final Matrix3f normal,
                               final float x, final float y, final float u, final float v) {
        buffer.vertex(position, x, y, 0.0F)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(PidsXiamenLayout.FULL_LIGHT)
                .normal(normal, 0.0F, 0.0F, -1.0F)
                .next();
    }

    private static final float CONSIST_LAYER_BLOCKS = 0.002F;

    private static final String CAR_SUFFIX = "车";

    private static void renderConsist(final MatrixStack matrices, final VertexConsumerProvider vertexConsumers,
                                      final Screen screen) {
        if (screen.kind() != PidsXiamenBlock.Kind.METRO) {
            return;
        }
        final Identifier id = PidsXiamenConsistTextures.texture(screen.cars());
        if (id == null) {
            return;
        }
        final float[] strip = PidsXiamenConsist.strip();
        matrices.push();
        try {
            matrices.translate(0.0F, 0.0F, -CONSIST_LAYER_BLOCKS * PidsXiamenLayout.SCREEN_SCALE_DIVISOR);

            drawQuad(matrices, vertexConsumers.getBuffer(lightLayer(id, true)),
                    strip[0], strip[1], strip[2], strip[3]);
        } finally {
            matrices.pop();
        }
    }

    private static void renderConsistText(final MatrixStack matrices, final TextRenderer textRenderer,
                                          final VertexConsumerProvider.Immediate immediate,
                                          final Screen screen) {
        if (screen.kind() != PidsXiamenBlock.Kind.METRO || screen.cars() <= 0) {
            return;
        }

        if (PidsXiamenConsistTextures.texture(screen.cars()) == null) {
            return;
        }
        final PidsXiamenConsist.Card[] cards = PidsXiamenConsist.layout(screen.cars());
        for (final PidsXiamenConsist.Card card : cards) {
            final String label = (card.index() + 1) + CAR_SUFFIX;
            PidsXiamenText.drawRun(matrices, textRenderer, immediate,
                    new PidsXiamenText.Segment[]{new PidsXiamenText.Segment(
                            label, PidsXiamenConsist.CAR_TEXT_INK_H, PidsXiamenLayout.COLOR_WHITE)},
                    card.textRight(), PidsXiamenConsist.CAR_TEXT_TOP,
                    PidsXiamenConsist.CAR_TEXT_INK_H,
                    PidsXiamenLayout.HAlign.RIGHT, card.textW(),
                    Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
        }
    }

    private void renderClock(final MatrixStack matrices, final TextRenderer textRenderer,
                             final VertexConsumerProvider.Immediate immediate,
                             final PidsXiamenBlock.Kind kind, final Screen screen) {
        final PidsXiamenLayout.Clock clock = clockOf(kind);
        final PidsXiamenLayout.Rect card = clock.card();
        final PidsXiamenLayout.TextStyle date = clock.date();
        final PidsXiamenLayout.TextStyle time = clock.time();
        drawFlow(matrices, textRenderer, immediate, card, clock.padRatio(), clock.gapRatio(),
                line(date, card, kind == PidsXiamenBlock.Kind.BRT ? screen.dateBrt() : screen.dateIso()),
                line(time, card, screen.clock()));
    }

    private void renderArrivals(final MatrixStack matrices, final TextRenderer textRenderer,
                                final VertexConsumerProvider.Immediate immediate,
                                final PidsXiamenBlock.Kind kind, final Screen screen) {
        if (kind == PidsXiamenBlock.Kind.BRT) {
            renderBrtRows(matrices, textRenderer, immediate, screen);
        } else {
            renderMetroRows(matrices, textRenderer, immediate, screen);
        }
    }

    private void renderMetroRows(final MatrixStack matrices, final TextRenderer textRenderer,
                                 final VertexConsumerProvider.Immediate immediate, final Screen screen) {
        final PidsXiamenLayout.Row[] rows = PidsXiamenLayout.METRO.rows();
        final TextFit.Metrics metrics = metrics(textRenderer);

        final List<PidsXiamenColumns.Label> labels = new ArrayList<>();
        float rowGlyph = 0.0F;
        for (int i = 0; i < rows.length; i++) {
            final PidsXiamenLayout.Row row = rows[i];
            labels.add(new PidsXiamenColumns.Label(Text.translatable(labelKey(i)).getString(),
                    size(row.label(), row.card())));
            labels.add(new PidsXiamenColumns.Label(Text.translatable(labelSubKey(i)).getString(),
                    size(row.labelSub(), row.card())));

            rowGlyph = Math.max(rowGlyph, size(row.dest(), row.card()));
        }

        final float labelW = PidsXiamenColumns.labelWidth(metrics, labels);
        final float gap = PidsXiamenColumns.gap(rowGlyph);
        for (int i = 0; i < rows.length; i++) {
            final PidsXiamenLayout.Row row = rows[i];
            final PidsXiamenLayout.Rect card = row.card();
            final PidsXiamenColumns.Columns cols = PidsXiamenColumns.of(
                    card.x0() + row.labelXInset(), labelW, rowGlyph, card.x1() - gap);
            final ArrivalEntry entry = entryAt(screen, i);
            final Route route = entry == null ? null : Mtr4Client.routeById(entry.routeId());

            if (entry == null || route == null) {
                continue;
            }

            drawFlow(matrices, textRenderer, immediate, card, row.padRatio(), row.gapRatio(),
                    line(row.label(), card, Text.translatable(labelKey(i)).getString(),
                            cols.labelX(), cols.labelW()),
                    line(row.labelSub(), card, Text.translatable(labelSubKey(i)).getString(),
                            cols.labelX(), cols.labelW()));

            final String[] destination = destinations(route, entry);
            final Countdown countdown = countdown(entry);

            drawFlow(matrices, textRenderer, immediate, card, row.padRatio(), row.gapRatio(),
                    fittedLine(row.dest(), card, destination[0], textRenderer,
                            cols.nameX(), cols.nameW()),
                    fittedLine(row.destSub(), card, destination[1], textRenderer,
                            cols.nameX(), cols.nameW()),
                    countLine(row.count(), row.unit(), card, countdown,
                            cols.nameX(), cols.nameW()));
        }
    }

    private void renderBrtRows(final MatrixStack matrices, final TextRenderer textRenderer,
                               final VertexConsumerProvider.Immediate immediate, final Screen screen) {
        final PidsXiamenLayout.BrtRow[] rows = PidsXiamenLayout.BRT.rows();
        for (int i = 0; i < rows.length; i++) {
            final PidsXiamenLayout.BrtRow row = rows[i];
            final PidsXiamenLayout.Rect card = row.card();
            final ArrivalEntry entry = entryAt(screen, i);
            final Route route = entry == null ? null : Mtr4Client.routeById(entry.routeId());
            if (entry == null || route == null) {
                continue;
            }

            final String destination = destinations(route, entry)[0];
            final String routeName = firstPart(route.getName());
            final Countdown countdown = countdown(entry);

            drawFlow(matrices, textRenderer, immediate, card, row.padRatio(), row.gapRatio(),
                    fittedLine(row.dest(), card, Text.translatable(PidsXiamenSettings.hideStationSuffix()
                                    ? "gui.mtrlte.pids.bound_for_station_plain"
                                    : "gui.mtrlte.pids.bound_for_station",
                            destination).getString(), textRenderer),
                    routeLine(row, card, route, routeName, countdown));
        }
    }

    private Line routeLine(final PidsXiamenLayout.BrtRow row, final PidsXiamenLayout.Rect card,
                           final Route route, final String routeName, final Countdown countdown) {
        final PidsXiamenLayout.TextStyle routeStyle = row.route();
        final PidsXiamenLayout.TextStyle about = row.about();
        final PidsXiamenLayout.TextStyle count = row.count();
        final PidsXiamenLayout.TextStyle unit = row.unit();

        if (countdown.unit().isEmpty()) {
            final float routeSize = size(routeStyle, card);
            final float stateSize = size(count, card);
            final PidsXiamenText.Segment[] state = {
                    new PidsXiamenText.Segment(routeName, routeSize, routeColor(route)),
                    new PidsXiamenText.Segment(" ", routeSize, PidsXiamenLayout.COLOR_WHITE),
                    new PidsXiamenText.Segment(countdown.number(), stateSize, count.color())
            };
            return new Line(state, Math.max(routeSize, stateSize), card.x(routeStyle.xRatio()),
                    PidsXiamenLayout.HAlign.LEFT, card.w() * 0.88F);
        }

        final float height = Math.max(Math.max(size(routeStyle, card), size(count, card)), size(unit, card));
        final PidsXiamenText.Segment[] segments = {
                new PidsXiamenText.Segment(routeName, size(routeStyle, card), routeColor(route)),

                new PidsXiamenText.Segment(" " + Text.translatable("gui.mtrlte.pids.about").getString(),
                        size(about, card), about.color()),
                new PidsXiamenText.Segment(pad(countdown.number()), size(count, card), count.color()),
                new PidsXiamenText.Segment(padUnit(countdown.unit()), size(unit, card), unit.color())
        };

        return new Line(segments, height, card.x(routeStyle.xRatio()),
                PidsXiamenLayout.HAlign.LEFT, card.w() * 0.88F);
    }

    private static int routeColor(final Route route) {
        if (route == null || (route.getColor() & 0xFFFFFF) == 0) {
            return PidsXiamenLayout.COLOR_WHITE;
        }
        return 0xFF000000 | (route.getColor() & 0xFFFFFF);
    }

    private Line countLine(final PidsXiamenLayout.TextStyle count, final PidsXiamenLayout.TextStyle unit,
                           final PidsXiamenLayout.Rect card, final Countdown countdown,
                           final float x, final float maxWidth) {
        final float countSize = size(count, card);
        final float unitSize = size(unit, card);
        final PidsXiamenText.Segment[] segments = {
                new PidsXiamenText.Segment(countdown.number(), countSize, count.color()),
                new PidsXiamenText.Segment(padUnit(countdown.unit()), unitSize, unit.color())
        };
        return new Line(segments, Math.max(countSize, unitSize),
                x, PidsXiamenLayout.HAlign.LEFT, maxWidth);
    }

    private record Slide(PidsXiamenAds.Ad ad, int index, int count, long tick) {

        private static final Slide NONE = new Slide(null, -1, 0, 0L);
    }

    private static Slide slideOf(final TextRenderer textRenderer, final PidsXiamenBlock.Kind kind,
                                 final long gameTick, final int adIndex,
                                 final List<PidsXiamenAds.Ad> ads) {
        if (!PidsXiamenSettings.advertisements()) {
            return Slide.NONE;
        }
        final int count = ads == null ? 0 : ads.size();
        if (count <= 0) {
            return Slide.NONE;
        }
        final PidsXiamenLayout.Rect bar = tickerOf(kind);
        final float sizeRatio = tickerTextOf(kind).sizeRatio();

        final PidsXiamenAds.Ad[] order = new PidsXiamenAds.Ad[count];
        final int[] dwell = new int[count];
        long total = 0L;
        for (int slot = 0; slot < count; slot++) {
            final int index = Math.floorMod(adIndex + slot, count);
            order[slot] = ads.get(index);
            dwell[slot] = dwellTicks(textRenderer, order[slot], bar, sizeRatio);
            total += dwell[slot];
        }
        if (total <= 0L) {
            return Slide.NONE;
        }

        long t = Math.floorMod(gameTick, total);
        for (int slot = 0; slot < count; slot++) {
            if (t < dwell[slot]) {
                final PidsXiamenAds.Ad ad = order[slot];
                if (ad == null || ad.image() == null) {
                    return Slide.NONE;
                }
                return new Slide(ad, Math.floorMod(adIndex + slot, count), count, t);
            }
            t -= dwell[slot];
        }
        return Slide.NONE;
    }

    private static int dwellTicks(final TextRenderer textRenderer, final PidsXiamenAds.Ad ad,
                                  final PidsXiamenLayout.Rect bar, final float sizeRatio) {
        if (ad == null) {
            return PidsXiamenLayout.AD_ADVANCE_TICKS;
        }
        final List<PidsXiamenTicker.Message> caption = captionOf(ad);
        final int ticks = PidsXiamenTicker.scrollSpanTicks(textRenderer,
                caption == null ? PidsXiamenTicker.messages() : caption, bar, sizeRatio);

        final int tickerTicks = ticks > 0 ? ticks : PidsXiamenLayout.AD_ADVANCE_TICKS;
        final long gifMs = AdAnimations.durationMs(ad.image());
        final int gifTicks = gifMs <= 0L ? 0 : (int) ((gifMs + 49L) / 50L);

        return gifTicks > 0 ? gifTicks : tickerTicks;
    }

    private static void drawAdvertisement(final MatrixStack matrices,
                                          final VertexConsumerProvider vertexConsumers,
                                          final PidsXiamenBlock.Kind kind, final Slide slide) {
        final PidsXiamenAds.Ad ad = slide.ad();
        if (ad == null || ad.image() == null) {
            return;
        }

        final PidsXiamenLayout.Rect box = adOf(kind);
        float width = box.w();
        float height = box.h();
        if (PidsXiamenLayout.AD_KEEP_ASPECT) {
            final float boxAspect = width / height;
            final float imageAspect = PidsXiamenAds.aspectRatio();
            if (imageAspect > 0.0F) {
                if (imageAspect > boxAspect) {
                    height = width / imageAspect;
                } else {
                    width = height * imageAspect;
                }
            }
        }
        drawQuad(matrices,
                vertexConsumers.getBuffer(lightLayer(
                        AdAnimations.frameOf(ad.image(), Math.max(0L, slide.tick()) * 50L), false)),
                box.x0() + (box.w() - width) * 0.5F,
                box.y0() + (box.h() - height) * 0.5F,
                width, height);

        if (AD_LOGGED.add(kind)) {
            LteLog.LOGGER.info("[lte] pids ad: kind={} box=({},{}..{},{}) index={}/{} tick={} tex={}",
                    kind, box.x0(), box.y0(), box.x1(), box.y1(),
                    slide.index(), slide.count(), slide.tick(), ad.image());
        }
    }

    static List<PidsXiamenTicker.Message> captionOf(final PidsXiamenAds.Ad ad) {
        if (ad == null || ad.text() == null) {
            return null;
        }
        final String text = ad.text().getString();
        if (text == null || text.isBlank()) {
            return null;
        }
        return List.of(new PidsXiamenTicker.Message(text, PidsXiamenLayout.COLOR_WHITE, 0.0F));
    }

    private void drawFlow(final MatrixStack matrices, final TextRenderer textRenderer,
                          final VertexConsumerProvider.Immediate immediate,
                          final PidsXiamenLayout.Rect card, final float padRatio, final float gapRatio,
                          final Line... lines) {
        if (lines.length == 0) {
            return;
        }
        final float gap = card.h() * gapRatio;
        float total = gap * (lines.length - 1);
        for (final Line line : lines) {
            total += line.height();
        }
        float y = card.y0() + (card.h() - total) * 0.5F;

        y = Math.max(y, card.y0() + card.h() * padRatio);
        for (final Line line : lines) {
            if (hasText(line)) {
                PidsXiamenText.drawRun(matrices, textRenderer, immediate, line.segments(),
                        line.x(), y, line.height(), line.align(), line.maxWidth(),
                        Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
            }
            y += line.height() + gap;
        }
    }

    private static boolean hasText(final Line line) {
        for (final PidsXiamenText.Segment segment : line.segments()) {
            if (segment.text() != null && !segment.text().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static Line line(final PidsXiamenLayout.TextStyle style, final PidsXiamenLayout.Rect card,
                             final String text) {
        return line(style, card, text, card.x(style.xRatio()), card.w() * style.maxWidthRatio());
    }

    private static Line line(final PidsXiamenLayout.TextStyle style, final PidsXiamenLayout.Rect card,
                             final String text, final float x, final float maxWidth) {
        final float size = size(style, card);
        return new Line(new PidsXiamenText.Segment[]{new PidsXiamenText.Segment(text, size, style.color())},
                size, x, style.align(), maxWidth);
    }

    private static TextFit.Metrics metrics(final TextRenderer textRenderer) {
        return (text, size) -> PidsXiamenText.width(textRenderer, text, size);
    }

    private static Line fittedLine(final PidsXiamenLayout.TextStyle style, final PidsXiamenLayout.Rect card,
                                   final String text, final TextRenderer textRenderer) {
        return fittedLine(style, card, text, textRenderer,
                card.x(style.xRatio()), card.w() * style.maxWidthRatio());
    }

    private static Line fittedLine(final PidsXiamenLayout.TextStyle style, final PidsXiamenLayout.Rect card,
                                   final String text, final TextRenderer textRenderer,
                                   final float x, final float maxWidth) {
        final float nominal = size(style, card);
        final TextFit.Fitted fitted = TextFit.fit(text, metrics(textRenderer),
                nominal, maxWidth, TextFit.MIN_SCALE);
        return new Line(new PidsXiamenText.Segment[]{
                new PidsXiamenText.Segment(fitted.text(), fitted.size(), style.color())},
                fitted.size(), x, style.align(), maxWidth);
    }

    private static float size(final PidsXiamenLayout.TextStyle style, final PidsXiamenLayout.Rect card) {
        return Math.max(3.0F, card.h() * style.sizeRatio());
    }

    private static String pad(final String text) {
        return text == null || text.isEmpty() ? "" : " " + text;
    }

    private static String padUnit(final String unit) {
        return unit == null || unit.isEmpty() ? "" : " " + unit;
    }

    private static PidsXiamenLayout.Clock clockOf(final PidsXiamenBlock.Kind kind) {
        return kind == PidsXiamenBlock.Kind.BRT ? PidsXiamenLayout.BRT.clock() : PidsXiamenLayout.METRO.clock();
    }

    private static PidsXiamenLayout.Rect adOf(final PidsXiamenBlock.Kind kind) {
        return kind == PidsXiamenBlock.Kind.BRT ? PidsXiamenLayout.BRT.ad() : PidsXiamenLayout.METRO.ad();
    }

    private static PidsXiamenLayout.Rect tickerOf(final PidsXiamenBlock.Kind kind) {
        return kind == PidsXiamenBlock.Kind.BRT
                ? PidsXiamenLayout.BRT.ticker() : PidsXiamenLayout.METRO.ticker();
    }

    private static PidsXiamenLayout.TextStyle tickerTextOf(final PidsXiamenBlock.Kind kind) {
        return kind == PidsXiamenBlock.Kind.BRT
                ? PidsXiamenLayout.BRT.tickerText() : PidsXiamenLayout.METRO.tickerText();
    }

    private static String labelKey(final int row) {
        return switch (row) {
            case 0 -> "gui.mtrlte.pids.bound_for_label";
            case 1 -> "gui.mtrlte.pids.next_train_label";
            default -> "gui.mtrlte.pids.third_train_label";
        };
    }

    private static String labelSubKey(final int row) {
        return switch (row) {
            case 0 -> "gui.mtrlte.pids.bound_for_sub";
            case 1 -> "gui.mtrlte.pids.next_train_sub";
            default -> "gui.mtrlte.pids.third_train_sub";
        };
    }

    public record ArrivalEntry(long routeId, long platformId, long arrivalMillis, String destination,
                               String routeName, int routeColor, int carCount, long departureIndex,
                               boolean terminating) implements Comparable<ArrivalEntry> {

        @Override
        public int compareTo(final ArrivalEntry other) {
            return Long.compare(this.arrivalMillis, other.arrivalMillis);
        }
    }

    private record Screen(PidsXiamenBlock.Kind kind, List<ArrivalEntry> schedules, int displayPage,
                          Slide slide, long gameTick, String clock, String dateIso, String dateBrt,
                          int cars) {
    }

    record Countdown(String number, String unit) {
    }

    static Countdown countdown(final ArrivalEntry entry) {
        return countdown(entry, false);
    }

    static Countdown countdown(final ArrivalEntry entry, final boolean psdLcd) {
        if (entry == null) {
            return new Countdown("", "");
        }
        final long remainingSeconds = (entry.arrivalMillis() - System.currentTimeMillis()) / 1000L;
        final ArrivalCountdown.State state =
                ArrivalCountdown.state(remainingSeconds, PidsXiamenSettings.arriving());
        final String stateKey = ArrivalCountdown.stateKey(state, psdLcd);
        if (stateKey != null) {
            return new Countdown(Text.translatable(stateKey).getString(), "");
        }
        final String unitKey = ArrivalCountdown.unitKey(state);
        return new Countdown(ArrivalCountdown.digits(state, remainingSeconds),
                unitKey == null ? "" : Text.translatable(unitKey).getString());
    }

    private static ArrivalEntry entryAt(final Screen screen, final int row) {
        final int index = row + screen.displayPage()
                * PidsXiamenLayout.rowsOf(screen.kind() == PidsXiamenBlock.Kind.BRT);
        return index >= 0 && index < screen.schedules().size() ? screen.schedules().get(index) : null;
    }

    static String[] destinations(final Route route, final ArrivalEntry entry) {
        try {
            final String destination = entry == null || entry.destination() == null ? "" : entry.destination();
            final String[] parts = destination.split("\\|", -1);
            final String first = firstPart(parts.length > 0 ? parts[0] : "");
            final String second = parts.length > 1 ? firstPart(parts[1]) : "";
            return new String[]{first, second};
        } catch (Throwable t) {
            return new String[]{"", ""};
        }
    }

    static String firstPart(final String raw) {
        if (raw == null) {
            return "";
        }
        final int bar = raw.indexOf('|');
        final String text = bar < 0 ? raw : raw.substring(0, bar);
        return text.replace("|", "").trim();
    }

    static Station resolveStation(final BlockPos pos) {
        try {
            final MinecraftClientData data = Mtr4Client.data();
            if (data == null) {
                return null;
            }
            final Set<Station> stations = new HashSet<>();
            for (final Station station : data.stations.toArray(new Station[0])) {
                if (station != null) {
                    stations.add(station);
                }
            }
            final PidsStationResolver.Result result = PidsStationResolver.resolve(stations, pos);
            return result == null ? null : result.station();
        } catch (Throwable t) {
            return null;
        }
    }

    private record SchedulesCache(long at, List<ArrivalEntry> list) {
    }

    private static final java.util.Map<Long, SchedulesCache> SCHEDULES = new java.util.HashMap<>();

    static List<ArrivalEntry> schedulesFor(final PidsXiamenBlockEntity entity, final BlockPos pos) {
        final long now = System.currentTimeMillis();
        final long id = pos.asLong();
        final SchedulesCache hit = SCHEDULES.get(id);
        if (hit != null && now - hit.at <= 500L) {
            return hit.list;
        }
        final Station station = resolveStation(pos);
        final List<ArrivalEntry> list = station == null ? Collections.emptyList()
                : getSchedules(entity, station, pos);
        if (SCHEDULES.size() > 256) {
            SCHEDULES.clear();
        }
        SCHEDULES.put(id, new SchedulesCache(now, list));
        return list;
    }

    private static boolean carsWarned;

    private static int consistOf(final ArrivalEntry entry) {
        if (entry != null && entry.carCount() > 0) {
            return entry.carCount();
        }
        if (!carsWarned) {
            carsWarned = true;
            LteLog.LOGGER.warn("[lte] xiamen pids: no live train for this platform, "
                    + "leaving the consist strip blank");
        }
        return 0;
    }

    static List<ArrivalEntry> getSchedules(final PidsXiamenBlockEntity entity, final Station station,
                                           final BlockPos pos) {
        if (station == null) {
            return Collections.emptyList();
        }
        final LongArrayList stationPlatformIds = new LongArrayList();
        try {
            for (final Platform platform : station.savedRails.toArray(new Platform[0])) {
                if (platform != null) {
                    stationPlatformIds.add(platform.getId());
                }
            }
        } catch (final Throwable ignored) {

        }
        if (stationPlatformIds.isEmpty()) {
            return Collections.emptyList();
        }

        final LongArrayList targets = new LongArrayList();
        final LongAVLTreeSet configured = entity.getPlatformIds();
        if (configured == null || configured.isEmpty()) {
            final long close = Mtr4Client.closePlatformId(pos);
            if (close != 0L && stationPlatformIds.contains(close)) {
                targets.add(close);
            }
        } else {
            for (final long platformId : stationPlatformIds.toLongArray()) {
                if (configured.contains(platformId)) {
                    targets.add(platformId);
                }
            }
        }
        if (targets.isEmpty()) {
            return Collections.emptyList();
        }

        final List<ArrivalEntry> entries = new ArrayList<>();
        try {
            final java.util.List<ArrivalResponse> responses =
                    ArrivalsCacheClient.INSTANCE.requestArrivals(targets);
            if (responses == null || responses.isEmpty()) {
                return Collections.emptyList();
            }
            final Set<String> seen = new HashSet<>();
            for (final ArrivalResponse response : responses) {
                if (response == null || !targets.contains(response.getPlatformId())) {
                    continue;
                }
                if (response.getIsTerminating()) {
                    continue;
                }
                final ArrivalEntry item = new ArrivalEntry(
                        response.getRouteId(),
                        response.getPlatformId(),
                        response.getArrival(),
                        response.getDestination(),
                        response.getRouteName(),
                        response.getRouteColor(),
                        response.getCarCount(),
                        response.getDepartureIndex(),
                        response.getIsTerminating());
                final String key = item.routeId() + "|" + item.platformId() + "|" + item.arrivalMillis()
                        + "|" + item.destination();
                if (seen.add(key)) {
                    entries.add(item);
                }
            }
        } catch (final Throwable ignored) {

        }
        if (entries.isEmpty()) {
            return Collections.emptyList();
        }
        Collections.sort(entries);
        return entries;
    }

    static String formatTime(final World world) {
        if (PidsXiamenSettings.localTime()) {
            final java.time.LocalTime now = java.time.LocalTime.now();
            return String.format("%02d:%02d", now.getHour(), now.getMinute());
        }
        final long modulo = world.getTimeOfDay() % 24000L;
        final long scaled = modulo * 36L / 10L;
        final long hour = (scaled / 3600L + 6L) % 24L;
        final long minute = scaled / 60L % 60L;
        return String.format("%02d:%02d", hour, minute);
    }

    static String formatIsoDate(final World world) {
        return dateNow(world).toString();
    }

    static LocalDate dateNow(final World world) {
        return PidsXiamenSettings.localTime() ? LocalDate.now() : worldDate(world);
    }

    private static LocalDate worldDate(final World world) {
        final long day = Math.max(0L, world.getTime() / 24000L);
        return EPOCH.plusDays(day);
    }

    private static String formatBrtDate(final World world) {
        final LocalDate date = dateNow(world);
        final String weekday = Text.translatable("gui.mtrlte.pids.weekday." + date.getDayOfWeek().getValue()).getString();
        return Text.translatable("gui.mtrlte.pids.date_line",
                date.getMonthValue(), date.getDayOfMonth(), weekday).getString();
    }

    private static long countTick() {
        return System.currentTimeMillis() / 50L;
    }

    private static void countDraw(final BlockPos pos, final PidsXiamenBlock.Kind kind,
                                  final Direction facing, final boolean partner) {
        final long tick = countTick();
        if (tick != countedTick) {
            countedTick = tick;
            DRAWN_THIS_TICK.clear();
        }
        final int count = DRAWN_THIS_TICK.merge(pos, 1, Integer::sum);
        if (count > 1 && !warnedDouble) {
            warnedDouble = true;
            LteLog.LOGGER.warn("[lte] pids draw: pos={} 同一帧被画了 {} 次（两半都在渲染？）", pos, count);
        }
    }

    private static void step(final String what, final Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                LteLog.LOGGER.error("[lte] xiamen pids: step '{}' failed", what, t);
            }
        }
    }

    @Override
    public boolean rendersOutsideBoundingBox(final PidsXiamenBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 64;
    }

    private static final class IBlockFacing {

        private static final Property<Direction> FACING = HorizontalFacingBlock.FACING;

        private IBlockFacing() {
        }

        static Direction of(final World world, final BlockPos pos) {
            try {
                final BlockState state = world.getBlockState(pos);
                final Property<Direction> property = HorizontalFacingBlock.FACING;
                return state.contains(property) ? state.get(property) : null;
            } catch (Throwable t) {
                return null;
            }
        }
    }
}
