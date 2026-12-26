package dev.js.mtrheadlight.forge.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraftforge.registries.NamespacedHolderHelper", remap = false)
public abstract class ForgeFrozenRegistryMixin {

    @Redirect(method = "createIntrusiveHolder", at = @At(value = "FIELD",
            target = "Lnet/minecraftforge/registries/NamespacedHolderHelper;frozen:Z",
            opcode = Opcodes.GETFIELD), remap = false)
    private boolean mtrlte$allowEarlyIntrusiveHolder(@Coerce final Object helper) {
        return false;
    }
}
