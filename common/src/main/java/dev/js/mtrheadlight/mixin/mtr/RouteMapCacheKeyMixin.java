package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.XiamenRouteScope;
import dev.js.mtrheadlight.xiamen.sign.WallSignLogos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = org.mtr.mod.client.DynamicTextureCache.class, remap = false)
public abstract class RouteMapCacheKeyMixin {

    @Redirect(
            method = {"getRouteMap", "getDirectionArrow", "getStationNameEntrance"},
            at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;", remap = false),
            remap = false)
    private static String lte$scopedKey(final String format, final Object[] args) {
        final String key = String.format(format, args);
        final String suffix = XiamenRouteScope.cacheKeySuffix() + WallSignLogos.cacheKeySuffix();
        return suffix.isEmpty() ? key : key + suffix;
    }
}
