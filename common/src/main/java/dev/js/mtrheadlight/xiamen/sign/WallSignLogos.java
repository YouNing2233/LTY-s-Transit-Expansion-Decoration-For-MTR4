
package dev.js.mtrheadlight.xiamen.sign;

public final class WallSignLogos {

    private static final ThreadLocal<String> BRAND = new ThreadLocal<>();

    private WallSignLogos() {
    }

    public static void push(final String brand) {
        if (brand == null || brand.isEmpty()) {
            return;
        }
        BRAND.set(brand);
    }

    public static void pop() {
        BRAND.remove();
    }

    public static String brand() {
        return BRAND.get();
    }

    public static String texturePath(final String logo) {

        return "textures/block/" + logo + ".png";
    }

    public static String cacheKeySuffix() {
        final String brand = BRAND.get();
        return brand == null ? "" : "_sign_" + brand;
    }
}
