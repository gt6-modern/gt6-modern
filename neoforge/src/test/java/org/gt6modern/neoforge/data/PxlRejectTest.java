// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-7: the rejection surface carries the specification's own codes.
 *
 * <p>{@code PXL006} (unsupported input bitmap) is deliberately absent: it is the
 * importer-side code for 16-bit / Adam7 input PNGs, and the compile path never
 * sees a bitmap, so it is unreachable from here by construction.</p>
 */
class PxlRejectTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();

    private static final String DOCUMENT = """
        {
          "format": "PXL",
          "version": 1,
          "encoding": "char",
          "width": %d,
          "height": %d,
          "palette": [
            "%s"
          ],
          "layers": [
            {
              "name": "reject",
              "blend": "normal",
              "ops": [
                {
                  "op": "%s",
                  "slot": 1
                }
              ]
            }
          ]
        }
        """;

    @Test
    void sizeAndPaletteViolationsUseTheirOwnCodes(@TempDir Path root) throws Exception {
        // 4096 x 4096 = 16,777,216 pixels, over the 2^22 canvas budget.
        PxlTestSupport.write(root, "area.pxl",
            DOCUMENT.formatted(4096, 4096, "FF0000FF", "fill"));
        assertEquals("PXL002",
            PxlTestSupport.compileError(root, "area.pxl", NO_BINDINGS).code(),
            "an over-budget canvas must report PXL002");

        // Palette entries are uppercase 8-digit hex only.
        PxlTestSupport.write(root, "palette.pxl",
            DOCUMENT.formatted(1, 1, "ff0000ff", "fill"));
        assertEquals("PXL005",
            PxlTestSupport.compileError(root, "palette.pxl", NO_BINDINGS).code(),
            "a malformed palette entry must report PXL005");
    }

    @Test
    void unknownOperationIsRejectedWithItsOwnCode(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "unknown-op.pxl",
            DOCUMENT.formatted(1, 1, "FF0000FF", "blur"));
        assertEquals("PXL004",
            PxlTestSupport.compileError(root, "unknown-op.pxl", NO_BINDINGS).code(),
            "an unknown op must report PXL004");
    }
}
