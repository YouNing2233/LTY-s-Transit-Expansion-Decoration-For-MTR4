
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

@Mixin(targets = "mtr.block.BlockPSDAPGDoorBase$TileEntityPSDAPGDoorBase")
public abstract class PsdDoorOverrideMixin {

    @Shadow private float openClient;

    @Inject(method = "getOpen(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$overrideOpen(final float delta, final CallbackInfoReturnable<Float> cir) {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        final BlockPos pos = entity.getPos();
        final Boolean forced = PslDoorOverride.get(world, pos);
        if (forced != null) {
            cir.setReturnValue(PslDoorOverride.progress(world, pos, forced, delta, this.openClient / 32.0F));
        }
    }

    @Inject(method = "isOpen", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$overrideIsOpen(final CallbackInfoReturnable<Boolean> cir) {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        final Boolean forced = PslDoorOverride.get(world, entity.getPos());
        if (forced != null) {
            cir.setReturnValue(forced);
        }
    }

    @Inject(method = "getOpenValue", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$overrideOpenValue(final CallbackInfoReturnable<Integer> cir) {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        if (world == null) {
            return;
        }
        final Boolean forced = PslDoorOverride.get(world, entity.getPos());
        if (forced != null) {
            cir.setReturnValue(forced ? 32 : 0);
        }
    }

    @Inject(method = "setOpen", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$blockSetOpen(final int open, final CallbackInfo ci) {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        if (world != null && PslDoorOverride.get(world, entity.getPos()) != null) {
            ci.cancel();
        }
    }
}
