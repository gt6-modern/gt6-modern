// =============================================================================
// tools/pxl/VerifyPixelLock.java - single-file Java 21 dev tool, zero dependencies.
//
// WHY  AGENTS.md / D194 flag that docs/archive/reports/data/PXL-PIXEL-LOCK.tsv had no consumer,
// so a stale row was silent. This tool is that consumer, and it enforces the table's
// own contract: every targets.tsv out has exactly one lock row (and nothing else), the
// locked pixel hash matches the committed PNG, and neither table carries a duplicate.
// Verifying only 'rows that still exist' would let a deleted or emptied row pass.
//
// USAGE: & "$env:JAVA_HOME\bin\java.exe" tools/pxl/VerifyPixelLock.java
// Prints `pixel-lock: verified=<n> mismatch=<m> missing=<k> expected=<t> ...`; exits
// non-zero on any drift, missing/extra row or duplicate key.
// =============================================================================
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

public final class VerifyPixelLock {
    private static final String TARGETS = "neoforge/src/main/pxl/targets.tsv";
    private static final String RESOURCES = "neoforge/src/main/resources";
    private static final String LOCK = "docs/archive/reports/data/PXL-PIXEL-LOCK.tsv";

    public static void main(String[] args) throws Exception {
        Path root = findRoot();
        Set<String> targets = readTargets(root);
        Map<String, String[]> lock = readLock(root);
        List<String> problems = new ArrayList<>();
        if (!lock.keySet().equals(targets)) {
            Set<String> missing = new TreeSet<>(targets);
            missing.removeAll(lock.keySet());
            Set<String> extra = new TreeSet<>(lock.keySet());
            extra.removeAll(targets);
            problems.add("lock/targets mismatch: missing=" + missing + " extra=" + extra);
        }
        int verified = 0, mismatch = 0, missing = 0;
        for (Map.Entry<String, String[]> row : lock.entrySet()) {
            String out = row.getKey();
            int width = Integer.parseInt(row.getValue()[0]);
            int height = Integer.parseInt(row.getValue()[1]);
            String sha = row.getValue()[2];
            Path png = root.resolve(RESOURCES).resolve(out);
            if (!Files.isRegularFile(png)) {
                missing++;
                problems.add("missing " + out);
                continue;
            }
            Pixels pixels = decode(png);
            if (pixels.rgba() == null) {
                mismatch++;
                problems.add("non-8-bit samples " + out);
                continue;
            }
            if (pixels.width() != width || pixels.height() != height
                    || !sha256(pixels.rgba()).equals(sha)) {
                mismatch++;
                problems.add("drift " + out);
            } else {
                verified++;
            }
        }
        String summary = "pixel-lock: verified=" + verified + " mismatch=" + mismatch
                + " missing=" + missing + " expected=" + targets.size()
                + " lockRows=" + lock.size();
        System.out.println(summary);
        for (String p : problems) System.out.println("  " + p);
        if (mismatch != 0 || missing != 0 || !lock.keySet().equals(targets)) {
            throw new IllegalStateException("PXL-PIXEL-LOCK.tsv is stale: " + summary);
        }
    }

    private record Pixels(int width, int height, byte[] rgba) {}

    /** Unique targets.tsv outs; a duplicate out fails (one target, one row). */
    private static Set<String> readTargets(Path root) throws Exception {
        Set<String> targets = new TreeSet<>();
        for (String line : Files.readAllLines(root.resolve(TARGETS), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            if (f.length < 3) throw new IllegalStateException("short targets row: " + line);
            String out = f[2].trim();
            if (!targets.add(out)) {
                throw new IllegalStateException("duplicate targets.tsv out: " + out);
            }
        }
        if (targets.isEmpty()) throw new IllegalStateException("targets.tsv has no outs");
        return targets;
    }

    /** Unique lock rows; a duplicate out fails (it would silently hide a wrong row). */
    private static Map<String, String[]> readLock(Path root) throws Exception {
        Map<String, String[]> lock = new TreeMap<>();
        for (String line : Files.readAllLines(root.resolve(LOCK), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            if (f.length != 4) throw new IllegalStateException("bad lock row: " + line);
            String out = f[0];
            if (lock.putIfAbsent(out, new String[] { f[1].trim(), f[2].trim(), f[3].trim() }) != null) {
                throw new IllegalStateException("duplicate PXL-PIXEL-LOCK.tsv out: " + out);
            }
        }
        if (lock.isEmpty()) throw new IllegalStateException("PXL-PIXEL-LOCK.tsv has no rows");
        return lock;
    }

    private static Pixels decode(Path file) throws Exception {
        try (ImageInputStream stream = ImageIO.createImageInputStream(file.toFile())) {
            if (stream == null) throw new IllegalStateException("unreadable PNG: " + file);
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalStateException("no PNG reader: " + file);
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                BufferedImage image = reader.read(0);
                Raster raster = image.getRaster();
                int w = raster.getWidth(), h = raster.getHeight(), n = w * h;
                int[] argb = new int[n];
                if (image.getColorModel() instanceof IndexColorModel palette) {
                    for (int i = 0; i < n; i++) {
                        argb[i] = palette.getRGB(raster.getSample(i % w, i / w, 0));
                    }
                } else {
                    int bands = raster.getNumBands();
                    for (int b = 0; b < bands; b++) {
                        if (raster.getSampleModel().getSampleSize(b) != 8) {
                            return new Pixels(w, h, null);
                        }
                    }
                    for (int i = 0; i < n; i++) {
                        int x = i % w, y = i / w;
                        int r = raster.getSample(x, y, 0);
                        int g = bands < 3 ? r : raster.getSample(x, y, 1);
                        int bl = bands < 3 ? r : raster.getSample(x, y, 2);
                        int a = bands == 2 ? raster.getSample(x, y, 1)
                                : bands > 3 ? raster.getSample(x, y, 3) : 255;
                        argb[i] = (a << 24) | (r << 16) | (g << 8) | bl;
                    }
                }
                byte[] rgba = new byte[n * 4];
                for (int i = 0; i < n; i++) {
                    int p = argb[i], alpha = p >>> 24;
                    int keep = alpha == 0 ? 0 : p;
                    rgba[i * 4] = (byte) (keep >>> 16);
                    rgba[i * 4 + 1] = (byte) (keep >>> 8);
                    rgba[i * 4 + 2] = (byte) keep;
                    rgba[i * 4 + 3] = (byte) alpha;
                }
                return new Pixels(w, h, rgba);
            } finally {
                reader.dispose();
            }
        }
    }

    private static String sha256(byte[] bytes) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) {
            hex.append(Character.forDigit((b >>> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString().toUpperCase(Locale.ROOT);
    }

    private static Path findRoot() {
        for (Path dir = Paths.get("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve(TARGETS))) return dir;
        }
        throw new IllegalStateException("no ancestor of cwd contains " + TARGETS);
    }
}
