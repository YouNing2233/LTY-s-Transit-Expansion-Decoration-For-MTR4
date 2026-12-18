
package dev.js.mtrheadlight.server;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class RegistrySelfCheck {

    private static final String[] PENDING_FIELDS = {
            "intrusiveValueToEntry", "intrusiveValues", "field_40584"
    };

    private RegistrySelfCheck() {
    }

    public static void reportBlocks(final String phase) {
        int total = 0;
        int unregistered = 0;
        for (final Block block : Registries.BLOCK) {
            total++;
            if (block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) {
                continue;
            }
            try {
                final BlockState state = block.getDefaultState();
                if (state == null || !state.isAir()) {
                    continue;
                }
                unregistered++;
                LteLog.LOGGER.warn("[lte] unregistered block: class={} id={} state={} ({} phase)",
                        block.getClass().getName(), String.valueOf(idOf(block)), String.valueOf(state), phase);
            } catch (final Throwable t) {
                unregistered++;
                LteLog.LOGGER.warn("[lte] unregistered block: class={} id={} state=<unreadable: {}> ({} phase)",
                        block.getClass().getName(), String.valueOf(idOf(block)), t.toString(), phase);
            }
        }
        LteLog.LOGGER.info("[lte] block registry: {} blocks, {} unregistered", Integer.valueOf(total),
                Integer.valueOf(unregistered));
    }

    private static Identifier idOf(final Block block) {
        try {
            return Registries.BLOCK.getId(block);
        } catch (final Throwable t) {
            return null;
        }
    }

    public static int countBlocks() {
        int n = 0;
        for (final Block ignored : Registries.BLOCK) {
            n++;
        }
        return n;
    }

    public static int countBlocks(final String namespace) {
        int n = 0;
        for (final Block block : Registries.BLOCK) {
            final Identifier id = idOf(block);
            if (id != null && namespace.equals(id.getNamespace())) {
                n++;
            }
        }
        return n;
    }

    public static int pendingCount() {
        final Map<Object, Object> pending = pendingTable(Registries.BLOCK);
        return pending == null ? 0 : pending.size();
    }

    @SuppressWarnings("unchecked")
    public static void purgePending(final String phase) {
        final Map<Object, Object> pending = pendingTable(Registries.BLOCK);
        if (pending == null || pending.isEmpty()) {
            return;
        }

        final List<Object> leaked = new ArrayList<>();
        for (final Map.Entry<Object, Object> entry : pending.entrySet()) {
            final Object key = entry.getKey();
            if (!(key instanceof Block)) {
                leaked.add(key);
                continue;
            }
            final Block block = (Block) key;

            if (Registries.BLOCK.getKey(block).isEmpty()) {
                leaked.add(key);
                LteLog.LOGGER.warn("[lte] unregistered block: class={} state={} (never reached the registry,"
                                + " id lookup would fall back to minecraft:air) [{} phase]",
                        block.getClass().getName(), safeState(block), phase);
            }
        }
        if (leaked.isEmpty()) {
            return;
        }
        for (final Object key : leaked) {
            pending.remove(key);
        }
        LteLog.LOGGER.warn("[lte] dropped {} leaked block reference(s) before the block registry froze [{} phase]"
                        + " - without this the server would crash with 'Some intrusive holders were not registered'."
                        + " The blocks named above are missing from this run (their registration threw).",
                Integer.valueOf(leaked.size()), phase);
    }

    private static String safeState(final Block block) {
        try {
            return String.valueOf(block.getDefaultState());
        } catch (final Throwable t) {
            return "<unreadable: " + t + ">";
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> pendingTable(final Object registry) {
        final Field field = findPendingField(registry.getClass());
        if (field == null) {
            return null;
        }
        try {
            field.setAccessible(true);
            final Object raw = field.get(registry);
            return raw instanceof Map ? (Map<Object, Object>) raw : null;
        } catch (final Throwable t) {
            return null;
        }
    }

    private static Field findPendingField(final Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            for (final String name : PENDING_FIELDS) {
                try {
                    return c.getDeclaredField(name);
                } catch (final NoSuchFieldException ignored) {

                }
            }
        }
        return null;
    }
}
