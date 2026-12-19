package dev.js.mtrheadlight.platform;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class LoaderCompat {

    private static final Class<?> FABRIC_LOADER_CLASS = load("net.fabricmc.loader.api.FabricLoader");

    private static final Object FABRIC_LOADER = fabricLoader();

    private static final Class<?> FORGE_MOD_LIST_CLASS = load("net.minecraftforge.fml.ModList");

    private static final Object FORGE_MOD_LIST = forgeModList();

    private LoaderCompat() {
    }

    private static Class<?> load(final String name) {
        try {
            return Class.forName(name, false, LoaderCompat.class.getClassLoader());
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object fabricLoader() {
        if (FABRIC_LOADER_CLASS == null) {
            return null;
        }
        try {
            return FABRIC_LOADER_CLASS.getMethod("getInstance").invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object forgeModList() {
        if (FORGE_MOD_LIST_CLASS == null) {
            return null;
        }
        try {
            return FORGE_MOD_LIST_CLASS.getMethod("get").invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isModLoaded(final String modId) {
        if (modId == null) {
            return false;
        }
        if (FABRIC_LOADER != null && FABRIC_LOADER_CLASS != null) {
            try {
                final Method method = FABRIC_LOADER_CLASS.getMethod("isModLoaded", String.class);
                return Boolean.TRUE.equals(method.invoke(FABRIC_LOADER, modId));
            } catch (Throwable ignored) {
                return false;
            }
        }
        final Object forgeList = FORGE_MOD_LIST != null ? FORGE_MOD_LIST : forgeModList();
        if (forgeList != null && FORGE_MOD_LIST_CLASS != null) {
            try {
                final Method method = FORGE_MOD_LIST_CLASS.getMethod("isLoaded", String.class);
                return Boolean.TRUE.equals(method.invoke(forgeList, modId));
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }

    public static Path getConfigDir() {
        if (FABRIC_LOADER != null && FABRIC_LOADER_CLASS != null) {
            try {
                final Object result = FABRIC_LOADER_CLASS.getMethod("getConfigDir").invoke(FABRIC_LOADER);
                if (result instanceof Path path) {
                    return path;
                }
            } catch (Throwable ignored) {
            }
        }
        try {
            final Class<?> paths = Class.forName("net.minecraftforge.fml.loading.FMLPaths");
            final Field field = paths.getField("CONFIGDIR");
            final Object holder = field.get(null);
            if (holder != null) {
                final Object result = holder.getClass().getMethod("get").invoke(holder);
                if (result instanceof Path path) {
                    return path;
                }
            }
        } catch (Throwable ignored) {
        }
        return Paths.get("config");
    }

    public static String modVersion(final String modId) {
        if (modId == null) {
            return "?";
        }
        if (FABRIC_LOADER != null && FABRIC_LOADER_CLASS != null) {
            try {
                final Object container = FABRIC_LOADER_CLASS.getMethod("getModContainer", String.class)
                        .invoke(FABRIC_LOADER, modId);
                if (container instanceof java.util.Optional<?> optional && optional.isPresent()) {
                    final Object value = optional.get();
                    final Object metadata = value.getClass().getMethod("getMetadata").invoke(value);
                    final Object version = metadata.getClass().getMethod("getVersion").invoke(metadata);
                    return String.valueOf(version.getClass().getMethod("getFriendlyString").invoke(version));
                }
            } catch (Throwable ignored) {
            }
        }
        final Object forgeList = FORGE_MOD_LIST != null ? FORGE_MOD_LIST : forgeModList();
        if (forgeList != null && FORGE_MOD_LIST_CLASS != null) {
            try {
                final Object container = FORGE_MOD_LIST_CLASS.getMethod("getModContainerById", String.class)
                        .invoke(forgeList, modId);
                if (container instanceof java.util.Optional<?> optional && optional.isPresent()) {
                    final Object value = optional.get();
                    final Object info = value.getClass().getMethod("getModInfo").invoke(value);
                    return String.valueOf(info.getClass().getMethod("getVersion").invoke(info));
                }
            } catch (Throwable ignored) {
            }
        }
        return "?";
    }
}
