
package dev.js.mtrheadlight.xiamen.fangsu;

import com.mojang.serialization.MapCodec;
import org.mtr.mod.block.IBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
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

public class FangsuPsdEndDoorBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends FangsuPsdEndDoorBlock> getCodec() {
        return createCodec(settings -> new FangsuPsdEndDoorBlock(this.def));
    }

    public static final BooleanProperty OPEN = BooleanProperty.of("open");

    private static final int HALVES = 2;

    private static final int FACINGS = 4;

    private final FangsuPsdDef def;

    private final VoxelShape[][] collision;

    private final VoxelShape[][] outline;

    private Item item;

    public FangsuPsdEndDoorBlock(final FangsuPsdDef def) {

        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(2.0F)
                .sounds(BlockSoundGroup.METAL)
                .nonOpaque());
        this.def = def;
        this.collision = new VoxelShape[HALVES][FACINGS];
        this.outline = new VoxelShape[HALVES][FACINGS];
        for (int half = 0; half < HALVES; half++) {
            for (int rotation = 0; rotation < FACINGS; rotation++) {
                final VoxelShape shape = FangsuPsdDoorBlock.buildShape(def.closeBoxes(), half, rotation * 90);
                this.collision[half][rotation] = shape;
                this.outline[half][rotation] = shape;
            }
        }
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)
                .with(OPEN, false));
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
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new FangsuPsdEndDoorEntity(pos, state);
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, Properties.DOUBLE_BLOCK_HALF, OPEN);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        if (!IBlock.isReplaceable(new org.mtr.mapping.holder.ItemPlacementContext(ctx),
                org.mtr.mapping.holder.Direction.convert(Direction.UP), 2)) {
            return null;
        }
        return getDefaultState()
                .with(FACING, FangsuPsdPlacement.facingOf(ctx))
                .with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)
                .with(OPEN, false);
    }

    @Override
    public void onPlaced(final World world, final BlockPos pos, final BlockState state,
                         final LivingEntity placer, final ItemStack stack) {
        if (world.isClient) {
            return;
        }
        world.setBlockState(pos.up(), state.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                Block.NOTIFY_ALL);
        world.updateNeighborsAlways(pos, Blocks.AIR);
        state.updateNeighbors(world, pos, Block.NOTIFY_ALL);
    }

    @Override
    public BlockState getStateForNeighborUpdate(final BlockState state, final Direction direction,
                                                final BlockState neighborState, final WorldAccess world,
                                                final BlockPos pos, final BlockPos neighborPos) {
        final boolean upper = state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
        if ((upper ? direction == Direction.DOWN : direction == Direction.UP) && !neighborState.isOf(this)) {
            return Blocks.AIR.getDefaultState();
        }
        return state;
    }

    @Override
    public BlockState onBreak(final World world, final BlockPos pos, final BlockState state,
                              final PlayerEntity player) {
        if (!world.isClient && state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            final BlockPos down = pos.down();
            final BlockState lower = world.getBlockState(down);
            if (lower.isOf(this) && lower.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) {
                if (player == null || player.isCreative()) {
                    IBlock.onBreakCreative(new org.mtr.mapping.holder.World(world),
                            player == null ? null : new org.mtr.mapping.holder.PlayerEntity(player),
                            new org.mtr.mapping.holder.BlockPos(down));
                } else {
                    world.breakBlock(down, true, player);
                }
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return state.get(OPEN) ? VoxelShapes.empty() : this.collision[halfIndex(state)][FangsuPsdDoorBlock.shapeQuarterTurns(state)];
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return this.outline[halfIndex(state)][FangsuPsdDoorBlock.shapeQuarterTurns(state)];
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    private static int halfIndex(final BlockState state) {
        return state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? 0 : 1;
    }

    public static boolean isOpen(final BlockState state) {
        return state.contains(OPEN) && state.get(OPEN);
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (!FangsuPsdInteract.isDriverKey(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) {

            return ActionResult.SUCCESS;
        }
        final boolean open = !isOpen(state);
        setColumnOpen(world, pos, state, open);
        world.playSound(null, pos,
                open ? SoundEvents.BLOCK_IRON_DOOR_OPEN : SoundEvents.BLOCK_IRON_DOOR_CLOSE,
                SoundCategory.BLOCKS, 1.0F, 1.0F);
        return ActionResult.CONSUME;
    }

    private static void setColumnOpen(final World world, final BlockPos pos, final BlockState state,
                                      final boolean open) {
        world.setBlockState(pos, state.with(OPEN, open), Block.NOTIFY_ALL);
        final BlockPos other = state.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER
                ? pos.up() : pos.down();
        final BlockState otherState = world.getBlockState(other);
        if (otherState.isOf(state.getBlock())) {
            world.setBlockState(other, otherState.with(OPEN, open), Block.NOTIFY_ALL);
        }
    }

    public static class FangsuPsdEndDoorEntity extends org.mtr.mapping.mapper.BlockEntityExtension {

        private final FangsuPsdProgress animation = new FangsuPsdProgress();

        public FangsuPsdEndDoorEntity(final BlockPos pos, final BlockState state) {
            this(new org.mtr.mapping.holder.BlockPos(pos),
                    new org.mtr.mapping.holder.BlockState(state == null ? Blocks.AIR.getDefaultState() : state));
        }

        public FangsuPsdEndDoorEntity(final org.mtr.mapping.holder.BlockPos pos,
                                      final org.mtr.mapping.holder.BlockState state) {
            super(new org.mtr.mapping.holder.BlockEntityType<>(FangsuPsdBlocks.endDoorEntityType()), pos, state);
        }

        public float progress(final BlockState state, final long ticks, final float tickDelta) {
            return this.animation.update(isOpen(state) ? 1.0F : 0.0F, ticks, tickDelta);
        }

        @Override
        public void writeCompoundTag(final org.mtr.mapping.holder.CompoundTag nbt) {

        }
    }
}
