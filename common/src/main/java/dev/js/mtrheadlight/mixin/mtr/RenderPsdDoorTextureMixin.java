package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.XiamenTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = org.mtr.mod.render.RenderPSDAPGDoor.class, remap = false)
public abstract class RenderPsdDoorTextureMixin {

    @Redirect(
            method = "render",
            at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", remap = false),
            remap = false)
    private static String lte$rewriteTextureId(final String format, final Object[] args) {
        return XiamenTextures.resolveActive(String.format(format, args));
    }
}
