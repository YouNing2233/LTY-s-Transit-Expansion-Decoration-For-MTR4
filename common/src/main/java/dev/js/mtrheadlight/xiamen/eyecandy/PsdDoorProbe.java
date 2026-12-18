
package dev.js.mtrheadlight.xiamen.eyecandy;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class PsdDoorProbe {

    private static final String[] OPEN_PROPERTIES = {"open", "door_open", "is_open", "opened"};

    private PsdDoorProbe() {
    }

    public static final class Scan {

        public static final Scan NONE = new Scan(false, false, false);

        public final boolean anyDoor;

        public final boolean open;

        public final boolean closing;

        private Scan(final boolean anyDoor, final boolean open, final boolean closing) {
            this.anyDoor = anyDoor;
            this.open = open;
            this.closing = closing;
        }
    }

    public static final class Tracker {

        private final Map<BlockPos, Integer> previous = new HashMap<>(8);

        private final Map<BlockPos, Integer> current = new HashMap<>(8);

        public Scan scan(final World world, final BlockPos center) {
            if (world == null || center == null) {
                return Scan.NONE;
            }
            this.current.clear();
            boolean open = false;
            boolean closing = false;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        final BlockPos pos = center.add(dx, dy, dz);

                        if (!world.isChunkLoaded(pos)) {
                            continue;
                        }
                        final BlockState state = world.getBlockState(pos);
                        if (state.isAir()) {
                            continue;
                        }
                        final Integer value = openValueOf(world, pos, state);
                        if (value == null) {
                            continue;
                        }
                        final int now = value.intValue();
                        this.current.put(pos, Integer.valueOf(now));
                        if (now > 0) {
                            open = true;
                        }
                        final Integer before = this.previous.get(pos);
                        if (before != null && now < before.intValue()) {

                            closing = true;
                        }
                    }
                }
            }
            this.previous.clear();
            this.previous.putAll(this.current);
            if (this.current.isEmpty()) {
                return Scan.NONE;
            }
            return new Scan(true, open, closing);
        }
    }

    private static Integer openValueOf(final World world, final BlockPos pos,
                                       final BlockState state) {
        final Integer fromProperties = openFromProperties(state);
        if (fromProperties != null) {
            return fromProperties;
        }

        if (state.getBlock() instanceof BlockPSDAPGDoorBase) {
            final BlockEntity entity = world.getBlockEntity(pos);
            if (entity instanceof TileEntityPSDAPGDoorBase door) {
                return Integer.valueOf(door.getOpenValue());
            }
            return Integer.valueOf(0);
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Integer openFromProperties(final BlockState state) {
        for (final Property<?> property : state.getProperties()) {
            final String name = property.getName().toLowerCase(Locale.ROOT);
            boolean matches = false;
            for (final String candidate : OPEN_PROPERTIES) {
                if (candidate.equals(name)) {
                    matches = true;
                    break;
                }
            }
            if (!matches) {
                continue;
            }
            final Comparable<?> value = state.get((Property) property);
            if (value instanceof Boolean bool) {
                return Integer.valueOf(bool.booleanValue() ? 1 : 0);
            }
            if (value instanceof Integer number) {
                return Integer.valueOf(Math.max(0, number.intValue()));
            }
            if (value instanceof Enum<?> constant) {
                final String constantName = constant.name().toLowerCase(Locale.ROOT);
                final boolean closed = constantName.equals("closed") || constantName.equals("false")
                        || constantName.equals("none");
                return Integer.valueOf(closed ? 0 : 1);
            }
        }
        return null;
    }
}
