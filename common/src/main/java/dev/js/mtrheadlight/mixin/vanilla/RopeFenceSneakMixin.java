package dev.js.mtrheadlight.mixin.vanilla;

import dev.js.mtrheadlight.railing.RopeFenceBlocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class RopeFenceSneakMixin {
    @Inject(method = "shouldCancelInteraction", at = @At("HEAD"), cancellable = true)
    private void mtrlte$ropeFenceNoCancel(CallbackInfoReturnable<Boolean> cir) {
        final PlayerEntity self = (PlayerEntity) (Object) this;
        final Item ropeFence = RopeFenceBlocks.item();
        if (ropeFence == null) {
            return;
        }
        final ItemStack main = self.getMainHandStack();
        if (main.isOf(ropeFence) || self.getOffHandStack().isOf(ropeFence)) {
            cir.setReturnValue(false);
        }
    }
}
