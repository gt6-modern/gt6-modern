// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-1: the token tier is derived from the declared palette length
 * ({@code char} ≤ 61, {@code index} ≤ 255, {@code index4} ≤ 65535); a mismatched
 * declaration is rejected with {@code PXL003}.
 */
class PxlEncodingTierTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();

    private static String document(String encoding, int paletteSize) {
        return """
            {
              "format": "PXL",
              "version": 1,
              "encoding": "%s",
              "width": 1,
              "height": 1,
              "palette": [
            %s
              ],
              "layers": [
                {
                  "name": "tier",
                  "blend": "normal",
                  "ops": [
                    {
                      "op": "fill",
                      "slot": 1
                    }
                  ]
                }
              ]
            }
            """.formatted(encoding, PxlTestSupport.palette(paletteSize));
    }

    @Test
    void tierFollowsPaletteLengthAtTheCharAndIndexBoundaries(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "char61.pxl", document("char", 61));
        PxlTestSupport.write(root, "char62.pxl", document("char", 62));
        PxlTestSupport.write(root, "index255.pxl", document("index", 255));
        PxlTestSupport.write(root, "index256.pxl", document("index", 256));

        // 61 colours still fit char: slot 1 is the first palette entry.
        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "char61.pxl", NO_BINDINGS), 1, 0, 0, "000000FF"
        );
        // 255 colours fit index.
        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "index255.pxl", NO_BINDINGS), 1, 0, 0, "000000FF"
        );
        // 62 colours no longer fit char, and 256 no longer fit index.
        assertEquals("PXL003",
            PxlTestSupport.compileError(root, "char62.pxl", NO_BINDINGS).code(),
            "char with 62 palette entries must be rejected");
        assertEquals("PXL003",
            PxlTestSupport.compileError(root, "index256.pxl", NO_BINDINGS).code(),
            "index with 256 palette entries must be rejected");
    }

    @Test
    void index4AcceptsLargePalettesAndRejectsDegenerateOnes(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "index4-300.pxl", document("index4", 300));
        PxlTestSupport.write(root, "index4-62.pxl", document("index4", 62));

        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "index4-300.pxl", NO_BINDINGS), 1, 0, 0, "000000FF"
        );
        // Declaring a tier wider than the palette needs is also a mismatch.
        assertEquals("PXL003",
            PxlTestSupport.compileError(root, "index4-62.pxl", NO_BINDINGS).code(),
            "index4 with 62 palette entries must be rejected");
    }
}
