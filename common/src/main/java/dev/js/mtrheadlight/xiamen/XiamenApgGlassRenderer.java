
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.xiamen.sz.ShenzhenRouteCache;
import mtr.block.IBlock;
import mtr.client.ClientData;
import mtr.client.IDrawing;
import mtr.render.RenderAPGGlass;
import mtr.render.RenderRouteBase;
import mtr.render.RenderTrains;
import mtr.render.StoredMatrixTransformations;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

public class XiamenApgGlassRenderer extends RenderAPGGlass {

    private static final ThreadLocal<SegmentPlanner.Segment> SZ_SEGMENT = new ThreadLocal<>();

    private static final ThreadLocal<SegmentPlanner.Segment> XM_DIRECTION = new ThreadLocal<>();

    private static final ThreadLocal<Boolean> XM_STATION = new ThreadLocal<>();

    public XiamenApgGlassRenderer(final BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }

    private static boolean isShenzhen(final BlockState state) {
        return state != null && "shenzhen".equals(XiamenObjects.lineOf(state.getBlock()).brand);
    }

    private static boolean isPlainGlass(final BlockState state) {
        return state != null
                && state.getBlock() instanceof XiamenPsdBlocks.ApgGlass glass
                && glass.isPlain();
    }

    private static boolean isContentHalf(final BlockState state) {
        return IBlock.getStatePropertySafe(state, HALF) == DoubleBlockHalf.UPPER;
    }

    private static RenderRouteBase.RenderType mtrType(final SegmentPlanner.Segment segment) {
        if (segment == null) {
            return RenderRouteBase.RenderType.NONE;
        }
        switch (segment) {
            case ROUTE:
                return RenderRouteBase.RenderType.ROUTE;
            case STATION:
            default:
                return RenderRouteBase.RenderType.NONE;
        }
    }

    @Override
    protected RenderRouteBase.RenderType getRenderType(final BlockView world, final BlockPos pos,
                                                       final BlockState state) {

        final SegmentPlanner.Segment segment = SegmentPlanner.forGlass(pos.getX(), pos.getZ());
        final SegmentPlanner.Segment drawSegment = isContentHalf(state) ? segment : null;

        if (isPlainGlass(state)) {
            XM_DIRECTION.remove();
            XM_STATION.remove();
            SZ_SEGMENT.remove();
            return RenderRouteBase.RenderType.NONE;
        }

        if (isShenzhen(state)) {
            XM_DIRECTION.remove();
            XM_STATION.remove();
            SZ_SEGMENT.set(drawSegment);
            return RenderRouteBase.RenderType.NONE;
        }

        if (drawSegment == SegmentPlanner.Segment.DIRECTION) {
            XM_STATION.remove();
            XM_DIRECTION.set(drawSegment);
            return RenderRouteBase.RenderType.NONE;
        }

        if (drawSegment == SegmentPlanner.Segment.STATION) {
            XM_DIRECTION.remove();
            XM_STATION.set(Boolean.TRUE);
            return RenderRouteBase.RenderType.NONE;
        }
        XM_DIRECTION.remove();
        XM_STATION.remove();
        XiamenRouteScope.push(true);
        XiamenRouteScope.brand(XiamenObjects.lineOf(state.getBlock()).brand);
        XiamenRouteScope.kind("glass");

        XiamenRouteScope.arrow(XiamenRouteScope.arrowOf(state));

        return mtrType(drawSegment);
    }

    @Override
    protected String getStationNameForRendering(final long platformId) {
        final mtr.data.Station station =
                mtr.client.ClientData.DATA_CACHE.platformIdToStation.get(platformId);
        return station == null ? null : station.name;
    }

    @Override
    protected void renderAdditional(final StoredMatrixTransformations storedMatrixTransformations,
                                    final long platformId, final BlockState state,
                                    final int leftBlocks, final int rightBlocks,
                                    final Direction facing, final int color, final int light) {

        if (isPlainGlass(state)) {
            XM_DIRECTION.remove();
            XM_STATION.remove();
            SZ_SEGMENT.remove();
            return;
        }
        if (isShenzhen(state)) {
            renderOwnPanel(storedMatrixTransformations, platformId, state, SZ_SEGMENT.get(),
                    true, leftBlocks, rightBlocks, facing, color, light);
            return;
        }
        final SegmentPlanner.Segment xiamenDirection = XM_DIRECTION.get();
        if (xiamenDirection != null) {

            XM_DIRECTION.remove();
            renderOwnPanel(storedMatrixTransformations, platformId, state, xiamenDirection,
                    false, leftBlocks, rightBlocks, facing, color, light);
            return;
        }
        if (Boolean.TRUE.equals(XM_STATION.get())) {

            XM_STATION.remove();
            renderStationNamePanel(storedMatrixTransformations, platformId, state,
                    leftBlocks, rightBlocks, facing, color, light);
            return;
        }
        try {
            super.renderAdditional(storedMatrixTransformations, platformId, state,
                    leftBlocks, rightBlocks, facing, color, light);
        } finally {
            XiamenRouteScope.pop();
        }
    }

    private void renderOwnPanel(final StoredMatrixTransformations stored, final long platformId,
                                final BlockState state, final SegmentPlanner.Segment segment,
                                final boolean shenzhen, final int leftBlocks, final int rightBlocks,
                                final Direction facing, final int color, final int light) {

        if (segment == null
                || IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0f;
        final float height = 1.0f - this.topPadding - this.bottomPadding;
        if (!(width > 0.0f) || !(height > 0.0f)) {
            return;
        }
        final float aspect = width / height;
        final int arrowDirection = XiamenRouteScope.arrowOf(state);

        final Identifier texture;
        switch (segment) {
            case DIRECTION:

                texture = shenzhen
                        ? ShenzhenRouteCache.directionArrow(platformId, arrowDirection, aspect, false)
                        : ShenzhenRouteCache.xiamenDirectionArrow(platformId, arrowDirection, aspect, false);
                break;
            case STATION:

                texture = ShenzhenRouteCache.stationPanel(platformId, arrowDirection, aspect, false);
                break;
            case ROUTE:
            default:

                texture = ShenzhenRouteCache.routeMap(platformId, arrowDirection, aspect, false);
                break;
        }
        if (texture != null) {
            drawPanel(stored, texture, leftBlocks, rightBlocks, facing, color, light, width);
        }

        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private void renderStationNamePanel(final StoredMatrixTransformations stored, final long platformId,
                                        final BlockState state, final int leftBlocks, final int rightBlocks,
                                        final Direction facing, final int color, final int light) {

        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }

        if (ClientData.DATA_CACHE.platformIdToStation.get(platformId) == null) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0f;
        final float height = 1.0f - this.topPadding - this.bottomPadding;
        if (!(width > 0.0f) || !(height > 0.0f)) {
            return;
        }
        final Identifier texture = ClientData.DATA_CACHE
                .getSingleRowStationName(platformId, width / height).resourceLocation;
        if (texture != null) {
            drawPanel(stored, texture, leftBlocks, rightBlocks, facing, color, light, width);
        }
        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private void drawPanel(final StoredMatrixTransformations stored, final Identifier texture,
                           final int leftBlocks, final int rightBlocks, final Direction facing,
                           final int color, final int light, final float width) {
        RenderTrains.scheduleRender(texture, false, RenderTrains.QueuedRenderLayer.EXTERIOR,
                (matrices, vertexConsumer) -> {
                    stored.transform(matrices);
                    IDrawing.drawTexture(matrices, vertexConsumer,
                            leftBlocks == 0 ? this.sidePadding : 0.0f, this.topPadding, 0.0f,
                            1.0f - (rightBlocks == 0 ? this.sidePadding : 0.0f),
                            1.0f - this.bottomPadding, 0.0f,
                            ((float) leftBlocks - (leftBlocks == 0 ? 0.0f : this.sidePadding)) / width, 0.0f,
                            (width - (float) rightBlocks
                                    + (rightBlocks == 0 ? 0.0f : this.sidePadding)) / width,
                            1.0f,
                            facing, color, light);
                    matrices.pop();
                });
    }

    private void renderColorStrip(final StoredMatrixTransformations stored, final long platformId,
                                  final BlockState state, final Direction facing,
                                  final int color, final int light) {
        try {
            final boolean isLeft = isLeft(state);
            final boolean isRight = isRight(state);
            final Identifier strip = ClientData.DATA_CACHE.getColorStrip(platformId).resourceLocation;
            RenderTrains.scheduleRender(strip, false, RenderTrains.QueuedRenderLayer.EXTERIOR,
                    (matrices, vertexConsumer) -> {
                        stored.transform(matrices);
                        IDrawing.drawTexture(matrices, vertexConsumer,
                                isLeft ? this.sidePadding : 0.0f, 0.75f, 0.0f,
                                isRight ? 1.0f - this.sidePadding : 1.0f, 0.78125f, 0.0f,
                                facing, color, light);
                        IDrawing.drawTexture(matrices, vertexConsumer,
                                isRight ? 1.0f - this.sidePadding : 1.0f, 0.75f, 0.125f,
                                isLeft ? this.sidePadding : 0.0f, 0.78125f, 0.125f,
                                facing, color, light);
                        matrices.pop();
                    });
        } catch (final Throwable ignored) {

        }
    }

    private static boolean leftward(final int arrowDirection) {
        return (arrowDirection & 1) != 0 && (arrowDirection & 2) == 0;
    }
}
