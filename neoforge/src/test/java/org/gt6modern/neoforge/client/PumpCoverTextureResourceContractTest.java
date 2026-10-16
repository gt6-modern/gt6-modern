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

class PumpCoverTextureResourceContractTest {
    @Test void fourSourceFilesAreExactCc0SpritesWithFourTwoTickFrames() throws Exception {
        Path root = root();
        String[][] expected = {
            {"in.png", "747247fb9612206a896dad20182634c686f0d6ac71020419cb22911fea174e3f"},
            {"out.png", "b5761893e65dbca350f3f768af52af59624448abbe2ed449da26974a92a82066"},
            {"in.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"},
            {"out.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"}
        };
        for (String[] file : expected) {
            Path path = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/" + file[0]);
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
        String provenance = Files.readString(root.resolve("docs/topics/ASSET_PROVENANCE.md"));
        for (String[] file : expected) assertTrue(provenance.contains(file[1]));
        assertTrue(provenance.contains("3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    @Test void existingRendererConsumesBothDirectionsThroughBlockAtlas() throws Exception {
        Path root = root();
        String renderer = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertTrue(renderer.contains("PumpCoverTexture.plan(visual)"));
        assertTrue(renderer.contains("texture(pump.front())"));
        assertTrue(renderer.contains("texture(pump.back())"));
        assertTrue(renderer.contains("Axis.YP.rotationDegrees(180)"));
        assertTrue(renderer.contains("InventoryMenu.BLOCK_ATLAS"));
        String tooltip = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/PumpCoverTooltips.java"));
        assertTrue(tooltip.contains("@EventBusSubscriber(modid = \"gt6modern\", value = Dist.CLIENT)"));
        assertTrue(tooltip.contains("@SubscribeEvent"));
    }
    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.isRegularFile(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
