package fotostudio.komponen;

import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket.ImagePanel;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/**
 * Utilitas cache gambar berbasis LRU (terbatas jumlah entri &amp; memori piksel)
 * dengan pemuatan asinkron di background thread pool terbatas.
 *
 * <p>Keunggulan:</p>
 * <ul>
 *   <li>Tidak memblokir Event Dispatch Thread (EDT) saat membaca atau mengecilkan gambar besar.</li>
 *   <li>Subsampling langsung melalui {@link ImageReader} untuk menghemat RAM saat membuka foto beresolusi tinggi.</li>
 *   <li>Rasio aspek gambar selalu dipertahankan (proporsional, tanpa distorsi).</li>
 *   <li>Cache menggunakan batas maksimum entri dan estimasi byte piksel (LRU eviction).</li>
 *   <li>Mencegah gambar tertukar dan memory leak memakai token permintaan + {@link WeakReference}.</li>
 * </ul>
 */
public final class ImageCacheUtil {

    /** Batas maksimum entri gambar tersimpan di cache LRU. */
    public static final int MAX_CACHE_ENTRIES = 48;

    /** Batas maksimum estimasi memori piksel cache (24 MB). */
    public static final long MAX_CACHE_BYTES = 24L * 1024L * 1024L;

    private static final int POOL_CORE_THREADS = 2;
    private static final int POOL_MAX_THREADS = 3;
    private static final long KEEP_ALIVE_SECONDS = 30L;

    private static final Object CACHE_LOCK = new Object();
    private static long currentCacheBytes = 0L;

    private static final LinkedHashMap<CacheKey, BufferedImage> LRU_CACHE =
            new LinkedHashMap<>(64, 0.75f, true);

    /** Pengunci per-key agar permintaan identik yang bersamaan tidak mendecode file dua kali. */
    private static final ConcurrentHashMap<CacheKey, Object> KEY_LOCKS = new ConcurrentHashMap<>();

    private static final ExecutorService LOADER_POOL = createDaemonPool();

    private ImageCacheUtil() {
        // Kelas utilitas statis
    }

    private static ExecutorService createDaemonPool() {
        AtomicInteger counter = new AtomicInteger(1);
        ThreadFactory factory = runnable -> {
            Thread t = new Thread(runnable, "fotostudio-img-loader-" + counter.getAndIncrement());
            t.setDaemon(true);
            t.setPriority(Thread.NORM_PRIORITY - 1);
            return t;
        };
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                POOL_CORE_THREADS,
                POOL_MAX_THREADS,
                KEEP_ALIVE_SECONDS,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                factory
        );
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }

    /**
     * Memuat gambar secara aman dan langsung menerapkan ke {@link ImagePanel}.
     * Jika sudah tersedia di cache LRU, langsung dipasang pada EDT tanpa thread baru.
     * Jika belum tersedia, menampilkan placeholder loading dan memproses di background thread.
     */
    public static void loadIntoImagePanel(String relativePath, int maxWidth, int maxHeight, ImagePanel target) {
        if (target == null) {
            return;
        }
        String normalized = normalizePath(relativePath);
        int safeW = Math.max(1, maxWidth);
        int safeH = Math.max(1, maxHeight);
        long token = target.nextLoadToken();

        if (normalized == null) {
            target.setFailed();
            return;
        }

        CacheKey key = new CacheKey(normalized, safeW, safeH);
        BufferedImage cached = getCached(key);
        if (cached != null) {
            target.setImage(cached);
            return;
        }

        target.setLoading();
        WeakReference<ImagePanel> panelRef = new WeakReference<>(target);
        loadAsync(
                normalized,
                safeW,
                safeH,
                () -> {
                    ImagePanel panel = panelRef.get();
                    return panel != null && panel.isCurrentToken(token);
                },
                img -> {
                    ImagePanel panel = panelRef.get();
                    if (panel == null || !panel.isCurrentToken(token)) {
                        return;
                    }
                    if (img != null) {
                        panel.setImage(img);
                    } else {
                        panel.setFailed();
                    }
                }
        );
    }

    /**
     * Memuat gambar secara asinkron dengan pengecekan pembatalan otomatis agar
     * perubahan halaman atau resize cepat tidak membuang CPU maupun menukar gambar.
     *
     * @param relativePath path relatif file gambar (mis. {@code assets/demo/...} atau {@code uploads/galeri/...})
     * @param maxWidth lebar maksimum hasil skala (rasio aspek dipertahankan)
     * @param maxHeight tinggi maksimum hasil skala (rasio aspek dipertahankan)
     * @param stillRelevant supplier untuk memverifikasi apakah komponen target masih membutuhkan hasil ini
     * @param onResultEdt callback yang selalu dipanggil di Event Dispatch Thread (EDT)
     */
    public static void loadAsync(String relativePath, int maxWidth, int maxHeight,
            BooleanSupplier stillRelevant, Consumer<BufferedImage> onResultEdt) {
        if (onResultEdt == null) {
            return;
        }
        String normalized = normalizePath(relativePath);
        if (normalized == null) {
            runOnEdt(() -> {
                if (stillRelevant == null || stillRelevant.getAsBoolean()) {
                    onResultEdt.accept(null);
                }
            });
            return;
        }

        int safeW = Math.max(1, maxWidth);
        int safeH = Math.max(1, maxHeight);
        CacheKey key = new CacheKey(normalized, safeW, safeH);
        BufferedImage cached = getCached(key);
        if (cached != null) {
            runOnEdt(() -> {
                if (stillRelevant == null || stillRelevant.getAsBoolean()) {
                    onResultEdt.accept(cached);
                }
            });
            return;
        }

        SwingWorker<BufferedImage, Void> worker = new SwingWorker<>() {
            @Override
            protected BufferedImage doInBackground() {
                if (stillRelevant != null && !stillRelevant.getAsBoolean()) {
                    return null;
                }
                return loadAndCache(key);
            }

            @Override
            protected void done() {
                if (isCancelled() || (stillRelevant != null && !stillRelevant.getAsBoolean())) {
                    return;
                }
                BufferedImage result = null;
                try {
                    result = get();
                } catch (Exception ignored) {
                    result = null;
                }
                onResultEdt.accept(result);
            }
        };
        LOADER_POOL.execute(worker);
    }

    /**
     * Mengambil gambar secara sinkron dari cache atau disk (untuk kebutuhan kompatibilitas).
     * Hindari pemanggilan langsung pada EDT untuk gambar berukuran besar.
     */
    public static BufferedImage loadSync(String relativePath, int maxWidth, int maxHeight) {
        String normalized = normalizePath(relativePath);
        if (normalized == null) {
            return null;
        }
        int safeW = Math.max(1, maxWidth);
        int safeH = Math.max(1, maxHeight);
        return loadAndCache(new CacheKey(normalized, safeW, safeH));
    }

    /** Mengambil gambar langsung dari cache LRU tanpa akses disk. */
    public static BufferedImage getCached(String relativePath, int maxWidth, int maxHeight) {
        String normalized = normalizePath(relativePath);
        if (normalized == null) {
            return null;
        }
        return getCached(new CacheKey(normalized, Math.max(1, maxWidth), Math.max(1, maxHeight)));
    }

    private static BufferedImage getCached(CacheKey key) {
        synchronized (CACHE_LOCK) {
            return LRU_CACHE.get(key);
        }
    }

    /** Menghapus seluruh entri cache gambar (mis. saat dibutuhkan pengosongan memori manual). */
    public static void clearCache() {
        synchronized (CACHE_LOCK) {
            LRU_CACHE.clear();
            currentCacheBytes = 0L;
        }
    }

    private static BufferedImage loadAndCache(CacheKey key) {
        BufferedImage quickHit = getCached(key);
        if (quickHit != null) {
            return quickHit;
        }

        Object keyLock = KEY_LOCKS.computeIfAbsent(key, k -> new Object());
        try {
            synchronized (keyLock) {
                BufferedImage secondHit = getCached(key);
                if (secondHit != null) {
                    return secondHit;
                }
                BufferedImage decoded;
                Path file = resolveExistingPath(key.normalizedPath);
                if (file != null) {
                    decoded = decodeAndScale(file, key.maxWidth, key.maxHeight);
                } else {
                    decoded = decodeFromClasspath(key.normalizedPath, key.maxWidth, key.maxHeight);
                }
                if (decoded != null) {
                    putCache(key, decoded);
                }
                return decoded;
            }
        } finally {
            KEY_LOCKS.remove(key, keyLock);
        }
    }

    private static void putCache(CacheKey key, BufferedImage image) {
        long bytes = estimateBytes(image);
        // Jangan menyimpan gambar tunggal yang lebih besar dari kapasitas total cache
        if (bytes > MAX_CACHE_BYTES) {
            return;
        }
        synchronized (CACHE_LOCK) {
            BufferedImage prev = LRU_CACHE.put(key, image);
            if (prev != null) {
                currentCacheBytes -= estimateBytes(prev);
            }
            currentCacheBytes += bytes;

            Iterator<Map.Entry<CacheKey, BufferedImage>> it = LRU_CACHE.entrySet().iterator();
            while ((LRU_CACHE.size() > MAX_CACHE_ENTRIES || currentCacheBytes > MAX_CACHE_BYTES) && it.hasNext()) {
                Map.Entry<CacheKey, BufferedImage> eldest = it.next();
                currentCacheBytes -= estimateBytes(eldest.getValue());
                it.remove();
            }
            if (currentCacheBytes < 0L) {
                currentCacheBytes = 0L;
            }
        }
    }

    private static long estimateBytes(BufferedImage img) {
        if (img == null) {
            return 0L;
        }
        return (long) img.getWidth() * (long) img.getHeight() * 4L;
    }

    private static BufferedImage decodeAndScale(Path file, int maxWidth, int maxHeight) {
        BufferedImage raw = null;
        try (ImageInputStream iis = ImageIO.createImageInputStream(file.toFile())) {
            if (iis == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                int srcW = reader.getWidth(0);
                int srcH = reader.getHeight(0);
                if (srcW <= 0 || srcH <= 0) {
                    return null;
                }

                // Subsampling agar foto beresolusi sangat besar tidak menghabiskan RAM
                int subsample = computeSubsample(srcW, srcH, maxWidth, maxHeight);
                ImageReadParam param = reader.getDefaultReadParam();
                if (subsample > 1) {
                    param.setSourceSubsampling(subsample, subsample, 0, 0);
                }
                raw = reader.read(0, param);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException ex) {
            raw = null;
        }

        if (raw == null) {
            try {
                raw = ImageIO.read(file.toFile());
            } catch (IOException | RuntimeException ignored) {
                return null;
            }
        }
        if (raw == null) {
            return null;
        }
        return scaleToFitProportional(raw, maxWidth, maxHeight);
    }

    private static int computeSubsample(int srcW, int srcH, int maxW, int maxH) {
        int sub = 1;
        while ((srcW / (sub * 2)) >= maxW && (srcH / (sub * 2)) >= maxH) {
            sub *= 2;
        }
        return Math.max(1, sub);
    }

    /**
     * Mengecilkan gambar secara bertahap dan menjaga rasio aspek asli.
     * Gambar yang sudah lebih kecil dari target tidak diperbesar agar tetap tajam dan hemat memori.
     */
    private static BufferedImage scaleToFitProportional(BufferedImage src, int maxW, int maxH) {
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        double ratio = Math.min((double) maxW / srcW, (double) maxH / srcH);
        if (ratio >= 1.0) {
            return src;
        }

        int targetW = Math.max(1, (int) Math.round(srcW * ratio));
        int targetH = Math.max(1, (int) Math.round(srcH * ratio));
        int imageType = src.getTransparency() == BufferedImage.OPAQUE
                ? BufferedImage.TYPE_INT_RGB
                : BufferedImage.TYPE_INT_ARGB;

        BufferedImage current = src;
        int w = srcW;
        int h = srcH;
        // Downscale bertahap 50% menjaga kualitas anti-aliasing foto
        while (w > targetW * 2 || h > targetH * 2) {
            w = Math.max(targetW, w / 2);
            h = Math.max(targetH, h / 2);
            BufferedImage step = new BufferedImage(w, h, imageType);
            Graphics2D g2 = step.createGraphics();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.drawImage(current, 0, 0, w, h, null);
            } finally {
                g2.dispose();
            }
            current = step;
        }

        if (current.getWidth() == targetW && current.getHeight() == targetH) {
            return current;
        }
        BufferedImage result = new BufferedImage(targetW, targetH, imageType);
        Graphics2D g2 = result.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.drawImage(current, 0, 0, targetW, targetH, null);
        } finally {
            g2.dispose();
        }
        return result;
    }

    private static String normalizePath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        String normalized = relativePath.trim().replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        if (normalized.contains("..")) {
            return null;
        }
        return normalized.isBlank() ? null : normalized;
    }

    /**
     * Mencari file gambar fisik secara tangguh pada Windows maupun Linux:
     * mendukung path absolut valid, path relatif terhadap {@code user.dir},
     * subfolder {@code FotoStudio/}, {@link Koneksi#getUploadsDir()},
     * parent directory hingga 4 level, serta lokasi folder kelas/JAR NetBeans.
     */
    public static Path resolveExistingPath(String normalizedPath) {
        if (normalizedPath == null || normalizedPath.isBlank() || normalizedPath.contains("..")) {
            return null;
        }
        String clean = normalizedPath.trim().replace('\\', '/');

        // 1. Cek jika path absolut valid (mis. file yang dipilih dari JFileChooser Windows)
        try {
            Path directPath = Path.of(clean);
            if (directPath.isAbsolute() && Files.isRegularFile(directPath)) {
                return directPath.normalize();
            }
        } catch (RuntimeException ignored) {
            // Lanjutkan pencarian berbasis path relatif
        }

        // Siapkan kandidat relatif (hapus leading '/' atau awalan 'FotoStudio/')
        String rel = clean;
        while (rel.startsWith("/")) {
            rel = rel.substring(1);
        }
        String strippedProjectPrefix = rel.startsWith("FotoStudio/")
                ? rel.substring("FotoStudio/".length())
                : null;

        Path cwd = Path.of("").toAbsolutePath().normalize();
        Path found = searchCandidatePaths(cwd, rel, strippedProjectPrefix, 4);
        if (found != null) {
            return found;
        }

        // 2. Cek folder uploads dari konfigurasi Koneksi jika path mengarah ke uploads/...
        String uploadsRel = rel.startsWith("uploads/")
                ? rel.substring("uploads/".length())
                : (strippedProjectPrefix != null && strippedProjectPrefix.startsWith("uploads/")
                        ? strippedProjectPrefix.substring("uploads/".length())
                        : null);
        if (uploadsRel != null) {
            try {
                Path uploadsDir = Koneksi.getUploadsDir();
                Path candidate = uploadsDir.resolve(uploadsRel).normalize();
                if (candidate.startsWith(uploadsDir) && Files.isRegularFile(candidate)) {
                    return candidate;
                }
            } catch (RuntimeException ignored) {
                // Abaikan jika konfigurasi uploads belum tersedia
            }
        }

        // 3. Fallback berdasarkan lokasi build/classes atau dist/FotoStudio.jar (NetBeans Run / JAR)
        try {
            URI codeUri = ImageCacheUtil.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path codePath = Path.of(codeUri).toAbsolutePath().normalize();
            Path base = Files.isDirectory(codePath) ? codePath : codePath.getParent();
            if (base != null) {
                return searchCandidatePaths(base, rel, strippedProjectPrefix, 5);
            }
        } catch (URISyntaxException | SecurityException | IllegalArgumentException ignored) {
            // Lanjutkan ke fallback classpath
        }
        return null;
    }

    private static Path searchCandidatePaths(Path startDir, String rel, String strippedPrefix, int maxLevelsUp) {
        Path found = searchAncestors(startDir, rel, maxLevelsUp);
        if (found != null) {
            return found;
        }
        if (strippedPrefix != null && !strippedPrefix.isBlank()) {
            return searchAncestors(startDir, strippedPrefix, maxLevelsUp);
        }
        return null;
    }

    private static Path searchAncestors(Path startDir, String normalizedRelative, int maxLevelsUp) {
        if (normalizedRelative == null || normalizedRelative.isBlank()) {
            return null;
        }
        Path dir = startDir;
        for (int level = 0; level <= maxLevelsUp && dir != null; level++) {
            Path direct = dir.resolve(normalizedRelative).normalize();
            if (direct.startsWith(dir) && Files.isRegularFile(direct)) {
                return direct;
            }
            Path nested = dir.resolve("FotoStudio").resolve(normalizedRelative).normalize();
            if (nested.startsWith(dir) && Files.isRegularFile(nested)) {
                return nested;
            }
            dir = dir.getParent();
        }
        return null;
    }

    private static BufferedImage decodeFromClasspath(String normalizedPath, int maxWidth, int maxHeight) {
        ClassLoader cl = ImageCacheUtil.class.getClassLoader();
        if (cl == null) {
            return null;
        }
        String resourcePath = normalizedPath.startsWith("/") ? normalizedPath.substring(1) : normalizedPath;
        try (InputStream in = cl.getResourceAsStream(resourcePath)) {
            if (in == null) {
                return null;
            }
            BufferedImage raw = ImageIO.read(in);
            return raw != null ? scaleToFitProportional(raw, maxWidth, maxHeight) : null;
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    private static void runOnEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }

    private static final class CacheKey {
        final String normalizedPath;
        final int maxWidth;
        final int maxHeight;

        CacheKey(String normalizedPath, int maxWidth, int maxHeight) {
            this.normalizedPath = normalizedPath;
            this.maxWidth = maxWidth;
            this.maxHeight = maxHeight;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof CacheKey other)) {
                return false;
            }
            return maxWidth == other.maxWidth
                    && maxHeight == other.maxHeight
                    && Objects.equals(normalizedPath, other.normalizedPath);
        }

        @Override
        public int hashCode() {
            return Objects.hash(normalizedPath, maxWidth, maxHeight);
        }
    }
}
