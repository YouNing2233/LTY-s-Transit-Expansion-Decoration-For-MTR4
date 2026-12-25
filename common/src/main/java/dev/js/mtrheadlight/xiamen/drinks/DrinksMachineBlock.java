
package dev.js.mtrheadlight.xiamen.drinks;

import com.mojang.serialization.MapCodec;
import java.util.List;

import dev.js.mtrheadlight.bind.MtrBalance;
import dev.js.mtrheadlight.rawmodel.RawModelJson;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionUtil;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

public class DrinksMachineBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends DrinksMachineBlock> getCodec() {
        return createCodec(settings -> new DrinksMachineBlock(settings, this.top, this.tooltipKey, this.variant));
    }

    public enum Variant {

        SINGLE("drinks_machine", 0.0F),

        DOUBLE("drinks_machine_double", -8.0F);

        private final String idBase;

        private final float modelDx;

        Variant(final String idBase, final float modelDx) {
            this.idBase = idBase;
            this.modelDx = modelDx;
        }

        public String idBase() {
            return this.idBase;
        }

        public float modelDx() {
            return this.modelDx;
        }
    }

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    public static final BooleanProperty OPEN = BooleanProperty.of("open");

    public static final int TOP_LUMINANCE = 10;

    public static final int BOTTOM_LUMINANCE = 6;

    public static final int PRICE = 3;

    public static final int OPEN_TICKS = 20;

    public static final String TOP_MODEL = "drinks_machine_top";

    public static final String BOTTOM_CLOSED_MODEL = "drinks_machine_bottom_closed";

    public static final String BOTTOM_OPENED_MODEL = "drinks_machine_bottom_opened";

    private static final float[] FALLBACK_BOX = {0.0F, 0.0F, 0.0F, 16.0F, 16.0F, 16.0F};

    private final VoxelShape[] shapes = new VoxelShape[4];

    private final String tooltipKey;

    private final boolean top;

    private final Variant variant;

    public DrinksMachineBlock(final AbstractBlock.Settings settings, final boolean top, final String tooltipKey) {
        this(settings, top, tooltipKey, Variant.SINGLE);
    }

    public DrinksMachineBlock(final AbstractBlock.Settings settings, final boolean top, final String tooltipKey,
                              final Variant variant) {
        super(settings);
        this.top = top;
        this.tooltipKey = tooltipKey;
        this.variant = variant == null ? Variant.SINGLE : variant;

        final BlockState defaults = this.stateManager.getDefaultState().with(FACING, Direction.NORTH);
        this.setDefaultState(this.top ? defaults : defaults.with(OPEN, false));

        final float[] raw = this.top ? boxOrFallback(TOP_MODEL) : boxOrFallback(BOTTOM_CLOSED_MODEL);
        final float dx = this.variant.modelDx();
        final float[] box = {raw[0] + dx, raw[1], raw[2], raw[3] + dx, raw[4], raw[5]};
        for (int i = 0; i < 4; i++) {
            this.shapes[i] = rotatedBox(box, i);
        }
    }

    public Variant variant() {
        return this.variant;
    }

    public float modelDx() {
        return this.variant.modelDx();
    }

    public boolean isTop() {
        return this.top;
    }

    public static String rawModel(final BlockState state) {
        if (isTopState(state)) {
            return TOP_MODEL;
        }
        return state.contains(OPEN) && state.get(OPEN) ? BOTTOM_OPENED_MODEL : BOTTOM_CLOSED_MODEL;
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        if (!this.top) {
            builder.add(OPEN);
        }
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return this.shapes[quarterTurns(state.get(FACING))];
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        return this.shapes[quarterTurns(state.get(FACING))];
    }

    private static float[] boxOrFallback(final String model) {
        final float[] bounds = RawModelJson.bounds(RawModelJson.id(model));
        return bounds == null ? FALLBACK_BOX : bounds;
    }

    private static VoxelShape rotatedBox(final float[] b, final int quarterTurns) {
        final double x1 = b[0];
        final double y1 = b[1];
        final double z1 = b[2];
        final double x2 = b[3];
        final double y2 = b[4];
        final double z2 = b[5];
        return switch (quarterTurns & 3) {
            case 1 -> box(16.0D - z2, y1, x1, 16.0D - z1, y2, x2);
            case 2 -> box(16.0D - x2, y1, 16.0D - z2, 16.0D - x1, y2, 16.0D - z1);
            case 3 -> box(z1, y1, 16.0D - x2, z2, y2, 16.0D - x1);
            default -> box(x1, y1, z1, x2, y2, z2);
        };
    }

    private static VoxelShape box(final double x1, final double y1, final double z1,
                                  final double x2, final double y2, final double z2) {
        return Block.createCuboidShape(x1, y1, z1, x2, y2, z2);
    }

    private static int quarterTurns(final Direction facing) {
        return switch (facing) {
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> 0;
        };
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new DrinksMachineBlockEntity(pos, state);
    }

    private static boolean free(final BlockState state) {
        return state.isAir() || state.isReplaceable();
    }

    private static boolean isTopState(final BlockState state) {
        return state.getBlock() instanceof DrinksMachineBlock block && block.top;
    }

    private static boolean isBottomState(final BlockState state) {
        return state.getBlock() instanceof DrinksMachineBlock block && !block.top;
    }

    private BlockState bottomState(final Direction facing) {
        return DrinksMachineObjects.bottom(this.variant).getDefaultState().with(FACING, facing).with(OPEN, false);
    }

    private BlockState topState(final Direction facing) {
        return DrinksMachineObjects.top(this.variant).getDefaultState().with(FACING, facing);
    }

    private boolean isMyTop(final BlockState state) {
        return state.getBlock() instanceof DrinksMachineBlock block && block.top && block.variant == this.variant;
    }

    private boolean isMyBottom(final BlockState state) {
        return state.getBlock() instanceof DrinksMachineBlock block && !block.top && block.variant == this.variant;
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final World world = ctx.getWorld();
        final BlockPos pos = ctx.getBlockPos();
        if (pos.getY() >= world.getTopY() - 1) {

            return null;
        }
        final Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();

        if (this.top) {

            return free(world.getBlockState(pos.down())) ? this.getDefaultState().with(FACING, facing) : null;
        }

        if (!free(world.getBlockState(pos.up()))) {
            return null;
        }
        return this.getDefaultState().with(FACING, facing).with(OPEN, false);
    }

    @Override
    public void onPlaced(final World world, final BlockPos pos, final BlockState state,
                         final LivingEntity placer, final ItemStack itemStack) {
        if (world.isClient) {
            return;
        }
        final Direction facing = state.get(FACING);
        if (this.top) {
            final BlockPos below = pos.down();
            if (free(world.getBlockState(below))) {
                world.setBlockState(below, bottomState(facing), Block.NOTIFY_ALL);
            }
            return;
        }
        final BlockPos above = pos.up();
        if (!isMyTop(world.getBlockState(above)) && free(world.getBlockState(above))) {
            world.setBlockState(above, topState(facing), Block.NOTIFY_ALL);
        }
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final WorldView world, final BlockPos pos) {
        return pos.getY() < world.getTopY() - 1 && pos.getY() > world.getBottomY();
    }

    @Override
    public BlockState getStateForNeighborUpdate(final BlockState state, final Direction direction,
                                                final BlockState neighborState, final WorldAccess world,
                                                final BlockPos pos, final BlockPos neighborPos) {
        if (this.top) {
            if (direction == Direction.DOWN && !isMyBottom(neighborState)) {
                return Blocks.AIR.getDefaultState();
            }
        } else if (direction == Direction.UP && !isMyTop(neighborState)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    private static Potion pickGlobalPotion(final World world, final Random random) {
        try {
            final net.minecraft.server.MinecraftServer server = world.getServer();
            if (server == null) {
                return null;
            }
            final java.util.Set<String> ids = dev.js.mtrheadlight.dashboard.DashboardState.get(server)
                    .get().drinkPresets();
            if (ids.isEmpty()) {
                return null;
            }
            final java.util.List<DrinksMachinePotions.Preset> pool = new java.util.ArrayList<>();
            for (final String id : ids) {
                for (final DrinksMachinePotions.Preset preset : DrinksMachinePotions.Preset.values()) {
                    if (preset.id().equals(id)) {
                        pool.add(preset);
                    }
                }
            }
            if (pool.isEmpty()) {
                return null;
            }
            return pool.get(random.nextInt(pool.size())).pick(random);
        } catch (final Throwable ignored) {
            return null;
        }
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }

        final BlockPos base = this.top ? pos.down() : pos;
        final BlockState baseState = world.getBlockState(base);
        if (!isBottomState(baseState)) {

            return ActionResult.PASS;
        }

        final ItemStack held = player.getStackInHand(hand);

        if (held.isOf(org.mtr.mod.Items.BRUSH.get().data)) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            final DrinksMachineBlockEntity entity = blockEntity(world, base);
            if (entity == null) {
                return ActionResult.SUCCESS;
            }
            final DrinksMachinePotions.Preset next = entity.getPreset().next();
            entity.setPreset(next);
            player.sendMessage(Text.translatable("message.mtrlte.drinks_machine.preset", next.displayName()), true);
            return ActionResult.SUCCESS;
        }

        if (!held.isEmpty()) {
            return ActionResult.PASS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (baseState.get(OPEN)) {
            player.sendMessage(Text.translatable("message.mtrlte.drinks_machine.open_busy"), true);
            return ActionResult.SUCCESS;
        }

        final int balance = MtrBalance.get(world, player);
        if (balance < PRICE) {

            player.sendMessage(Text.translatable("message.mtrlte.drinks_machine.no_money", balance, PRICE), true);
            return ActionResult.SUCCESS;
        }

        final DrinksMachineBlockEntity entity = blockEntity(world, base);
        final DrinksMachinePotions.Preset preset = entity == null
                ? DrinksMachinePotions.Preset.MIXED : entity.getPreset();
        final Random random = world.getRandom();

        Potion globalPick = pickGlobalPotion(world, random);
        final Potion potion = globalPick != null ? globalPick : preset.pick(random);
        final ItemStack bottle = new ItemStack(Items.POTION);
        PotionUtil.setPotion(bottle, potion);

        final int after = MtrBalance.add(world, player, -PRICE);
        if (after != balance - PRICE) {
            player.sendMessage(Text.translatable("message.mtrlte.drinks_machine.no_money", balance, PRICE), true);
            return ActionResult.SUCCESS;
        }

        final Text potionName = bottle.getName();
        if (!player.getInventory().insertStack(bottle)) {
            player.dropItem(bottle, false);
        }

        world.playSound(null, base, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.9F, 1.4F);
        world.playSound(null, base, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.BLOCKS, 0.7F, 1.2F);
        world.setBlockState(base, baseState.with(OPEN, true), Block.NOTIFY_ALL);
        world.scheduleBlockTick(base, DrinksMachineObjects.bottom(this.variant), OPEN_TICKS);

        player.sendMessage(Text.translatable("message.mtrlte.drinks_machine.bought", potionName, after), true);
        return ActionResult.SUCCESS;
    }

    @Override
    public void scheduledTick(final BlockState state, final ServerWorld world, final BlockPos pos,
                              final Random random) {
        if (!this.top && state.contains(OPEN) && state.get(OPEN)) {
            world.setBlockState(pos, state.with(OPEN, false), Block.NOTIFY_ALL);
        }
    }

    private static DrinksMachineBlockEntity blockEntity(final World world, final BlockPos base) {
        return world.getBlockEntity(base) instanceof DrinksMachineBlockEntity entity ? entity : null;
    }

    @Override
    public void appendTooltip(final ItemStack stack, final BlockView world,
                              final List<Text> tooltip, final TooltipContext context) {

        tooltip.add(Text.translatable(this.tooltipKey).formatted(Formatting.GRAY));
    }
}
