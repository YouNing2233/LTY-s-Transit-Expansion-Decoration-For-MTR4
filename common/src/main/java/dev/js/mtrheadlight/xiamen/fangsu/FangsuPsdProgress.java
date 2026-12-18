
package dev.js.mtrheadlight.xiamen.fangsu;

final class FangsuPsdProgress {

    static final float MOVE_TICKS = 7.0F;

    private double progress;

    private double lastSample = Double.NaN;

    private long origin = Long.MIN_VALUE;

    float update(final float target, final long ticks, final float tickDelta) {
        if (this.origin == Long.MIN_VALUE) {
            this.origin = ticks;
        }
        final double now = (double) (ticks - this.origin) + (double) tickDelta;
        final float clamped = Math.max(0.0F, Math.min(1.0F, target));
        if (Double.isNaN(this.lastSample)) {

            this.lastSample = now;
            this.progress = clamped;
            return (float) this.progress;
        }

        final double dt = Math.max(0.0D, Math.min(4.0D, now - this.lastSample));
        this.lastSample = now;
        final double step = dt / MOVE_TICKS;
        final double delta = (double) clamped - this.progress;
        if (Math.abs(delta) <= step) {
            this.progress = clamped;
        } else {
            this.progress += Math.signum(delta) * step;
        }
        return (float) this.progress;
    }
}
