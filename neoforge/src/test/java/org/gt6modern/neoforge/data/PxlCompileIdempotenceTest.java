// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-8: compiling the same source twice yields the same pixels, and the
 * result does not depend on where the source happens to sit on disk.
 *
 * <p>Byte equality of the produced PNG is intentionally not asserted: the
 * project contract is pixel equivalence, so a texel upgrade or another platform
 * is free to re-encode identical pixels (D191).</p>
 */
class PxlCompileIdempotenceTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();

    private static final String DOCUMENT = """
        {
          "format": "PXL",
          "version": 1,
          "encoding": "char",
          "width": 3,
          "height": 2,
          "palette": [
            "FF0000FF",
            "00FF00FF",
            "0000FFFF"
          ],
          "layers": [
            {
              "name": "repeat",
              "blend": "normal",
              "ops": [
                {
                  "op": "grid",
                  "x": 0,
                  "y": 0,
                  "grid": [
                    "012",
                    "210"
                  ]
                }
              ]
            }
          ]
        }
        """;

    @Test
    void compilingTheSameSourceTwiceYieldsTheSamePixels(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "entry.pxl", DOCUMENT);
        byte[] first = PxlTestSupport.compile(root, "entry.pxl", NO_BINDINGS);
        byte[] second = PxlTestSupport.compile(root, "entry.pxl", NO_BINDINGS);
        assertArrayEquals(first, second, "recompiling the same source must not move a pixel");
    }

    @Test
    void theSameSourceCompilesIdenticallyFromAnotherLocation(@TempDir Path first, @TempDir Path second)
            throws Exception {
        PxlTestSupport.write(first, "entry.pxl", DOCUMENT);
        Files.createDirectories(second);
        PxlTestSupport.write(second, "entry.pxl", DOCUMENT);

        assertArrayEquals(
            PxlTestSupport.compile(first, "entry.pxl", NO_BINDINGS),
            PxlTestSupport.compile(second, "entry.pxl", NO_BINDINGS),
            "the source's location must not influence the pixels"
        );
    }
}
