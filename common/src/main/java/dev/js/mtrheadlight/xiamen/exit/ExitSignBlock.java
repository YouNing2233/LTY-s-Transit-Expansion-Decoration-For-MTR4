
package dev.js.mtrheadlight.xiamen.exit;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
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

public class ExitSignBlock extends Block {

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final IntProperty ARROW = IntProperty.of("arrow", 0, 2);

    private static VoxelShape shapeFor(final Direction facing) {
        return switch (facing) {
            case SOUTH -> Block.createCuboidShape(4.5, 4.0, 0.0, 11.5, 7.0, 0.5);
            case NORTH -> Block.createCuboidShape(4.5, 4.0, 15.5, 11.5, 7.0, 16.0);
            case EAST -> Block.createCuboidShape(0.0, 4.0, 4.5, 0.5, 7.0, 11.5);
            default -> Block.createCuboidShape(15.5, 4.0, 4.5, 16.0, 7.0, 11.5);
        };
    }

    public ExitSignBlock(final Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH).with(ARROW, 0));
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, ARROW);
    }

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
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return shapeFor(state.get(FACING));
    }

    @Override
    public boolean isTransparent(final BlockState state, final BlockView world, final BlockPos pos) {
        return true;
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (!player.isHolding(org.mtr.mod.Items.BRUSH.get().data)) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            final int arrow = (state.get(ARROW) + 1) % 3;
            world.setBlockState(pos, state.with(ARROW, arrow), Block.NOTIFY_ALL);
            if (player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer) {
                serverPlayer.sendMessage(Text.translatable("message.mtrlte.exit_sign.arrow."
                        + arrow), true);
            }
        }
        return ActionResult.success(world.isClient);
    }

    @Override
    public BlockState rotate(final BlockState state, final net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(final BlockState state, final net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

}
