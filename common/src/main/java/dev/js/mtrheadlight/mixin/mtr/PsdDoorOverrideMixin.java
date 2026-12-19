package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.psl.PslDoorOverride;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = org.mtr.mod.block.BlockPSDAPGDoorBase.BlockEntityBase.class, remap = false)
public abstract class PsdDoorOverrideMixin {

    @Shadow private double doorValue;

    @Inject(method = "getDoorValue", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$overrideOpen(final CallbackInfoReturnable<Double> cir) {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        final BlockPos pos = entity.getPos();
        final Boolean forced = PslDoorOverride.get(world, pos);
        if (forced != null) {
            cir.setReturnValue((double) PslDoorOverride.progress(world, pos, forced, 1.0F,
                    (float) this.doorValue));
        }
    }

    @Inject(method = "setDoorValue", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$blockSetOpen(final double value, final CallbackInfo ci) {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        final Boolean forced = PslDoorOverride.get(world, entity.getPos());
        if (forced != null && !PslDoorOverride.bypass()) {
            ci.cancel();
        }
    }
}
