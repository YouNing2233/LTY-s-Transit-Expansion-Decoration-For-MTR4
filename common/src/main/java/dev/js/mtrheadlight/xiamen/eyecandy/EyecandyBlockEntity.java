
package dev.js.mtrheadlight.xiamen.eyecandy;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class EyecandyBlockEntity extends BlockEntity {

    public static final int BLINK_PHASE_TICKS = 12;

    public static final int BLINK_FLASHES = 3;

    public static final int BLINK_TOTAL_TICKS = BLINK_PHASE_TICKS * 2 * BLINK_FLASHES;

    static final int SCAN_INTERVAL_TICKS = 1;

    private boolean doorOpen;

    private boolean initialised;

    private boolean blinking;

    private long blinkStart;

    private int scanCountdown;

    private final PsdDoorProbe.Tracker doorTracker = new PsdDoorProbe.Tracker();

    private boolean lit;

    public EyecandyBlockEntity(final BlockPos pos, final BlockState state) {
        super(EyecandyBlocks.entityType(), pos, state == null ? Blocks.AIR.getDefaultState() : state);
    }

    public static void tick(final World world, final BlockPos pos, final BlockState state,
                            final EyecandyBlockEntity entity) {
        entity.tick(world, pos);
    }

    public static boolean blinkLit(final long elapsed) {
        return (elapsed / BLINK_PHASE_TICKS) % 2L == 0L;
    }

    private void tick(final World world, final BlockPos pos) {
        final long now = world.getTime();

        if (this.blinking) {
            final long elapsed = now - this.blinkStart;
            if (elapsed >= BLINK_TOTAL_TICKS) {
                this.blinking = false;
                this.lit = this.doorOpen;
            } else {
                this.lit = blinkLit(elapsed);
            }
        } else {
            this.lit = this.initialised && this.doorOpen;
        }

        if (--this.scanCountdown > 0) {
            return;
        }
        this.scanCountdown = SCAN_INTERVAL_TICKS;

        final PsdDoorProbe.Scan scan = this.doorTracker.scan(world, pos);
        if (!scan.anyDoor) {

            return;
        }

        final boolean target = scan.open && !scan.closing;
        if (!this.initialised) {

            this.initialised = true;
            this.doorOpen = target;
            this.lit = target;
            return;
        }
        if (target == this.doorOpen) {
            return;
        }

        this.doorOpen = target;
        startBlink(now);
    }

    private void startBlink(final long now) {
        this.blinking = true;
        this.blinkStart = now;
        this.lit = true;
    }

    public boolean isLit() {
        return this.lit;
    }

    public boolean isDoorOpen() {
        return this.doorOpen;
    }

    public boolean isBlinking() {
        return this.blinking;
    }
}
