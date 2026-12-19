
package dev.js.mtrheadlight.xiamen.pids;

import com.mojang.serialization.MapCodec;
import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class PsdLcdBlock extends HorizontalFacingBlock implements BlockEntityProvider {

    @Override
    protected MapCodec<? extends PsdLcdBlock> getCodec() {
        return createCodec(PsdLcdBlock::new);
    }

    public static final String ID = "psd_lcd_xiamen";

    public static final int MAX_SEGMENTS = 32;

    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    public static final BooleanProperty HALF_CUT = BooleanProperty.of("half_cut");

    private static final float PANEL_Z0 = PsdLcdLayout.PANEL_Z0_PX;
    private static final float PANEL_Z1 = PANEL_Z0 + PsdLcdLayout.BOARD_THICKNESS_PX;

    public static final float CUT_BOTTOM_Y_PX = 7.5F;

    public PsdLcdBlock(final Settings settings) {
        super(settings);
        this.setDefaultState(this.getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(HALF_CUT, false));
    }

    @Override
    protected void appendProperties(final StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF_CUT);
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world,
                                        final BlockPos pos, final ShapeContext context) {
        return outline(state.get(FACING), isCut(state));
    }

    public static boolean isCut(final BlockState state) {
        return state != null && state.contains(HALF_CUT) && state.get(HALF_CUT);
    }

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world,
                                      final BlockPos pos, final ShapeContext context) {
        return outline(state.get(FACING), isCut(state));
    }

    private static VoxelShape outline(final Direction facing, final boolean cut) {

        final float y0 = cut ? CUT_BOTTOM_Y_PX : 0.0F;
        final float y1 = 16.0F;
        final float z0 = PANEL_Z0;
        final float z1 = PANEL_Z1;
        return switch (facing == null ? Direction.NORTH : facing) {
            case EAST -> Block.createCuboidShape(16.0D - z1, y0, 0.0D, 16.0D - z0, y1, 16.0D);
            case SOUTH -> Block.createCuboidShape(0.0D, y0, 16.0D - z1, 16.0D, y1, 16.0D - z0);
            case WEST -> Block.createCuboidShape(z0, y0, 0.0D, z1, y1, 16.0D);
            default -> Block.createCuboidShape(0.0D, y0, z0, 16.0D, y1, z1);
        };
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public boolean canPlaceAt(final BlockState state, final net.minecraft.world.WorldView world,
                              final BlockPos pos) {
        return true;
    }

    @Override
    public BlockState getPlacementState(final ItemPlacementContext ctx) {
        final Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        return this.getDefaultState().with(FACING, facing);
    }

    @Override
    public org.mtr.mapping.mapper.BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
        return new PsdLcdBlockEntity(pos, state);
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (player.isHolding(org.mtr.mod.Items.BRUSH.get().data)) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            if (player instanceof ServerPlayerEntity serverPlayer
                    && ServerPlayNetworking.canSend(serverPlayer, PidsXiamenNet.ID)) {
                PidsXiamenNet.openScreenAt(serverPlayer, world, anchorOf(world, pos),
                        partnerOf(world, anchorOf(world, pos)));
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        }
        if (player.isHolding(Items.SHEARS)) {
            if (world.isClient) {
                return ActionResult.SUCCESS;
            }
            final boolean cut = !isCut(state);
            world.setBlockState(pos, state.with(HALF_CUT, cut), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS,
                    1.0F, 1.2F);

            return ActionResult.SUCCESS;
        }
        return super.onUse(state, world, pos, player, hand, hit);
    }

    private static Direction stateFacing(final BlockView world, final BlockPos pos) {
        final BlockState state = world.getBlockState(pos);
        return state.contains(FACING) ? state.get(FACING) : null;
    }

    public static boolean isLcd(final BlockState state) {
        return state.getBlock() instanceof PsdLcdBlock;
    }

    public static Direction stepOf(final Direction facing) {
        return facing.rotateYClockwise();
    }

    public static BlockPos anchorOf(final BlockView world, final BlockPos pos) {
        final Direction facing = stateFacing(world, pos);
        if (facing == null) {
            return pos;
        }
        final Direction step = stepOf(facing);
        BlockPos cursor = pos;
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            final BlockPos next = cursor.offset(step);
            if (!isLcd(world.getBlockState(next))) {
                return cursor;
            }
            cursor = next;
        }
        return cursor;
    }

    public static int lengthOf(final BlockView world, final BlockPos anchor) {
        final Direction facing = stateFacing(world, anchor);
        if (facing == null) {
            return 1;
        }
        final Direction back = stepOf(facing).getOpposite();
        int length = 1;
        BlockPos cursor = anchor;
        while (length < MAX_SEGMENTS) {
            final BlockPos next = cursor.offset(back);
            if (!isLcd(world.getBlockState(next))) {
                return length;
            }
            cursor = next;
            length++;
        }
        return length;
    }

    public static int indexOf(final BlockView world, final BlockPos pos) {
        final BlockPos anchor = anchorOf(world, pos);
        final Direction facing = stateFacing(world, pos);
        if (facing == null) {
            return 0;
        }
        final Direction back = stepOf(facing).getOpposite();
        BlockPos cursor = anchor;
        int index = 0;
        while (index < MAX_SEGMENTS && !cursor.equals(pos)) {
            cursor = cursor.offset(back);
            index++;
        }
        return index;
    }

    public static BlockPos partnerOf(final BlockView world, final BlockPos anchor) {
        final Direction facing = stateFacing(world, anchor);
        if (facing == null) {
            return anchor;
        }
        final BlockPos next = anchor.offset(stepOf(facing).getOpposite());
        return isLcd(world.getBlockState(next)) ? next : anchor;
    }

    public static List<BlockPos> run(final BlockView world, final BlockPos anchor) {
        final Direction facing = stateFacing(world, anchor);
        if (facing == null) {
            return List.of(anchor);
        }
        final Direction back = stepOf(facing).getOpposite();
        final int length = lengthOf(world, anchor);
        final BlockPos[] out = new BlockPos[length];
        for (int i = 0; i < length; i++) {
            out[i] = anchor.offset(back, i);
        }
        return List.of(out);
    }
}
