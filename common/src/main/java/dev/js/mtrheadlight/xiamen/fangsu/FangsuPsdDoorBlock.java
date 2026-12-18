
package dev.js.mtrheadlight.xiamen.fangsu;

import java.util.ArrayList;
import java.util.List;

import dev.js.mtrheadlight.LteLog;
import mtr.block.BlockPSDAPGDoorBase;
import mtr.block.BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase;
import mtr.block.IBlock;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public class FangsuPsdDoorBlock extends BlockPSDAPGDoorBase {

    private static final int HALVES = 2;

    private static final int FACINGS = 4;

    private final FangsuPsdDef def;

    private final VoxelShape[][] collision;

    private final VoxelShape[][] outline;

    private Item item;

    public FangsuPsdDoorBlock(final FangsuPsdDef def) {
        this.def = def;

        setDefaultState(getDefaultState().with(UNLOCKED, true));

        this.collision = new VoxelShape[HALVES][FACINGS];
        this.outline = new VoxelShape[HALVES][FACINGS];
        for (int half = 0; half < HALVES; half++) {
            for (int rotation = 0; rotation < FACINGS; rotation++) {
                final VoxelShape shape = buildShape(def.closeBoxes(), half, rotation * 90);
                this.collision[half][rotation] = shape;
                this.outline[half][rotation] = shape;
            }
        }
    }

    public FangsuPsdDef def() {
        return this.def;
    }

    public void setItem(final Item item) {
        this.item = item;
    }

    @Override
    public Item asItem() {
        return this.item == null ? Items.AIR : this.item;
    }

    @Override
    public BlockEntityMapper createBlockEntity(final BlockPos pos, final BlockState state) {
        return new FangsuPsdDoorEntity(pos, state);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext context) {
        final BlockState state = super.getPlacementState(context);
        return state == null ? null : state.with(FACING, FangsuPsdPlacement.facingOf(context));
    }

    @Override
    public BlockState getStateForNeighborUpdate(final BlockState state, final Direction direction,
                                                final BlockState neighborState, final WorldAccess world,
                                                final BlockPos pos, final BlockPos neighborPos) {
        final boolean upper = IBlock.getStatePropertySafe(state, HALF) == DoubleBlockHalf.UPPER;
        if ((upper ? direction == Direction.DOWN : direction == Direction.UP) && !neighborState.isOf(this)) {
            return net.minecraft.block.Blocks.AIR.getDefaultState();
        }
        return state;
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        if (isOpen(world, pos)) {
            return VoxelShapes.empty();
        }
        return this.collision[halfIndex(state)][shapeQuarterTurns(state)];
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return this.outline[halfIndex(state)][shapeQuarterTurns(state)];
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    private static boolean isOpen(final BlockView world, final BlockPos pos) {
        final BlockEntity entity = world.getBlockEntity(pos);
        return entity instanceof TileEntityPSDAPGDoorBase door && door.isOpen();
    }

    private static int halfIndex(final BlockState state) {
        return IBlock.getStatePropertySafe(state, HALF) == DoubleBlockHalf.LOWER ? 0 : 1;
    }

    static int shapeQuarterTurns(final BlockState state) {
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        return switch (facing) {
            case EAST -> 3;
            case SOUTH -> 0;
            case WEST -> 1;
            default -> 2;
        };
    }

    static VoxelShape buildShape(final List<double[]> boxes, final int half, final int yRotation) {
        final double lowY = half == 0 ? 0.0D : 16.0D;
        final double highY = lowY + 16.0D;
        final List<VoxelShape> parts = new ArrayList<>(boxes.size());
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
            parts.add(VoxelShapes.cuboid(x1 / 16.0D, (cy1 - lowY) / 16.0D, z1 / 16.0D,
                    x2 / 16.0D, (cy2 - lowY) / 16.0D, z2 / 16.0D));
        }
        return parts.isEmpty() ? VoxelShapes.empty()
                : VoxelShapes.union(VoxelShapes.empty(), parts.toArray(new VoxelShape[0]));
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (!FangsuPsdInteract.isBrush(player.getStackInHand(hand))) {
            return super.onUse(state, world, pos, player, hand, hit);
        }
        if (player.isSneaking()) {
            return super.onUse(state, world, pos, player, hand, hit);
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        final Boolean on = toggleColumnDoorSound(world, pos, state);
        if (on != null) {

            player.sendMessage(Text.translatable(on.booleanValue()
                    ? "opt.doorSound.on" : "opt.doorSound.off"), true);
        }
        return ActionResult.CONSUME;
    }

    private static Boolean toggleColumnDoorSound(final World world, final BlockPos pos,
                                                 final BlockState state) {
        final BlockPos lower = IBlock.getStatePropertySafe(state, HALF) == DoubleBlockHalf.LOWER
                ? pos : pos.down();
        Boolean now = null;
        for (int i = 0; i < HALVES; i++) {
            final BlockPos at = i == 0 ? lower : lower.up();
            if (world.getBlockEntity(at) instanceof FangsuPsdDoorEntity door) {
                if (now == null) {
                    now = Boolean.valueOf(!door.doorSoundEnabled());
                }
                door.setDoorSoundEnabled(now.booleanValue());
            }
        }
        return now;
    }

    public static class FangsuPsdDoorEntity extends TileEntityPSDAPGDoorBase {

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

        public FangsuPsdDoorEntity(final BlockPos pos, final BlockState state) {
            super(FangsuPsdBlocks.entityType(), pos, state);
        }

        public float progress(final long ticks, final float tickDelta) {
            return this.animation.update(this.getOpenValue() / (float) MAX_OPEN_VALUE, ticks, tickDelta);
        }

        public boolean doorSoundEnabled() {
            return this.doorSound;
        }

        public void setDoorSoundEnabled(final boolean on) {
            if (this.doorSound == on) {
                return;
            }
            this.doorSound = on;
            this.markDirty();
            this.syncData();
        }

        public int tickDoorSound(final World world, final BlockPos pos, final boolean globalEnabled) {
            if (world == null || pos == null) {
                return 0;
            }
            final long ticks = world.getTime();
            final int now = this.getOpenValue();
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
        public void readCompoundTag(final NbtCompound nbt) {
            super.readCompoundTag(nbt);

            this.doorSound = !nbt.contains(DOOR_SOUND_TAG) || nbt.getBoolean(DOOR_SOUND_TAG);
        }

        @Override
        public void writeCompoundTag(final NbtCompound nbt) {
            super.writeCompoundTag(nbt);
            nbt.putBoolean(DOOR_SOUND_TAG, this.doorSound);
        }
    }
}
