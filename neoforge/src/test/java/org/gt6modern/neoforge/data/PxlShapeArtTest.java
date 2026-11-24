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
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * D191 pilot: the committed {@code ring.png} artifact is produced from
 * {@code neoforge/src/main/pxl/item/form_shape/ring.pxl}, so the source and the
 * artifact are held to identical <em>pixels</em>. Byte equality is deliberately
 * not asserted: texel may re-encode the same pixels after an upgrade or on
 * another platform, and that must not be treated as a regression.
 */
class PxlShapeArtTest {
    private static final String RING_ENTRY = "item/form_shape/ring.pxl";
    private static final Path PXL_ROOT =
        repositoryRoot().resolve("neoforge/src/main/pxl");
    private static final Path RING_PNG = repositoryRoot().resolve(
        "neoforge/src/main/resources/assets/gt6modern/textures/item/form_shape/ring.png");

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isDirectory(current.resolve("legacy-reference"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate repository root");
    }

    private static BufferedImage compileRing() throws IOException, PxlFormatException {
        PxlCompiler.Compiled compiled = PxlCompiler.compile(
            RING_ENTRY, FileAssetResolver.rootedAt(PXL_ROOT), Map.of()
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
                assertEquals(
                    expected.getRGB(x, y), actual.getRGB(x, y),
                    what + ": pixel drift at (" + x + "," + y + ")"
                );
            }
        }
    }

    @Test
    void committedRingArtifactMatchesItsPxlSource() throws Exception {
        assertTrue(Files.isRegularFile(RING_PNG), "missing committed artifact " + RING_PNG);
        assertTrue(Files.isRegularFile(PXL_ROOT.resolve(RING_ENTRY)),
            "missing PXL source " + RING_ENTRY);
        assertSamePixels(
            compileRing(), decode(Files.readAllBytes(RING_PNG)), "committed ring artifact"
        );
    }

    @Test
    void recompilingTheSameSourceKeepsIdenticalPixels() throws Exception {
        assertSamePixels(compileRing(), compileRing(), "recompiled ring source");
    }
}
