// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-4: call-time bindings are substituted into the document, and a
 * missing or ill-typed binding is rejected with {@code PXL012}.
 *
 * <p>Bindings are a compile-time input, never a document field: the same
 * {@code entry.pxl} compiles to different pixels only because the caller passes
 * a different value.</p>
 */
class PxlBindingsTest {
    private static final String DOCUMENT = """
        {
          "format": "PXL",
          "version": 1,
          "encoding": "char",
          "width": 1,
          "height": 1,
          "params": {
            "n": {
              "type": "integer"
            }
          },
          "palette": [
            "FF0000FF",
            "00FF00FF"
          ],
          "layers": [
            {
              "name": "bound",
              "blend": "normal",
              "ops": [
                {
                  "op": "fill",
                  "slot": "$n"
                }
              ]
            }
          ]
        }
        """;

    @Test
    void bindingSelectsTheSlotAtCompileTime(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "entry.pxl", DOCUMENT);

        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "entry.pxl", Map.of("n", "1")), 1, 0, 0, "FF0000FF"
        );
        PxlTestSupport.assertPixel(
            PxlTestSupport.compile(root, "entry.pxl", Map.of("n", "2")), 1, 0, 0, "00FF00FF"
        );
    }

    @Test
    void missingAndIllTypedBindingsAreRejected(@TempDir Path root) throws Exception {
        PxlTestSupport.write(root, "entry.pxl", DOCUMENT);

        assertEquals("PXL012",
            PxlTestSupport.compileError(root, "entry.pxl", Map.of()).code(),
            "a missing binding is a bindings error");
        assertEquals("PXL012",
            PxlTestSupport.compileError(root, "entry.pxl", Map.of("n", "not-a-number")).code(),
            "an integer param must reject a non-integer value");
    }
}
