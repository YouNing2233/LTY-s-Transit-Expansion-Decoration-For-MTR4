
package dev.js.mtrheadlight.xiamen.pids;

import mtr.block.BlockPIDSBaseHorizontal;
import mtr.block.IBlock;
import mtr.mappings.BlockEntityMapper;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.Identifier;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class PidsXiamenBlock extends BlockPIDSBaseHorizontal {

    @Override
    public void onPlaced(final net.minecraft.world.World world, final BlockPos pos,
                         final BlockState state, final net.minecraft.entity.LivingEntity placer,
                         final net.minecraft.item.ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient) {
            PidsCopy.applyOnPlace(world, pos, stack);
        }
    }

    public enum Kind {

        METRO("pids_xiamen_metro", "block/pids_xiamen_metro"),
        BRT("pids_xiamen_brt", "block/pids_xiamen_brt");

        private final String id;
        private final String texturePath;

        Kind(final String id, final String texturePath) {
            this.id = id;
            this.texturePath = texturePath;
        }

        public String id() {
            return this.id;
        }

        public Identifier screenTexture() {
            return new Identifier(PidsXiamenObjects.NAMESPACE, "textures/" + this.texturePath + ".png");
        }

        public Identifier itemTexture() {
            return new Identifier(PidsXiamenObjects.NAMESPACE, this.texturePath.replace("block/", "item/"));
        }
    }

    private final Kind kind;

    public PidsXiamenBlock(final Kind kind) {
        super();
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    @Override
    public BlockEntityMapper createBlockEntity(final BlockPos pos, final BlockState state) {

        return new PidsXiamenBlockEntity(pos, state == null ? getDefaultState() : state);
    }

    @Override
    public VoxelShape getCullingShape(final BlockState state, final BlockView world, final BlockPos pos) {
        return VoxelShapes.empty();
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (player.isHolding(mtr.Items.BRUSH.get())) {
            if (world.isClient) {

                return ActionResult.SUCCESS;
            }
            if (player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer
                    && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(
                            serverPlayer, PidsXiamenNet.ID)) {
                PidsXiamenNet.openScreen(serverPlayer, world, pos);
                return ActionResult.SUCCESS;
            }

            return super.onUse(state, world, pos, player, hand, hit);
        }
        return super.onUse(state, world, pos, player, hand, hit);
    }

    @Override
    public void onBreak(final World world, final BlockPos pos, final BlockState state,
                        final PlayerEntity player) {
        if (!world.isClient) {

            PLAYER_BREAK.set(Boolean.TRUE);
            dropOne(world, pos, player);
            removePartner(world, pos, player);
        }
        super.onBreak(world, pos, state, player);
    }

    private static final ThreadLocal<Boolean> PLAYER_BREAK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private void dropOne(final World world, final BlockPos pos, final PlayerEntity player) {
        if (player != null && player.getAbilities().creativeMode) {
            return;
        }
        Block.dropStack(world, pos, new ItemStack(this));
    }

    @Override
    public void onStateReplaced(final BlockState state, final World world, final BlockPos pos,
                                final BlockState newState, final boolean moved) {
        super.onStateReplaced(state, world, pos, newState, moved);
        if (world.isClient || newState.isOf(this)) {
            return;
        }

        if (PLAYER_BREAK.get()) {
            PLAYER_BREAK.set(Boolean.FALSE);
            removePartner(world, pos, null);
            return;
        }

        if (!clearingPartner && canStoreData(world, pos)) {
            Block.dropStack(world, pos, new ItemStack(this));
        }
        removePartner(world, pos, null);
    }

    private static boolean clearingPartner;

    private void removePartner(final World world, final BlockPos pos, final PlayerEntity player) {
        if (clearingPartner) {
            return;
        }
        final Direction facing = IBlock.getStatePropertySafe(world, pos, HorizontalFacingBlock.FACING);
        if (facing == null) {
            return;
        }
        final BlockPos partnerPos = pos.offset(facing);
        if (world.getBlockState(partnerPos).getBlock() != this) {
            return;
        }
        clearingPartner = true;
        try {
            world.breakBlock(partnerPos, false, player, 512);
        } catch (Throwable t) {

            world.setBlockState(partnerPos, Blocks.AIR.getDefaultState(),
                    Block.NOTIFY_ALL | Block.SKIP_DROPS);
        } finally {
            clearingPartner = false;
        }
    }

    public static boolean canStoreData(final BlockView world, final BlockPos pos) {
        final Direction facing = IBlock.getStatePropertySafe(world, pos, HorizontalFacingBlock.FACING);
        return facing == Direction.SOUTH || facing == Direction.WEST;
    }

    public static BlockPos dataPos(final BlockView world, final BlockPos pos) {
        if (canStoreData(world, pos)) {
            return pos;
        }
        final Direction facing = IBlock.getStatePropertySafe(world, pos, HorizontalFacingBlock.FACING);
        return facing == null ? pos : pos.offset(facing);
    }
}
