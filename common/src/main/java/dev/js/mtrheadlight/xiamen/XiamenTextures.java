
package dev.js.mtrheadlight.xiamen;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

public final class XiamenTextures {

    public static final String MOD_NAMESPACE = "mtrlte";

    public static final String PACK_NAMESPACE = "mtr";

    public static volatile boolean useModTextures = true;

    private static final Map<String, String> RESOLVED = new ConcurrentHashMap<>();

    private static volatile ResourceManager lastManager;

    private static final ThreadLocal<String> ACTIVE_NAMESPACE = new ThreadLocal<>();

    private static final ThreadLocal<String> ACTIVE_LIGHT_COLOR = new ThreadLocal<>();

    private static final ThreadLocal<String> ACTIVE_VARIANT = new ThreadLocal<>();

    private XiamenTextures() {
    }

    public static void withNamespace(final String namespace, final Runnable body) {
        withNamespace(namespace, null, body);
    }

    public static void withNamespace(final String namespace, final String doorLightColor, final Runnable body) {
        withVariant(namespace, null, doorLightColor, body);
    }

    public static void withVariant(final String namespace, final String variant, final String doorLightColor,
                                   final Runnable body) {
        if (body == null) {
            return;
        }
        if (!useModTextures || namespace == null || namespace.isEmpty() || PACK_NAMESPACE.equals(namespace)) {
            body.run();
            return;
        }
        final String previous = ACTIVE_NAMESPACE.get();
        final String previousColor = ACTIVE_LIGHT_COLOR.get();
        final String previousVariant = ACTIVE_VARIANT.get();
        ACTIVE_NAMESPACE.set(namespace);
        if (doorLightColor != null) {
            ACTIVE_LIGHT_COLOR.set(doorLightColor);
        }
        if (variant != null && !variant.isEmpty()) {
            ACTIVE_VARIANT.set(variant);
        }
        try {
            body.run();
        } finally {
            if (previous == null) {
                ACTIVE_NAMESPACE.remove();
            } else {
                ACTIVE_NAMESPACE.set(previous);
            }
            if (previousColor == null) {
                ACTIVE_LIGHT_COLOR.remove();
            } else {
                ACTIVE_LIGHT_COLOR.set(previousColor);
            }
            if (previousVariant == null) {
                ACTIVE_VARIANT.remove();
            } else {
                ACTIVE_VARIANT.set(previousVariant);
            }
        }
    }

    public static void withVariant(final String variant, final String doorLightColor, final Runnable body) {
        withVariant(MOD_NAMESPACE, variant, doorLightColor, body);
    }

    public static String resolveActive(final String formatted) {
        final String namespace = ACTIVE_NAMESPACE.get();
        if (namespace == null) {
            return formatted;
        }
        try {
            return resolve(namespace, formatted, ACTIVE_VARIANT.get(), ACTIVE_LIGHT_COLOR.get());
        } catch (Throwable t) {

            return formatted;
        }
    }

    public static String resolve(final Object renderer, final String raw) {
        if (!useModTextures || raw == null || !(renderer instanceof IXiamenTextureNamespace provider)) {
            return raw;
        }
        return resolve(provider.lte$textureNamespace(), raw);
    }

    public static String resolve(final String namespace, final String raw) {
        return resolve(namespace, raw, null);
    }

    public static String resolve(final String namespace, final String raw, final String doorLightColor) {
        return resolve(namespace, raw, null, doorLightColor);
    }

    public static String resolve(final String namespace, final String raw, final String variant,
                                 final String doorLightColor) {
        if (!useModTextures || raw == null) {
            return raw;
        }
        if (namespace == null || namespace.isEmpty() || PACK_NAMESPACE.equals(namespace)
                || !raw.startsWith(PACK_NAMESPACE + ":")) {
            return raw;
        }

        resetIfResourceManagerChanged();
        final String tint = doorLightColor == null ? "" : doorLightColor;
        final String suffix = variant == null ? "" : variant;
        final String key = namespace + '|' + suffix + '|' + tint + '|' + raw;
        final String cached = RESOLVED.get(key);
        if (cached != null) {
            return cached;
        }
        final String resolved = remap(namespace, raw, suffix, tint);
        RESOLVED.put(key, resolved);
        return resolved;
    }

    private static String remap(final String namespace, final String raw, final String variant,
                                final String lightColor) {
        final String path = raw.substring(PACK_NAMESPACE.length() + 1);
        final boolean hasVariant = variant != null && !variant.isEmpty();
        final boolean colored = lightColor != null && !lightColor.isEmpty() && !"orange".equals(lightColor)
                && isDoorLight(path);

        final java.util.List<String> tries = new java.util.ArrayList<>(4);
        if (colored) {
            if (hasVariant) {
                tries.add(insertBeforeExtension(path, variant + '_' + lightColor));
            }
            tries.add(insertBeforeExtension(path, '_' + lightColor));
        }
        if (hasVariant) {
            tries.add(insertBeforeExtension(path, variant));
        }
        tries.add(path);

        for (final String candidatePath : tries) {
            final String candidate = namespace + ':' + candidatePath;
            if (exists(candidate)) {
                return candidate;
            }
        }
        return raw;
    }

    private static String insertBeforeExtension(final String path, final String suffix) {
        return path.endsWith(".png")
                ? path.substring(0, path.length() - 4) + suffix + ".png"
                : path + suffix + ".png";
    }

    private static boolean isDoorLight(final String path) {
        return path.endsWith("light_on.png") || path.endsWith("light_off.png");
    }

    private static boolean exists(final String id) {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) {
                return false;
            }
            final Identifier identifier = Identifier.tryParse(id);
            if (identifier == null) {
                return false;
            }
            return !client.getResourceManager().getAllResources(identifier).isEmpty();
        } catch (Throwable t) {

            return false;
        }
    }

    private static void resetIfResourceManagerChanged() {
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) {
                return;
            }
            final ResourceManager manager = client.getResourceManager();
            if (manager != lastManager) {
                lastManager = manager;
                RESOLVED.clear();
            }
        } catch (Throwable ignored) {

        }
    }

    public static int cachedCount() {
        return RESOLVED.size();
    }
}
