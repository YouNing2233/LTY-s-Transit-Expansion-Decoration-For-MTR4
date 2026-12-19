
package dev.js.mtrheadlight.pole;

import com.mojang.serialization.MapCodec;
import org.jetbrains.annotations.Nullable;

import net.minecraft.block.BlockState;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class AmtrPoleBottomBlock extends BlockWithEntity {

    @Override
    protected MapCodec<? extends AmtrPoleBottomBlock> getCodec() {
        return createCodec(AmtrPoleBottomBlock::new);
    }

    public AmtrPoleBottomBlock(final Settings settings) {
        super(settings);
    }

    @Override
    public BlockRenderType getRenderType(final BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new AmtrPoleBottomBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> net.minecraft.block.entity.BlockEntityTicker<T> getTicker(
            final World world, final BlockState state,
            final net.minecraft.block.entity.BlockEntityType<T> type) {
        if (type != PoleBlocks.bottomEntityType()) {
            return null;
        }
        return (net.minecraft.block.entity.BlockEntityTicker<T>)
                (net.minecraft.block.entity.BlockEntityTicker<AmtrPoleBottomBlockEntity>)
                        AmtrPoleBottomBlockEntity::tick;
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {
        if (!player.getStackInHand(hand).isOf(org.mtr.mod.Items.BRUSH.get().data)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(world.getBlockEntity(pos) instanceof AmtrPoleBottomBlockEntity pole)) {
            return ActionResult.SUCCESS;
        }
        if (player.isSneaking()) {
            pole.resetToStationColor();
        } else if (player instanceof ServerPlayerEntity serverPlayer) {
            PoleNet.sendOpen(serverPlayer, pos, pole);
        }
        return ActionResult.SUCCESS;
    }

    public static int effectiveTint(@Nullable final BlockView world, @Nullable final BlockPos pos) {
        if (world == null || pos == null) {
            return PoleColors.WHITE;
        }
        if (world.getBlockEntity(pos) instanceof AmtrPoleBottomBlockEntity pole) {
            return pole.cacheOnlyColor();
        }
        return PoleColors.WHITE;
    }

    @Override
    public void afterBreak(final World world, final PlayerEntity player, final BlockPos pos,
                           final BlockState state, @Nullable final BlockEntity blockEntity,
                           final ItemStack tool) {
        if (!world.isClient && !player.isCreative()
                && blockEntity instanceof AmtrPoleBottomBlockEntity pole) {
            final ItemStack drop = new ItemStack(PoleBlocks.bottomItem());
            if (pole.isCustomMode()) {
                PoleItemData.write(drop, true, pole.customColor());
            }
            final ItemEntity entity = new ItemEntity(world,
                    pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, drop);
            entity.setToDefaultPickupDelay();
            world.spawnEntity(entity);
            return;
        }
        super.afterBreak(world, player, pos, state, blockEntity, tool);
    }
}
