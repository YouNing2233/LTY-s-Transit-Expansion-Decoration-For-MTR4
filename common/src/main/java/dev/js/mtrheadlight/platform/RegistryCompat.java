package dev.js.mtrheadlight.platform;

import dev.architectury.platform.Platform;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RegistryCompat {

    private static final String MOD_ID = "mtrlte";

    private static final Object LOCK = new Object();

    private static final Map<Registry<?>, Map<Identifier, Object>> CACHE = new HashMap<>();

    private static final Map<String, List<Pending>> PENDING = new LinkedHashMap<>();

    private static ForgeRegistrar FORGE_REGISTRAR;

    public interface ForgeRegistrar {

        boolean register(String registryName, String namespace, String path, Object value);
    }

    public static final class Pending {

        private final String namespace;

        private final String path;

        private final Object value;

        private Pending(final String namespace, final String path, final Object value) {
            this.namespace = namespace;
            this.path = path;
            this.value = value;
        }

        public String namespace() {
            return namespace;
        }

        public String path() {
            return path;
        }

        public Object value() {
            return value;
        }
    }

    private RegistryCompat() {
    }

    public static void setForgeRegistrar(final ForgeRegistrar registrar) {
        synchronized (LOCK) {
            FORGE_REGISTRAR = registrar;
        }
    }

    private static Map<Identifier, Object> cache(final Registry<?> registry) {
        return CACHE.computeIfAbsent(registry, key -> new HashMap<>());
    }

    private static String registryName(final Registry<?> registry) {
        try {
            return String.valueOf(registry.getKey().getValue());
        } catch (final Throwable ignored) {
            return null;
        }
    }

    public static <R, T extends R> T register(final Registry<R> registry, final Identifier id, final T value) {
        if (registry == null || id == null || value == null) {
            return value;
        }
        synchronized (LOCK) {
            cache(registry).put(id, value);
            if (Platform.isFabric()) {
                Registry.register(registry, id, value);
            } else {
                final String name = registryName(registry);
                if (name != null) {
                    final ForgeRegistrar registrar = FORGE_REGISTRAR;
                    if (registrar == null || !registrar.register(name, id.getNamespace(), id.getPath(), value)) {
                        PENDING.computeIfAbsent(name, key -> new ArrayList<>())
                                .add(new Pending(id.getNamespace(), id.getPath(), value));
                    }
                }
            }
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(final Registry<T> registry, final Identifier id) {
        if (registry == null || id == null) {
            return null;
        }
        synchronized (LOCK) {
            final Map<Identifier, Object> map = CACHE.get(registry);
            if (map != null && map.containsKey(id)) {
                final Object value = map.get(id);
                return value == null ? null : (T) value;
            }
        }
        return registry.get(id);
    }

    public static Map<String, List<Pending>> drainPending() {
        synchronized (LOCK) {
            final Map<String, List<Pending>> copy = new LinkedHashMap<>(PENDING);
            PENDING.clear();
            return copy;
        }
    }

    public static void flush() {
    }
}
