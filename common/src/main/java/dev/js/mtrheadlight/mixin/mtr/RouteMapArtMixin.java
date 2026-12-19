package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.xiamen.XiamenRouteStrip;
import net.minecraft.client.texture.NativeImage;
import org.mtr.mod.client.RouteMapGenerator;
import org.mtr.mod.data.IGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RouteMapGenerator.class, remap = false)
public abstract class RouteMapArtMixin {

    @Inject(method = "generateRouteMap", at = @At("HEAD"), cancellable = true, remap = false)
    private static void lte$routeMap(final long platformId, final boolean vertical, final boolean flip,
                                     final float aspectRatio, final boolean transparentWhite,
                                     final CallbackInfoReturnable<org.mtr.mapping.holder.NativeImage> cir) {
        final NativeImage image = XiamenRouteStrip.paint(platformId, vertical, flip, aspectRatio, transparentWhite);
        if (image != null) {
            cir.setReturnValue(new org.mtr.mapping.holder.NativeImage(image));
        }
    }

    @Inject(method = "generateColorStrip", at = @At("HEAD"), cancellable = true, remap = false)
    private static void lte$colorStrip(final long platformId,
                                       final CallbackInfoReturnable<org.mtr.mapping.holder.NativeImage> cir) {
        final NativeImage image = XiamenRouteStrip.colorStrip(platformId);
        if (image != null) {
            cir.setReturnValue(new org.mtr.mapping.holder.NativeImage(image));
        }
    }

    @Inject(method = "generateDirectionArrow", at = @At("HEAD"), cancellable = true, remap = false)
    private static void lte$directionArrow(final long platformId, final boolean hasLeft, final boolean hasRight,
                                           final IGui.HorizontalAlignment horizontalAlignment,
                                           final boolean showToString, final float paddingScale,
                                           final float aspectRatio, final int backgroundColor, final int textColor,
                                           final int transparentColor,
                                           final CallbackInfoReturnable<org.mtr.mapping.holder.NativeImage> cir) {
        final NativeImage image = XiamenRouteStrip.directionArrow(platformId, hasLeft, hasRight, showToString,
                aspectRatio);
        if (image != null) {
            cir.setReturnValue(new org.mtr.mapping.holder.NativeImage(image));
        }
    }
}
