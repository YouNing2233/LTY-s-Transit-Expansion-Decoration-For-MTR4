
package dev.js.mtrheadlight.xiamen;

import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.mtr.mod.block.IBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

public class PsdAPGItem extends BlockItem {

    public enum Kind {

        DOOR("psd_apg_door", true, true),

        GLASS("psd_apg_glass", false, true),

        END("psd_apg_glass_end", false, true),

        APG_DOOR("apg_door", true, false),

        APG_GLASS("apg_glass", false, false),

        APG_END("apg_glass_end", false, false);

        private final String name;
        private final boolean door;
        private final boolean topPanel;

        Kind(String name, boolean door, boolean topPanel) {
            this.name = name;
            this.door = door;
            this.topPanel = topPanel;
        }

        public String translationKey() {
            return "tooltip.mtrlte." + this.name;
        }
    }

    private final Kind kind;

    public PsdAPGItem(Block block, Kind kind, Settings settings) {
        super(block, settings);
        this.kind = kind;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        int horizontalBlocks = this.kind.door ? 2 : 1;

        int checkHeight = this.kind.topPanel ? 3 : 2;
        Block baseBlock = this.getBlock();
        if (blocksNotReplaceable(context, horizontalBlocks, checkHeight, baseBlock)) {
            return ActionResult.FAIL;
        }
        World world = context.getWorld();
        Direction playerFacing = context.getHorizontalPlayerFacing();
        BlockPos pos = context.getBlockPos().offset(context.getSide());

        for (int x = 0; x < horizontalBlocks; x++) {
            BlockPos newPos = pos.offset(playerFacing.rotateYClockwise(), x);
            for (int y = 0; y < 2; y++) {
                BlockState state = baseBlock.getDefaultState()
                        .with(Properties.HORIZONTAL_FACING, playerFacing)
                        .with(IBlock.HALF.data, y == 1 ? IBlock.DoubleBlockHalf.UPPER : IBlock.DoubleBlockHalf.LOWER);
                if (this.kind.door) {
                    world.setBlockState(newPos.up(y), state
                            .with(IBlock.SIDE.data, x == 0 ? IBlock.EnumSide.LEFT : IBlock.EnumSide.RIGHT)
                            .with(BlockPSDAPGDoorBase.UNLOCKED.data, true));
                } else {
                    world.setBlockState(newPos.up(y),
                            state.with(IBlock.SIDE_EXTENDED.data, IBlock.EnumSide.SINGLE));
                }
            }

            if (this.kind.topPanel) {
                world.setBlockState(newPos.up(2), XiamenPsdBlocks.Top.actualState(
                        new org.mtr.mapping.holder.BlockView(world),
                        new org.mtr.mapping.holder.BlockPos(newPos.up(2))).data);
            }
        }

        context.getStack().decrement(1);
        return ActionResult.SUCCESS;
    }

    public static boolean blocksNotReplaceable(ItemUsageContext context, int width, int height, Block blacklistBlock) {
        Direction facing = context.getHorizontalPlayerFacing();
        World world = context.getWorld();
        BlockPos startingPos = context.getBlockPos().offset(context.getSide());
        for (int x = 0; x < width; x++) {
            BlockPos offsetPos = startingPos.offset(facing.rotateYClockwise(), x);
            if (blacklistBlock != null) {
                boolean blacklistedBelow = world.getBlockState(offsetPos.down()).isOf(blacklistBlock);
                boolean blacklistedAbove = world.getBlockState(offsetPos.up(height)).isOf(blacklistBlock);
                if (blacklistedBelow || blacklistedAbove) {
                    return true;
                }
            }
            for (int y = 0; y < height; y++) {
                if (world.getBlockState(offsetPos.up(y)).isReplaceable()) {
                    continue;
                }
                return true;
            }
        }
        return false;
    }
}
