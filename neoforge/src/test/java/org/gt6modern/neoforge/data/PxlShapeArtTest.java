// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.texel.core.FileAssetResolver;
import io.github.texel.core.PngEncoder;
import io.github.texel.core.PxlCompiler;
import io.github.texel.core.PxlFormatException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * D191/D192: every committed {@code item/form_shape} PNG is produced from a PXL source under
 * {@code neoforge/src/main/pxl}, so source and artifact are held to identical <em>pixels</em>:
 * alpha is compared everywhere, RGB only where alpha is non-zero (the PXL transparent slot is
 * {@code 00000000}, so RGB under alpha 0 is don't-care). Byte equality is deliberately not
 * asserted: texel may re-encode unchanged pixels after an upgrade or on another platform.
 */
class PxlShapeArtTest {
    private static final String FORM_SHAPE = "item/form_shape/";
    private static final String TEXTURES =
        "neoforge/src/main/resources/assets/gt6modern/textures/item/form_shape/";
    private static volatile Path repoRoot;

    /** Repository root: the build passes {@code gt6modern.repoRoot}; otherwise walk up to the marker. */
    private static Path repositoryRoot() {
        Path known = repoRoot;
        if (known != null) {
            return known;
        }
        String configured = System.getProperty("gt6modern.repoRoot");
        if (configured != null && !configured.isBlank()) {
            Path root = Path.of(configured).toAbsolutePath().normalize();
            if (Files.isDirectory(root.resolve("neoforge/src/main/pxl"))) {
                repoRoot = root;
                return root;
            }
            throw new IllegalStateException(
                "gt6modern.repoRoot=" + configured + " has no neoforge/src/main/pxl directory");
        }
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("settings.gradle"))) {
                repoRoot = current;
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Cannot locate the gt6modern repository root above "
            + Path.of("").toAbsolutePath()
            + "; pass -Dgt6modern.repoRoot=<repository root> or run through Gradle");
    }

    private static Path pxlRoot() {
        return repositoryRoot().resolve("neoforge/src/main/pxl");
    }

    private static Path artifact(String shape) {
        return repositoryRoot().resolve(TEXTURES + shape + ".png");
    }

    private static BufferedImage compile(String entry) throws IOException, PxlFormatException {
        PxlCompiler.Compiled compiled = PxlCompiler.compile(
            entry, FileAssetResolver.rootedAt(pxlRoot()), Map.of()
        );
        return decode(
            PngEncoder.encode(compiled.width(), compiled.height(), compiled.renderRgba())
        );
    }

    private static BufferedImage decode(byte[] png) {
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(png));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot decode PNG", exception);
        }
        assertNotNull(image, "PNG decoder returned no image");
        return image;
    }

    private static void assertSamePixels(BufferedImage expected, BufferedImage actual, String what) {
        assertEquals(expected.getWidth(), actual.getWidth(), what + ": width drift");
        assertEquals(expected.getHeight(), actual.getHeight(), what + ": height drift");
        for (int y = 0; y < expected.getHeight(); y++) {
            for (int x = 0; x < expected.getWidth(); x++) {
                int want = expected.getRGB(x, y);
                int got = actual.getRGB(x, y);
                assertEquals(want >>> 24, got >>> 24, what + ": alpha drift at (" + x + "," + y + ")");
                if ((want >>> 24) != 0) {
                    assertEquals(want & 0xFFFFFF, got & 0xFFFFFF,
                        what + ": rgb drift at (" + x + "," + y + ")");
                }
            }
        }
    }

    /** D193 S3b: S1 piloted {@code ring}; the remaining 19 shapes are held to the same rule. */
    @Test
    void everyPxlOwnedFormShapeArtifactMatchesItsPxlSource() throws Exception {
        for (String shape : FormIconAssetsProvider.PXL_OWNED_SHAPES.stream().sorted().toList()) {
            String entry = FORM_SHAPE + shape + ".pxl";
            Path source = pxlRoot().resolve(entry);
            Path png = artifact(shape);
            assertTrue(Files.isRegularFile(source), "missing PXL source " + source);
            assertTrue(Files.isRegularFile(png), "missing committed artifact " + png);
            assertSamePixels(compile(entry), decode(Files.readAllBytes(png)), "form shape " + shape);
        }
    }

    /**
     * Replaces the former {@code recompilingTheSameSourceKeepsIdenticalPixels}, which compared a
     * call with itself and therefore could not fail for any implementation. Datagen rewrites the
     * PNG of every shape absent from {@link FormIconAssetsProvider}'s PXL-owned set, so a source
     * migrated without its registry entry has its committed pixels silently overwritten, and a
     * registry entry without a source is promised pixel ownership it cannot deliver.
     */
    @Test
    void everyCommittedFormShapeSourceIsRegisteredAsPxlOwned() throws IOException {
        Set<String> sources = new TreeSet<>();
        try (Stream<Path> files = Files.list(pxlRoot().resolve("item/form_shape"))) {
            files.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith(".pxl"))
                .forEach(path -> sources.add(path.getFileName().toString().replace(".pxl", "")));
        }
        assertEquals(new TreeSet<>(FormIconAssetsProvider.PXL_OWNED_SHAPES), sources,
            "PXL form-shape sources and FormIconAssetsProvider.PXL_OWNED_SHAPES disagree");
    }
}
