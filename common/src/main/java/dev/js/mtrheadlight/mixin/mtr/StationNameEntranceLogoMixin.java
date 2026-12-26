package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.sign.WallSignLogos;
import org.mtr.mod.client.RouteMapGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = RouteMapGenerator.class, remap = false)
public abstract class StationNameEntranceLogoMixin {

    private static final java.util.Set<String> ONCE = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @ModifyArg(
            method = "drawResource",
            at = @At(value = "INVOKE",
                    target = "Lorg/mtr/mapping/holder/Identifier;<init>(Ljava/lang/String;Ljava/lang/String;)V",
                    remap = false),
            index = 0,
            remap = false)
    private static String lte$brandLogoNamespace(final String namespace) {
        final String brand = WallSignLogos.brand();
        if (brand == null || !"mtr".equals(namespace)) {
            return namespace;
        }
        return "mtrlte";
    }

    @ModifyArg(
            method = "drawResource",
            at = @At(value = "INVOKE",
                    target = "Lorg/mtr/mapping/holder/Identifier;<init>(Ljava/lang/String;Ljava/lang/String;)V",
                    remap = false),
            index = 1,
            remap = false)
    private static String lte$brandLogoPath(final String path) {
        final String brand = WallSignLogos.brand();
        if (brand == null || path == null || !path.endsWith("sign/logo.png")) {
            return path;
        }
        return WallSignLogos.texturePath(brand);
    }
}
