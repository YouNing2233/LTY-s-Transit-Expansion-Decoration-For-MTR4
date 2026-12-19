
package dev.js.mtrheadlight.xiamen.ticket;

import org.mtr.mapping.holder.ActionResult;
import org.mtr.mapping.holder.Block;
import org.mtr.mapping.holder.BlockEntityType;
import org.mtr.mapping.holder.BlockHitResult;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.Entity;
import org.mtr.mapping.holder.Hand;
import org.mtr.mapping.holder.ItemPlacementContext;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.Property;
import org.mtr.mapping.holder.ShapeContext;
import org.mtr.mapping.holder.SoundEvent;
import org.mtr.mapping.holder.Vector3d;
import org.mtr.mapping.holder.VoxelShape;
import org.mtr.mapping.holder.VoxelShapes;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.BlockEntityExtension;
import org.mtr.mapping.mapper.BlockExtension;
import org.mtr.mapping.mapper.BlockWithEntity;
import org.mtr.mapping.mapper.DirectionHelper;
import org.mtr.mod.block.BlockTicketBarrier;
import org.mtr.mod.block.IBlock;
import org.mtr.mod.data.TicketSystem;

public class XiamenTicketGate extends BlockTicketBarrier implements BlockWithEntity {

    private final boolean entrance;

    private final String rawModel;

    public XiamenTicketGate(final boolean isEntrance, final String rawModel) {
        super(isEntrance);
        this.entrance = isEntrance;
        this.rawModel = rawModel;
    }

    public boolean entrance() {
        return this.entrance;
    }

    public String rawModel() {
        return this.rawModel;
    }

    private static final double COLLISION_TOP = 24.0D;

    @Override
    public BlockState getPlacementState2(final ItemPlacementContext ctx) {
        return getDefaultState2()
                .with(new Property<>(FACING.data), ctx.getPlayerFacing().data)
                .with(new Property<>(OPEN.data), TicketSystem.EnumTicketBarrierOpen.CLOSED);
    }

    @Override
    public VoxelShape getOutlineShape2(final BlockState state, final BlockView world, final BlockPos pos,
                                       final ShapeContext context) {
        return IBlock.getVoxelShapeByDirection(12.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D,
                IBlock.getStatePropertySafe(state, FACING));
    }

    @Override
    public VoxelShape getCollisionShape2(final BlockState state, final BlockView world, final BlockPos pos,
                                         final ShapeContext context) {
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        final VoxelShape frame = IBlock.getVoxelShapeByDirection(12.0D, 0.0D, 0.0D, 16.0D, COLLISION_TOP, 16.0D, facing);
        final TicketSystem.EnumTicketBarrierOpen open = IBlock.getStatePropertySafe(state, new Property<>(OPEN.data));
        if (open == TicketSystem.EnumTicketBarrierOpen.OPEN || open == TicketSystem.EnumTicketBarrierOpen.OPEN_CONCESSIONARY) {
            return frame;
        }
        return VoxelShapes.union(frame,
                IBlock.getVoxelShapeByDirection(0.0D, 0.0D, 7.0D, 16.0D, COLLISION_TOP, 9.0D, facing));
    }

    @Override
    public BlockEntityExtension createBlockEntity(final BlockPos pos, final BlockState state) {
        return new XiamenTicketGateBlockEntity(pos, state);
    }

    @Override
    public void onEntityCollision2(final BlockState state, final World world, final BlockPos pos,
                                   final Entity entity) {
        if (world.isClient()) {
            return;
        }
        if (!PlayerEntity.isInstance(entity)) {
            return;
        }
        final PlayerEntity player = PlayerEntity.cast(entity);
        final Direction facing = IBlock.getStatePropertySafe(state, FACING);
        final Vector3d local = entity.getPos()
                .subtract(pos.getX() + 0.5D, 0.0D, pos.getZ() + 0.5D)
                .rotateY((float) Math.toRadians(facing.asRotation()));

        final TicketSystem.EnumTicketBarrierOpen open = IBlock.getStatePropertySafe(state, new Property<>(OPEN.data));
        if (open == TicketSystem.EnumTicketBarrierOpen.OPEN || open == TicketSystem.EnumTicketBarrierOpen.OPEN_CONCESSIONARY) {
            if (local.getZMapped() > 0.0D) {
                world.setBlockState(pos, state.with(new Property<>(OPEN.data), TicketSystem.EnumTicketBarrierOpen.CLOSED));
            }
            return;
        }
        if (local.getZMapped() >= 0.0D) {
            return;
        }

        world.setBlockState(pos, state.with(new Property<>(OPEN.data), TicketSystem.EnumTicketBarrierOpen.PENDING));
        final BlockPos posCopy = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
        final BlockState pendingState = state;
        TicketSystem.passThrough(world, posCopy, player,
                this.entrance, !this.entrance,
                new SoundEvent(XiamenTicketGateSounds.CRT_TICKET),
                new SoundEvent(XiamenTicketGateSounds.CRT_TICKET),
                new SoundEvent(XiamenTicketGateSounds.CRT_TICKET),
                new SoundEvent(XiamenTicketGateSounds.CRT_TICKET),
                new SoundEvent(XiamenTicketGateSounds.CRT_TICKET_ERROR), false,
                result -> {
                    world.setBlockState(posCopy, pendingState.with(new Property<>(OPEN.data), result));
                    if (result != TicketSystem.EnumTicketBarrierOpen.CLOSED
                            && !BlockExtension.hasScheduledBlockTick(world, posCopy, new Block(this))) {
                        BlockExtension.scheduleBlockTick(world, posCopy, new Block(this), 40);
                    }
                });
    }
}
