
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.bind.Mtr4Client;
import dev.js.mtrheadlight.xiamen.sz.ShenzhenRouteCache;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mod.block.BlockAPGGlass;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.DynamicTextureCache;
import org.mtr.mod.client.IDrawing;
import org.mtr.mod.render.MainRenderer;
import org.mtr.mod.render.QueuedRenderLayer;
import org.mtr.mod.render.RenderRouteBase;
import org.mtr.mod.render.StoredMatrixTransformations;

public class XiamenApgGlassRenderer extends RenderRouteBase<XiamenPsdBlocks.TileEntityXiamenAPGGlass> {

    private static final float COLOR_STRIP_START = 0.75F;
    private static final float COLOR_STRIP_END = 0.78125F;

    private static final ThreadLocal<SegmentPlanner.Segment> SZ_SEGMENT = new ThreadLocal<>();

    private static final ThreadLocal<SegmentPlanner.Segment> XM_DIRECTION = new ThreadLocal<>();

    private static final ThreadLocal<Boolean> XM_STATION = new ThreadLocal<>();

    public XiamenApgGlassRenderer(final BlockEntityRenderer.Argument argument) {
        super(argument, 4.0F, 8.0F, 4.0F, 8.0F, false, 2, BlockAPGGlass.ARROW_DIRECTION);
    }

    private static boolean isShenzhen(final net.minecraft.block.BlockState state) {
        return state != null && "shenzhen".equals(XiamenObjects.lineOf(state.getBlock()).brand);
    }

    private static boolean isPlainGlass(final net.minecraft.block.BlockState state) {
        return state != null
                && state.getBlock() instanceof XiamenPsdBlocks.ApgGlass glass
                && glass.isPlain();
    }

    private static boolean isContentHalf(final BlockState state) {
        return IBlock.getStatePropertySafe(state, HALF) == IBlock.DoubleBlockHalf.UPPER;
    }

    @Override
    protected RenderType getRenderType(final World world, final BlockPos pos, final BlockState state) {
        final SegmentPlanner.Segment segment = SegmentPlanner.forGlass(pos.getX(), pos.getZ());
        final SegmentPlanner.Segment drawSegment = isContentHalf(state) ? segment : null;

        if (isPlainGlass(state.data)) {
            XM_DIRECTION.remove();
            XM_STATION.remove();
            SZ_SEGMENT.remove();
            return RenderType.NONE;
        }

        if (isShenzhen(state.data)) {
            XM_DIRECTION.remove();
            XM_STATION.remove();
            SZ_SEGMENT.set(drawSegment);
            return RenderType.NONE;
        }

        if (drawSegment == SegmentPlanner.Segment.DIRECTION) {
            XM_STATION.remove();
            XM_DIRECTION.set(drawSegment);
            return RenderType.NONE;
        }

        if (drawSegment == SegmentPlanner.Segment.STATION) {
            XM_DIRECTION.remove();
            XM_STATION.set(Boolean.TRUE);
            return RenderType.NONE;
        }
        XM_DIRECTION.remove();
        XM_STATION.remove();
        XiamenRouteScope.push(true);
        XiamenRouteScope.brand(XiamenObjects.lineOf(state.data.getBlock()).brand);
        XiamenRouteScope.kind("glass");
        XiamenRouteScope.arrow(XiamenRouteScope.arrowOf(state));
        return drawSegment == SegmentPlanner.Segment.ROUTE ? RenderType.ROUTE : RenderType.NONE;
    }

    @Override
    protected void renderAdditional(final StoredMatrixTransformations storedMatrixTransformations,
                                    final long platformId, final BlockState state,
                                    final int leftBlocks, final int rightBlocks,
                                    final Direction facing, final int color, final int light) {
        if (isPlainGlass(state.data)) {
            XM_DIRECTION.remove();
            XM_STATION.remove();
            SZ_SEGMENT.remove();
            return;
        }
        if (isShenzhen(state.data)) {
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
            renderMtrAdditional(storedMatrixTransformations, platformId, state,
                    leftBlocks, rightBlocks, facing, color, light);
        } finally {
            XiamenRouteScope.pop();
        }
    }

    private void renderMtrAdditional(final StoredMatrixTransformations stored, final long platformId,
                                     final BlockState state, final int leftBlocks, final int rightBlocks,
                                     final Direction facing, final int color, final int light) {
        if (IBlock.getStatePropertySafe(state, HALF) == IBlock.DoubleBlockHalf.UPPER
                && IBlock.getStatePropertySafe(state, SIDE_EXTENDED) != IBlock.EnumSide.SINGLE) {
            final boolean isLeft = isLeft(state);
            final boolean isRight = isRight(state);
            MainRenderer.scheduleRender(DynamicTextureCache.instance.getColorStrip(platformId).identifier,
                    false, QueuedRenderLayer.EXTERIOR, (graphicsHolder, offset) -> {
                        stored.transform(graphicsHolder, offset);
                        IDrawing.drawTexture(graphicsHolder, isLeft ? sidePadding : 0, COLOR_STRIP_START, 0,
                                isRight ? 1 - sidePadding : 1, COLOR_STRIP_END, 0, facing, color, light);
                        IDrawing.drawTexture(graphicsHolder, isRight ? 1 - sidePadding : 1, COLOR_STRIP_START,
                                0.125F, isLeft ? sidePadding : 0, COLOR_STRIP_END, 0.125F, facing, color, light);
                        graphicsHolder.pop();
                    });
            final float width = leftBlocks + rightBlocks + 1 - sidePadding * 2;
            final float height = 1 - topPadding - bottomPadding;
            MainRenderer.scheduleRender(
                    DynamicTextureCache.instance.getSingleRowStationName(platformId, width / height).identifier,
                    false, QueuedRenderLayer.EXTERIOR, (graphicsHolder, offset) -> {
                        stored.transform(graphicsHolder, offset);
                        IDrawing.drawTexture(graphicsHolder,
                                1 - (rightBlocks == 0 ? sidePadding : 0), topPadding, 0.125F,
                                leftBlocks == 0 ? sidePadding : 0, 1 - bottomPadding, 0.125F,
                                (rightBlocks - (rightBlocks == 0 ? 0 : sidePadding)) / width, 0,
                                (width - leftBlocks + (leftBlocks == 0 ? 0 : sidePadding)) / width, 1,
                                facing, color, light);
                        graphicsHolder.pop();
                    });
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
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0F;
        final float height = 1.0F - this.topPadding - this.bottomPadding;
        if (!(width > 0.0F) || !(height > 0.0F)) {
            return;
        }
        final float aspect = width / height;
        final int arrowDirection = XiamenRouteScope.arrowOf(state);

        final net.minecraft.util.Identifier texture;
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
            drawPanel(stored, new Identifier(texture), leftBlocks, rightBlocks, facing, color, light, width);
        }
        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private void renderStationNamePanel(final StoredMatrixTransformations stored, final long platformId,
                                        final BlockState state, final int leftBlocks, final int rightBlocks,
                                        final Direction facing, final int color, final int light) {
        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        if (Mtr4Client.stationOfPlatform(platformId) == null) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0F;
        final float height = 1.0F - this.topPadding - this.bottomPadding;
        if (!(width > 0.0F) || !(height > 0.0F)) {
            return;
        }
        final Identifier texture = DynamicTextureCache.instance
                .getSingleRowStationName(platformId, width / height).identifier;
        if (texture != null) {
            drawPanel(stored, texture, leftBlocks, rightBlocks, facing, color, light, width);
        }
        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private void drawPanel(final StoredMatrixTransformations stored, final Identifier texture,
                           final int leftBlocks, final int rightBlocks, final Direction facing,
                           final int color, final int light, final float width) {
        MainRenderer.scheduleRender(texture, false, QueuedRenderLayer.EXTERIOR,
                (graphicsHolder, offset) -> {
                    stored.transform(graphicsHolder, offset);
                    IDrawing.drawTexture(graphicsHolder,
                            leftBlocks == 0 ? this.sidePadding : 0.0F, this.topPadding, 0.0F,
                            1.0F - (rightBlocks == 0 ? this.sidePadding : 0.0F),
                            1.0F - this.bottomPadding, 0.0F,
                            ((float) leftBlocks - (leftBlocks == 0 ? 0.0F : this.sidePadding)) / width, 0.0F,
                            (width - (float) rightBlocks
                                    + (rightBlocks == 0 ? 0.0F : this.sidePadding)) / width,
                            1.0F, facing, color, light);
                    graphicsHolder.pop();
                });
    }

    private void renderColorStrip(final StoredMatrixTransformations stored, final long platformId,
                                  final BlockState state, final Direction facing,
                                  final int color, final int light) {
        try {
            final boolean isLeft = isLeft(state);
            final boolean isRight = isRight(state);
            final Identifier strip = DynamicTextureCache.instance.getColorStrip(platformId).identifier;
            MainRenderer.scheduleRender(strip, false, QueuedRenderLayer.EXTERIOR,
                    (graphicsHolder, offset) -> {
                        stored.transform(graphicsHolder, offset);
                        IDrawing.drawTexture(graphicsHolder,
                                isLeft ? this.sidePadding : 0.0F, COLOR_STRIP_START, 0.0F,
                                isRight ? 1.0F - this.sidePadding : 1.0F, COLOR_STRIP_END, 0.0F,
                                facing, color, light);
                        IDrawing.drawTexture(graphicsHolder,
                                isRight ? 1.0F - this.sidePadding : 1.0F, COLOR_STRIP_START, 0.125F,
                                isLeft ? this.sidePadding : 0.0F, COLOR_STRIP_END, 0.125F,
                                facing, color, light);
                        graphicsHolder.pop();
                    });
        } catch (final Throwable ignored) {

        }
    }

    private static boolean leftward(final int arrowDirection) {
        return (arrowDirection & 1) != 0 && (arrowDirection & 2) == 0;
    }
}
