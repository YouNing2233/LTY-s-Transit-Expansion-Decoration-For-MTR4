
package dev.js.mtrheadlight.xiamen.pids;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.mtr.mapping.holder.BlockHitResult;
import org.mtr.mapping.holder.Hand;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.VoxelShape;
import org.mtr.mapping.holder.WorldAccess;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.tool.HolderBase;
import org.mtr.mod.block.BlockPIDSBase;
import org.mtr.mod.block.IBlock;
import org.mtr.mapping.mapper.DirectionHelper;

public class PidsXiamenBlock extends BlockPIDSBase {

    public static final BiPredicate<org.mtr.mapping.holder.World, org.mtr.mapping.holder.BlockPos> MAPPED_CAN_STORE =
            (world, pos) -> canStoreData(world.data, pos.data);

    public static final BiFunction<org.mtr.mapping.holder.World, org.mtr.mapping.holder.BlockPos, org.mtr.mapping.holder.BlockPos> MAPPED_DATA_POS =
            (world, pos) -> new org.mtr.mapping.holder.BlockPos(dataPos(world.data, pos.data));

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
        super(PidsXiamenLayout.rowsOf(kind == Kind.BRT), MAPPED_CAN_STORE, MAPPED_DATA_POS);
        this.kind = kind;
    }

    public Kind kind() {
        return this.kind;
    }

    @Override
    public void addBlockProperties(final List<HolderBase<?>> properties) {
        super.addBlockProperties(properties);
        properties.add(FACING);
    }

    @Override
    public BlockEntityExtension createBlockEntity(final org.mtr.mapping.holder.BlockPos pos,
                                                 final org.mtr.mapping.holder.BlockState state) {
        return new PidsXiamenBlockEntity(pos, state, this.kind);
    }

    @Override
    public org.mtr.mapping.holder.BlockState getPlacementState2(final ItemPlacementContext ctx) {
        final org.mtr.mapping.holder.Direction direction = ctx.getPlayerFacing().getOpposite();
        return IBlock.isReplaceable(ctx, direction, 2)
                ? getDefaultState2().with(new Property<>(FACING.data), direction.data) : null;
    }

    @Override
    public void onPlaced2(final org.mtr.mapping.holder.World world,
                          final org.mtr.mapping.holder.BlockPos pos,
                          final org.mtr.mapping.holder.BlockState state,
                          final org.mtr.mapping.holder.LivingEntity placer,
                          final org.mtr.mapping.holder.ItemStack itemStack) {
        if (!world.isClient()) {
            final org.mtr.mapping.holder.Direction direction = IBlock.getStatePropertySafe(state, FACING);
            world.setBlockState(pos.offset(direction), getDefaultState2()
                    .with(new Property<>(FACING.data), direction.getOpposite().data), 3);
            world.updateNeighbors(pos, org.mtr.mapping.holder.Blocks.getAirMapped());
            state.updateNeighbors(new WorldAccess(world.data), pos, 3);
            PidsCopy.applyOnPlace(world.data, pos.data, (ItemStack) itemStack.data);
        }
    }

    @Override
    public VoxelShape getCullingShape2(final org.mtr.mapping.holder.BlockState state,
                                       final org.mtr.mapping.holder.BlockView world,
                                       final org.mtr.mapping.holder.BlockPos pos) {
        return org.mtr.mapping.holder.VoxelShapes.empty();
    }

    @Override
    public org.mtr.mapping.holder.ActionResult onUse2(final org.mtr.mapping.holder.BlockState state,
                                                      final org.mtr.mapping.holder.World world,
                                                      final org.mtr.mapping.holder.BlockPos pos,
                                                      final PlayerEntity player,
                                                      final Hand hand,
                                                      final BlockHitResult hit) {
        final net.minecraft.entity.player.PlayerEntity vanilla = (net.minecraft.entity.player.PlayerEntity) player.data;
        if (vanilla.isHolding(org.mtr.mod.Items.BRUSH.get().data)) {
            if (world.isClient()) {
                return org.mtr.mapping.holder.ActionResult.SUCCESS;
            }
            if (vanilla instanceof ServerPlayerEntity serverPlayer
                    && dev.architectury.networking.NetworkManager.canPlayerReceive(
                            serverPlayer, PidsXiamenNet.ID)) {
                PidsXiamenNet.openScreen(serverPlayer, world.data, pos.data);
                return org.mtr.mapping.holder.ActionResult.SUCCESS;
            }
            return super.onUse2(state, world, pos, player, hand, hit);
        }
        return super.onUse2(state, world, pos, player, hand, hit);
    }

    @Override
    public void onBreak2(final org.mtr.mapping.holder.World world,
                         final org.mtr.mapping.holder.BlockPos pos,
                         final org.mtr.mapping.holder.BlockState state,
                         final PlayerEntity player) {
        if (!world.isClient()) {
            PLAYER_BREAK.set(Boolean.TRUE);
            dropOne(world.data, pos.data, (net.minecraft.entity.player.PlayerEntity) player.data);
            removePartner(world.data, pos.data, (net.minecraft.entity.player.PlayerEntity) player.data);
        }
        super.onBreak2(world, pos, state, player);
    }

    private static final ThreadLocal<Boolean> PLAYER_BREAK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private void dropOne(final World world, final BlockPos pos,
                         final net.minecraft.entity.player.PlayerEntity player) {
        if (player != null && player.getAbilities().creativeMode) {
            return;
        }
        Block.dropStack(world, pos, new ItemStack(this));
    }

    @Override
    public void onStateReplaced2(final org.mtr.mapping.holder.BlockState state,
                                 final org.mtr.mapping.holder.World world,
                                 final org.mtr.mapping.holder.BlockPos pos,
                                 final org.mtr.mapping.holder.BlockState newState,
                                 final boolean moved) {
        super.onStateReplaced2(state, world, pos, newState, moved);
        if (world.isClient() || newState.isOf(new org.mtr.mapping.holder.Block(this))) {
            return;
        }
        if (PLAYER_BREAK.get()) {
            PLAYER_BREAK.set(Boolean.FALSE);
            removePartnerFromState(world.data, pos.data, state.data, null);
            return;
        }
        if (!clearingPartner && canStoreData(state.data)) {
            Block.dropStack(world.data, pos.data, new ItemStack(this));
        }
        removePartnerFromState(world.data, pos.data, state.data, null);
    }

    private static boolean clearingPartner;

    private void removePartner(final World world, final BlockPos pos,
                               final net.minecraft.entity.player.PlayerEntity player) {
        if (clearingPartner) {
            return;
        }
        removePartnerAt(world, pos, world.getBlockState(pos), player);
    }

    private void removePartnerFromState(final World world, final BlockPos pos,
                                        final net.minecraft.block.BlockState oldState,
                                        final net.minecraft.entity.player.PlayerEntity player) {
        if (clearingPartner) {
            return;
        }
        removePartnerAt(world, pos, oldState, player);
    }

    private void removePartnerAt(final World world, final BlockPos pos,
                                 final net.minecraft.block.BlockState state,
                                 final net.minecraft.entity.player.PlayerEntity player) {
        if (clearingPartner || state == null || !(state.getBlock() instanceof PidsXiamenBlock)) {
            return;
        }
        final Direction facing = state.get(net.minecraft.block.HorizontalFacingBlock.FACING);
        if (facing == null) {
            return;
        }
        final BlockPos partnerPos = pos.offset(facing);
        if (world.getBlockState(partnerPos).getBlock() != state.getBlock()) {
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
        return canStoreData(world.getBlockState(pos));
    }

    public static boolean canStoreData(final net.minecraft.block.BlockState state) {
        if (state == null || !(state.getBlock() instanceof PidsXiamenBlock)) {
            return false;
        }
        final Direction facing = state.get(net.minecraft.block.HorizontalFacingBlock.FACING);
        return facing == Direction.SOUTH || facing == Direction.WEST;
    }

    public static BlockPos dataPos(final BlockView world, final BlockPos pos) {
        if (canStoreData(world, pos)) {
            return pos;
        }
        final net.minecraft.block.BlockState state = world.getBlockState(pos);
        if (state == null || !(state.getBlock() instanceof PidsXiamenBlock)) {
            return pos;
        }
        final Direction facing = state.get(net.minecraft.block.HorizontalFacingBlock.FACING);
        return facing == null ? pos : pos.offset(facing);
    }
}
