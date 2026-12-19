package dev.js.mtrheadlight.xiamen;

import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.block.PlatformHelper;

public final class XiamenPlatformDoorType {

    private static final String PSD = "psd";

    private XiamenPlatformDoorType() {
    }

    public static boolean isFullHeightFamily(final Block above) {
        return above != null && (above.data instanceof XiamenPsdBlocks.Door
                || above.data instanceof XiamenPsdBlocks.Glass
                || above.data instanceof XiamenPsdBlocks.GlassEnd);
    }

    public static BlockState actualState(final BlockView world, final BlockPos pos, final BlockState state) {
        final BlockPos abovePos = pos.up();
        final BlockState above = world.getBlockState(abovePos);

        Direction facing = IBlock.getStatePropertySafe(above, DirectionHelper.FACING);

        final boolean isDoor = above.getBlock().data instanceof BlockPSDAPGDoorBase;
        final BlockState counterClockwise = world.getBlockState(abovePos.offset(facing.rotateYCounterclockwise()));
        final BlockState clockwise = world.getBlockState(abovePos.offset(facing.rotateYClockwise()));
        final boolean isDoorCounterClockwise = counterClockwise.getBlock().data instanceof BlockPSDAPGDoorBase;
        final boolean isDoorClockwise = clockwise.getBlock().data instanceof BlockPSDAPGDoorBase;

        final int side;
        if (isDoor && isDoorClockwise) {
            side = 2;
        } else if (isDoor && isDoorCounterClockwise) {
            side = 3;
        } else if (isDoorClockwise) {
            side = 1;
            facing = IBlock.getStatePropertySafe(clockwise, DirectionHelper.FACING);
        } else if (isDoorCounterClockwise) {
            side = 4;
            facing = IBlock.getStatePropertySafe(counterClockwise, DirectionHelper.FACING);
        } else {
            side = 0;
        }

        return withDoorType(state, PSD)
                .with(new Property<>(DirectionHelper.FACING.data), facing.data)
                .with(new Property<>(PlatformHelper.SIDE.data), Integer.valueOf(side));
    }

    private static BlockState withDoorType(final BlockState state, final String name) {
        for (final PlatformHelper.EnumDoorType candidate : PlatformHelper.EnumDoorType.values()) {
            if (name.equalsIgnoreCase(candidate.name())) {
                return state.with(new Property<>(PlatformHelper.DOOR_TYPE.data), candidate);
            }
        }
        return state;
    }
}
