
package dev.js.mtrheadlight.xiamen.esb;

import dev.js.mtrheadlight.platform.RegistryCompat;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class XiamenEmergencyButton extends HorizontalFacingBlock {

    @Override
    protected MapCodec<? extends XiamenEmergencyButton> getCodec() {
        return createCodec(XiamenEmergencyButton::new);
    }

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    public static final Identifier BELL_ID = new Identifier("mtrlte", "esb_bell");

    public static SoundEvent BELL;

    private static boolean soundRegistered;

    public static void registerSound() {
        if (soundRegistered) {
            return;
        }
        soundRegistered = true;
        BELL = dev.js.mtrheadlight.platform.RegistryCompat.register(Registries.SOUND_EVENT, BELL_ID,
                SoundEvent.of(BELL_ID));
    }

    public XiamenEmergencyButton(final AbstractBlock.Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {

        final Direction side = ctx.getSide();
        final Direction facing = side.getAxis().isHorizontal()
                ? side
                : ctx.getHorizontalPlayerFacing().getOpposite();
        return this.getDefaultState().with(FACING, facing);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            if (player instanceof net.minecraft.client.network.ClientPlayerEntity) {
                XiamenEsbClient.requestTrigger(pos);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(final World world, final BlockPos pos, final BlockState state, final PlayerEntity player) {
        if (!world.isClient && world instanceof ServerWorld serverWorld) {
            XiamenEsbDispatch.onBlockRemoved(serverWorld, pos,
                    player instanceof ServerPlayerEntity serverPlayer ? serverPlayer : null);
        }
        return super.onBreak(world, pos, state, player);
    }

    public static SoundEvent bell() {
        return BELL != null ? BELL : net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
    }

    private static VoxelShape shapeFor(final Direction facing) {
        return switch (facing) {
            case NORTH -> Block.createCuboidShape(5.5, 0.0, 15.8, 10.5, 16.0, 16.0);
            case EAST -> Block.createCuboidShape(0.0, 0.0, 5.5, 0.2, 16.0, 10.5);
            case WEST -> Block.createCuboidShape(15.8, 0.0, 5.5, 16.0, 16.0, 10.5);
            default -> Block.createCuboidShape(5.5, 0.0, 0.0, 10.5, 16.0, 0.2);
        };
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }
}
