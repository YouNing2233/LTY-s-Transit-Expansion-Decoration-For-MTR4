
package dev.js.mtrheadlight.region.hk;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MosaicTileBlock extends Block implements BlockEntityProvider {

    public MosaicTileBlock(final AbstractBlock.Settings settings) {
        super(settings);
    }

    @Override
    public BlockRenderType getRenderType(final BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(final BlockPos pos, final BlockState state) {
        return new MosaicTileBlockEntity(pos, state);
    }

    @Override
    public ActionResult onUse(final BlockState state, final World world, final BlockPos pos,
                              final PlayerEntity player, final Hand hand, final BlockHitResult hit) {

        if (!player.isHolding(org.mtr.mod.Items.BRUSH.get().data)) {
            return ActionResult.PASS;
        }
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof final ServerPlayerEntity serverPlayer) {
            MosaicNet.open(serverPlayer, pos);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onPlaced(final World world, final BlockPos pos, final BlockState state,
                         final net.minecraft.entity.LivingEntity placer, final ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (world.isClient) {
            return;
        }
        final net.minecraft.nbt.NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(MosaicClipboard.TAG_ITEM_COLORS)) {
            return;
        }
        final int[] data = nbt.getIntArray(MosaicClipboard.TAG_ITEM_COLORS);
        if (data.length != MosaicTileBlockEntity.TILES) {
            return;
        }
        if (world.getBlockEntity(pos) instanceof final MosaicTileBlockEntity mosaic) {
            final int[] indices = new int[data.length];
            for (int i = 0; i < indices.length; i++) {
                indices[i] = i;
            }
            mosaic.apply(indices, data);
        }
    }

    @Override
    public void appendTooltip(final ItemStack stack, final net.minecraft.world.BlockView world,
                              final List<Text> tooltip, final net.minecraft.client.item.TooltipContext context) {
        tooltip.add(Text.translatable("tooltip.mtrlte.hk_mosaic_tile").formatted(Formatting.GRAY));
    }
}
