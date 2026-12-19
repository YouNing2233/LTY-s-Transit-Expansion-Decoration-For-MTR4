package dev.js.mtrheadlight.platform;

import dev.architectury.platform.Platform;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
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

    private static final Map<Registry<?>, List<Entry>> PENDING = new LinkedHashMap<>();

    private static final class Entry {

        private final Identifier id;

        private final Object value;

        private Entry(final Identifier id, final Object value) {
            this.id = id;
            this.value = value;
        }
    }

    private RegistryCompat() {
    }

    private static Map<Identifier, Object> cache(final Registry<?> registry) {
        return CACHE.computeIfAbsent(registry, key -> new HashMap<>());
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
                PENDING.computeIfAbsent(registry, key -> new ArrayList<>()).add(new Entry(id, value));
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

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void flush() {
        if (Platform.isFabric()) {
            return;
        }
        synchronized (LOCK) {
            if (PENDING.isEmpty()) {
                return;
            }
            for (final Map.Entry<Registry<?>, List<Entry>> registryEntry : PENDING.entrySet()) {
                final Registry registry = registryEntry.getKey();
                final RegistryKey<? extends Registry<?>> key = registry.getKey();
                if (key == null) {
                    continue;
                }
                final DeferredRegister deferred = DeferredRegister.create(MOD_ID, (RegistryKey) key);
                for (final Entry entry : registryEntry.getValue()) {
                    deferred.register(entry.id.getPath(), () -> entry.value);
                }
                deferred.register();
            }
            PENDING.clear();
        }
    }
}
