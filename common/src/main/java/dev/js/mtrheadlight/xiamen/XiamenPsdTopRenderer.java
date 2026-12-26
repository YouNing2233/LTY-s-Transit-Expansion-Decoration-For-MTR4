
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.bind.Mtr4Client;
import dev.js.mtrheadlight.xiamen.sz.ShenzhenRouteCache;
import org.mtr.core.data.Station;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Identifier;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityRenderer;
import org.mtr.mapping.mapper.GraphicsHolder;
import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.mtr.mod.block.BlockPSDAPGGlassEndBase;
import org.mtr.mod.block.BlockPSDAPGBase;
import org.mtr.mod.block.BlockPSDTop;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.client.DynamicTextureCache;
import org.mtr.mod.client.IDrawing;
import org.mtr.mod.data.IGui;
import org.mtr.mod.render.MainRenderer;
import org.mtr.mod.render.QueuedRenderLayer;
import org.mtr.mod.render.RenderRouteBase;
import org.mtr.mod.render.StoredMatrixTransformations;
import org.mtr.mapping.mapper.DirectionHelper;

public class XiamenPsdTopRenderer extends RenderRouteBase<XiamenPsdBlocks.TileEntityXiamenPSDTop> {

    private static final float END_FRONT_OFFSET = (float) (1.0D / (Math.sqrt(2.0D) * 16.0D));
    private static final float BOTTOM_DIAGONAL_OFFSET = (float) ((Math.sqrt(3.0D) - 1.0D) / 32.0D);
    private static final float ROOT_TWO_SCALED = (float) (Math.sqrt(2.0D) / 16.0D);
    private static final float BOTTOM_END_DIAGONAL_OFFSET =
            END_FRONT_OFFSET - BOTTOM_DIAGONAL_OFFSET / (float) Math.sqrt(2.0D);
    private static final float COLOR_STRIP_START = 14.5F / 16.0F;
    private static final float COLOR_STRIP_END = 15.0F / 16.0F;

    private static final ThreadLocal<SegmentPlanner.Segment> SZ_SEGMENT = new ThreadLocal<>();

    private static final ThreadLocal<SegmentPlanner.Segment> XM_DIRECTION = new ThreadLocal<>();

    private static final ThreadLocal<SegmentPlanner.Segment> XM_SEGMENT = new ThreadLocal<>();

    public XiamenPsdTopRenderer(final BlockEntityRenderer.Argument argument) {
        super(argument, 2.0F - IGui.SMALL_OFFSET_16, 7.5F, 1.5F, 0.125F, true, 3,
                BlockPSDTop.ARROW_DIRECTION);
    }

    private static boolean isShenzhen(final BlockState state) {
        return state != null && "shenzhen".equals(XiamenObjects.lineOf(state.data.getBlock()).brand);
    }

    private static SegmentPlanner.Segment segmentOf(final World world, final BlockPos pos,
                                                    final BlockState state) {
        final BlockPSDTop.EnumPersistent persistent =
                IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT);
        if (persistent == BlockPSDTop.EnumPersistent.NONE
                && world.getBlockState(pos.down()).getBlock().data instanceof BlockPSDAPGGlassEndBase) {
            return null;
        }

        final Direction facing = IBlock.getStatePropertySafe(state, DirectionHelper.FACING);
        final boolean runAlongX = facing.data.getAxis() == net.minecraft.util.math.Direction.Axis.Z;
        return SegmentPlanner.forTop(pos.getX(), pos.getZ(), runAlongX, isAboveDoor(world, pos));
    }

    private static boolean isAboveDoor(final World world, final BlockPos pos) {
        BlockPos cursor = pos;
        for (int i = 0; i < 3; i++) {
            cursor = cursor.down();
            final BlockState below = world.getBlockState(cursor);
            final Object block = below.getBlock().data;
            if (block instanceof BlockPSDAPGDoorBase) {
                return true;
            }
            if (!(block instanceof BlockPSDAPGBase) && !below.data.isAir()) {
                return false;
            }
        }
        return false;
    }

    @Override
    protected RenderType getRenderType(final World world, final BlockPos pos, final BlockState state) {
        final SegmentPlanner.Segment segment = segmentOf(world, pos, state);

        if (isShenzhen(state)) {
            XM_DIRECTION.remove();
            XM_SEGMENT.remove();
            SZ_SEGMENT.set(segment);
            return RenderType.NONE;
        }

        if (segment == SegmentPlanner.Segment.DIRECTION) {
            XM_SEGMENT.remove();
            XM_DIRECTION.set(segment);
            return RenderType.NONE;
        }
        XM_DIRECTION.remove();
        XiamenRouteScope.push(true);
        XiamenRouteScope.brand(XiamenObjects.lineOf(state.data.getBlock()).brand);
        XiamenRouteScope.kind("top");
        XiamenRouteScope.arrow(XiamenRouteScope.arrowOf(state));

        XM_SEGMENT.set(segment);
        if (segment == SegmentPlanner.Segment.ROUTE) {
            return RenderType.ROUTE;
        }
        return RenderType.NONE;
    }

    @Override
    protected void renderAdditional(final StoredMatrixTransformations storedMatrixTransformations,
                                    final long platformId, final BlockState state,
                                    final int leftBlocks, final int rightBlocks,
                                    final Direction facing, final int color, final int light) {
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
        final SegmentPlanner.Segment segment = XM_SEGMENT.get();
        XM_SEGMENT.remove();
        try {
            if (segment == SegmentPlanner.Segment.STATION) {
                renderStationNamePanel(storedMatrixTransformations, platformId, state,
                        leftBlocks, rightBlocks, facing, color, light);
            } else {
                renderMtrAdditional(storedMatrixTransformations, platformId, state,
                        leftBlocks, rightBlocks, facing, color, light);
            }
        } finally {
            XiamenRouteScope.pop();
        }
    }

    @Override
    protected void renderAdditionalUnmodified(final StoredMatrixTransformations storedMatrixTransformations,
                                              final BlockState state, final Direction facing,
                                              final int light) {
        final boolean airLeft = IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_LEFT);
        final boolean airRight = IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_RIGHT);
        final boolean persistent =
                IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT) != BlockPSDTop.EnumPersistent.NONE;
        if (!airLeft && !airRight || persistent) {
            return;
        }
        MainRenderer.scheduleRender(new Identifier("mtr", "textures/block/psd_top.png"), false,
                QueuedRenderLayer.EXTERIOR, (graphicsHolder, offset) -> {
                    storedMatrixTransformations.transform(graphicsHolder, offset);
                    if (airLeft) {
                        IDrawing.drawTexture(graphicsHolder, -0.125F, 0, 0.5F, 0.5F, 0, -0.125F, 0.5F, 1,
                                -0.125F, -0.125F, 1, 0.5F, 0, 0, 1, 1, facing, -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F - END_FRONT_OFFSET, 0.0625F,
                                -0.5F - END_FRONT_OFFSET, -0.25F - END_FRONT_OFFSET, 0.0625F,
                                0.25F - END_FRONT_OFFSET, -0.25F - END_FRONT_OFFSET, 1,
                                0.25F - END_FRONT_OFFSET, 0.5F - END_FRONT_OFFSET, 1,
                                -0.5F - END_FRONT_OFFSET, 0, 0, 1, 0.9375F, facing.getOpposite(), -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F - BOTTOM_END_DIAGONAL_OFFSET,
                                BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET,
                                -0.25F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET,
                                0.25F - BOTTOM_END_DIAGONAL_OFFSET, -0.25F - END_FRONT_OFFSET, 0.0625F,
                                0.25F - END_FRONT_OFFSET, 0.5F - END_FRONT_OFFSET, 0.0625F,
                                -0.5F - END_FRONT_OFFSET, 0, 0.9375F, 1, 0.96875F, facing.getOpposite(), -1,
                                light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F, 0, -0.5F, -0.25F, 0, 0.25F,
                                -0.25F - BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET,
                                0.25F - BOTTOM_END_DIAGONAL_OFFSET, 0.5F - BOTTOM_END_DIAGONAL_OFFSET,
                                BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, 0, 0.96875F, 1, 1,
                                facing.getOpposite(), -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F, IGui.SMALL_OFFSET, -0.125F, -0.125F,
                                IGui.SMALL_OFFSET, 0.5F, -0.125F, IGui.SMALL_OFFSET, 0.125F, 0.5F,
                                IGui.SMALL_OFFSET, -0.5F, 0.125F, 0.125F, 0.1875F, 0.1875F, facing, -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F, 1 - IGui.SMALL_OFFSET, -0.5F, -0.125F,
                                1 - IGui.SMALL_OFFSET, 0.125F, -0.125F, 1 - IGui.SMALL_OFFSET, 0.5F, 0.5F,
                                1 - IGui.SMALL_OFFSET, -0.125F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP,
                                -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F - END_FRONT_OFFSET, 1 - IGui.SMALL_OFFSET,
                                -0.5F - END_FRONT_OFFSET, -0.125F - ROOT_TWO_SCALED, 1 - IGui.SMALL_OFFSET,
                                0.125F, -0.125F, 1 - IGui.SMALL_OFFSET, 0.125F, 0.5F, 1 - IGui.SMALL_OFFSET,
                                -0.5F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP, -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F, 0.0625F, -0.5F, 0.5F - END_FRONT_OFFSET,
                                0.0625F, -0.5F - END_FRONT_OFFSET, 0.5F - END_FRONT_OFFSET, 1,
                                -0.5F - END_FRONT_OFFSET, 0.5F, 1, -0.5F, 0.9375F, 0, 1, 0.9375F, facing, -1,
                                light);
                        IDrawing.drawTexture(graphicsHolder, 0.5F, 0, -0.5F, 0.5F - BOTTOM_END_DIAGONAL_OFFSET,
                                BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET,
                                0.5F - END_FRONT_OFFSET, 0.0625F, -0.5F - END_FRONT_OFFSET, 0.5F, 0.0625F,
                                -0.5F, 0.9375F, 0.9375F, 1, 1, facing, -1, light);
                    }
                    if (airRight) {
                        IDrawing.drawTexture(graphicsHolder, -0.5F, 0, -0.125F, 0.125F, 0, 0.5F, 0.125F, 1,
                                0.5F, -0.5F, 1, -0.125F, 0, 0, 1, 1, facing, -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.25F + END_FRONT_OFFSET, 0.0625F,
                                0.25F - END_FRONT_OFFSET, -0.5F + END_FRONT_OFFSET, 0.0625F,
                                -0.5F - END_FRONT_OFFSET, -0.5F + END_FRONT_OFFSET, 1,
                                -0.5F - END_FRONT_OFFSET, 0.25F + END_FRONT_OFFSET, 1,
                                0.25F - END_FRONT_OFFSET, 0, 0, 1, 0.9375F, facing.getOpposite(), -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.25F + BOTTOM_END_DIAGONAL_OFFSET,
                                BOTTOM_DIAGONAL_OFFSET, 0.25F - BOTTOM_END_DIAGONAL_OFFSET,
                                -0.5F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET,
                                -0.5F - BOTTOM_END_DIAGONAL_OFFSET, -0.5F + END_FRONT_OFFSET, 0.0625F,
                                -0.5F - END_FRONT_OFFSET, 0.25F + END_FRONT_OFFSET, 0.0625F,
                                0.25F - END_FRONT_OFFSET, 0, 0.9375F, 1, 0.96875F, facing.getOpposite(), -1,
                                light);
                        IDrawing.drawTexture(graphicsHolder, 0.25F, 0, 0.25F, -0.5F, 0, -0.5F,
                                -0.5F + BOTTOM_END_DIAGONAL_OFFSET, BOTTOM_DIAGONAL_OFFSET,
                                -0.5F - BOTTOM_END_DIAGONAL_OFFSET, 0.25F + BOTTOM_END_DIAGONAL_OFFSET,
                                BOTTOM_DIAGONAL_OFFSET, 0.25F - BOTTOM_END_DIAGONAL_OFFSET, 0, 0.96875F, 1, 1,
                                facing.getOpposite(), -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.125F, IGui.SMALL_OFFSET, 0.5F, -0.5F,
                                IGui.SMALL_OFFSET, -0.125F, -0.5F, IGui.SMALL_OFFSET, -0.5F, 0.125F,
                                IGui.SMALL_OFFSET, 0.125F, 0.125F, 0.125F, 0.1875F, 0.1875F, facing, -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.125F, 1 - IGui.SMALL_OFFSET, 0.125F, -0.5F,
                                1 - IGui.SMALL_OFFSET, -0.5F, -0.5F, 1 - IGui.SMALL_OFFSET, -0.125F, 0.125F,
                                1 - IGui.SMALL_OFFSET, 0.5F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP,
                                -1, light);
                        IDrawing.drawTexture(graphicsHolder, 0.125F + ROOT_TWO_SCALED, 1 - IGui.SMALL_OFFSET,
                                0.125F, -0.5F + END_FRONT_OFFSET, 1 - IGui.SMALL_OFFSET,
                                -0.5F - END_FRONT_OFFSET, -0.5F, 1 - IGui.SMALL_OFFSET, -0.5F, 0.125F,
                                1 - IGui.SMALL_OFFSET, 0.125F, 0.125F, 0.125F, 0.1875F, 0.1875F, Direction.UP,
                                -1, light);
                        IDrawing.drawTexture(graphicsHolder, -0.5F + END_FRONT_OFFSET, 0.0625F,
                                -0.5F - END_FRONT_OFFSET, -0.5F, 0.0625F, -0.5F, -0.5F, 1, -0.5F,
                                -0.5F + END_FRONT_OFFSET, 1, -0.5F - END_FRONT_OFFSET, 0, 0, 0.0625F,
                                0.9375F, facing, -1, light);
                        IDrawing.drawTexture(graphicsHolder, -0.5F + BOTTOM_END_DIAGONAL_OFFSET,
                                BOTTOM_DIAGONAL_OFFSET, -0.5F - BOTTOM_END_DIAGONAL_OFFSET, -0.5F, 0, -0.5F,
                                -0.5F, 0.0625F, -0.5F, -0.5F + END_FRONT_OFFSET, 0.0625F,
                                -0.5F - END_FRONT_OFFSET, 0, 0.9375F, 0.0625F, 1, facing, -1, light);
                    }
                    graphicsHolder.pop();
                });
    }

    @Override
    protected float getAdditionalOffset(final BlockState state) {
        return IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT) == BlockPSDTop.EnumPersistent.NONE
                ? 0 : BlockPSDTop.PERSISTENT_OFFSET_SMALL;
    }

    private void renderMtrAdditional(final StoredMatrixTransformations stored, final long platformId,
                                     final BlockState state, final int leftBlocks, final int rightBlocks,
                                     final Direction facing, final int color, final int light) {
        final boolean isNotPersistent =
                IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT) == BlockPSDTop.EnumPersistent.NONE;
        final boolean airLeft = isNotPersistent && IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_LEFT);
        final boolean airRight = isNotPersistent && IBlock.getStatePropertySafe(state, BlockPSDTop.AIR_RIGHT);
        MainRenderer.scheduleRender(DynamicTextureCache.instance.getColorStrip(platformId).identifier,
                false, QueuedRenderLayer.EXTERIOR, (graphicsHolder, offset) -> {
                    stored.transform(graphicsHolder, offset);
                    IDrawing.drawTexture(graphicsHolder, airLeft ? 0.625F : 0, COLOR_STRIP_START, 0,
                            airRight ? 0.375F : 1, COLOR_STRIP_END, 0, facing, color, light);
                    if (airLeft) {
                        IDrawing.drawTexture(graphicsHolder, END_FRONT_OFFSET, COLOR_STRIP_START,
                                -0.625F - END_FRONT_OFFSET, 0.75F + END_FRONT_OFFSET, COLOR_STRIP_END,
                                0.125F - END_FRONT_OFFSET, facing, -1, light);
                    }
                    if (airRight) {
                        IDrawing.drawTexture(graphicsHolder, 0.25F - END_FRONT_OFFSET, COLOR_STRIP_START,
                                0.125F - END_FRONT_OFFSET, 1 - END_FRONT_OFFSET, COLOR_STRIP_END,
                                -0.625F - END_FRONT_OFFSET, facing, -1, light);
                    }
                    graphicsHolder.pop();
                });
    }

    private void renderStationNamePanel(final StoredMatrixTransformations stored, final long platformId,
                                        final BlockState state, final int leftBlocks, final int rightBlocks,
                                        final Direction facing, final int color, final int light) {
        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        final Station station = Mtr4Client.stationOfPlatform(platformId);
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0F;
        final float height = 1.0F - this.topPadding - this.bottomPadding;
        if (station != null && width > 0.0F && height > 0.0F) {
            final Identifier texture = DynamicTextureCache.instance
                    .getStationName(station.getName(), width / height).identifier;
            if (texture != null) {
                drawPanel(stored, texture, leftBlocks, rightBlocks, facing, ARGB_BLACK, light, width);
            }
        }
        renderMtrAdditional(stored, platformId, state, leftBlocks, rightBlocks, facing, color, light);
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

    private void renderOwnPanel(final StoredMatrixTransformations stored, final long platformId,
                                final BlockState state, final SegmentPlanner.Segment segment,
                                final boolean shenzhen, final int leftBlocks, final int rightBlocks,
                                final Direction facing, final int color, final int light) {
        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0F;
        final float height = 1.0F - this.topPadding - this.bottomPadding;
        if (segment == null || !(width > 0.0F) || !(height > 0.0F)) {
            renderMtrAdditional(stored, platformId, state, leftBlocks, rightBlocks, facing, color, light);
            return;
        }
        final float aspect = width / height;
        final int arrowDirection = XiamenRouteScope.arrowOf(state);

        final net.minecraft.util.Identifier texture;
        switch (segment) {
            case ROUTE:
                texture = ShenzhenRouteCache.routeMap(platformId, arrowDirection, aspect, true);
                break;
            case DIRECTION:
                texture = shenzhen
                        ? ShenzhenRouteCache.directionArrow(platformId, arrowDirection, aspect, true)
                        : ShenzhenRouteCache.xiamenDirectionArrow(platformId, arrowDirection, aspect, true);
                break;
            case STATION:
            default:
                texture = ShenzhenRouteCache.stationPanel(platformId, arrowDirection, aspect, true);
                break;
        }
        if (texture != null) {
            drawPanel(stored, new Identifier(texture), leftBlocks, rightBlocks, facing, color, light, width);
        }
        renderMtrAdditional(stored, platformId, state, leftBlocks, rightBlocks, facing, color, light);
    }

    private static boolean leftward(final int arrowDirection) {
        return (arrowDirection & 1) != 0 && (arrowDirection & 2) == 0;
    }
}
