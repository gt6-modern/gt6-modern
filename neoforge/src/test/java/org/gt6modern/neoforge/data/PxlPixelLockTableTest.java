// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.junit.jupiter.api.Test;

/**
 * D194 follow-up: {@code docs/archive/reports/data/PXL-PIXEL-LOCK.tsv} had no consumer, so a PNG
 * edited without regenerating the lock was a silent staleness. This test is that consumer
 * (runs on every {@code :neoforge:test}); it recomputes each row's D192 alpha-weighted pixel
 * hash straight from the committed PNG and fails on any drift, missing row or extra target.
 *
 * <p>Decode/hash rule is identical to the table's generator, {@code tools/pxl/PxlPixelLock.java}:
 * read the stored samples via {@code ImageReader.read(0)} (never getRGB, which colour-manages
 * grey PNGs), force R/G/B to 0 wherever A is 0, then upper-case SHA-256 over the row-major RGBA.
 * The {@code gt6modern.repoRoot} system property is set by {@code neoforge/build.gradle}.
 */
class PxlPixelLockTableTest {
    private static final String LOCK = "docs/archive/reports/data/PXL-PIXEL-LOCK.tsv";
    private static final String TARGETS = "neoforge/src/main/pxl/targets.tsv";
    private static final String RESOURCES = "neoforge/src/main/resources";

    @Test
    void committedPixelLockMatchesCommittedPngPixels() throws Exception {
        Path repoRoot = Paths.get(System.getProperty("gt6modern.repoRoot", "."));
        Path lock = repoRoot.resolve(LOCK);
        Path resources = repoRoot.resolve(RESOURCES);
        assertTrue(Files.isRegularFile(lock), "missing lock table: " + lock);

        Map<String, String[]> rows = new LinkedHashMap<>();
        for (String line : Files.readAllLines(lock, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            assertEquals(4, f.length, "bad lock row: " + line);
            assertTrue(
                rows.put(f[0], new String[] { f[1].trim(), f[2].trim(), f[3].trim() }) == null,
                "duplicate PXL-PIXEL-LOCK.tsv out: " + f[0]
            );
        }
        TreeSet<String> targets = new TreeSet<>();
        for (String line : Files.readAllLines(repoRoot.resolve(TARGETS), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            assertTrue(f.length >= 3, "bad targets row: " + line);
            assertTrue(targets.add(f[2].trim()), "duplicate targets.tsv out: " + f[2].trim());
        }
        assertEquals(targets, rows.keySet(),
                "PXL-PIXEL-LOCK.tsv rows must be exactly the targets.tsv outs");

        List<String> problems = new ArrayList<>();
        for (Map.Entry<String, String[]> row : rows.entrySet()) {
            String out = row.getKey();
            int width = Integer.parseInt(row.getValue()[0]);
            int height = Integer.parseInt(row.getValue()[1]);
            String sha = row.getValue()[2];
            Path png = resources.resolve(out);
            if (!Files.isRegularFile(png)) {
                problems.add("missing " + out);
                continue;
            }
            byte[] rgba = decodeRgba(png);
            assertNotNull(rgba, "non-8-bit samples: " + out);
            BufferedImage probe = ImageIO.read(png.toFile());
            if (probe.getWidth() != width || probe.getHeight() != height
                    || !sha256(rgba).equals(sha)) {
                problems.add("drift " + out);
            }
        }
        assertTrue(problems.isEmpty(),
                () -> "PXL-PIXEL-LOCK.tsv is stale vs committed PNGs: " + problems);
        assertTrue(rows.size() > 4000, "unexpectedly small lock table: " + rows.size());
    }

    /** D192 canonical RGBA bytes, or null when a band is not 8-bit. */
    private static byte[] decodeRgba(Path file) throws Exception {
        try (ImageInputStream stream = ImageIO.createImageInputStream(file.toFile())) {
            assertNotNull(stream, "unreadable PNG: " + file);
            var readers = ImageIO.getImageReaders(stream);
            assertTrue(readers.hasNext(), "no PNG reader: " + file);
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
                        if (raster.getSampleModel().getSampleSize(b) != 8) return null;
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
                return rgba;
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
}
