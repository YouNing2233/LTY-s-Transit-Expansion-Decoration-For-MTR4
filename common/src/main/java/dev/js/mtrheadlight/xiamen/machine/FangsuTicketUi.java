
package dev.js.mtrheadlight.xiamen.machine;

import java.lang.reflect.Method;
import java.util.function.BiConsumer;

import dev.js.mtrheadlight.LteLog;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class FangsuTicketUi {

    private static final String HOOKS_CLASS = "com.fangsu.client.ClientHooks";

    private static final String OPEN_METHOD = "openTicketMachineScreen";

    private static final String MOD_ID = "fangsu";

    private static volatile BiConsumer<Text, BlockPos> opener;

    private static boolean attempted;

    private FangsuTicketUi() {
    }

    public static boolean loaded() {
        try {
            return FabricLoader.getInstance().isModLoaded(MOD_ID);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void installClientBridge() {
        if (attempted) {
            return;
        }
        attempted = true;
        if (!loaded()) {
            LteLog.LOGGER.info("[lte] ticket machine: fangsu not installed, vanilla MTR UI only");
            return;
        }
        try {
            final Class<?> hooks = Class.forName(HOOKS_CLASS);
            for (final Method candidate : hooks.getMethods()) {
                if (!OPEN_METHOD.equals(candidate.getName())) {
                    continue;
                }
                final Class<?>[] params = candidate.getParameterTypes();
                if (params.length != 2
                        || !params[0].isAssignableFrom(Text.class)
                        || !params[1].isAssignableFrom(BlockPos.class)) {
                    continue;
                }
                candidate.setAccessible(true);
                opener = (title, pos) -> {
                    try {
                        candidate.invoke(null, title, pos);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException("fangsu " + OPEN_METHOD + " failed", e);
                    }
                };
                LteLog.LOGGER.info("[lte] ticket machine: fangsu UI bridge ready ({})", candidate);
                return;
            }
            LteLog.LOGGER.warn("[lte] ticket machine: {}#{} not found, falling back to the vanilla UI",
                    HOOKS_CLASS, OPEN_METHOD);
        } catch (Throwable t) {
            LteLog.LOGGER.warn("[lte] ticket machine: could not reach the fangsu UI", t);
        }
    }

    public static boolean open(final Text title, final BlockPos pos) {

        installClientBridge();
        final BiConsumer<Text, BlockPos> hook = opener;
        if (hook == null) {
            return false;
        }
        try {
            hook.accept(title, pos);
            return true;
        } catch (Throwable t) {
            opener = null;
            LteLog.LOGGER.warn("[lte] ticket machine: the fangsu UI threw, disabling the bridge", t);
            return false;
        }
    }
}
