
package dev.js.mtrheadlight.xiamen;

import dev.js.mtrheadlight.xiamen.sz.ShenzhenRouteCache;
import mtr.block.BlockPSDAPGGlassEndBase;
import mtr.block.BlockPSDTop;
import mtr.block.IBlock;
import mtr.client.IDrawing;
import mtr.render.RenderPSDTop;
import mtr.render.RenderRouteBase;
import mtr.render.RenderTrains;
import mtr.render.StoredMatrixTransformations;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

public class XiamenPsdTopRenderer extends RenderPSDTop {

    private static final ThreadLocal<SegmentPlanner.Segment> SZ_SEGMENT = new ThreadLocal<>();

    private static final ThreadLocal<SegmentPlanner.Segment> XM_DIRECTION = new ThreadLocal<>();

    public XiamenPsdTopRenderer(final BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }

    private static boolean isShenzhen(final BlockState state) {
        return state != null && "shenzhen".equals(XiamenObjects.lineOf(state.getBlock()).brand);
    }

    private static SegmentPlanner.Segment segmentOf(final BlockView world, final BlockPos pos,
                                                    final BlockState state) {

        final BlockPSDTop.EnumPersistent persistent =
                IBlock.getStatePropertySafe(state, BlockPSDTop.PERSISTENT);
        if (persistent == BlockPSDTop.EnumPersistent.NONE
                && world.getBlockState(pos.down()).getBlock() instanceof BlockPSDAPGGlassEndBase) {
            return null;
        }

        final Direction facing = IBlock.getStatePropertySafe(state, Properties.HORIZONTAL_FACING);
        final boolean runAlongX = facing.getAxis() == Direction.Axis.Z;
        return SegmentPlanner.forTop(pos.getX(), pos.getZ(), runAlongX, isAboveDoor(world, pos));
    }

    private static boolean isAboveDoor(final BlockView world, final BlockPos pos) {
        BlockPos cursor = pos;
        for (int i = 0; i < 3; i++) {
            cursor = cursor.down();
            final BlockState below = world.getBlockState(cursor);
            final net.minecraft.block.Block block = below.getBlock();
            if (block instanceof mtr.block.BlockPSDAPGDoorBase) {

                return true;
            }

            if (!(block instanceof mtr.block.BlockPSDAPGBase) && !below.isAir()) {
                return false;
            }
        }
        return false;
    }

    private static RenderRouteBase.RenderType mtrType(final SegmentPlanner.Segment segment) {
        if (segment == null) {
            return RenderRouteBase.RenderType.NONE;
        }
        switch (segment) {
            case STATION:
                return RenderRouteBase.RenderType.STATION_NAME;
            case ROUTE:
            default:
                return RenderRouteBase.RenderType.ROUTE;
        }
    }

    @Override
    protected RenderRouteBase.RenderType getRenderType(final BlockView world, final BlockPos pos,
                                                       final BlockState state) {
        final SegmentPlanner.Segment segment = segmentOf(world, pos, state);

        if (isShenzhen(state)) {
            XM_DIRECTION.remove();
            SZ_SEGMENT.set(segment);
            return RenderRouteBase.RenderType.NONE;
        }

        if (segment == SegmentPlanner.Segment.DIRECTION) {
            XM_DIRECTION.set(segment);
            return RenderRouteBase.RenderType.NONE;
        }
        XM_DIRECTION.remove();
        XiamenRouteScope.push(true);
        XiamenRouteScope.brand(XiamenObjects.lineOf(state.getBlock()).brand);
        XiamenRouteScope.kind("top");

        XiamenRouteScope.arrow(XiamenRouteScope.arrowOf(state));

        return mtrType(segment);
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

        if (IBlock.getStatePropertySafe(state, SIDE_EXTENDED) == IBlock.EnumSide.SINGLE) {
            return;
        }
        final float width = (float) (leftBlocks + rightBlocks + 1) - this.sidePadding * 2.0f;
        final float height = 1.0f - this.topPadding - this.bottomPadding;
        if (segment == null || !(width > 0.0f) || !(height > 0.0f)) {

            super.renderAdditional(stored, platformId, state, leftBlocks, rightBlocks, facing, color, light);
            return;
        }
        final float aspect = width / height;

        final int arrowDirection = XiamenRouteScope.arrowOf(state);

        final Identifier texture;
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

        super.renderAdditional(stored, platformId, state, leftBlocks, rightBlocks, facing, color, light);
    }

    private static boolean leftward(final int arrowDirection) {
        return (arrowDirection & 1) != 0 && (arrowDirection & 2) == 0;
    }
}
