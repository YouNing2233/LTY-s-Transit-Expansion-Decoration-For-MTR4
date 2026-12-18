
package dev.js.mtrheadlight.xiamen.pids;

public final class PsdLcdLayout {

    private PsdLcdLayout() {
    }

    public static final float PX_PER_BLOCK = 520.0F;

    public enum Face {
        NORTH(0, -1),
        EAST(1, 0),
        SOUTH(0, 1),
        WEST(-1, 0);

        public final int dx;

        public final int dz;

        Face(final int dx, final int dz) {
            this.dx = dx;
            this.dz = dz;
        }

        public Face opposite() {
            return switch (this) {
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case EAST -> WEST;
                case WEST -> EAST;
            };
        }

        public Face right() {
            return switch (this) {
                case NORTH -> WEST;
                case WEST -> SOUTH;
                case SOUTH -> EAST;
                case EAST -> NORTH;
            };
        }

        public int blockstateY() {
            return switch (this) {
                case NORTH -> 0;
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
            };
        }

        public boolean negativeAxis() {
            return this.dx < 0 || this.dz < 0;
        }
    }

    public static final float PANEL_Z0_PX = 10.0F;

    public static final float PANEL_Z1_PX = 16.0F;

    public static final float BOARD_THICKNESS_PX = 6.0F;

    public static final float SCREEN_RECESS_PX = 0.2F;

    public static final float SCREEN_FACE_Z_PX = PANEL_Z0_PX + SCREEN_RECESS_PX;

    public static final float FACE_GAP_PX = 0.016F;

    public static final float WINDOW_Y0_PX = 1.5F;

    public static final float WINDOW_Y1_PX = 8.5F;

    public static final float CUT_WINDOW_Y0_PX = 9.0F;

    public static final float CUT_WINDOW_Y1_PX = 16.0F;

    public static final float WINDOW_X0_PX = 0.0F;
    public static final float WINDOW_X1_PX = 16.0F;

    public static float[] windowBandPx(final boolean cut) {
        return cut
                ? new float[]{CUT_WINDOW_Y0_PX, CUT_WINDOW_Y1_PX}
                : new float[]{WINDOW_Y0_PX, WINDOW_Y1_PX};
    }

    public static float[] windowBandBlocks(final boolean cut) {
        final float[] px = windowBandPx(cut);
        return new float[]{px[0] / 16.0F, px[1] / 16.0F};
    }

    public static final float WINDOW_ASPECT = (WINDOW_X1_PX - WINDOW_X0_PX) / (WINDOW_Y1_PX - WINDOW_Y0_PX);

    public static final float HEIGHT_BLOCKS = (WINDOW_Y1_PX - WINDOW_Y0_PX) / 16.0F;

    public static final float HEIGHT_PX = PX_PER_BLOCK * HEIGHT_BLOCKS;

    public static final float WINDOW_Y0_BLOCKS = WINDOW_Y0_PX / 16.0F;
    public static final float WINDOW_Y1_BLOCKS = WINDOW_Y1_PX / 16.0F;

    public static final float CUT_WINDOW_Y0_BLOCKS = CUT_WINDOW_Y0_PX / 16.0F;
    public static final float CUT_WINDOW_Y1_BLOCKS = CUT_WINDOW_Y1_PX / 16.0F;

    public static final float WINDOW_DEPTH_BLOCKS = (SCREEN_FACE_Z_PX - FACE_GAP_PX) / 16.0F;

    public static final float CENTER_Y_BLOCKS = ((WINDOW_Y0_PX + WINDOW_Y1_PX) * 0.5F) / 16.0F;

    public static final float STRIP_Y0_PX = 1.0F;

    public static final float STRIP_Y1_PX = 1.5F;

    public static final float CUT_STRIP_Y0_PX = 8.5F;

    public static final float CUT_STRIP_Y1_PX = 9.0F;

    public static final float STRIP_HEIGHT_PX = STRIP_Y1_PX - STRIP_Y0_PX;

    public static final float STRIP_DEPTH_BLOCKS = (PANEL_Z0_PX - FACE_GAP_PX) / 16.0F;

    public static float[] stripBandPx(final boolean cut) {
        return cut
                ? new float[]{CUT_STRIP_Y0_PX, CUT_STRIP_Y1_PX}
                : new float[]{STRIP_Y0_PX, STRIP_Y1_PX};
    }

    public static float[] stripBandBlocks(final boolean cut) {
        final float[] px = stripBandPx(cut);
        return new float[]{px[0] / 16.0F, px[1] / 16.0F};
    }

    public static float[][] stripQuad(final Face facing, final float startPx, final float endPx,
                                      final boolean cut) {
        final float[] band = stripBandPx(cut);
        return planeQuad(facing, startPx, endPx, band[0], band[1], STRIP_DEPTH_BLOCKS);
    }

    public static float[][] stripQuad(final Face facing, final float startPx, final float endPx,
                                      final boolean cut, final float v0, final float v1) {
        final float[] band = stripBandPx(cut);
        final float h = band[1] - band[0];
        return planeQuad(facing, startPx, endPx, band[0] + h * Math.min(v0, v1),
                band[0] + h * Math.max(v0, v1), STRIP_DEPTH_BLOCKS);
    }

    public static final float BITMAP_SCALE = 1.0F;

    public static float widthPx(final int segments) {
        return Math.max(1, segments) * PX_PER_BLOCK;
    }

    public static int bitmapWidth(final int segments) {
        return Math.max(1, Math.round(widthPx(segments) * BITMAP_SCALE));
    }

    public static int bitmapWidthFor(final float spanPx) {
        return Math.max(1, Math.round(Math.max(1.0F, spanPx) / 16.0F * PX_PER_BLOCK * BITMAP_SCALE));
    }

    public static int bitmapHeight(final boolean cut) {
        final float[] band = windowBandPx(cut);
        final float blocks = (band[1] - band[0]) / 16.0F;
        return Math.max(1, Math.round(blocks * PX_PER_BLOCK * BITMAP_SCALE));
    }

    public static int bitmapHeight() {
        return bitmapHeight(false);
    }

    public static float[][] windowQuad(final Face facing, final int segments) {
        return windowQuad(facing, 0, segments, false);
    }

    public static float[][] windowQuad(final Face facing, final float startPx, final float endPx) {
        return windowQuad(facing, startPx, endPx, false);
    }

    public static float[][] windowQuad(final Face facing, final int segments, final boolean cut) {
        return windowQuad(facing, 0, segments, cut);
    }

    public static float[][] windowQuad(final Face facing, final float startPx, final float endPx,
                                       final boolean cut) {
        final float[] band = windowBandPx(cut);
        return planeQuad(facing, startPx, endPx, band[0], band[1],
                (SCREEN_FACE_Z_PX - FACE_GAP_PX) / 16.0F);
    }

    public static float[] screenNormal(final Face facing) {
        final Face f = facing == null ? Face.NORTH : facing;
        return new float[]{f.dx, 0.0F, f.dz};
    }

    public static float[][] bandQuad(final Face facing, final float totalPx,
                                     final float fx0, final float fx1,
                                     final float fy0, final float fy1,
                                     final boolean cut, final float liftPx) {
        final float[] band = windowBandPx(cut);
        final float startPx = Math.min(fx0, fx1) * totalPx;
        final float endPx = Math.max(fx0, fx1) * totalPx;
        final float span = band[1] - band[0];
        final float top = band[1] - Math.min(fy0, fy1) * span;
        final float bottom = band[1] - Math.max(fy0, fy1) * span;
        return planeQuad(facing, startPx, endPx, bottom, top,
                (SCREEN_FACE_Z_PX - FACE_GAP_PX - liftPx) / 16.0F);
    }

    public static float[][] adQuad(final Face facing, final float totalPx, final float fx0,
                                   final boolean cut) {
        final float left = Math.max(0.0F, Math.min(1.0F, fx0));
        return bandQuad(facing, totalPx, left, 1.0F, 0.0F, 1.0F, cut, 0.0F);
    }

    private static float[][] planeQuad(final Face facing, final float startPx, final float endPx,
                                       final float y0Px, final float y1Px, final float zBlocks) {
        final Face f = facing == null ? Face.NORTH : facing;
        final Face right = f.right();
        final float from = Math.min(startPx, endPx) / 16.0F;
        final float to = Math.max(startPx, endPx) / 16.0F;
        final float y0 = Math.min(y0Px, y1Px) / 16.0F;
        final float y1 = Math.max(y0Px, y1Px) / 16.0F;

        final float plane = f.negativeAxis() ? zBlocks : 1.0F - zBlocks;

        final float startX = 0.5F - right.dx * 0.5F;
        final float startZ = 0.5F - right.dz * 0.5F;

        if (right.dx != 0) {

            final float x0 = startX + right.dx * from;
            final float x1 = startX + right.dx * to;
            return new float[][]{
                    {x0, y1, plane},
                    {x0, y0, plane},
                    {x1, y0, plane},
                    {x1, y1, plane}
            };
        }

        final float z0 = startZ + right.dz * from;
        final float z1 = startZ + right.dz * to;
        return new float[][]{
                {plane, y1, z0},
                {plane, y0, z0},
                {plane, y0, z1},
                {plane, y1, z1}
        };
    }
}
