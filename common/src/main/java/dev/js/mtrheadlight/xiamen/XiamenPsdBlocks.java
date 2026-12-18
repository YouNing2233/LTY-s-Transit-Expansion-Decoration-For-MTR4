
package dev.js.mtrheadlight.xiamen;

import java.util.function.Consumer;

import mtr.block.BlockAPGDoor;
import mtr.block.BlockAPGGlass;
import mtr.block.BlockAPGGlassEnd;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.BlockPSDAPGBase;
import mtr.block.BlockPSDAPGGlassBase;
import mtr.block.BlockPSDAPGGlassEndBase;
import mtr.block.BlockPSDTop;
import mtr.block.IBlock;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public final class XiamenPsdBlocks {

    private XiamenPsdBlocks() {
    }

    private static Item itemOrAir(Item item) {
        return item == null ? Items.AIR : item;
    }

    public interface LineAware {

        XiamenLine line();
    }

    private static BlockState withoutTemp(final BlockState state) {
        return state.contains(BlockPSDAPGDoorBase.TEMP)
                ? state.with(BlockPSDAPGDoorBase.TEMP, false)
                : state;
    }

    public static final class Door extends BlockPSDAPGDoorBase implements LineAware {

        private final XiamenLine line;

        public Door(final XiamenLine line) {
            this.line = line;

            setDefaultState(withoutTemp(getDefaultState()));
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public BlockState getPlacementState(final ItemPlacementContext context) {
            final BlockState state = super.getPlacementState(context);
            return state == null ? null : withoutTemp(state);
        }

        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileEntityXiamenPSDDoor(pos, state);
        }

        @Override
        public Item asItem() {
            return itemOrAir(XiamenObjects.set(this.line).doorItem);
        }
    }

    public static final class TileEntityXiamenPSDDoor extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase {

        public TileEntityXiamenPSDDoor(BlockPos pos, BlockState state) {
            super(XiamenObjects.psdDoorEntityType(), pos, state);
        }
    }

    public static final class Glass extends BlockPSDAPGGlassBase implements LineAware {

        private final XiamenLine line;

        public Glass(final XiamenLine line) {
            this.line = line;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public Item asItem() {
            return itemOrAir(XiamenObjects.set(this.line).glassItem);
        }

        @Override
        public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                  Hand hand, BlockHitResult hit) {
            return super.onUse(state, world, pos, player, hand, hit);
        }
    }

    public static final class GlassEnd extends BlockPSDAPGGlassEndBase implements LineAware {

        private final XiamenLine line;

        public GlassEnd(final XiamenLine line) {
            this.line = line;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public Item asItem() {
            return itemOrAir(XiamenObjects.set(this.line).endItem);
        }
    }

    public static final class Top extends BlockPSDTop implements LineAware {

        private final XiamenLine line;

        public Top(final XiamenLine line) {
            this.line = line;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileEntityXiamenPSDTop(pos, state);
        }

        @Override
        public Item asItem() {
            return itemOrAir(XiamenObjects.set(this.line).glassItem);
        }

        @Override
        public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                    WorldAccess world, BlockPos pos, BlockPos neighborPos) {
            if (direction == Direction.DOWN
                    && IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE
                    && !(neighborState.getBlock() instanceof BlockPSDAPGBase)) {
                return Blocks.AIR.getDefaultState();
            }
            return actualState(world, pos);
        }

        @Override
        public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                 Hand hand, BlockHitResult hit) {

            final net.minecraft.item.Item brush = mtr.Items.BRUSH.get();
            return IBlock.checkHoldingItem(world, player, item -> {
                Direction facing = IBlock.getStatePropertySafe(state, FACING);
                if (item == brush) {
                    world.setBlockState(pos, state.cycle(ARROW_DIRECTION));
                    this.propagate(world, pos, facing.rotateYClockwise(), ARROW_DIRECTION, 1);
                    this.propagate(world, pos, facing.rotateYCounterclockwise(), ARROW_DIRECTION, 1);
                } else {
                    boolean shouldBePersistent = IBlock.getStatePropertySafe(state, PERSISTENT) == EnumPersistent.NONE;
                    this.setState(world, pos, shouldBePersistent);
                    this.propagate(world, pos, facing.rotateYClockwise(),
                            offsetPos -> this.setState(world, offsetPos, shouldBePersistent), 1);
                    this.propagate(world, pos, facing.rotateYCounterclockwise(),
                            offsetPos -> this.setState(world, offsetPos, shouldBePersistent), 1);
                }
            }, null, brush, Items.SHEARS);
        }

        private void setState(World world, BlockPos pos, boolean persistent) {
            Block blockBelow = world.getBlockState(pos.down()).getBlock();
            if (!(blockBelow instanceof BlockPSDAPGBase)) {
                return;
            }
            EnumPersistent value;
            if (!persistent) {
                value = EnumPersistent.NONE;
            } else if (blockBelow instanceof BlockPSDAPGDoorBase) {
                value = EnumPersistent.ARROW;
            } else if (blockBelow instanceof BlockPSDAPGGlassEndBase) {
                value = EnumPersistent.BLANK;
            } else {
                value = EnumPersistent.ROUTE;
            }
            world.setBlockState(pos, world.getBlockState(pos).with(PERSISTENT, value));
        }

        public static BlockState actualState(BlockView world, BlockPos pos) {
            Direction facing = null;
            IBlock.EnumSide side = null;
            boolean airLeft = false;
            boolean airRight = false;

            BlockState stateBelow = world.getBlockState(pos.down());
            Block blockBelow = stateBelow.getBlock();
            if (blockBelow instanceof BlockPSDAPGBase) {
                side = blockBelow instanceof BlockPSDAPGDoorBase
                        ? IBlock.getStatePropertySafe(stateBelow, IBlock.SIDE)
                        : IBlock.getStatePropertySafe(stateBelow, IBlock.SIDE_EXTENDED);
                if (blockBelow instanceof BlockPSDAPGGlassEndBase) {
                    if (IBlock.getStatePropertySafe(stateBelow,
                            BlockPSDAPGGlassEndBase.TOUCHING_LEFT) == BlockPSDAPGGlassEndBase.EnumPSDAPGGlassEndSide.AIR) {
                        airLeft = true;
                    }
                    if (IBlock.getStatePropertySafe(stateBelow,
                            BlockPSDAPGGlassEndBase.TOUCHING_RIGHT) == BlockPSDAPGGlassEndBase.EnumPSDAPGGlassEndSide.AIR) {
                        airRight = true;
                    }
                }
                facing = IBlock.getStatePropertySafe(stateBelow, FACING);
            }

            BlockState oldState = world.getBlockState(pos);
            BlockState base = oldState.getBlock() instanceof Top
                    ? oldState
                    : XiamenObjects.set(XiamenObjects.lineOf(blockBelow)).top.getDefaultState();
            BlockState newState = base.with(AIR_LEFT, airLeft).with(AIR_RIGHT, airRight);
            if (facing != null) {
                newState = newState.with(FACING, facing);
            }
            if (side != null) {
                newState = newState.with(SIDE_EXTENDED, side);
            }
            return newState;
        }
    }

    public static final class TileEntityXiamenPSDTop extends BlockPSDTop.TileEntityRouteBase {

        public TileEntityXiamenPSDTop(BlockPos pos, BlockState state) {
            super(XiamenObjects.psdTopEntityType(), pos, state);
        }
    }

    public static final class ApgDoor extends BlockAPGDoor implements LineAware {

        private final XiamenLine line;

        public ApgDoor(final XiamenLine line) {
            this.line = line;

            setDefaultState(withoutTemp(getDefaultState()));
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public BlockState getPlacementState(final ItemPlacementContext context) {
            final BlockState state = super.getPlacementState(context);
            return state == null ? null : withoutTemp(state);
        }

        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileEntityXiamenAPGDoor(pos, state);
        }

        @Override
        public Item asItem() {
            return itemOrAir(XiamenObjects.set(this.line).apgDoorItem);
        }
    }

    public static final class TileEntityXiamenAPGDoor extends BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase {

        public TileEntityXiamenAPGDoor(BlockPos pos, BlockState state) {
            super(XiamenObjects.apgDoorEntityType(), pos, state);
        }
    }

    public static final class ApgGlass extends BlockAPGGlass implements LineAware {

        private final XiamenLine line;

        private final boolean plain;

        public ApgGlass(final XiamenLine line) {
            this(line, false);
        }

        public ApgGlass(final XiamenLine line, final boolean plain) {
            this.line = line;
            this.plain = plain;
        }

        public boolean isPlain() {
            return this.plain;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
            return new TileEntityXiamenAPGGlass(pos, state);
        }

        @Override
        public Item asItem() {

            return this.plain
                    ? itemOrAir(XiamenObjects.plainApgGlassItem())
                    : itemOrAir(XiamenObjects.set(this.line).apgGlassItem);
        }

        @Override
        public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                  Hand hand, BlockHitResult hit) {
            final double hitY = hit.getPos().y;
            final boolean panelHit = IBlock.getStatePropertySafe(state, HALF) == DoubleBlockHalf.UPPER
                    && hitY - Math.floor(hitY) > 0.21875;
            if (!panelHit) {

                super.onUse(state, world, pos, player, hand, hit);
            }
            return IBlock.checkHoldingBrush(world, player, () -> {
                final BlockState now = world.getBlockState(pos);
                if (!now.contains(ARROW_DIRECTION)) {
                    return;
                }
                final Direction facing = IBlock.getStatePropertySafe(now, FACING);
                world.setBlockState(pos, now.cycle(ARROW_DIRECTION));
                this.propagate(world, pos, facing.rotateYClockwise(), ARROW_DIRECTION, 3);
                this.propagate(world, pos, facing.rotateYCounterclockwise(), ARROW_DIRECTION, 3);
            });
        }
    }

    public static final class TileEntityXiamenAPGGlass extends BlockPSDTop.TileEntityRouteBase {

        public TileEntityXiamenAPGGlass(BlockPos pos, BlockState state) {
            super(XiamenObjects.apgGlassEntityType(), pos, state);
        }
    }

    public static final class ApgEnd extends BlockAPGGlassEnd implements LineAware {

        private final XiamenLine line;

        public ApgEnd(final XiamenLine line) {
            this.line = line;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public Item asItem() {
            return itemOrAir(XiamenObjects.set(this.line).apgEndItem);
        }
    }
}
