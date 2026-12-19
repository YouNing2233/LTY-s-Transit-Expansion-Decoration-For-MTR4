
package dev.js.mtrheadlight.xiamen.fangsu;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.Items;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

public class FangsuPsdGlassBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends FangsuPsdGlassBlock> getCodec() {
        return createCodec(settings -> new FangsuPsdGlassBlock(this.def));
    }

    public static final IntProperty FORM_LEFT = IntProperty.of("form_left", 0, 3);

    public static final IntProperty FORM_RIGHT = IntProperty.of("form_right", 0, 3);

    public static final BooleanProperty AUTO_LEFT = BooleanProperty.of("auto_left");

    public static final BooleanProperty AUTO_RIGHT = BooleanProperty.of("auto_right");

    private static final int MAX_FORMS = 4;

    private static final int FACINGS = 4;

    private static final int MAX_RUN = 64;

    private final FangsuPsdGlassDef def;

    private final VoxelShape[][][] shapes;

    private Item item;

    public FangsuPsdGlassBlock(final FangsuPsdGlassDef def) {

        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.CLEAR)
                .strength(1.0F)
                .sounds(BlockSoundGroup.GLASS)
                .nonOpaque());
        this.def = def;
        final int leftForms = Math.min(MAX_FORMS, def.left().size());
        final int rightForms = Math.min(MAX_FORMS, def.right().size());
        this.shapes = new VoxelShape[leftForms][rightForms][FACINGS];
        for (int left = 0; left < leftForms; left++) {
            for (int right = 0; right < rightForms; right++) {

                for (int rotation = 0; rotation < FACINGS; rotation++) {
                    this.shapes[left][right][rotation] = buildShape(
                            def.leftForm(left).shape(), def.rightForm(right).shape(), rotation);
                }
            }
        }
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(FORM_LEFT, Math.min(MAX_FORMS - 1, def.defaultLeft()))
                .with(FORM_RIGHT, Math.min(MAX_FORMS - 1, def.defaultRight()))
                .with(AUTO_LEFT, true)
                .with(AUTO_RIGHT, true));
    }

    public FangsuPsdGlassDef def() {
        return this.def;
    }

    public int leftFormOf(final BlockState state) {
        return clampForm(state.contains(FORM_LEFT) ? state.get(FORM_LEFT) : this.def.defaultLeft(),
                this.def.left().size());
    }

    public int rightFormOf(final BlockState state) {
        return clampForm(state.contains(FORM_RIGHT) ? state.get(FORM_RIGHT) : this.def.defaultRight(),
                this.def.right().size());
    }

    public static boolean isAutoLeft(final BlockState state) {
        return state.contains(AUTO_LEFT) && state.get(AUTO_LEFT);
    }

    public static boolean isAutoRight(final BlockState state) {
        return state.contains(AUTO_RIGHT) && state.get(AUTO_RIGHT);
    }

    public String leftKeyOf(final BlockState state) {
        return isAutoLeft(state) ? FangsuPsdGlassDef.AUTO_KEY
                : this.def.leftForm(leftFormOf(state)).key();
    }

    public String rightKeyOf(final BlockState state) {
        return isAutoRight(state) ? FangsuPsdGlassDef.AUTO_KEY
                : this.def.rightForm(rightFormOf(state)).key();
    }

    private static int clampForm(final int stored, final int forms) {
        return Math.max(0, Math.min(Math.min(MAX_FORMS, forms) - 1, stored));
    }

    public void setItem(final Item item) {
        this.item = item;
    }

    @Override
    public Item asItem() {
        return this.item == null ? Items.AIR : this.item;
    }

    private static VoxelShape buildShape(final List<double[]> left, final List<double[]> right,
                                         final int quarters) {
        final List<VoxelShape> parts = new ArrayList<>(left.size() + right.size());
        addBoxes(parts, left, quarters);
        addBoxes(parts, right, quarters);
        return parts.isEmpty() ? VoxelShapes.empty()
                : VoxelShapes.union(VoxelShapes.empty(), parts.toArray(new VoxelShape[0]));
    }

    private static void addBoxes(final List<VoxelShape> parts, final List<double[]> boxes, final int quarters) {
        for (final double[] box : boxes) {
            double x1 = box[0];
            double y1 = box[1];
            double z1 = box[2];
            double x2 = box[3];
            double y2 = box[4];
            double z2 = box[5];
            for (int i = 0; i < quarters; i++) {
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
            if (x2 - x1 < 0.01D || z2 - z1 < 0.01D || y2 - y1 < 0.01D) {
                continue;
            }
            parts.add(VoxelShapes.cuboid(x1 / 16.0D, y1 / 16.0D, z1 / 16.0D,
                    x2 / 16.0D, y2 / 16.0D, z2 / 16.0D));
        }
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    private VoxelShape shapeFor(final BlockState state) {
        final int left = Math.min(this.shapes.length - 1, leftFormOf(state));
        final int right = Math.min(this.shapes[left].length - 1, rightFormOf(state));
        return this.shapes[left][right][shapeQuarterTurns(state)];
    }

    private static int shapeQuarterTurns(final BlockState state) {
        return switch (state.get(FACING)) {
            case EAST -> 3;
            case SOUTH -> 0;
            case WEST -> 1;
            default -> 2;
        };
    }

    private static Direction leftOf(final BlockState state) {
        return state.get(FACING).rotateYCounterclockwise();
    }

    private static Direction rightOf(final BlockState state) {
        return state.get(FACING).rotateYClockwise();
    }

    private static String kindAt(final BlockView world, final BlockPos pos, final Direction facing) {
        final BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof FangsuPsdGlassBlock) {
            return state.contains(FACING) && state.get(FACING) == facing
                    ? FangsuPsdGlassDef.SCREENDOOR_GLASS : FangsuPsdGlassDef.NULL;
        }
        if (state.getBlock() instanceof FangsuPsdDoorBlock) {

            return !state.contains(FACING) || state.get(FACING) == facing
                    ? FangsuPsdGlassDef.SCREENDOOR_DOOR : FangsuPsdGlassDef.NULL;
        }
        return FangsuPsdGlassDef.NULL;
    }

    private int resolveAuto(final BlockState state, final BlockView world, final BlockPos pos,
                            final boolean left) {
        final Direction facing = state.get(FACING);
        final String leftBlock = kindAt(world, pos.offset(facing.rotateYCounterclockwise()), facing);
        final String rightBlock = kindAt(world, pos.offset(facing.rotateYClockwise()), facing);
        for (final FangsuPsdGlassDef.AutoRule rule : this.def.auto()) {
            if (!rule.matches(leftBlock, rightBlock)) {
                continue;
            }
            final String key = left ? rule.left() : rule.right();
            if (key == null) {
                continue;
            }
            final int index = left ? this.def.leftIndexOf(key) : this.def.rightIndexOf(key);
            if (index >= 0) {
                return index;
            }
        }
        return left ? this.def.defaultLeft() : this.def.defaultRight();
    }

    BlockState relink(final BlockState state, final BlockView world, final BlockPos pos) {
        if (world == null || (!isAutoLeft(state) && !isAutoRight(state))) {
            return state;
        }
        BlockState out = state;
        if (isAutoLeft(state)) {
            out = out.with(FORM_LEFT, clampForm(resolveAuto(state, world, pos, true), this.def.left().size()));
        }
        if (isAutoRight(state)) {
            out = out.with(FORM_RIGHT, clampForm(resolveAuto(state, world, pos, false), this.def.right().size()));
        }
        return out;
    }

    @Override
    public BlockState getStateForNeighborUpdate(final BlockState state, final Direction direction,
                                                final BlockState neighborState, final WorldAccess world,
                                                final BlockPos pos, final BlockPos neighborPos) {
        if (direction != leftOf(state) && direction != rightOf(state)) {
            return state;
        }
        return relink(state, world, pos);
    }

    private static int refreshRun(final World world, final BlockPos pos, final boolean forceAuto) {
        final BlockState start = world.getBlockState(pos);
        if (!(start.getBlock() instanceof FangsuPsdGlassBlock)) {
            return 0;
        }
        final Direction facing = start.get(FACING);
        int changed = applyRelink(world, pos, forceAuto) ? 1 : 0;
        for (final Direction side : new Direction[] {leftOf(start), rightOf(start)}) {
            BlockPos at = pos;
            for (int i = 0; i < MAX_RUN; i++) {
                final BlockPos next = at.offset(side);
                final BlockState nextState = world.getBlockState(next);
                if (!(nextState.getBlock() instanceof FangsuPsdGlassBlock)
                        || !nextState.contains(FACING) || nextState.get(FACING) != facing) {
                    break;
                }
                if (applyRelink(world, next, forceAuto)) {
                    changed++;
                }
                at = next;
            }
        }
        return changed;
    }

    private static boolean applyRelink(final World world, final BlockPos pos, final boolean forceAuto) {
        final BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof FangsuPsdGlassBlock glass)) {
            return false;
        }
        final BlockState base = forceAuto ? state.with(AUTO_LEFT, true).with(AUTO_RIGHT, true) : state;
        final BlockState relinked = glass.relink(base, world, pos);
        if (relinked == state) {
            return false;
        }
        world.setBlockState(pos, relinked, Block.NOTIFY_ALL);
        return true;
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final BlockState placed = getDefaultState()
                .with(FACING, FangsuPsdPlacement.facingOf(ctx))
                .with(AUTO_LEFT, true)
                .with(AUTO_RIGHT, true);
        return relink(placed, ctx.getWorld(), ctx.getBlockPos());
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORM_LEFT, FORM_RIGHT, AUTO_LEFT, AUTO_RIGHT);
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (!FangsuPsdInteract.isBrush(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (player.isSneaking()) {

            final int changed = refreshRun(world, pos, true);
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4F, 1.4F);
            player.sendMessage(Text.translatable("block.mtrlte.fangsu_psd_glass_auto.reconnect", changed),
                    true);
            return ActionResult.CONSUME;
        }
        final boolean leftHalf = hitLeftHalf(state, hit, pos);
        final BlockState next = cycleHalf(state, leftHalf);
        world.setBlockState(pos, next, Block.NOTIFY_ALL);

        refreshRun(world, pos, false);
        world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4F,
                1.0F + (leftHalf ? 0.0F : 0.1F));
        player.sendMessage(Text.translatable(leftHalf ? "block.mtrlte.fangsu_psd_glass_half.left"
                        : "block.mtrlte.fangsu_psd_glass_half.right")
                .append(Text.literal(": "))
                .append(Text.translatable(FangsuPsdGlassDef.langKey(
                        leftHalf ? leftKeyOf(next) : rightKeyOf(next)))), true);
        return ActionResult.CONSUME;
    }

    private static boolean hitLeftHalf(final BlockState state, final BlockHitResult hit, final BlockPos pos) {
        final Direction left = leftOf(state);
        final Vec3d at = hit.getPos();
        final double along = (at.x - (pos.getX() + 0.5D)) * left.getOffsetX()
                + (at.z - (pos.getZ() + 0.5D)) * left.getOffsetZ();
        return along >= 0.0D;
    }

    private BlockState cycleHalf(final BlockState state, final boolean leftHalf) {
        final int count = Math.min(MAX_FORMS,
                (leftHalf ? this.def.left() : this.def.right()).size());
        final IntProperty form = leftHalf ? FORM_LEFT : FORM_RIGHT;
        final BooleanProperty auto = leftHalf ? AUTO_LEFT : AUTO_RIGHT;
        if (count <= 0) {
            return state;
        }
        final boolean currentlyAuto = leftHalf ? isAutoLeft(state) : isAutoRight(state);
        if (currentlyAuto) {

            return state.with(auto, false).with(form, 0);
        }
        final int current = leftHalf ? leftFormOf(state) : rightFormOf(state);
        if (current + 1 < count) {
            return state.with(auto, false).with(form, current + 1);
        }

        return state.with(auto, true);
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new FangsuPsdGlassEntity(pos, state);
    }

    public static class FangsuPsdGlassEntity extends org.mtr.mapping.mapper.BlockEntityExtension {

        public FangsuPsdGlassEntity(final BlockPos pos, final BlockState state) {
            this(new org.mtr.mapping.holder.BlockPos(pos),
                    new org.mtr.mapping.holder.BlockState(state == null ? Blocks.AIR.getDefaultState() : state));
        }

        public FangsuPsdGlassEntity(final org.mtr.mapping.holder.BlockPos pos,
                                    final org.mtr.mapping.holder.BlockState state) {
            super(new org.mtr.mapping.holder.BlockEntityType<>(FangsuPsdBlocks.glassEntityType()), pos, state);
        }

        @Override
        public void writeCompoundTag(final org.mtr.mapping.holder.CompoundTag nbt) {

        }
    }
}
