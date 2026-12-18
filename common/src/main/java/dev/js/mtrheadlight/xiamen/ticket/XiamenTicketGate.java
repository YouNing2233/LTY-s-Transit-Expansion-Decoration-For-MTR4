
package dev.js.mtrheadlight.xiamen.ticket;

import mtr.block.BlockTicketBarrier;
import mtr.block.IBlock;
import mtr.data.TicketSystem;
import mtr.mappings.Utilities;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class XiamenTicketGate extends BlockTicketBarrier implements BlockEntityProvider {

    private final boolean entrance;

    private final String rawModel;

    public XiamenTicketGate(final boolean isEntrance, final String rawModel) {
        super(isEntrance);
        this.entrance = isEntrance;
        this.rawModel = rawModel;
    }

    public static Direction sideOf(final Direction facing) {
        return facing.rotateYCounterclockwise();
    }

    public boolean entrance() {
        return this.entrance;
    }

    public String rawModel() {
        return this.rawModel;
    }

    @Override
    public BlockState getPlacementState(final net.minecraft.item.ItemPlacementContext ctx) {
        return getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing())
                .with(OPEN, TicketSystem.EnumTicketBarrierOpen.CLOSED);
    }

    private static final double COLLISION_TOP = 24.0D;

    @Override
    public VoxelShape getOutlineShape(final BlockState state, final BlockView world, final BlockPos pos,
                                      final ShapeContext context) {
        return IBlock.getVoxelShapeByDirection(12.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D, state.get(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(final BlockState state, final BlockView world, final BlockPos pos,
                                        final ShapeContext context) {
        final Direction facing = state.get(FACING);

        final VoxelShape frame = IBlock.getVoxelShapeByDirection(12.0D, 0.0D, 0.0D, 16.0D, COLLISION_TOP, 16.0D, facing);
        if (state.get(OPEN).isOpen()) {
            return frame;
        }

        return VoxelShapes.union(frame,
                IBlock.getVoxelShapeByDirection(0.0D, 0.0D, 7.0D, 16.0D, COLLISION_TOP, 9.0D, facing));
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new XiamenTicketGateBlockEntity(pos, state);
    }

    @Override
    public void onEntityCollision(final BlockState state, final World world, final BlockPos pos,
                                  final Entity entity) {
        if (world.isClient) {
            return;
        }
        if (!(entity instanceof PlayerEntity player)) {
            return;
        }

        final Direction facing = state.get(FACING);
        final Vec3d local = player.getPos()
                .subtract(pos.getX() + 0.5D, 0.0D, pos.getZ() + 0.5D)
                .rotateY((float) Math.toRadians(facing.asRotation()));

        final TicketSystem.EnumTicketBarrierOpen open = state.get(OPEN);
        if (open.isOpen()) {

            if (local.z > 0.0D) {
                world.setBlockState(pos, state.with(OPEN, TicketSystem.EnumTicketBarrierOpen.CLOSED));
            }
            return;
        }
        if (local.z >= 0.0D) {

            return;
        }

        final TicketSystem.EnumTicketBarrierOpen result = TicketSystem.passThrough(world, pos, player,
                this.entrance, !this.entrance,
                XiamenTicketGateSounds.CRT_TICKET, XiamenTicketGateSounds.CRT_TICKET,
                XiamenTicketGateSounds.CRT_TICKET, XiamenTicketGateSounds.CRT_TICKET,
                XiamenTicketGateSounds.CRT_TICKET_ERROR, false);
        world.setBlockState(pos, state.with(OPEN, result));

        if (result != TicketSystem.EnumTicketBarrierOpen.CLOSED
                && !world.getBlockTickScheduler().isQueued(pos, this)) {

            Utilities.scheduleBlockTick(world, pos, this, 40);
        }
    }
}
