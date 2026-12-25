package dev.js.mtrheadlight.security;

import com.mojang.serialization.MapCodec;
import java.util.List;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class LiquidScannerBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends LiquidScannerBlock> getCodec() {
        return createCodec(settings -> new LiquidScannerBlock());
    }

    public enum Result implements StringIdentifiable {

        NONE("none"),

        GREEN("green"),

        RED("red");

        private final String id;

        Result(final String id) {
            this.id = id;
        }

        @Override
        public String asString() {
            return this.id;
        }
    }

    public static final EnumProperty<Result> RESULT = EnumProperty.of("result", Result.class);

    public static final int LAMP_TICKS = 60;

    private static final double MIN_X = 3.0D;
    private static final double MAX_X = 13.0D;
    private static final double MIN_Z = 2.0D;
    private static final double MAX_Z = 14.0D;

    private static final double MIN_Y = 0.0D;
    private static final double MAX_Y = 8.66875D;

    private static final VoxelShape SHAPE_NORTH = rotatedBox(90);
    private static final VoxelShape SHAPE_EAST = rotatedBox(180);
    private static final VoxelShape SHAPE_SOUTH = rotatedBox(270);

    private static final VoxelShape SHAPE_WEST = rotatedBox(0);

    public LiquidScannerBlock() {

        super(AbstractBlock.Settings.create()
                .mapColor(MapColor.IRON_GRAY)
                .strength(3.5F)
                .sounds(BlockSoundGroup.METAL)
                .requiresTool()
                .nonOpaque());

        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(RESULT, Result.NONE));
    }

    private static VoxelShape box(final double x1, final double x2, final double z1, final double z2) {
        return Block.createCuboidShape(x1, MIN_Y, z1, x2, MAX_Y, z2);
    }

    private static VoxelShape rotatedBox(final int yRotation) {
        switch (((yRotation % 360) + 360) % 360) {
            case 90:
                return box(16.0D - MAX_Z, 16.0D - MIN_Z, MIN_X, MAX_X);
            case 180:
                return box(16.0D - MAX_X, 16.0D - MIN_X, 16.0D - MAX_Z, 16.0D - MIN_Z);
            case 270:
                return box(MIN_Z, MAX_Z, 16.0D - MAX_X, 16.0D - MIN_X);
            case 0:
            default:
                return box(MIN_X, MAX_X, MIN_Z, MAX_Z);
        }
    }

    private static VoxelShape shapeFor(final Direction facing) {
        switch (facing) {
            case EAST:
                return SHAPE_EAST;
            case SOUTH:
                return SHAPE_SOUTH;
            case WEST:
                return SHAPE_WEST;
            case NORTH:
            default:

                return SHAPE_NORTH;
        }
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, RESULT);
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        return getDefaultState().with(FACING, facing);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new LiquidScannerBlockEntity(pos, state);
    }

    public static final Identifier LIQUID_LAVA = new Identifier("mtrlte", "liquid/lava");
    public static final Identifier LIQUID_WATER = new Identifier("mtrlte", "liquid/water");
    public static final Identifier LIQUID_MILK = new Identifier("mtrlte", "liquid/milk");
    public static final Identifier LIQUID_HONEY = new Identifier("mtrlte", "liquid/honey");
    public static final Identifier LIQUID_COD = new Identifier("mtrlte", "liquid/cod");
    public static final Identifier LIQUID_SALMON = new Identifier("mtrlte", "liquid/salmon");
    public static final Identifier LIQUID_PUFFERFISH = new Identifier("mtrlte", "liquid/pufferfish");
    public static final Identifier LIQUID_TROPICAL_FISH = new Identifier("mtrlte", "liquid/tropical_fish");
    public static final Identifier LIQUID_AXOLOTL = new Identifier("mtrlte", "liquid/axolotl");
    public static final Identifier LIQUID_TADPOLE = new Identifier("mtrlte", "liquid/tadpole");

    public static final List<Identifier> EXTRA_LIQUIDS = List.of(
            LIQUID_LAVA,
            LIQUID_WATER,
            LIQUID_MILK,
            LIQUID_HONEY,
            LIQUID_COD,
            LIQUID_SALMON,
            LIQUID_PUFFERFISH,
            LIQUID_TROPICAL_FISH,
            LIQUID_AXOLOTL,
            LIQUID_TADPOLE);

    public static Identifier liquidId(final ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        final Item item = stack.getItem();
        if (item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
            final Potion potion = PotionUtil.getPotion(stack);
            return potion == null ? null : Registries.POTION.getId(potion);
        }
        if (item == Items.LAVA_BUCKET) {
            return LIQUID_LAVA;
        }
        if (item == Items.WATER_BUCKET) {
            return LIQUID_WATER;
        }
        if (item == Items.MILK_BUCKET) {
            return LIQUID_MILK;
        }
        if (item == Items.HONEY_BOTTLE) {
            return LIQUID_HONEY;
        }
        if (item == Items.COD_BUCKET) {
            return LIQUID_COD;
        }
        if (item == Items.SALMON_BUCKET) {
            return LIQUID_SALMON;
        }
        if (item == Items.PUFFERFISH_BUCKET) {
            return LIQUID_PUFFERFISH;
        }
        if (item == Items.TROPICAL_FISH_BUCKET) {
            return LIQUID_TROPICAL_FISH;
        }
        if (item == Items.AXOLOTL_BUCKET) {
            return LIQUID_AXOLOTL;
        }
        if (item == Items.TADPOLE_BUCKET) {
            return LIQUID_TADPOLE;
        }
        return null;
    }

    public static boolean isLiquid(final ItemStack stack) {
        return liquidId(stack) != null;
    }

    public static boolean isConfiscatedByDefault(final ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() == Items.LAVA_BUCKET;
    }

    public static boolean isHarmful(final ItemStack stack) {
        return PotionUtil.getPotionEffects(stack).stream()
                .map(StatusEffectInstance::getEffectType)
                .anyMatch(effect -> effect.getCategory() == StatusEffectCategory.HARMFUL);
    }

    private static java.util.Set<String> globalLiquids(final World world) {
        try {
            final net.minecraft.server.MinecraftServer server = world.getServer();
            if (server != null) {
                return dev.js.mtrheadlight.dashboard.DashboardState.get(server).get().liquidConfiscate();
            }
        } catch (final Throwable ignored) {

        }
        return java.util.Collections.emptySet();
    }

    private void showLamp(final World world, final BlockPos pos, final BlockState state,
                          final Result result) {
        if (!(world instanceof ServerWorld)) {
            return;
        }
        world.setBlockState(pos, state.with(RESULT, result), Block.NOTIFY_ALL);
        world.scheduleBlockTick(pos, this, LAMP_TICKS);
    }

    @Override
    public void scheduledTick(final BlockState state, final ServerWorld world, final BlockPos pos,
                              final Random random) {
        if (state.get(RESULT) != Result.NONE) {
            world.setBlockState(pos, state.with(RESULT, Result.NONE), Block.NOTIFY_ALL);
        }
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        final ItemStack held = player.getStackInHand(hand);

        if (held.isOf(org.mtr.mod.Items.BRUSH.get().data)) {

            if (world.isClient || !(player instanceof ServerPlayerEntity serverPlayer)) {
                return ActionResult.SUCCESS;
            }
            LiquidScannerNet.sendOpen(serverPlayer, pos,
                    world.getBlockEntity(pos) instanceof LiquidScannerBlockEntity entity ? entity : null);
            return ActionResult.SUCCESS;
        }

        if (!isLiquid(held)) {
            return ActionResult.PASS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        final LiquidScannerBlockEntity entity =
                world.getBlockEntity(pos) instanceof LiquidScannerBlockEntity be ? be : null;
        boolean confiscate;
        final java.util.Set<String> globalLiquids = globalLiquids(world);
        if (!globalLiquids.isEmpty()) {
            final Identifier liquid = liquidId(held);
            confiscate = liquid != null && globalLiquids.contains(liquid.toString());
        } else {
            confiscate = entity == null
                    ? isHarmful(held) || isConfiscatedByDefault(held)
                    : entity.shouldConfiscate(held);
        }

        if (confiscate) {

            held.decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 0.8F, 0.7F);
            player.sendMessage(Text.translatable("message.mtrlte.liquid_scanner.confiscated"), true);
            showLamp(world, pos, state, Result.RED);
            return ActionResult.CONSUME;
        }

        final ItemStack scanned = held.copyWithCount(1);
        held.decrement(1);
        if (!player.getInventory().insertStack(scanned)) {
            player.dropItem(scanned, false);
        }
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                SoundCategory.BLOCKS, 1.0F, 1.4F);
        player.sendMessage(Text.translatable("message.mtrlte.liquid_scanner.approved"), true);
        showLamp(world, pos, state, Result.GREEN);
        return ActionResult.CONSUME;
    }
}
