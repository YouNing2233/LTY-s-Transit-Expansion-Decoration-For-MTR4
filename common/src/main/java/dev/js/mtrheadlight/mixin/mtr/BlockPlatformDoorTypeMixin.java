
package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.XiamenPlatformDoorType;
import mtr.block.BlockPlatform;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BlockPlatform.class, remap = false)
public abstract class BlockPlatformDoorTypeMixin {

    @Inject(method = "getActualState", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$resolveXiamenPsdDoorType(final BlockView world, final BlockPos pos, final BlockState state,
                                              final CallbackInfoReturnable<BlockState> cir) {

        if (!XiamenPlatformDoorType.isFullHeightFamily(world.getBlockState(pos.up()).getBlock())) {
            return;
        }
        cir.setReturnValue(XiamenPlatformDoorType.actualState(world, pos, state));
    }
}
