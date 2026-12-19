
package dev.js.mtrheadlight.pole;

import dev.js.mtrheadlight.LteLog;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PoleTint {

    private static final Map<String, Integer> CLIENT_COLORS = new ConcurrentHashMap<>();
    private static final int CLIENT_CACHE_LIMIT = 4096;

    private PoleTint() {
    }

    public static void register() {
        try {
            final AmtrPoleBottomBlock block = PoleBlocks.bottom();
            if (block == null) {
                return;
            }
            ColorHandlerRegistry.registerBlockColors((state, world, pos, tintIndex) -> {
                if (tintIndex != 0 || !(world instanceof World level) || pos == null) {
                    return 0xFFFFFFFF;
                }
                final int rgb = colorAt(level, pos);
                return 0xFF000000 | rgb;
            }, block);
            LteLog.LOGGER.info("[lte] pole tint provider registered");
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] pole tint provider unavailable (the groove stays white)", t);
        }
    }

    private static int colorAt(final World world, final BlockPos pos) {
        try {
            final int fromEntity = AmtrPoleBottomBlock.effectiveTint(world, pos) & 0xFFFFFF;
            if (fromEntity != 0xFFFFFF) {
                return fromEntity;
            }
            if (CLIENT_COLORS.size() > CLIENT_CACHE_LIMIT) {
                CLIENT_COLORS.clear();
            }
            final String key = world.getRegistryKey().getValue() + "#" + pos.asLong();
            final int cached = CLIENT_COLORS.computeIfAbsent(key, k -> PoleColors.resolve(world, pos));
            return cached == 0 ? 0xFFFFFF : (cached & 0xFFFFFF);
        } catch (final Throwable t) {
            return 0xFFFFFF;
        }
    }
}
