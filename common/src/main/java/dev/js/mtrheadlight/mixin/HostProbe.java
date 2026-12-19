package dev.js.mtrheadlight.mixin;

public final class HostProbe {

    private static final String MTR_PIDS_RENDERER = "org.mtr.mod.render.RenderPIDS";

    private static final String TJ_PIDS_RENDERER = "ziyue.tjmetro.render.RenderPIDSTianjin";

    private static final String MTR_PSD_DOOR_RENDERER = "org.mtr.mod.render.RenderPSDAPGDoor";

    private static final String MTR_ROUTE_MAP = "org.mtr.mod.client.RouteMapGenerator";

    private static final String MTR_BLOCK_PLATFORM = "org.mtr.mod.block.BlockPlatform";

    private static final boolean MTR_PIDS = present(MTR_PIDS_RENDERER);
    private static final boolean TJ_PIDS = present(TJ_PIDS_RENDERER);
    private static final boolean MTR_PSD_DOOR = present(MTR_PSD_DOOR_RENDERER);
    private static final boolean MTR_ROUTE_MAP_PRESENT = present(MTR_ROUTE_MAP);
    private static final boolean MTR_PLATFORM_BLOCK = present(MTR_BLOCK_PLATFORM);

    private HostProbe() {
    }

    public static boolean mtrPidsRenderer() {
        return MTR_PIDS;
    }

    public static boolean tjPidsRenderer() {
        return TJ_PIDS;
    }

    public static boolean mtrPsdDoorRenderer() {
        return MTR_PSD_DOOR;
    }

    public static boolean mtrRouteMap() {
        return MTR_ROUTE_MAP_PRESENT;
    }

    public static boolean mtrBlockPlatform() {
        return MTR_PLATFORM_BLOCK;
    }

    private static boolean present(final String className) {

        final String path = className.replace('.', '/') + ".class";
        try {
            final ClassLoader own = HostProbe.class.getClassLoader();
            if (own != null && own.getResource(path) != null) {
                return true;
            }
        } catch (Throwable ignored) {

        }
        try {
            final ClassLoader ctx = Thread.currentThread().getContextClassLoader();
            if (ctx != null && ctx.getResource(path) != null) {
                return true;
            }
        } catch (Throwable ignored) {

        }
        return modLoadedFor(className);
    }

    private static boolean modLoadedFor(final String className) {
        final String modId;
        if (className.startsWith("mtr.") || className.startsWith("org.mtr.")) {
            modId = "mtr";
        } else if (className.startsWith("ziyue.")) {
            modId = "tjmetro";
        } else {
            return false;
        }
        try {
            final Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader");
            final Object loader = loaderClass.getMethod("getInstance").invoke(null);
            return (Boolean) loaderClass.getMethod("isModLoaded", String.class).invoke(loader, modId);
        } catch (Throwable t) {
            return false;
        }
    }
}
