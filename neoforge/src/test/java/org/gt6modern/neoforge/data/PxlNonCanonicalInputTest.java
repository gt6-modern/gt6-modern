// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-6: the renderer must accept any legal JSON wording, not only the
 * canonical serialisation — otherwise a hand edit or a foreign writer would
 * break the document. Canonical form only matters for zero-diff output.
 */
class PxlNonCanonicalInputTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();

    private static final String CANONICAL = """
        {
          "format": "PXL",
          "version": 1,
          "encoding": "char",
          "width": 2,
          "height": 2,
          "palette": [
            "FF0000FF",
            "00FF00FF"
          ],
          "layers": [
            {
              "name": "shape",
              "blend": "normal",
              "ops": [
                {
                  "op": "grid",
                  "x": 0,
                  "y": 0,
                  "grid": [
                    "01",
                    "10"
                  ]
                }
              ]
            }
          ]
        }
        """;

    @Test
    void equivalentWordingCompilesToTheSamePixels(@TempDir Path canonicalRoot, @TempDir Path variantRoot)
            throws Exception {
        // Same document, hostile-but-legal wording: CRLF, no trailing newline,
        // trailing spaces, reordered members and an integral value written as 2.0.
        String variant = "{\r\n"
            + "  \"layers\": [ {\r\n"
            + "    \"blend\": \"normal\",   \r\n"
            + "    \"ops\": [ {\r\n"
            + "      \"grid\": [ \"01\", \"10\" ],\r\n"
            + "      \"y\": 0,\r\n"
            + "      \"op\": \"grid\",\r\n"
            + "      \"x\": 0\r\n"
            + "    } ],\r\n"
            + "    \"name\": \"shape\"\r\n"
            + "  } ],\r\n"
            + "  \"palette\": [ \"FF0000FF\", \"00FF00FF\" ],\r\n"
            + "  \"height\": 2.0,\r\n"
            + "  \"width\": 2.0,\r\n"
            + "  \"encoding\": \"char\",\r\n"
            + "  \"version\": 1,\r\n"
            + "  \"format\": \"PXL\"\r\n"
            + "}";

        byte[] canonical =
            PxlTestSupport.compileDocument(canonicalRoot, CANONICAL, NO_BINDINGS);
        PxlTestSupport.write(variantRoot, "entry.pxl", variant);
        byte[] reworded = PxlTestSupport.compile(variantRoot, "entry.pxl", NO_BINDINGS);

        PxlTestSupport.assertPixel(canonical, 2, 0, 0, "FF0000FF");
        PxlTestSupport.assertPixel(canonical, 2, 1, 0, "00FF00FF");
        PxlTestSupport.assertPixel(canonical, 2, 1, 1, "FF0000FF");
        assertArrayEquals(canonical, reworded, "legal rewording must not change a pixel");
    }
}
