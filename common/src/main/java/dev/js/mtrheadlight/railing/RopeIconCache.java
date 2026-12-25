package dev.js.mtrheadlight.railing;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

public final class RopeIconCache {

    private static final String[] IMAGE_SUFFIXES = {".png", ".jpg", ".jpeg", ".gif"};

    private static final int MAX_FRAMES = 400;

    private static final int DEFAULT_DELAY_CS = 10;

    private static final int MAX_URL_DIMENSION = 4096;

    private static final long MAX_URL_PIXELS = 0x400000L;

    private static final int MAX_URL_ENTRIES = 32;

    private static final Object LOCK = new Object();

    private static final Map<String, Icon> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Double> ASPECTS = new ConcurrentHashMap<>();
    private static final Map<Identifier, RenderLayer> LAYERS = new ConcurrentHashMap<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    private static final Map<String, UrlEntry> URLS = new ConcurrentHashMap<>();
    private static final ExecutorService URL_POOL = Executors.newFixedThreadPool(2, r -> {
        final Thread t = new Thread(r, "lted-rope-icon-url");
        t.setDaemon(true);
        return t;
    });
    private static volatile List<Identifier> ALL_IMAGES;

    private RopeIconCache() {
    }

    public static boolean isSupported(final String path) {
        if (path == null) {
            return false;
        }
        final String lower = path.toLowerCase(Locale.ROOT);
        for (final String suffix : IMAGE_SUFFIXES) {
            if (lower.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isHttpUrl(final String value) {
        return RopeNetImageLoader.isHttpUrl(value);
    }

    public static List<Identifier> listAllImages() {
        List<Identifier> cached = ALL_IMAGES;
        if (cached != null) {
            return cached;
        }
        final List<Identifier> out = new ArrayList<>();
        try {
            final MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) {
                final Map<Identifier, Resource> found = client.getResourceManager()
                        .findResources("", id -> isSupported(id.getPath()));
                for (final Identifier id : found.keySet()) {
                    if (isSupported(id.getPath())) {
                        out.add(id);
                    }
                }
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] rope icons: could not scan resource packs", t);
        }
        out.sort(Comparator.comparing(Identifier::toString));
        cached = Collections.unmodifiableList(out);
        ALL_IMAGES = cached;
        return cached;
    }

    public static String fileName(final Identifier id) {
        if (id == null) {
            return "";
        }
        final String path = id.getPath();
        final int slash = path.lastIndexOf('/');
        final String name = slash >= 0 ? path.substring(slash + 1) : path;
        return "minecraft".equals(id.getNamespace()) ? name : id.getNamespace() + ":" + name;
    }

    public static Identifier parse(final String value) {
        if (value == null || value.isBlank() || isHttpUrl(value)) {
            return null;
        }
        try {
            return Identifier.tryParse(value.trim());
        } catch (final Throwable ignored) {
            return null;
        }
    }

    public static String sourceOf(final RopeConfig cfg) {
        if (cfg == null) {
            return "";
        }
        if (cfg.iconUrl != null && isHttpUrl(cfg.iconUrl)) {
            return cfg.iconUrl.trim();
        }
        return cfg.icon == null ? "" : cfg.icon.trim();
    }

    public static String displayName(final String source) {
        if (source == null || source.isBlank()) {
            return "";
        }
        if (isHttpUrl(source)) {
            final String s = source.trim();
            try {
                final URI uri = URI.create(s);
                final String host = uri.getHost() == null ? "url" : uri.getHost();
                final String path = uri.getPath();
                if (path == null || path.isEmpty()) {
                    return host;
                }
                final int slash = path.lastIndexOf('/');
                final String last = slash >= 0 ? path.substring(slash + 1) : path;
                return last.isEmpty() ? host : host + "/" + last;
            } catch (final Throwable ignored) {
                return s;
            }
        }
        final Identifier id = parse(source);
        return id == null ? source : fileName(id);
    }

    public static void requestUrl(final String rawUrl) {
        if (!isHttpUrl(rawUrl)) {
            return;
        }
        final String url = rawUrl.trim();
        final UrlEntry existing = URLS.get(url);
        if (existing != null && existing.state != UrlEntry.FAILED) {
            return;
        }
        if (existing == null && URLS.size() >= MAX_URL_ENTRIES) {

            URLS.entrySet().removeIf(e -> e.getValue().state == UrlEntry.FAILED);
            if (URLS.size() >= MAX_URL_ENTRIES) {
                final UrlEntry rejected = new UrlEntry();
                rejected.state = UrlEntry.FAILED;
                rejected.error = "网络图数量已达上限（" + MAX_URL_ENTRIES + "）";
                URLS.put(url, rejected);
                return;
            }
        }
        final UrlEntry entry = new UrlEntry();
        URLS.put(url, entry);
        try {
            URL_POOL.execute(() -> {
                try {
                    final byte[] bytes = RopeNetImageLoader.download(url);
                    if (bytes == null || bytes.length == 0) {
                        throw new IOException("图床返回空内容");
                    }
                    final Decoded decoded = decodeWebBytes(bytes);
                    if (decoded == null || decoded.frames == null || decoded.frames.length == 0) {
                        throw new IOException("无法解码图片");
                    }
                    entry.frames = decoded.frames;
                    entry.delaysMs = decoded.delaysMs;
                    entry.state = UrlEntry.READY;
                    LteLog.LOGGER.info("[lte] rope icon url loaded: {} frames={} {}x{}",
                            displayName(url), Integer.valueOf(decoded.frames.length),
                            Integer.valueOf(decoded.frames[0].getWidth()),
                            Integer.valueOf(decoded.frames[0].getHeight()));
                } catch (final Throwable t) {
                    entry.error = t.getMessage() == null || t.getMessage().isBlank()
                            ? t.getClass().getSimpleName() : t.getMessage();
                    entry.state = UrlEntry.FAILED;
                    LteLog.LOGGER.warn("[lte] rope icon url failed: {} ({})", displayName(url), entry.error);
                }
            });
        } catch (final Throwable t) {
            entry.error = "下载任务无法提交";
            entry.state = UrlEntry.FAILED;
        }
    }

    public static String statusText(final String rawUrl) {
        if (!isHttpUrl(rawUrl)) {
            return "";
        }
        final UrlEntry entry = URLS.get(rawUrl.trim());
        if (entry == null) {
            return "";
        }
        if (entry.state == UrlEntry.PENDING) {
            return "下载中…";
        }
        if (entry.state == UrlEntry.READY) {
            final int frames = entry.frames == null ? 0 : entry.frames.length;
            return frames > 1 ? "图床已连接（gif " + frames + " 帧）" : "图床已连接（静态图）";
        }
        return "连接失败：" + (entry.error == null || entry.error.isBlank() ? "未知错误" : entry.error);
    }

    public static boolean urlReady(final String rawUrl) {
        if (!isHttpUrl(rawUrl)) {
            return false;
        }
        final UrlEntry entry = URLS.get(rawUrl.trim());
        return entry != null && entry.state == UrlEntry.READY;
    }

    public static double pixelAspect(final String source) {
        if (source == null || source.isBlank()) {
            return 1.0D;
        }
        final String key = source.trim();
        final Double cached = ASPECTS.get(key);
        if (cached != null) {
            return cached;
        }
        double aspect = 1.0D;
        boolean finalValue = true;
        try {
            if (isHttpUrl(key)) {
                final UrlEntry entry = URLS.get(key);
                if (entry == null || entry.state != UrlEntry.READY
                        || entry.frames == null || entry.frames.length == 0) {
                    finalValue = false;
                } else if (entry.frames[0].getWidth() > 0 && entry.frames[0].getHeight() > 0) {
                    aspect = (double) entry.frames[0].getWidth() / (double) entry.frames[0].getHeight();
                }
            } else {
                final Identifier id = parse(key);
                if (id == null) {
                    finalValue = false;
                } else {
                    final byte[] bytes = readBytes(id);
                    if (bytes != null && bytes.length >= 4) {
                        if (isGif(bytes)) {
                            ImageReader reader = null;
                            ImageInputStream iis = null;
                            try {
                                final Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
                                if (readers.hasNext()) {
                                    reader = readers.next();
                                    iis = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes));
                                    reader.setInput(iis, false);
                                    final int w = reader.getWidth(0);
                                    final int h = reader.getHeight(0);
                                    if (w > 0 && h > 0) {
                                        aspect = (double) w / (double) h;
                                    }
                                }
                            } finally {
                                closeQuietly(iis, reader);
                            }
                        } else {
                            try (InputStream in = new ByteArrayInputStream(bytes)) {
                                final BufferedImage img = ImageIO.read(in);
                                if (img != null && img.getWidth() > 0 && img.getHeight() > 0) {
                                    aspect = (double) img.getWidth() / (double) img.getHeight();
                                }
                            }
                        }
                    }
                }
            }
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] rope icons: could not read size of {}", key, t);
        }
        if (finalValue) {
            ASPECTS.put(key, aspect);
        }
        return aspect;
    }

    public static double pixelAspect(final Identifier source) {
        return source == null ? 1.0D : pixelAspect(source.toString());
    }

    public static Identifier frameOf(final String source, final long nowMs) {
        if (source == null || source.isBlank()) {
            return null;
        }
        final String key = source.trim();
        if (isHttpUrl(key)) {
            return frameOfUrl(key, nowMs);
        }
        return frameOfResource(key, nowMs);
    }

    private static Identifier frameOfUrl(final String url, final long nowMs) {
        Icon icon = CACHE.get(url);
        if (icon == null) {
            final UrlEntry entry = URLS.get(url);
            if (entry == null) {
                requestUrl(url);
                return null;
            }
            if (entry.state != UrlEntry.READY || entry.frames == null || entry.frames.length == 0) {
                return null;
            }
            synchronized (LOCK) {
                icon = CACHE.get(url);
                if (icon == null) {
                    icon = registerIcon(url, entry.frames, entry.delaysMs);
                    if (icon == null) {
                        return null;
                    }
                    CACHE.put(url, icon);
                }
            }
        }
        return icon.frameAt(nowMs);
    }

    private static Identifier frameOfResource(final String key, final long nowMs) {
        Icon icon = CACHE.get(key);
        if (icon == null) {
            synchronized (LOCK) {
                icon = CACHE.get(key);
                if (icon == null) {
                    if (FAILED.contains(key)) {
                        return null;
                    }
                    icon = loadResource(key);
                    if (icon == null) {
                        FAILED.add(key);
                        return null;
                    }
                    CACHE.put(key, icon);
                }
            }
        }
        return icon.frameAt(nowMs);
    }

    public static RenderLayer layer(final Identifier textureId) {
        if (textureId == null) {
            return null;
        }
        return LAYERS.computeIfAbsent(textureId, id -> RenderLayer.getEntityCutoutNoCull(id));
    }

    public static void clear() {
        synchronized (LOCK) {
            final MinecraftClient client = MinecraftClient.getInstance();
            for (final Icon icon : CACHE.values()) {
                if (client == null) {
                    break;
                }
                try {
                    client.getTextureManager().destroyTexture(icon.textureId);
                } catch (final Throwable ignored) {

                }
            }
            CACHE.clear();
            LAYERS.clear();
            ASPECTS.clear();
            FAILED.clear();
            ALL_IMAGES = null;
        }
    }

    private static byte[] readBytes(final Identifier source) throws IOException {
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return null;
        }
        final Optional<Resource> resource = client.getResourceManager().getResource(source);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream raw = resource.get().getInputStream()) {
            return raw.readAllBytes();
        }
    }

    private static boolean isGif(final byte[] bytes) {
        return bytes.length >= 4 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
    }

    private static Icon loadResource(final String key) {
        try {
            final Identifier id = Identifier.tryParse(key);
            if (id == null) {
                return null;
            }
            final byte[] bytes = readBytes(id);
            if (bytes == null || bytes.length == 0) {
                return null;
            }
            final Decoded decoded = decodeBytes(bytes);
            if (decoded == null || decoded.frames == null || decoded.frames.length == 0) {
                return null;
            }
            final Icon icon = registerIcon(key, decoded.frames, decoded.delaysMs);
            if (icon != null) {
                LteLog.LOGGER.info("[lte] rope icon loaded: {} frames={} {}x{}", key,
                        Integer.valueOf(decoded.frames.length),
                        Integer.valueOf(decoded.frames[0].getWidth()),
                        Integer.valueOf(decoded.frames[0].getHeight()));
            }
            return icon;
        } catch (final Throwable t) {
            LteLog.LOGGER.warn("[lte] rope icons: could not load {}", key, t);
            return null;
        }
    }

    private static Icon registerIcon(final String key, final BufferedImage[] frames, final int[] delaysMs) {
        if (frames == null || frames.length == 0 || frames[0] == null) {
            return null;
        }
        final MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return null;
        }
        final TextureManager textures = client.getTextureManager();
        final Identifier id = new Identifier("mtrlte",
                "rope_icon/" + Integer.toHexString(key.hashCode()));
        final NativeImage first = toNativeImage(frames[0]);
        final NativeImageBackedTexture texture;
        try {
            texture = new NativeImageBackedTexture(first);
            textures.registerTexture(id, texture);
        } catch (final Throwable t) {
            try {
                first.close();
            } catch (final Throwable ignored) {

            }
            LteLog.LOGGER.warn("[lte] rope icons: could not register texture for {}", key, t);
            return null;
        }
        long totalMs = 0L;
        for (final int d : delaysMs) {
            totalMs += d;
        }
        ASPECTS.put(key, (double) frames[0].getWidth() / (double) frames[0].getHeight());
        return new Icon(id, texture, frames, delaysMs, totalMs);
    }

    private static Decoded decodeBytes(final byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        if (isGif(bytes)) {
            final Decoded decoded = decodeGif(bytes);
            if (decoded == null || decoded.frames == null || decoded.frames.length == 0) {
                return null;
            }
            final int[] delaysMs = new int[decoded.frames.length];
            if (decoded.delaysMs != null) {
                System.arraycopy(decoded.delaysMs, 0, delaysMs, 0,
                        Math.min(delaysMs.length, decoded.delaysMs.length));
            }
            return new Decoded(decoded.frames, delaysMs);
        }
        try (InputStream in = new ByteArrayInputStream(bytes)) {
            final BufferedImage raw = ImageIO.read(in);
            if (raw == null) {
                return null;
            }
            return new Decoded(new BufferedImage[]{toArgb(raw)}, new int[]{0});
        }
    }

    private static Decoded decodeWebBytes(final byte[] bytes) throws IOException {
        if (bytes == null || bytes.length == 0) {
            throw new IOException("图床返回空内容");
        }

        try (ImageInputStream iis = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            final Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                throw new IOException("不支持的图片格式");
            }
            final ImageReader reader = readers.next();
            try {
                reader.setInput(iis, false);
                if ("gif".equalsIgnoreCase(reader.getFormatName())) {
                    final int[] canvas = canvasSizeOf(reader);
                    int count;
                    try {
                        count = reader.getNumImages(true);
                    } catch (final IOException e) {
                        count = 1;
                    }
                    if (count <= 0) {
                        count = 1;
                    }
                    checkWebSize(canvas[0], canvas[1], Math.min(count, MAX_FRAMES));
                } else {
                    checkWebSize(reader.getWidth(0), reader.getHeight(0), 1);
                }
            } finally {
                try {
                    reader.dispose();
                } catch (final Throwable ignored) {

                }
            }
        }
        final Decoded decoded = decodeBytes(bytes);
        if (decoded == null || decoded.frames == null || decoded.frames.length == 0) {
            throw new IOException("无法解码图片");
        }
        final BufferedImage first = decoded.frames[0];
        checkWebSize(first.getWidth(), first.getHeight(), decoded.frames.length);
        return decoded;
    }

    private static void checkWebSize(final int width, final int height, final int frames) throws IOException {
        if (width <= 0 || height <= 0 || width > MAX_URL_DIMENSION || height > MAX_URL_DIMENSION
                || (long) width * (long) height * (long) Math.max(1, frames) > MAX_URL_PIXELS) {
            throw new IOException("图片分辨率过大");
        }
    }

    private static Decoded decodeGif(final byte[] data) throws IOException {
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
            int count;
            try {
                count = reader.getNumImages(true);
            } catch (final IOException e) {
                count = 1;
            }
            if (count <= 0) {
                count = 1;
            }
            count = Math.min(count, MAX_FRAMES);
            final int[] canvas = canvasSizeOf(reader);
            final int screenW = Math.max(1, canvas[0]);
            final int screenH = Math.max(1, canvas[1]);
            final int[] delaysMs = new int[count];
            final List<BufferedImage> images = new ArrayList<>(count);
            BufferedImage canvasImg = new BufferedImage(screenW, screenH, BufferedImage.TYPE_INT_ARGB);
            BufferedImage savedBefore = null;
            FrameMeta previous = null;
            for (int i = 0; i < count; i++) {
                FrameMeta meta;
                try {
                    meta = metaOf(reader.getImageMetadata(i), screenW, screenH);
                } catch (final Throwable t) {
                    meta = FrameMeta.fallback(screenW, screenH);
                }
                if (previous != null) {
                    if (previous.disposal == FrameMeta.DISPOSE_BACKGROUND) {
                        final Graphics2D g = canvasImg.createGraphics();
                        try {
                            g.setComposite(AlphaComposite.Clear);
                            g.fillRect(previous.x, previous.y, Math.max(1, previous.w), Math.max(1, previous.h));
                        } finally {
                            g.dispose();
                        }
                    } else if (previous.disposal == FrameMeta.DISPOSE_PREVIOUS && savedBefore != null) {
                        canvasImg = copyOf(savedBefore);
                    }
                }
                savedBefore = meta.disposal == FrameMeta.DISPOSE_PREVIOUS ? copyOf(canvasImg) : null;
                final BufferedImage patch = reader.read(i);
                if (patch != null) {
                    final Graphics2D g = canvasImg.createGraphics();
                    try {
                        g.drawImage(patch, meta.x, meta.y, null);
                    } finally {
                        g.dispose();
                    }
                }
                images.add(copyOf(canvasImg));
                delaysMs[i] = Math.max(1, meta.delayCs) * 10;
                previous = meta;
            }
            if (images.isEmpty()) {
                return null;
            }
            return new Decoded(images.toArray(new BufferedImage[0]), delaysMs);
        } finally {
            closeQuietly(iis, reader);
        }
    }

    private static int[] canvasSizeOf(final ImageReader reader) {
        try {
            final IIOMetadata meta = reader.getStreamMetadata();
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
            return new int[]{Math.max(1, reader.getWidth(0)), Math.max(1, reader.getHeight(0))};
        } catch (final Throwable t) {
            return new int[]{1, 1};
        }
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

    private static BufferedImage toArgb(final BufferedImage source) {
        final int w = Math.max(1, source.getWidth());
        final int h = Math.max(1, source.getHeight());
        final BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D g = out.createGraphics();
        try {
            g.setComposite(AlphaComposite.Src);
            g.drawImage(source, 0, 0, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static BufferedImage copyOf(final BufferedImage source) {
        return toArgb(source);
    }

    private static NativeImage toNativeImage(final BufferedImage source) {
        final int w = Math.max(1, source.getWidth());
        final int h = Math.max(1, source.getHeight());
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

    private static void closeQuietly(final ImageInputStream iis, final ImageReader reader) {
        if (iis != null) {
            try {
                iis.close();
            } catch (final IOException ignored) {

            }
        }
        if (reader != null) {
            try {
                reader.dispose();
            } catch (final Throwable ignored) {

            }
        }
    }

    private record Decoded(BufferedImage[] frames, int[] delaysMs) {
    }

    private static final class UrlEntry {
        static final int PENDING = 0;
        static final int READY = 1;
        static final int FAILED = 2;

        volatile int state = PENDING;
        volatile String error = "";
        volatile BufferedImage[] frames;
        volatile int[] delaysMs;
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

    private static final class Icon {
        final Identifier textureId;
        final NativeImageBackedTexture texture;
        final BufferedImage[] frames;
        final int[] delaysMs;
        final long totalMs;
        private int shown = -1;

        Icon(final Identifier textureId, final NativeImageBackedTexture texture,
             final BufferedImage[] frames, final int[] delaysMs, final long totalMs) {
            this.textureId = textureId;
            this.texture = texture;
            this.frames = frames;
            this.delaysMs = delaysMs;
            this.totalMs = totalMs;
        }

        Identifier frameAt(final long elapsedMs) {
            if (this.textureId == null || this.frames == null || this.frames.length == 0) {
                return null;
            }
            if (this.frames.length == 1 || this.totalMs <= 0L) {
                return this.textureId;
            }
            long t = Math.floorMod(elapsedMs, this.totalMs);
            int index = this.frames.length - 1;
            for (int i = 0; i < this.frames.length; i++) {
                if (t < this.delaysMs[i]) {
                    index = i;
                    break;
                }
                t -= this.delaysMs[i];
            }
            if (index != this.shown) {
                this.shown = index;
                upload(index);
            }
            return this.textureId;
        }

        private void upload(final int index) {
            try {
                final BufferedImage frame = this.frames[index];
                final NativeImage target = this.texture.getImage();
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
                this.texture.upload();
            } catch (final Throwable ignored) {

            }
        }
    }
}
