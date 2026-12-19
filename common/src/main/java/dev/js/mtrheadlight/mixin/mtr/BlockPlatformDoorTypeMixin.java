package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.XiamenPlatformDoorType;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.BlockView;
import org.mtr.mapping.holder.Direction;
import org.mtr.mapping.holder.WorldAccess;
import org.mtr.mod.block.BlockPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockPlatform.class, remap = false)
public abstract class BlockPlatformDoorTypeMixin {

    @Inject(method = "getStateForNeighborUpdate2", at = @At("RETURN"), cancellable = true, remap = false)
    private void lte$resolveXiamenPsdDoorType(final BlockState state, final Direction direction,
                                              final BlockState neighborState, final WorldAccess world,
                                              final BlockPos pos, final BlockPos neighborPos,
                                              final CallbackInfoReturnable<BlockState> cir) {
        final BlockState current = cir.getReturnValue();
        if (current == null) {
            return;
        }
        if (!XiamenPlatformDoorType.isFullHeightFamily(world.getBlockState(pos.up()).getBlock())) {
            return;
        }
        cir.setReturnValue(XiamenPlatformDoorType.actualState(new BlockView(world.data), pos, current));
    }
}
