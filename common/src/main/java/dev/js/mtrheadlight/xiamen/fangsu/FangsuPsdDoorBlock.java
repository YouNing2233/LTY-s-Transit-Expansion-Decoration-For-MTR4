
package dev.js.mtrheadlight.xiamen.fangsu;

import java.util.ArrayList;
import java.util.List;

import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockHitResult;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.CompoundTag;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Hand;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.ShapeContext;
import org.mtr.mapping.holder.VoxelShape;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.holder.WorldAccess;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mod.block.BlockPSDAPGDoorBase;
import org.mtr.mod.block.IBlock;

public class FangsuPsdDoorBlock extends BlockPSDAPGDoorBase {

    private static final int HALVES = 2;

    private static final int FACINGS = 4;

    private final FangsuPsdDef def;

    private final net.minecraft.util.shape.VoxelShape[][] collision;

    private final net.minecraft.util.shape.VoxelShape[][] outline;

    private net.minecraft.item.Item item;

    public FangsuPsdDoorBlock(final FangsuPsdDef def) {
        this.def = def;

        setDefaultState2(getDefaultState2().with(new Property<>(UNLOCKED.data), Boolean.TRUE));

        this.collision = new net.minecraft.util.shape.VoxelShape[HALVES][FACINGS];
        this.outline = new net.minecraft.util.shape.VoxelShape[HALVES][FACINGS];
        for (int half = 0; half < HALVES; half++) {
            for (int rotation = 0; rotation < FACINGS; rotation++) {
                final net.minecraft.util.shape.VoxelShape shape = buildShape(def.closeBoxes(), half, rotation * 90);
                this.collision[half][rotation] = shape;
                this.outline[half][rotation] = shape;
            }
        }
    }

    public FangsuPsdDef def() {
        return this.def;
    }

    public void setItem(final net.minecraft.item.Item item) {
        this.item = item;
    }

    @Override
    public org.mtr.mapping.holder.Item asItem2() {
        return new org.mtr.mapping.holder.Item(this.item == null ? net.minecraft.item.Items.AIR : this.item);
    }

    @Override
    public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
        return new FangsuPsdDoorEntity(pos.data, state.data);
    }

    @Override
    public BlockState getPlacementState2(final ItemPlacementContext context) {
        final BlockState state = super.getPlacementState2(context);
        return state == null ? null : state.with(new Property<>(FACING.data), context.getPlayerFacing().data);
    }

    @Override
    public BlockState getStateForNeighborUpdate2(final BlockState state, final Direction direction,
                                                 final BlockState neighborState, final WorldAccess world,
                                                 final BlockPos pos, final BlockPos neighborPos) {
        final boolean upper = IBlock.getStatePropertySafe(state, HALF) == IBlock.DoubleBlockHalf.UPPER;
        if ((upper ? direction == Direction.DOWN : direction == Direction.UP)
                && !neighborState.isOf(new org.mtr.mapping.holder.Block(this))) {
            return org.mtr.mapping.holder.Blocks.getAirMapped().getDefaultState();
        }
        return state;
    }

    @Override
    public VoxelShape getCollisionShape2(final BlockState state, final BlockView world, final BlockPos pos,
                                         final ShapeContext context) {
        if (isOpen(world.data, pos.data)) {
            return new VoxelShape(net.minecraft.util.shape.VoxelShapes.empty());
        }
        return new VoxelShape(this.collision[halfIndex(state.data)][shapeQuarterTurns(state.data)]);
    }

    @Override
    public VoxelShape getOutlineShape2(final BlockState state, final BlockView world, final BlockPos pos,
                                       final ShapeContext context) {
        return new VoxelShape(this.outline[halfIndex(state.data)][shapeQuarterTurns(state.data)]);
    }

    @Override
    public VoxelShape getCullingShape2(final BlockState state, final BlockView world, final BlockPos pos) {
        return new VoxelShape(net.minecraft.util.shape.VoxelShapes.empty());
    }

    private static boolean isOpen(final net.minecraft.world.BlockView world, final net.minecraft.util.math.BlockPos pos) {
        final net.minecraft.block.entity.BlockEntity entity = world.getBlockEntity(pos);
        return entity instanceof BlockPSDAPGDoorBase.BlockEntityBase door && door.getDoorValue() > 0.0D;
    }

    private static int halfIndex(final net.minecraft.block.BlockState state) {
        return IBlock.getStatePropertySafe(new BlockState(state), HALF) == IBlock.DoubleBlockHalf.LOWER ? 0 : 1;
    }

    static int shapeQuarterTurns(final net.minecraft.block.BlockState state) {
        final Direction facing = IBlock.getStatePropertySafe(new BlockState(state), FACING);
        return switch (facing) {
            case EAST -> 3;
            case SOUTH -> 0;
            case WEST -> 1;
            default -> 2;
        };
    }

    private static VoxelShape buildHolderShape(final List<double[]> boxes, final int half, final int yRotation) {
        return new VoxelShape(buildShape(boxes, half, yRotation));
    }

    static net.minecraft.util.shape.VoxelShape buildShape(final List<double[]> boxes, final int half, final int yRotation) {
        final double lowY = half == 0 ? 0.0D : 16.0D;
        final double highY = lowY + 16.0D;
        final List<net.minecraft.util.shape.VoxelShape> parts = new ArrayList<>(boxes.size());
        for (final double[] box : boxes) {
            double x1 = box[0];
            double y1 = box[1];
            double z1 = box[2];
            double x2 = box[3];
            double y2 = box[4];
            double z2 = box[5];
            for (int i = 0; i < (((yRotation % 360) + 360) % 360) / 90; i++) {
                final double nx1 = 16.0D - z2;
                final double nx2 = 16.0D - z1;
                z1 = x1;
                z2 = x2;
                x1 = nx1;
                x2 = nx2;
            }
            x1 = Math.max(0.0D, x1);
            x2 = Math.min(16.0D, x2);
            z1 = Math.max(0.0D, z1);
            z2 = Math.min(16.0D, z2);
            final double cy1 = Math.max(y1, lowY);
            final double cy2 = Math.min(y2, highY);
            if (x2 - x1 < 0.01D || z2 - z1 < 0.01D || cy2 - cy1 < 0.01D) {
                continue;
            }
            parts.add(net.minecraft.util.shape.VoxelShapes.cuboid(x1 / 16.0D, (cy1 - lowY) / 16.0D, z1 / 16.0D,
                    x2 / 16.0D, (cy2 - lowY) / 16.0D, z2 / 16.0D));
        }
        return parts.isEmpty() ? net.minecraft.util.shape.VoxelShapes.empty()
                : net.minecraft.util.shape.VoxelShapes.union(net.minecraft.util.shape.VoxelShapes.empty(),
                        parts.toArray(new net.minecraft.util.shape.VoxelShape[0]));
    }

    @Override
    public org.mtr.mapping.holder.ActionResult onUse2(final BlockState state, final World world, final BlockPos pos,
                                                      final PlayerEntity player, final Hand hand,
                                                      final BlockHitResult hit) {
        if (!FangsuPsdInteract.isBrush(player.getStackInHand(hand).data)) {
            return super.onUse2(state, world, pos, player, hand, hit);
        }
        if (player.isSneaking()) {
            return super.onUse2(state, world, pos, player, hand, hit);
        }
        if (world.isClient()) {
            return org.mtr.mapping.holder.ActionResult.SUCCESS;
        }
        final Boolean on = toggleColumnDoorSound(world.data, pos.data, state.data);
        if (on != null) {
            ((net.minecraft.entity.player.PlayerEntity) player.data).sendMessage(
                    net.minecraft.text.Text.translatable(on.booleanValue()
                            ? "opt.doorSound.on" : "opt.doorSound.off"), true);
        }
        return org.mtr.mapping.holder.ActionResult.CONSUME;
    }

    private static Boolean toggleColumnDoorSound(final net.minecraft.world.World world,
                                                 final net.minecraft.util.math.BlockPos pos,
                                                 final net.minecraft.block.BlockState state) {
        final net.minecraft.util.math.BlockPos lower = IBlock.getStatePropertySafe(new BlockState(state), HALF)
                == IBlock.DoubleBlockHalf.LOWER ? pos : pos.down();
        Boolean now = null;
        for (int i = 0; i < HALVES; i++) {
            final net.minecraft.util.math.BlockPos at = i == 0 ? lower : lower.up();
            if (world.getBlockEntity(at) instanceof FangsuPsdDoorEntity door) {
                if (now == null) {
                    now = Boolean.valueOf(!door.doorSoundEnabled());
                }
                door.setDoorSoundEnabled(now.booleanValue());
            }
        }
        return now;
    }

    public static class FangsuPsdDoorEntity extends BlockPSDAPGDoorBase.BlockEntityBase {

        public static final float MOVE_TICKS = FangsuPsdProgress.MOVE_TICKS;

        private final FangsuPsdProgress animation = new FangsuPsdProgress();

        private static final String DOOR_SOUND_TAG = "lte_door_sound";

        private boolean doorSound = true;

        private static final int NO_OPEN_SEEN = -1;

        private int lastOpen = NO_OPEN_SEEN;

        private long lastOpenTick;

        private static final long STALE_TICKS = 40L;

        private boolean closingFired;

        private static boolean playLogged;

        public FangsuPsdDoorEntity(final net.minecraft.util.math.BlockPos pos, final net.minecraft.block.BlockState state) {
            this(new org.mtr.mapping.holder.BlockPos(pos), new BlockState(state));
        }

        public FangsuPsdDoorEntity(final BlockPos pos, final BlockState state) {
            super(new BlockEntityType<>(FangsuPsdBlocks.entityType()), pos, state);
        }

        public float progress(final long ticks, final float tickDelta) {
            return this.animation.update((float) this.getDoorValue(), ticks, tickDelta);
        }

        public boolean doorSoundEnabled() {
            return this.doorSound;
        }

        public void setDoorSoundEnabled(final boolean on) {
            if (this.doorSound == on) {
                return;
            }
            this.doorSound = on;
            this.markDirty2();
        }

        public int tickDoorSound(final net.minecraft.world.World world, final net.minecraft.util.math.BlockPos pos,
                                 final boolean globalEnabled) {
            if (world == null || pos == null) {
                return 0;
            }
            final long ticks = world.getTime();
            final int now = (int) Math.round(this.getDoorValue() * 100.0D);
            final int before = this.lastOpen;
            final boolean fresh = before == NO_OPEN_SEEN || ticks - this.lastOpenTick > STALE_TICKS;
            this.lastOpen = now;
            this.lastOpenTick = ticks;
            if (fresh || now == before) {
                return 0;
            }

            final boolean opening = before == 0 && now > 0;

            final boolean closing = before > 0 && now < before && !this.closingFired;
            if (closing) {
                this.closingFired = true;
            }
            if (now == 0) {
                this.closingFired = false;
            }
            if (!opening && !closing) {
                return 0;
            }

            if (!this.doorSound || !globalEnabled) {
                return 0;
            }
            if (FangsuPsdSounds.BRT_DOOR == null) {
                return 0;
            }
            return opening ? 1 : 2;
        }

        @Override
        public void readCompoundTag(final CompoundTag nbt) {
            super.readCompoundTag(nbt);

            this.doorSound = !nbt.contains(DOOR_SOUND_TAG) || nbt.getBoolean(DOOR_SOUND_TAG);
        }

        @Override
        public void writeCompoundTag(final CompoundTag nbt) {
            super.writeCompoundTag(nbt);
            nbt.putBoolean(DOOR_SOUND_TAG, this.doorSound);
        }
    }
}
