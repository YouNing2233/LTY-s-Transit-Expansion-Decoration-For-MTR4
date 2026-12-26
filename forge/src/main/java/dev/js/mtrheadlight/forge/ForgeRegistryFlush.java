package dev.js.mtrheadlight.forge;

import dev.js.mtrheadlight.platform.RegistryCompat;
import net.minecraft.util.Identifier;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ForgeRegistryFlush {

    private ForgeRegistryFlush() {
    }

    private static Identifier identifier(final String name) {
        final int index = name.indexOf(':');
        if (index < 0) {
            return new Identifier("minecraft", name);
        }
        return new Identifier(name.substring(0, index), name.substring(index + 1));
    }

    private static Method registerMethod(final Class<?> type, final boolean withKey) {
        for (final Method method : type.getMethods()) {
            if (!method.getName().equals("register")) {
                continue;
            }
            final Class<?>[] params = method.getParameterTypes();
            if (withKey && params.length == 2 && params[0].isAssignableFrom(Identifier.class)) {
                return method;
            }
            if (!withKey && params.length == 1) {
                return method;
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void install() {
        RegistryCompat.setForgeRegistrar((registryName, namespace, path, value) -> {
            try {
                final ForgeRegistry registry = RegistryManager.ACTIVE.getRegistry(identifier(registryName));
                if (registry == null) {
                    return false;
                }
                final Identifier id = new Identifier(namespace, path);
                final Method twoArg = registerMethod(registry.getClass(), true);
                final Method oneArg = twoArg == null ? registerMethod(registry.getClass(), false) : null;
                if (twoArg == null && oneArg == null) {
                    return false;
                }
                final Class<?> entryType = oneArg == null ? null : oneArg.getParameterTypes()[0];
                if (entryType != null && !entryType.isInstance(value)) {
                    return false;
                }
                final Method unfreeze = registry.getClass().getMethod("unfreeze");
                final Method freeze = registry.getClass().getMethod("freeze");
                if (entryType != null) {
                    final Method getName = entryType.getMethod("getRegistryName");
                    if (getName.invoke(value) == null) {
                        entryType.getMethod("setRegistryName", Identifier.class).invoke(value, id);
                    }
                }
                unfreeze.invoke(registry);
                try {
                    if (twoArg != null) {
                        twoArg.invoke(registry, id, value);
                    } else {
                        oneArg.invoke(registry, value);
                    }
                } finally {
                    freeze.invoke(registry);
                }
                return true;
            } catch (final Throwable ignored) {
                return false;
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void flush() {
        final Map<String, List<RegistryCompat.Pending>> pending = RegistryCompat.drainPending();
        if (pending.isEmpty()) {
            return;
        }
        final Map<String, DeferredRegister<Object>> registers = new HashMap<>();
        for (final Map.Entry<String, List<RegistryCompat.Pending>> entry : pending.entrySet()) {
            final String registryName = entry.getKey();
            final DeferredRegister<Object> deferred = registers.computeIfAbsent(registryName, name -> {
                final DeferredRegister<Object> created = DeferredRegister.create(identifier(name), "mtrlte");
                created.register(FMLJavaModLoadingContext.get().getModEventBus());
                return created;
            });
            for (final RegistryCompat.Pending item : entry.getValue()) {
                deferred.register(item.path(), () -> item.value());
            }
        }
    }
}
