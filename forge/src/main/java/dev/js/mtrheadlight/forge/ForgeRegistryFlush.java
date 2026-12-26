package dev.js.mtrheadlight.forge;

import dev.js.mtrheadlight.platform.RegistryCompat;
import net.minecraft.util.Identifier;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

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

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void install() {
        RegistryCompat.setForgeRegistrar((registryName, namespace, path, value) -> {
            final ForgeRegistry<Object> registry =
                    (ForgeRegistry<Object>) (ForgeRegistry) RegistryManager.ACTIVE.getRegistry(identifier(registryName));
            if (registry == null) {
                return false;
            }
            registry.unfreeze();
            try {
                registry.register(new Identifier(namespace, path), value);
            } finally {
                registry.freeze();
            }
            return true;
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
