package dev.js.mtrheadlight.mixin.mtr;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import dev.js.mtrheadlight.xiamen.XiamenRouteScope;
import mtr.client.ClientCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ClientCache.class, remap = false)
public abstract class RouteAsyncScopeMixin {

    @Redirect(
            method = "getResource",
            at = @At(value = "INVOKE",
                    target = "Ljava/util/concurrent/CompletableFuture;supplyAsync",
                    remap = false),
            remap = false)
    private <U> CompletableFuture<U> lte$carryScope(final Supplier<U> supplier) {

        final String signLogo = dev.js.mtrheadlight.xiamen.sign.WallSignLogos.brand();
        final boolean routeActive = XiamenRouteScope.active();
        if (!routeActive && signLogo == null) {
            return CompletableFuture.supplyAsync(supplier);
        }

        final int arrow = XiamenRouteScope.arrowDirection();
        return CompletableFuture.supplyAsync(() -> {
            if (routeActive) {
                XiamenRouteScope.push(true);
                XiamenRouteScope.arrow(arrow);
            }
            dev.js.mtrheadlight.xiamen.sign.WallSignLogos.push(signLogo);
            try {
                return supplier.get();
            } finally {
                dev.js.mtrheadlight.xiamen.sign.WallSignLogos.pop();
                if (routeActive) {
                    XiamenRouteScope.pop();
                }
            }
        });
    }
}
