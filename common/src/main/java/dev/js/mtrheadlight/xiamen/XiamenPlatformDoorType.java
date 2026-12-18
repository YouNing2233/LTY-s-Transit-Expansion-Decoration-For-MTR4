
package dev.js.mtrheadlight.xiamen;

import mtr.block.BlockPlatform;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.IBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

public final class XiamenPlatformDoorType {

    private static final String PSD = "psd";

    private XiamenPlatformDoorType() {
    }

    public static boolean isFullHeightFamily(Block above) {
        return above instanceof XiamenPsdBlocks.Door
                || above instanceof XiamenPsdBlocks.Glass
                || above instanceof XiamenPsdBlocks.GlassEnd;
    }

    public static BlockState actualState(BlockView world, BlockPos pos, BlockState state) {
        final BlockPos abovePos = pos.up();
        final BlockState above = world.getBlockState(abovePos);

        Direction facing = IBlock.getStatePropertySafe(above, Properties.HORIZONTAL_FACING);

        final boolean isDoor = above.getBlock() instanceof BlockPSDAPGDoorBase;
        final BlockState counterClockwise = world.getBlockState(abovePos.offset(facing.rotateYCounterclockwise()));
        final BlockState clockwise = world.getBlockState(abovePos.offset(facing.rotateYClockwise()));
        final boolean isDoorCounterClockwise = counterClockwise.getBlock() instanceof BlockPSDAPGDoorBase;
        final boolean isDoorClockwise = clockwise.getBlock() instanceof BlockPSDAPGDoorBase;

        final int side;
        if (isDoor && isDoorClockwise) {
            side = 2;
        } else if (isDoor && isDoorCounterClockwise) {
            side = 3;
        } else if (isDoorClockwise) {
            side = 1;
            facing = IBlock.getStatePropertySafe(clockwise, Properties.HORIZONTAL_FACING);
        } else if (isDoorCounterClockwise) {
            side = 4;
            facing = IBlock.getStatePropertySafe(counterClockwise, Properties.HORIZONTAL_FACING);
        } else {
            side = 0;
        }

        return withDoorType(state, PSD)
                .with(Properties.HORIZONTAL_FACING, facing)
                .with(BlockPlatform.SIDE, side);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState withDoorType(BlockState state, String name) {
        final Property property = BlockPlatform.DOOR_TYPE;
        for (final Object candidate : (Iterable<?>) property.getValues()) {
            if (candidate instanceof Enum && name.equalsIgnoreCase(((Enum<?>) candidate).name())) {
                return state.with(property, (Comparable) candidate);
            }
        }

        return state;
    }
}
