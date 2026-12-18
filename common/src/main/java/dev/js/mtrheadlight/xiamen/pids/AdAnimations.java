
package dev.js.mtrheadlight.xiamen.pids;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;

import dev.js.mtrheadlight.LteLog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

public final class AdAnimations {

    private static final int MAX_FRAMES = 4000;

    private static final long MAX_PIXELS = 96_000_000L;

    private static final int MAX_ANIMATIONS = 32;

    private static final int DEFAULT_DELAY_CS = 10;

    private static final String NAMESPACE = "mtrlte";

    private static final Map<Identifier, Animation> CACHE = new HashMap<>();

    private static final Set<Identifier> PENDING = new HashSet<>();

    private static final Map<Identifier, Decoded> DECODED = new HashMap<>();

    private static final Set<Identifier> WARNED = new HashSet<>();

    private static int generation = 0;

    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "LteAdGif");
        thread.setDaemon(true);
        return thread;
    });

    private AdAnimations() {
    }

    public static Identifier frameOf(final Identifier image, final long nowMs) {
        if (image == null) {
            return null;
        }
        synchronized (CACHE) {
            Animation animation = CACHE.get(image);
            if (animation == null) {

                requestDecodeLocked(image);
                return image;
            }
            if (animation.state == Animation.State.DECODING) {

                animation = promoteLocked(image);
                if (animation.state != Animation.State.READY) {
                    return image;
                }
            }
            if (animation.state != Animation.State.READY) {
                return image;
            }
            return animation.frameAt(nowMs);
        }
    }

    public static long durationMs(final Identifier image) {
        if (image == null) {
            return 0L;
        }
        synchronized (CACHE) {
            final Animation animation = CACHE.get(image);
            if (animation == null || animation.state != Animation.State.READY) {
                return 0L;
            }
            return animation.totalMs;
        }
    }

    public static void clear() {
        synchronized (CACHE) {
            clearLocked();
        }
    }

    private static void requestDecodeLocked(final Identifier image) {
        if (PENDING.contains(image)) {
            return;
        }
        if (CACHE.size() >= MAX_ANIMATIONS) {
            clearLocked();
        }
        PENDING.add(image);
        CACHE.put(image, Animation.DECODING);
        final int gen = generation;
        try {
            DECODER.execute(() -> decodeAsync(image, gen));
        } catch (final Throwable t) {

            PENDING.remove(image);
            CACHE.put(image, Animation.STATIC);
            warnOnce(image, t);
        }
    }

    private static void decodeAsync(final Identifier image, final int gen) {
        Decoded decoded = null;
        Throwable error = null;
        String limit = null;
        try {
            decoded = load(image);
        } catch (final TooBig e) {
            limit = e.getMessage();
        } catch (final Throwable t) {
            error = t;
        }
        synchronized (CACHE) {
            if (gen != generation) {

                if (decoded != null) {
                    decoded.close();
                }
                return;
            }
            PENDING.remove(image);
            if (decoded != null) {
                DECODED.put(image, decoded);
                return;
            }

            if (error != null) {
                warnOnce(image, error);
            } else if (limit != null) {
                warnLimit(image, limit);
            }
            CACHE.put(image, Animation.STATIC);
        }
    }

    private static Animation promoteLocked(final Identifier image) {
        final Decoded decoded = DECODED.remove(image);
        if (decoded == null) {
            final Animation animation = CACHE.get(image);
            return animation == null ? Animation.STATIC : animation;
        }
        PENDING.remove(image);
        final Animation ready = register(image, decoded);
        final Animation result = ready == null ? Animation.STATIC : ready;
        CACHE.put(image, result);
        return result;
    }

    private static void clearLocked() {
        generation++;
        for (final Animation animation : CACHE.values()) {
            animation.destroy();
        }
        CACHE.clear();
        for (final Decoded decoded : DECODED.values()) {
            decoded.close();
        }
        DECODED.clear();
        PENDING.clear();
        WARNED.clear();
    }

    private static void warnOnce(final Identifier image, final Throwable t) {
        if (WARNED.add(image)) {
            LteLog.LOGGER.warn("[lte] ad gif: cannot decode {}, keeping the static image", image, t);
        }
    }

    private static void warnLimit(final Identifier image, final String why) {
        if (WARNED.add(image)) {
            LteLog.LOGGER.warn("[lte] ad gif: {} is {}, keeping the static image", image, why);
        }
    }

    private static Decoded load(final Identifier image) throws IOException {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return null;
        }
        final Optional<Resource> resource = client.getResourceManager().getResource(image);
        if (resource.isEmpty()) {
            return null;
        }
        final byte[] bytes;
        try (InputStream raw = resource.get().getInputStream()) {
            bytes = raw.readAllBytes();
        }

        if (bytes.length < 4 || bytes[0] != 'G' || bytes[1] != 'I' || bytes[2] != 'F' || bytes[3] != '8') {
            return null;
        }
        return decode(bytes);
    }

    private static Decoded decode(final byte[] data) throws IOException {
        ImageReader reader = null;
        ImageInputStream iis = null;
        try {
            final Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
            if (!readers.hasNext()) {
                return null;
            }
            reader = readers.next();

            iis = new MemoryCacheImageInputStream(new ByteArrayInputStream(data));
            reader.setInput(iis, false);

            final int count;
            try {
                count = reader.getNumImages(true);
            } catch (final IOException e) {
                return null;
            }
            if (count <= 1) {
                return null;
            }
            if (count > MAX_FRAMES) {
                throw new TooBig("too many frames (" + count + " > " + MAX_FRAMES + ")");
            }

            final int[] canvasSize = canvasSizeOf(reader);
            final int screenW = canvasSize[0];
            final int screenH = canvasSize[1];
            if (screenW <= 0 || screenH <= 0) {
                return null;
            }

            return compose(reader, count, screenW, screenH);
        } finally {
            if (iis != null) {
                try {
                    iis.close();
                } catch (final IOException ignored) {

                }
            }
            if (reader != null) {
                reader.dispose();
            }
        }
    }

    private static int[] canvasSizeOf(final ImageReader reader) {
        try {
            final javax.imageio.metadata.IIOMetadata meta = reader.getStreamMetadata();
            if (meta != null) {
                final Node root = meta.getAsTree(meta.getNativeMetadataFormatName());
                for (Node child = root.getFirstChild(); child != null; child = child.getNextSibling()) {
                    if (!"LogicalScreenDescriptor".equals(child.getNodeName())) {
                        continue;
                    }
                    final Node w = child.getAttributes().getNamedItem("logicalScreenWidth");
                    final Node h = child.getAttributes().getNamedItem("logicalScreenHeight");
                    if (w != null && h != null) {
                        return new int[]{Math.max(1, Integer.parseInt(w.getNodeValue())),
                                Math.max(1, Integer.parseInt(h.getNodeValue()))};
                    }
                }
            }
        } catch (final Throwable ignored) {

        }
        try {
            return new int[]{reader.getWidth(0), reader.getHeight(0)};
        } catch (final Throwable t) {
            return new int[]{0, 0};
        }
    }

    private static Decoded compose(final ImageReader reader, final int count,
                                   final int screenW, final int screenH) throws IOException {
        final int[] delaysMs = new int[count];

        final long budget = MAX_PIXELS;
        final double fit = (double) budget / Math.max(1L, (long) screenW * screenH * count);
        final double scale = fit >= 1.0 ? 1.0 : Math.sqrt(fit);
        final List<BufferedImage> images = new ArrayList<>(count);
        BufferedImage canvas = new BufferedImage(screenW, screenH, BufferedImage.TYPE_INT_ARGB);
        BufferedImage savedBefore = null;
        FrameMeta previous = null;
        long totalMs = 0L;
        for (int i = 0; i < count; i++) {
            FrameMeta meta;
            try {
                meta = metaOf(reader.getImageMetadata(i), screenW, screenH);
            } catch (final Throwable t) {

                meta = FrameMeta.fallback(screenW, screenH);
            }

            if (previous != null) {
                if (previous.disposal == FrameMeta.DISPOSE_BACKGROUND) {
                    clearRect(canvas, previous);
                } else if (previous.disposal == FrameMeta.DISPOSE_PREVIOUS && savedBefore != null) {
                    canvas = copyOf(savedBefore);
                }
            }
            savedBefore = meta.disposal == FrameMeta.DISPOSE_PREVIOUS ? copyOf(canvas) : null;

            final BufferedImage patch = reader.read(i);
            if (patch != null) {
                final Graphics2D g = canvas.createGraphics();
                try {
                    g.drawImage(patch, meta.x, meta.y, null);
                } finally {
                    g.dispose();
                }
            }

            images.add(scale >= 0.999 ? copyOf(canvas) : scaled(canvas, scale));
            delaysMs[i] = Math.max(1, meta.delayCs) * 10;
            totalMs += delaysMs[i];
            previous = meta;
        }

        return new Decoded(images.toArray(new BufferedImage[0]), delaysMs, totalMs,
                toNativeImage(images.get(0)));
    }

    private static BufferedImage scaled(final BufferedImage source, final double scale) {
        final int w = Math.max(1, (int) Math.round(source.getWidth() * scale));
        final int h = Math.max(1, (int) Math.round(source.getHeight() * scale));
        final BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static NativeImage toNativeImage(final BufferedImage source) {
        final int w = source.getWidth();
        final int h = source.getHeight();
        final NativeImage image = new NativeImage(NativeImage.Format.RGBA, w, h, true);
        try {
            final int[] pixels = source.getRGB(0, 0, w, h, null, 0, w);
            for (int y = 0; y < h; y++) {
                final int row = y * w;
                for (int x = 0; x < w; x++) {
                    final int argb = pixels[row + x];

                    image.setColor(x, y,
                            (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
                }
            }
            return image;
        } catch (final Throwable t) {
            image.close();
            throw t;
        }
    }

    private static Animation register(final Identifier image, final Decoded decoded) {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            decoded.close();
            return null;
        }
        final TextureManager textures = client.getTextureManager();
        final String hash = Integer.toHexString(image.toString().hashCode());
        final Identifier id = new Identifier(NAMESPACE, "ad_gif/" + hash);
        try {
            final NativeImage first = decoded.first;
            final NativeImageBackedTexture texture = new NativeImageBackedTexture(first);
            textures.registerTexture(id, texture);

            LteLog.LOGGER.info("[lte] ad gif: {} frames={} {}x{} total={}ms",
                    image, decoded.frames.length, first.getWidth(), first.getHeight(), decoded.totalMs);
            return new Animation(Animation.State.READY, id, texture, decoded.frames,
                    decoded.delaysMs, decoded.totalMs);
        } catch (final Throwable t) {
            try {
                textures.destroyTexture(id);
            } catch (final Throwable ignored) {

            }
            decoded.close();
            warnOnce(image, t);
            return null;
        }
    }

    private static void clearRect(final BufferedImage canvas, final FrameMeta meta) {
        final Graphics2D g = canvas.createGraphics();
        try {
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(meta.x, meta.y, Math.max(1, meta.w), Math.max(1, meta.h));
        } finally {
            g.dispose();
        }
    }

    private static BufferedImage copyOf(final BufferedImage source) {
        final BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = copy.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.drawImage(source, 0, 0, null);
        } finally {
            g.dispose();
        }
        return copy;
    }

    private static FrameMeta metaOf(final IIOMetadata metadata, final int screenW, final int screenH) {
        if (metadata == null) {
            return FrameMeta.fallback(screenW, screenH);
        }
        int x = 0;
        int y = 0;
        int w = screenW;
        int h = screenH;
        int delayCs = DEFAULT_DELAY_CS;
        int disposal = FrameMeta.DISPOSE_NONE;
        try {
            final Node root = metadata.getAsTree("javax_imageio_gif_image_1.0");
            for (Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
                final String name = node.getNodeName();
                final NamedNodeMap attributes = node.getAttributes();
                if (attributes == null) {
                    continue;
                }
                if ("ImageDescriptor".equals(name)) {
                    x = intAttr(attributes, "imageLeftPosition", x);
                    y = intAttr(attributes, "imageTopPosition", y);
                    w = intAttr(attributes, "imageWidth", w);
                    h = intAttr(attributes, "imageHeight", h);
                } else if ("GraphicControlExtension".equals(name)) {
                    delayCs = intAttr(attributes, "delayTime", delayCs);
                    final Node disposalNode = attributes.getNamedItem("disposalMethod");
                    if (disposalNode != null) {
                        disposal = FrameMeta.disposalOf(disposalNode.getNodeValue());
                    }
                }
            }
        } catch (final Throwable ignored) {

        }
        return new FrameMeta(x, y, w, h, delayCs <= 0 ? DEFAULT_DELAY_CS : delayCs, disposal);
    }

    private static int intAttr(final NamedNodeMap attributes, final String name, final int fallback) {
        try {
            final Node node = attributes.getNamedItem(name);
            if (node == null || node.getNodeValue() == null) {
                return fallback;
            }
            return Integer.parseInt(node.getNodeValue().trim());
        } catch (final Throwable ignored) {
            return fallback;
        }
    }

    private static final class TooBig extends RuntimeException {
        TooBig(final String why) {
            super(why, null, false, false);
        }
    }

    private static final class Decoded {
        final BufferedImage[] frames;
        final int[] delaysMs;
        final long totalMs;
        final NativeImage first;

        Decoded(final BufferedImage[] frames, final int[] delaysMs, final long totalMs,
                final NativeImage first) {
            this.frames = frames;
            this.delaysMs = delaysMs;
            this.totalMs = totalMs;
            this.first = first;
        }

        void close() {
            try {
                first.close();
            } catch (final Throwable ignored) {

            }
        }
    }

    private static final class FrameMeta {
        static final int DISPOSE_NONE = 0;
        static final int DISPOSE_BACKGROUND = 1;
        static final int DISPOSE_PREVIOUS = 2;

        final int x;
        final int y;
        final int w;
        final int h;
        final int delayCs;
        final int disposal;

        FrameMeta(final int x, final int y, final int w, final int h,
                  final int delayCs, final int disposal) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.delayCs = delayCs;
            this.disposal = disposal;
        }

        static FrameMeta fallback(final int screenW, final int screenH) {
            return new FrameMeta(0, 0, screenW, screenH, DEFAULT_DELAY_CS, DISPOSE_NONE);
        }

        static int disposalOf(final String value) {
            if (value == null) {
                return DISPOSE_NONE;
            }
            return switch (value.trim()) {
                case "restoreToBackgroundColor" -> DISPOSE_BACKGROUND;
                case "restoreToPrevious" -> DISPOSE_PREVIOUS;
                default -> DISPOSE_NONE;
            };
        }
    }

    private static final class Animation {

        enum State {
            STATIC,
            DECODING,
            READY
        }

        static final Animation STATIC = new Animation(State.STATIC, null, null, null, null, 0L);
        static final Animation DECODING = new Animation(State.DECODING, null, null, null, null, 0L);

        final State state;
        final Identifier id;
        final NativeImageBackedTexture texture;
        final BufferedImage[] frames;
        final int[] delaysMs;
        final long totalMs;

        private int shown = -1;

        Animation(final State state, final Identifier id, final NativeImageBackedTexture texture,
                  final BufferedImage[] frames, final int[] delaysMs, final long totalMs) {
            this.state = state;
            this.id = id;
            this.texture = texture;
            this.frames = frames;
            this.delaysMs = delaysMs;
            this.totalMs = totalMs;
        }

        Identifier frameAt(final long elapsedMs) {
            if (id == null || frames == null || frames.length == 0) {
                return null;
            }
            if (frames.length == 1 || totalMs <= 0L) {
                return id;
            }
            long t = Math.floorMod(elapsedMs, totalMs);
            int index = frames.length - 1;
            for (int i = 0; i < frames.length; i++) {
                if (t < delaysMs[i]) {
                    index = i;
                    break;
                }
                t -= delaysMs[i];
            }
            if (index != this.shown) {
                this.shown = index;
                upload(index);
            }
            return id;
        }

        private void upload(final int index) {
            try {
                final BufferedImage frame = frames[index];
                final NativeImage target = texture.getImage();
                if (target == null) {
                    return;
                }
                final int w = Math.min(frame.getWidth(), target.getWidth());
                final int h = Math.min(frame.getHeight(), target.getHeight());
                final int[] pixels = frame.getRGB(0, 0, w, h, null, 0, w);
                for (int y = 0; y < h; y++) {
                    final int row = y * w;
                    for (int x = 0; x < w; x++) {
                        final int argb = pixels[row + x];
                        target.setColor(x, y,
                                (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF));
                    }
                }
                texture.upload();
            } catch (final Throwable t) {
                warnOnce(id, t);
            }
        }

        void destroy() {
            if (id == null) {
                return;
            }
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) {
                return;
            }
            try {
                client.getTextureManager().destroyTexture(id);
            } catch (final Throwable ignored) {

            }
        }
    }
}
