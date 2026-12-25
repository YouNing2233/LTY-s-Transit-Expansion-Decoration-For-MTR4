
package dev.js.mtrheadlight.xiamen;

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

    private static final ThreadLocal<Boolean> XM_SCOPE = new ThreadLocal<>();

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

    private static RenderRouteBase.RenderType mtrType(final SegmentPlanner.Segment segment) {
        if (segment == null) {
            return RenderRouteBase.RenderType.NONE;
        }
        switch (segment) {
            case ROUTE:
                return RenderRouteBase.RenderType.ROUTE;
            case STATION:
            case DIRECTION:
            default:
                return RenderRouteBase.RenderType.NONE;
        }
    }

    private static void clearXiamenState() {
        XM_DIRECTION.remove();
        XM_STATION.remove();
        XM_SCOPE.remove();
    }

    @Override
    protected RenderType getRenderType(final World world, final BlockPos pos, final BlockState state) {
        final SegmentPlanner.Segment segment = SegmentPlanner.forGlass(pos.getX(), pos.getZ());
        final SegmentPlanner.Segment drawSegment = isContentHalf(state) ? segment : null;

        if (isPlainGlass(state.data)) {
            clearXiamenState();
            SZ_SEGMENT.remove();
            return RenderType.NONE;
        }

        if (isShenzhen(state.data)) {
            clearXiamenState();
            SZ_SEGMENT.set(drawSegment);
            return RenderType.NONE;
        }
        SZ_SEGMENT.remove();

        if (drawSegment == SegmentPlanner.Segment.DIRECTION) {
            XM_STATION.remove();
            XM_SCOPE.remove();
            XM_DIRECTION.set(drawSegment);
            return RenderType.NONE;
        }

        if (drawSegment == SegmentPlanner.Segment.STATION) {
            XM_DIRECTION.remove();
            XM_SCOPE.remove();
            XM_STATION.set(Boolean.TRUE);
            return RenderType.NONE;
        }

        XM_DIRECTION.remove();
        XM_STATION.remove();
        XiamenRouteScope.push(true);
        XiamenRouteScope.brand(XiamenObjects.lineOf(state.data.getBlock()).brand);
        XiamenRouteScope.kind("glass");
        XiamenRouteScope.arrow(XiamenRouteScope.arrowOf(state));
        XM_SCOPE.set(Boolean.TRUE);
        return mtrType(drawSegment);
    }

    @Override
    protected void renderAdditional(final StoredMatrixTransformations storedMatrixTransformations,
                                    final long platformId, final BlockState state,
                                    final int leftBlocks, final int rightBlocks,
                                    final Direction facing, final int color, final int light) {
        if (isPlainGlass(state.data)) {
            clearXiamenState();
            SZ_SEGMENT.remove();
            return;
        }
        if (isShenzhen(state.data)) {
            final SegmentPlanner.Segment segment = SZ_SEGMENT.get();
            SZ_SEGMENT.remove();
            renderOwnPanel(storedMatrixTransformations, platformId, state, segment,
                    true, leftBlocks, rightBlocks, facing, color, light);
            return;
        }

        final SegmentPlanner.Segment xmDirection = XM_DIRECTION.get();
        final boolean xmStation = Boolean.TRUE.equals(XM_STATION.get());
        final boolean scoped = Boolean.TRUE.equals(XM_SCOPE.get());
        XM_DIRECTION.remove();
        XM_STATION.remove();
        XM_SCOPE.remove();
        try {
            if (xmDirection != null) {
                renderOwnPanel(storedMatrixTransformations, platformId, state, xmDirection,
                        false, leftBlocks, rightBlocks, facing, color, light);
                return;
            }
            if (xmStation) {
                renderStationNamePanel(storedMatrixTransformations, platformId, state,
                        leftBlocks, rightBlocks, facing, color, light);
                return;
            }
            if (isContentHalf(state)) {
                renderBackStationNameAndStrip(storedMatrixTransformations, platformId, state,
                        leftBlocks, rightBlocks, facing, color, light);
            }
        } finally {
            if (scoped) {
                XiamenRouteScope.pop();
            }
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
                texture = shenzhen
                        ? ShenzhenRouteCache.stationPanel(platformId, arrowDirection, aspect, false)
                        : xiamenStationBoard(platformId, aspect);
                break;
            case ROUTE:
            default:
                texture = ShenzhenRouteCache.routeMap(platformId, arrowDirection, aspect, false);
                break;
        }
        if (texture != null) {
            drawPanel(stored, new Identifier(texture), leftBlocks, rightBlocks, facing, color, light, width);
        }
        drawBackStationName(stored, platformId, aspect, leftBlocks, rightBlocks, facing, color, light, width);
        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private void renderStationNamePanel(final StoredMatrixTransformations stored, final long platformId,
                                        final BlockState state, final int leftBlocks, final int rightBlocks,
                                        final Direction facing, final int color, final int light) {
        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        if (platformId == 0L) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0F;
        final float height = 1.0F - this.topPadding - this.bottomPadding;
        if (!(width > 0.0F) || !(height > 0.0F)) {
            return;
        }
        final float aspect = width / height;
        final net.minecraft.util.Identifier panel = xiamenStationBoard(platformId, aspect);
        if (panel != null) {
            drawPanel(stored, new Identifier(panel), leftBlocks, rightBlocks, facing, color, light, width, false);
        }
        drawBackStationName(stored, platformId, aspect, leftBlocks, rightBlocks, facing, color, light, width);
        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private static net.minecraft.util.Identifier xiamenStationBoard(final long platformId, final float aspect) {
        final net.minecraft.util.Identifier panel = ShenzhenRouteCache.xiamenStationPanel(platformId, 0, aspect, false);
        if (panel != null) {
            return panel;
        }
        return ShenzhenRouteCache.xiamenStationName(platformId, aspect, false);
    }

    private void renderBackStationNameAndStrip(final StoredMatrixTransformations stored, final long platformId,
                                               final BlockState state, final int leftBlocks, final int rightBlocks,
                                               final Direction facing, final int color, final int light) {
        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0F;
        final float height = 1.0F - this.topPadding - this.bottomPadding;
        if (!(width > 0.0F) || !(height > 0.0F)) {
            return;
        }
        drawBackStationName(stored, platformId, width / height, leftBlocks, rightBlocks,
                facing, color, light, width);
        renderColorStrip(stored, platformId, state, facing, color, light);
    }

    private void drawBackStationName(final StoredMatrixTransformations stored, final long platformId,
                                     final float aspect, final int leftBlocks, final int rightBlocks,
                                     final Direction facing, final int color, final int light,
                                     final float width) {
        final net.minecraft.util.Identifier back = ShenzhenRouteCache.xiamenStationPanel(platformId, 0, aspect, false);
        if (back == null) {
            return;
        }
        drawPanel(stored, new Identifier(back), leftBlocks, rightBlocks, facing, color, light, width, true);
    }

    private void drawPanel(final StoredMatrixTransformations stored, final Identifier texture,
                           final int leftBlocks, final int rightBlocks, final Direction facing,
                           final int color, final int light, final float width) {
        drawPanel(stored, texture, leftBlocks, rightBlocks, facing, color, light, width, false);
    }

    private void drawPanel(final StoredMatrixTransformations stored, final Identifier texture,
                           final int leftBlocks, final int rightBlocks, final Direction facing,
                           final int color, final int light, final float width, final boolean back) {
        final float z = back ? 0.125F : 0.0F;
        MainRenderer.scheduleRender(texture, false, QueuedRenderLayer.EXTERIOR,
                (graphicsHolder, offset) -> {
                    stored.transform(graphicsHolder, offset);
                    if (back) {
                        IDrawing.drawTexture(graphicsHolder,
                                1.0F - (rightBlocks == 0 ? this.sidePadding : 0.0F), this.topPadding, z,
                                leftBlocks == 0 ? this.sidePadding : 0.0F, 1.0F - this.bottomPadding, z,
                                ((float) rightBlocks - (rightBlocks == 0 ? 0.0F : this.sidePadding)) / width, 0.0F,
                                (width - (float) leftBlocks
                                        + (leftBlocks == 0 ? 0.0F : this.sidePadding)) / width, 1.0F,
                                facing, color, light);
                    } else {
                        IDrawing.drawTexture(graphicsHolder,
                                leftBlocks == 0 ? this.sidePadding : 0.0F, this.topPadding, z,
                                1.0F - (rightBlocks == 0 ? this.sidePadding : 0.0F),
                                1.0F - this.bottomPadding, z,
                                ((float) leftBlocks - (leftBlocks == 0 ? 0.0F : this.sidePadding)) / width, 0.0F,
                                (width - (float) rightBlocks
                                        + (rightBlocks == 0 ? 0.0F : this.sidePadding)) / width, 1.0F,
                                facing, color, light);
                    }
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
