package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.pole.PoleClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientPickMixin {

    @Inject(method = "doItemPick", at = @At("HEAD"), cancellable = true)
    private void lte$poleCopyProperties(final CallbackInfo ci) {

        if (PoleClient.tryCopyProperties((MinecraftClient) (Object) this)) {
            ci.cancel();
            return;
        }

        if (dev.js.mtrheadlight.region.fuzhou.FuzhouMachineCopy.tryCopy((MinecraftClient) (Object) this)) {
            ci.cancel();
            return;
        }

        if (dev.js.mtrheadlight.xiamen.pids.PidsCopy.tryCopy((MinecraftClient) (Object) this)) {
            ci.cancel();
            return;
        }

        if (dev.js.mtrheadlight.region.hk.MosaicClipboard.tryCopy((MinecraftClient) (Object) this)) {
            ci.cancel();
        }
    }
}
