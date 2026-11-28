// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-3: the three layer blends compose with the specified integer formula.
 *
 * <p>One 1×1 canvas, one opaque base layer (200,100,50,255), one top layer whose
 * expected result is computed by hand from the specification:</p>
 *
 * <ul>
 *   <li>{@code normal} with an opaque top → the top colour, unchanged.</li>
 *   <li>{@code multiply} → {@code div255(s*d)} per channel:
 *       128*200→100, 128*100→50, 128*50→25.</li>
 *   <li>{@code mask} → only the alpha channel is multiplied and the base RGB
 *       survives: {@code div255(255*128) = 128}.</li>
 * </ul>
 */
class PxlBlendTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();

    private static String document(String blend, String topColor) {
        return """
            {
              "format": "PXL",
              "version": 1,
              "encoding": "char",
              "width": 1,
              "height": 1,
              "palette": [
                "C86432FF",
                "%s"
              ],
              "layers": [
                {
                  "name": "base",
                  "blend": "normal",
                  "ops": [
                    {
                      "op": "fill",
                      "slot": 1
                    }
                  ]
                },
                {
                  "name": "top",
                  "blend": "%s",
                  "ops": [
                    {
                      "op": "fill",
                      "slot": 2
                    }
                  ]
                }
              ]
            }
            """.formatted(topColor, blend);
    }

    @Test
    void normalMultiplyAndMaskComposeAsSpecified(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "normal.pxl", document("normal", "808080FF"));
        PxlTestSupport.write(root, "multiply.pxl", document("multiply", "808080FF"));
        PxlTestSupport.write(root, "mask.pxl", document("mask", "80808080"));

        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "normal.pxl", NO_BINDINGS), 1, 0, 0, "808080FF"
        );
        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "multiply.pxl", NO_BINDINGS), 1, 0, 0, "643219FF"
        );
        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "mask.pxl", NO_BINDINGS), 1, 0, 0, "C8643280"
        );
    }
}
