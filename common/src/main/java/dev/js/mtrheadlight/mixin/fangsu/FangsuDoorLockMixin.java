
package dev.js.mtrheadlight.mixin.fangsu;

import dev.js.mtrheadlight.xiamen.psl.PslDoorOverride;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = {
        "com.fangsu.blockEntities.BlockEntityScreendoor",
        "com.fangsu.blockEntities.BlockEntityAutoPlatformComponent"
})
public abstract class FangsuDoorLockMixin {

    @Inject(method = "setDoorTarget", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$blockDoorTarget(final boolean target, final CallbackInfo ci) {
        if (locked()) {
            ci.cancel();
        }
    }

    @Inject(method = "setDoorValue", at = @At("HEAD"), cancellable = true, remap = false)
    private void lte$blockDoorValue(final float value, final CallbackInfo ci) {
        if (locked()) {
            ci.cancel();
        }
    }

    private boolean locked() {
        final BlockEntity entity = (BlockEntity) (Object) this;
        final World world = entity.getWorld();
        return world != null
                && PslDoorOverride.get(world, entity.getPos()) != null
                && !PslDoorOverride.bypass();
    }
}
