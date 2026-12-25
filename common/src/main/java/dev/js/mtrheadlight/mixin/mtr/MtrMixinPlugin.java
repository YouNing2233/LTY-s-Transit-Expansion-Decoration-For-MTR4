package dev.js.mtrheadlight.mixin.mtr;

import dev.js.mtrheadlight.mixin.HostProbe;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class MtrMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(final String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(final String targetClassName, final String mixinClassName) {
        if (mixinClassName.endsWith(".MinecraftClientPickMixin")
                || mixinClassName.endsWith(".BlockPlatformDoorTypeMixin")
                || mixinClassName.endsWith(".PsdDoorOverrideMixin")) {
            return true;
        }
        if (mixinClassName.endsWith(".RenderPsdDoorTextureMixin")) {
            return HostProbe.mtrPsdDoorRenderer();
        }
        if (mixinClassName.endsWith(".RouteMapArtMixin")
                || mixinClassName.endsWith(".StationNameEntranceLogoMixin")
                || mixinClassName.endsWith(".RouteAsyncScopeMixin")
                || mixinClassName.endsWith(".RouteMapCacheKeyMixin")) {
            return HostProbe.mtrRouteMap();
        }
        return false;
    }

    @Override
    public void acceptTargets(final Set<String> myTargets, final Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(final String targetClassName, final ClassNode targetClass,
                         final String mixinClassName, final IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(final String targetClassName, final ClassNode targetClass,
                          final String mixinClassName, final IMixinInfo mixinInfo) {
    }
}
