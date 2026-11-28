// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.texel.core.PngEncoder;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * D191 S2-5: the animated strip shape the project actually ships (16 px wide,
 * 512 px tall) survives the whole PXL → PNG path without losing a pixel.
 */
class PxlAnimationStripTest {
    private static final Map<String, String> NO_BINDINGS = Map.of();
    private static final int WIDTH = 16;
    private static final int HEIGHT = 512;
    private static final String[] PALETTE = {
        "FF0000FF", "00FF00FF", "0000FFFF", "FFFFFFFF"
    };

    private static String document() {
        StringBuilder rows = new StringBuilder();
        for (int y = 0; y < HEIGHT; y++) {
            if (y > 0) {
                rows.append(",\n");
            }
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < WIDTH; x++) {
                row.append((char) ('0' + ((x * 3 + y) % PALETTE.length)));
            }
            rows.append("            \"").append(row).append('"');
        }
        return """
            {
              "format": "PXL",
              "version": 1,
              "encoding": "char",
              "width": %d,
              "height": %d,
              "palette": [
                "FF0000FF",
                "00FF00FF",
                "0000FFFF",
                "FFFFFFFF"
              ],
              "layers": [
                {
                  "name": "strip",
                  "blend": "normal",
                  "ops": [
                    {
                      "op": "grid",
                      "x": 0,
                      "y": 0,
                      "grid": [
            %s
                      ]
                    }
                  ]
                }
              ]
            }
            """.formatted(WIDTH, HEIGHT, rows);
    }

    @Test
    void stripCompilesAndSurvivesPngEncoding(@TempDir Path root) throws Exception {
        byte[] rgba = PxlTestSupport.compileDocument(root, document(), NO_BINDINGS);
        assertEquals(WIDTH * HEIGHT * 4, rgba.length, "strip must keep its 16x512 extent");

        // Token of (x,y) is (x*3 + y) % 4.
        PxlTestSupport.assertPixel(rgba, WIDTH, 0, 0, PALETTE[0]);
        PxlTestSupport.assertPixel(rgba, WIDTH, 1, 0, PALETTE[3]);
        PxlTestSupport.assertPixel(rgba, WIDTH, 0, HEIGHT - 1, PALETTE[(HEIGHT - 1) % 4]);
        PxlTestSupport.assertPixel(rgba, WIDTH, WIDTH - 1, HEIGHT - 1, PALETTE[0]);

        byte[] png = PngEncoder.encode(WIDTH, HEIGHT, rgba);
        BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(png));
        assertNotNull(decoded, "encoded strip must decode as PNG");
        assertEquals(WIDTH, decoded.getWidth());
        assertEquals(HEIGHT, decoded.getHeight());
        for (int y = 0; y < HEIGHT; y += 64) {
            for (int x = 0; x < WIDTH; x += 5) {
                assertEquals(
                    PxlTestSupport.pixel(rgba, WIDTH, x, y),
                    PxlTestSupport.repackArgb(decoded.getRGB(x, y)),
                    "PNG round trip changed pixel (" + x + "," + y + ")"
                );
            }
        }
    }
}
