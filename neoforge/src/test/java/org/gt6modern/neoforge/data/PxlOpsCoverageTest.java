// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-2: all eight operations render as specified on one canvas, and
 * out-of-bounds writes are clipped per pixel instead of being rejected.
 */
class PxlOpsCoverageTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();

    @Test
    void allEightOpsProduceTheirSpecifiedPixels(@TempDir Path root) throws Exception {
        String document = """
            {
              "format": "PXL",
              "version": 1,
              "encoding": "char",
              "width": 8,
              "height": 8,
              "palette": [
                "FF0000FF",
                "00FF00FF"
              ],
              "sprites": {
                "dot": [
                  "1"
                ]
              },
              "layers": [
                {
                  "name": "all",
                  "blend": "normal",
                  "ops": [
                    {
                      "op": "fill",
                      "slot": 1
                    },
                    {
                      "op": "erase",
                      "x": 0,
                      "y": 0,
                      "w": 2,
                      "h": 2
                    },
                    {
                      "op": "rect",
                      "x": 2,
                      "y": 0,
                      "w": 2,
                      "h": 2,
                      "slot": 2
                    },
                    {
                      "op": "pixel",
                      "x": 0,
                      "y": 0,
                      "slot": 2
                    },
                    {
                      "op": "line",
                      "x0": 0,
                      "y0": 7,
                      "x1": 7,
                      "y1": 7,
                      "slot": 2
                    },
                    {
                      "op": "grid",
                      "x": 4,
                      "y": 1,
                      "grid": [
                        "10",
                        "01"
                      ]
                    },
                    {
                      "op": "mirror",
                      "from": {
                        "x": 0,
                        "y": 7,
                        "w": 2,
                        "h": 1
                      },
                      "to": {
                        "x": 0,
                        "y": 6
                      }
                    },
                    {
                      "op": "stamp",
                      "sprite": "dot",
                      "x": 7,
                      "y": 0
                    }
                  ]
                }
              ]
            }
            """;
        byte[] rgba = PxlTestSupport.compileDocument(root, document, NO_BINDINGS);
        int width = 8;

        // erase then pixel: the erased corner is transparent except the repainted pixel.
        PxlTestSupport.assertPixel(rgba, width, 0, 0, "00FF00FF");
        PxlTestSupport.assertTransparent(rgba, width, 1, 0);
        // rect covers (2..3, 0..1) only.
        PxlTestSupport.assertPixel(rgba, width, 2, 0, "00FF00FF");
        PxlTestSupport.assertPixel(rgba, width, 3, 1, "00FF00FF");
        // fill survives everywhere else.
        PxlTestSupport.assertPixel(rgba, width, 6, 5, "FF0000FF");
        // grid: row 0 is "21", row 1 is "12".
        PxlTestSupport.assertPixel(rgba, width, 4, 1, "00FF00FF");
        PxlTestSupport.assertPixel(rgba, width, 5, 1, "FF0000FF");
        PxlTestSupport.assertPixel(rgba, width, 4, 2, "FF0000FF");
        PxlTestSupport.assertPixel(rgba, width, 5, 2, "00FF00FF");
        // line paints the whole bottom row green.
        PxlTestSupport.assertPixel(rgba, width, 0, 7, "00FF00FF");
        PxlTestSupport.assertPixel(rgba, width, 7, 7, "00FF00FF");
        // mirror copies (0..1, 7) up to y=6.
        PxlTestSupport.assertPixel(rgba, width, 0, 6, "00FF00FF");
        PxlTestSupport.assertPixel(rgba, width, 1, 6, "00FF00FF");
        // stamp writes the one-pixel sprite.
        PxlTestSupport.assertPixel(rgba, width, 7, 0, "00FF00FF");
    }

    @Test
    void outOfBoundsWritesAreClippedInsteadOfRejected(@TempDir Path root) throws Exception {
        String document = """
            {
              "format": "PXL",
              "version": 1,
              "encoding": "char",
              "width": 4,
              "height": 4,
              "palette": [
                "FF0000FF",
                "00FF00FF"
              ],
              "sprites": {
                "dot": [
                  "1"
                ]
              },
              "layers": [
                {
                  "name": "clipped",
                  "blend": "normal",
                  "ops": [
                    {
                      "op": "rect",
                      "x": -2,
                      "y": -2,
                      "w": 4,
                      "h": 4,
                      "slot": 1
                    },
                    {
                      "op": "pixel",
                      "x": -1,
                      "y": -1,
                      "slot": 2
                    },
                    {
                      "op": "line",
                      "x0": -3,
                      "y0": 2,
                      "x1": 6,
                      "y1": 2,
                      "slot": 2
                    },
                    {
                      "op": "grid",
                      "x": -1,
                      "y": 3,
                      "grid": [
                        "00",
                        "00"
                      ]
                    },
                    {
                      "op": "stamp",
                      "sprite": "dot",
                      "x": 10,
                      "y": 10
                    }
                  ]
                }
              ]
            }
            """;
        byte[] rgba = PxlTestSupport.compileDocument(root, document, NO_BINDINGS);
        int width = 4;

        // rect(-2,-2,4,4) keeps exactly (0..1, 0..1).
        PxlTestSupport.assertPixel(rgba, width, 0, 0, "FF0000FF");
        PxlTestSupport.assertPixel(rgba, width, 1, 1, "FF0000FF");
        PxlTestSupport.assertTransparent(rgba, width, 2, 0);
        // pixel(-1,-1) is fully outside: nothing is written.
        PxlTestSupport.assertTransparent(rgba, width, 3, 3);
        // line(-3,2)->(6,2) clips to the visible row.
        PxlTestSupport.assertPixel(rgba, width, 0, 2, "00FF00FF");
        PxlTestSupport.assertPixel(rgba, width, 3, 2, "00FF00FF");
        // grid at x=-1 loses its first column and keeps the second.
        PxlTestSupport.assertPixel(rgba, width, 0, 3, "FF0000FF");
        // the fully outside stamp is a no-op.
        assertEquals(0, PxlTestSupport.pixel(rgba, width, 2, 3), "stamp must not write at (2,3)");
    }
}
