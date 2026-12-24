// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class RobotArmCoverTextureResourceContractTest {
    @Test void fourSourceFilesAreExactCc0SpritesWithFourTwoTickFrames() throws Exception {
        Path root = root();
        String[][] expected = {
            {"in.png", "9e41ccc13c149f3f82ca52d3b41bcfcfcb831fdbb5665601ccab837e4b61566e"},
            {"out.png", "b4f0125e39d28a71e5f9d2b16c2abf9fe257c9a4cbf91b5737c0a91ddf91a648"},
            {"in.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"},
            {"out.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"}
        };
        for (String[] file : expected) {
            Path path = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/" + file[0]);
            assertEquals(file[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))));
            if (file[0].endsWith(".png")) {
                var image = ImageIO.read(path.toFile());
                assertNotNull(image); assertEquals(16, image.getWidth()); assertEquals(64, image.getHeight());
                assertTrue(image.getColorModel().hasAlpha());
            } else {
                var metadata = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                assertEquals(2, metadata.getAsJsonObject("animation").get("frametime").getAsInt());
            }
        }
        String provenance = Files.readString(root.resolve("docs/archive/reports/B04-ROBOT-ARM-COVER-ASSET-SOURCES-2026-10-13.md"));
        for (String[] file : expected) assertTrue(provenance.contains(file[1]));
        assertTrue(provenance.contains("3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.isRegularFile(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
