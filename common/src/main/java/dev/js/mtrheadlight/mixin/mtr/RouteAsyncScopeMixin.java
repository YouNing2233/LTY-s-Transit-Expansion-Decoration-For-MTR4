package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.XiamenRouteScope;
import dev.js.mtrheadlight.xiamen.sign.WallSignLogos;
import org.mtr.mod.render.WorkerThread;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = org.mtr.mod.client.DynamicTextureCache.class, remap = false)
public abstract class RouteAsyncScopeMixin {

    @Redirect(
            method = "getResource",
            at = @At(value = "INVOKE",
                    target = "Lorg/mtr/mod/render/WorkerThread;scheduleDynamicTextures(Ljava/lang/Runnable;)V",
                    remap = false),
            remap = false)
    private void lte$carryScope(final WorkerThread worker, final Runnable runnable) {
        final String signLogo = WallSignLogos.brand();
        final boolean routeActive = XiamenRouteScope.active();
        if (!routeActive && signLogo == null) {
            worker.scheduleDynamicTextures(runnable);
            return;
        }
        final int arrow = XiamenRouteScope.arrowDirection();
        final String brand = XiamenRouteScope.brand();
        final String kind = XiamenRouteScope.kind();
        worker.scheduleDynamicTextures(() -> {
            if (routeActive) {
                XiamenRouteScope.push(true);
                XiamenRouteScope.arrow(arrow);
                if (brand != null) {
                    XiamenRouteScope.brand(brand);
                }
                if (kind != null) {
                    XiamenRouteScope.kind(kind);
                }
            }
            WallSignLogos.push(signLogo);
            try {
                runnable.run();
            } finally {
                WallSignLogos.pop();
                if (routeActive) {
                    XiamenRouteScope.pop();
                }
            }
        });
    }
}
