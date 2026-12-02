// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import io.github.texel.core.FileAssetResolver;
import io.github.texel.core.PxlCompiler;
import io.github.texel.core.PxlFormatException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Mechanical helpers shared by the PXL specification tests (D191 S2).
 *
 * <p>Everything here is stateless plumbing: write a document, compile it, read
 * one pixel. No specification semantics live here, so the individual tests stay
 * the only place where an expectation is stated.</p>
 */
final class PxlTestSupport {
    private PxlTestSupport() {
    }

    /** Writes {@code content} verbatim (UTF-8, LF preserved) and returns the file. */
    static Path write(Path directory, String name, String content) throws IOException {
        Path file = directory.resolve(name);
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        return file;
    }

    /** Compiles {@code entry} against {@code root} and returns the raw RGBA8 buffer. */
    static byte[] compile(Path root, String entry, Map<String, String> bindings)
            throws IOException, PxlFormatException {
        PxlCompiler.Compiled compiled =
            PxlCompiler.compile(entry, FileAssetResolver.rootedAt(root), bindings);
        return compiled.renderRgba();
    }

    /** Compiles a document written on the fly and returns the raw RGBA8 buffer. */
    static byte[] compileDocument(Path root, String pxl, Map<String, String> bindings)
            throws IOException, PxlFormatException {
        write(root, "entry.pxl", pxl);
        return compile(root, "entry.pxl", bindings);
    }

    /** Packs one pixel as 0xRRGGBBAA so assertions read like the palette entries. */
    static int pixel(byte[] rgba, int width, int x, int y) {
        int offset = (y * width + x) * 4;
        return ((rgba[offset] & 0xFF) << 24)
            | ((rgba[offset + 1] & 0xFF) << 16)
            | ((rgba[offset + 2] & 0xFF) << 8)
            | (rgba[offset + 3] & 0xFF);
    }

    static void assertPixel(byte[] rgba, int width, int x, int y, String expectedHex) {
        int expected = (int) Long.parseLong(expectedHex, 16);
        assertEquals(
            String.format("%08X", expected), String.format("%08X", pixel(rgba, width, x, y)),
            "pixel (" + x + "," + y + ")"
        );
    }

    static void assertTransparent(byte[] rgba, int width, int x, int y) {
        assertEquals(0, pixel(rgba, width, x, y), "pixel (" + x + "," + y + ") must be transparent");
    }

    /** Re-packs a {@link java.awt.image.BufferedImage} ARGB pixel as 0xRRGGBBAA. */
    static int repackArgb(int argb) {
        return ((argb >> 16) & 0xFF) << 24
            | ((argb >> 8) & 0xFF) << 16
            | (argb & 0xFF) << 8
            | ((argb >>> 24) & 0xFF);
    }

    /** Compiles and returns the specification error, failing when none is raised. */
    static PxlFormatException compileError(Path root, String entry, Map<String, String> bindings)
            throws IOException {
        try {
            compile(root, entry, bindings);
        } catch (PxlFormatException expected) {
            return expected;
        }
        return fail("expected a PXL specification error for " + entry);
    }

    /** Builds {@code count} distinct opaque palette entries ({@code RRGGBBFF}). */
    static String palette(int count) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < count; index++) {
            if (index > 0) {
                text.append(",\n");
            }
            text.append("    \"")
                .append(String.format(
                    "%02X%02X%02XFF",
                    (index >>> 16) & 0xFF, (index >>> 8) & 0xFF, index & 0xFF
                ))
                .append('"');
        }
        return text.toString();
    }
}
