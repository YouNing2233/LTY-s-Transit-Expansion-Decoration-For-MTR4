
package dev.js.mtrheadlight.xiamen;

import org.mtr.mapping.holder.ActionResult;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockHitResult;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Hand;
import org.mtr.mapping.holder.Item;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.holder.WorldAccess;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mod.block.BlockAPGDoor;
import org.mtr.mod.block.BlockAPGGlass;
import org.mtr.mod.block.BlockAPGGlassEnd;
import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.mtr.mod.block.BlockPSDAPGBase;
import org.mtr.mod.block.BlockPSDAPGGlassBase;
import org.mtr.mod.block.BlockPSDAPGGlassEndBase;
import org.mtr.mod.block.BlockPSDTop;
import org.mtr.mod.block.IBlock;

public final class XiamenPsdBlocks {

    private XiamenPsdBlocks() {
    }

    private static net.minecraft.item.Item vanillaItem(final net.minecraft.item.Item item) {
        return item == null ? net.minecraft.item.Items.AIR : item;
    }

    public interface LineAware {

        XiamenLine line();
    }

    public static final class Door extends BlockPSDAPGDoorBase implements LineAware {

        private final XiamenLine line;

        public Door(final XiamenLine line) {
            this.line = line;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
            return new TileEntityXiamenPSDDoor(pos, state);
        }

        @Override
        public Item asItem2() {
            return new Item(vanillaItem(XiamenObjects.set(this.line).doorItem));
        }
    }

    public static final class TileEntityXiamenPSDDoor extends BlockPSDAPGDoorBase.BlockEntityBase {

        public TileEntityXiamenPSDDoor(final net.minecraft.util.math.BlockPos pos,
                                       final net.minecraft.block.BlockState state) {
            this(new BlockPos(pos), new BlockState(state));
        }

        public TileEntityXiamenPSDDoor(final BlockPos pos, final BlockState state) {
            super(new BlockEntityType<>(XiamenObjects.psdDoorEntityType()), pos, state);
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
        public Item asItem2() {
            return new Item(vanillaItem(XiamenObjects.set(this.line).glassItem));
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
        public Item asItem2() {
            return new Item(vanillaItem(XiamenObjects.set(this.line).endItem));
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
        public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
            return new TileEntityXiamenPSDTop(pos, state);
        }

        @Override
        public Item asItem2() {
            return new Item(vanillaItem(XiamenObjects.set(this.line).glassItem));
        }

        @Override
        public BlockState getStateForNeighborUpdate2(final BlockState state, final Direction direction,
                                                     final BlockState neighborState, final WorldAccess world,
                                                     final BlockPos pos, final BlockPos neighborPos) {
            if (direction == Direction.DOWN
                    && IBlock.getStatePropertySafe(state, new Property<>(PERSISTENT.data)) == EnumPersistent.NONE
                    && !(neighborState.getBlock().data instanceof BlockPSDAPGBase)) {
                return org.mtr.mapping.holder.Blocks.getAirMapped().getDefaultState();
            }
            return actualState(new BlockView(world.data), pos);
        }

        @Override
        public ActionResult onUse2(final BlockState state, final World world, final BlockPos pos,
                                   final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
            return IBlock.checkHoldingItem(world, player, item -> {
                final Direction facing = IBlock.getStatePropertySafe(state, FACING);
                if (item.data instanceof org.mtr.mod.item.ItemBrush) {
                    world.setBlockState(pos, state.cycle(new Property<>(ARROW_DIRECTION.data)));
                    propagate(world, pos, facing.rotateYClockwise(), new Property<>(ARROW_DIRECTION.data), 1);
                    propagate(world, pos, facing.rotateYCounterclockwise(), new Property<>(ARROW_DIRECTION.data), 1);
                } else {
                    final boolean shouldBePersistent = IBlock.getStatePropertySafe(state,
                            new Property<>(PERSISTENT.data)) == EnumPersistent.NONE;
                    this.setState(world, pos, shouldBePersistent);
                    this.propagate(world, pos, facing.rotateYClockwise(),
                            offsetPos -> this.setState(world, offsetPos, shouldBePersistent), 1);
                    this.propagate(world, pos, facing.rotateYCounterclockwise(),
                            offsetPos -> this.setState(world, offsetPos, shouldBePersistent), 1);
                }
            }, null, org.mtr.mod.Items.BRUSH.get(), org.mtr.mapping.holder.Items.getShearsMapped());
        }

        private void setState(final World world, final BlockPos pos, final boolean persistent) {
            final Block blockBelow = world.getBlockState(pos.down()).getBlock();
            if (!(blockBelow.data instanceof BlockPSDAPGBase)) {
                return;
            }
            final EnumPersistent value;
            if (!persistent) {
                value = EnumPersistent.NONE;
            } else if (blockBelow.data instanceof BlockPSDAPGDoorBase) {
                value = EnumPersistent.ARROW;
            } else if (blockBelow.data instanceof BlockPSDAPGGlassEndBase) {
                value = EnumPersistent.BLANK;
            } else {
                value = EnumPersistent.ROUTE;
            }
            world.setBlockState(pos, world.getBlockState(pos).with(new Property<>(PERSISTENT.data), value));
        }

        public static BlockState actualState(final BlockView world, final BlockPos pos) {
            Direction facing = null;
            IBlock.EnumSide side = null;
            boolean airLeft = false;
            boolean airRight = false;

            final BlockState stateBelow = world.getBlockState(pos.down());
            final Block blockBelow = stateBelow.getBlock();
            if (blockBelow.data instanceof BlockPSDAPGBase) {
                side = blockBelow.data instanceof BlockPSDAPGDoorBase
                        ? IBlock.getStatePropertySafe(stateBelow, IBlock.SIDE)
                        : IBlock.getStatePropertySafe(stateBelow, IBlock.SIDE_EXTENDED);
                if (blockBelow.data instanceof BlockPSDAPGGlassEndBase) {
                    if (IBlock.getStatePropertySafe(stateBelow,
                            new Property<>(BlockPSDAPGGlassEndBase.TOUCHING_LEFT.data)) == BlockPSDAPGGlassEndBase.EnumPSDAPGGlassEndSide.AIR) {
                        airLeft = true;
                    }
                    if (IBlock.getStatePropertySafe(stateBelow,
                            new Property<>(BlockPSDAPGGlassEndBase.TOUCHING_RIGHT.data)) == BlockPSDAPGGlassEndBase.EnumPSDAPGGlassEndSide.AIR) {
                        airRight = true;
                    }
                }
                facing = IBlock.getStatePropertySafe(stateBelow, FACING);
            }

            final BlockState oldState = world.getBlockState(pos);
            final BlockState base = oldState.getBlock().data instanceof Top
                    ? oldState
                    : XiamenObjects.set(XiamenObjects.lineOf(blockBelow.data)).top.getDefaultState2();
            BlockState newState = base.with(new Property<>(AIR_LEFT.data), airLeft).with(new Property<>(AIR_RIGHT.data), airRight);
            if (facing != null) {
                newState = newState.with(new Property<>(FACING.data), facing.data);
            }
            if (side != null) {
                newState = newState.with(new Property<>(SIDE_EXTENDED.data), side);
            }
            return newState;
        }
    }

    public static final class TileEntityXiamenPSDTop extends BlockPSDTop.BlockEntityBase {

        public TileEntityXiamenPSDTop(final net.minecraft.util.math.BlockPos pos,
                                      final net.minecraft.block.BlockState state) {
            this(new BlockPos(pos), new BlockState(state));
        }

        public TileEntityXiamenPSDTop(final BlockPos pos, final BlockState state) {
            super(new BlockEntityType<>(XiamenObjects.psdTopEntityType()), pos, state);
        }
    }

    public static final class ApgDoor extends BlockAPGDoor implements LineAware {

        private final XiamenLine line;

        public ApgDoor(final XiamenLine line) {
            this.line = line;
        }

        @Override
        public XiamenLine line() {
            return this.line;
        }

        @Override
        public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
            return new TileEntityXiamenAPGDoor(pos, state);
        }

        @Override
        public Item asItem2() {
            return new Item(vanillaItem(XiamenObjects.set(this.line).apgDoorItem));
        }
    }

    public static final class TileEntityXiamenAPGDoor extends BlockPSDAPGDoorBase.BlockEntityBase {

        public TileEntityXiamenAPGDoor(final net.minecraft.util.math.BlockPos pos,
                                       final net.minecraft.block.BlockState state) {
            this(new BlockPos(pos), new BlockState(state));
        }

        public TileEntityXiamenAPGDoor(final BlockPos pos, final BlockState state) {
            super(new BlockEntityType<>(XiamenObjects.apgDoorEntityType()), pos, state);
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
        public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
            return new TileEntityXiamenAPGGlass(pos, state);
        }

        @Override
        public Item asItem2() {
            return new Item(vanillaItem(this.plain
                    ? XiamenObjects.plainApgGlassItem()
                    : XiamenObjects.set(this.line).apgGlassItem));
        }

        @Override
        public ActionResult onUse2(final BlockState state, final World world, final BlockPos pos,
                                   final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
            final double hitY = hit.getPos().getYMapped();
            final boolean panelHit = IBlock.getStatePropertySafe(state, IBlock.HALF) == IBlock.DoubleBlockHalf.UPPER
                    && hitY - Math.floor(hitY) > 0.21875;
            if (!panelHit) {
                super.onUse2(state, world, pos, player, hand, hit);
            }
            return IBlock.checkHoldingBrush(world, player, () -> {
                final BlockState now = world.getBlockState(pos);
                if (!now.contains(new Property<>(ARROW_DIRECTION.data))) {
                    return;
                }
                final Direction facing = IBlock.getStatePropertySafe(now, FACING);
                world.setBlockState(pos, now.cycle(new Property<>(ARROW_DIRECTION.data)));
                this.propagate(world, pos, facing.rotateYClockwise(), new Property<>(ARROW_DIRECTION.data), 3);
                this.propagate(world, pos, facing.rotateYCounterclockwise(), new Property<>(ARROW_DIRECTION.data), 3);
            });
        }
    }

    public static final class TileEntityXiamenAPGGlass extends BlockPSDTop.BlockEntityBase {

        public TileEntityXiamenAPGGlass(final net.minecraft.util.math.BlockPos pos,
                                        final net.minecraft.block.BlockState state) {
            this(new BlockPos(pos), new BlockState(state));
        }

        public TileEntityXiamenAPGGlass(final BlockPos pos, final BlockState state) {
            super(new BlockEntityType<>(XiamenObjects.apgGlassEntityType()), pos, state);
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
        public Item asItem2() {
            return new Item(vanillaItem(XiamenObjects.set(this.line).apgEndItem));
        }
    }
}
