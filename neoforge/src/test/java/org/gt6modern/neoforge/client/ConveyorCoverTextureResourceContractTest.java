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

class ConveyorCoverTextureResourceContractTest {
    @Test void fourSourceFilesAreExactCc0SpritesWithFourTwoTickFrames() throws Exception {
        Path root = root();
        String[][] expected = {
            {"in.png", "1a98c8952bc685f3a7c4b93bb3b26ad8440b340063d77cd658c072dfe3dfdc8a"},
            {"out.png", "c7da006b0724127581662e5a853654ef69f92bd909582e74d94d4cb6a0fc11d7"},
            {"in.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"},
            {"out.png.mcmeta", "920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891"}
        };
        for (String[] file : expected) {
            Path path = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/" + file[0]);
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
        String provenance = Files.readString(root.resolve("docs/assets/ASSET_PROVENANCE.md"));
        for (String[] file : expected) assertTrue(provenance.contains(file[1]));
        assertTrue(provenance.contains("3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    @Test void existingRendererConsumesBothDirectionsThroughBlockAtlas() throws Exception {
        Path root = root();
        String renderer = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertTrue(renderer.contains("ConveyorCoverTexture.plan(visual)"));
        assertTrue(renderer.contains("texture(conveyor.front())"));
        assertTrue(renderer.contains("texture(conveyor.back())"));
        assertTrue(renderer.contains("Axis.YP.rotationDegrees(180)"));
        assertTrue(renderer.contains("InventoryMenu.BLOCK_ATLAS"));
        String tooltip = Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/ConveyorCoverTooltips.java"));
        assertTrue(tooltip.contains("@EventBusSubscriber(modid = \"gt6modern\", value = Dist.CLIENT)"));
        assertTrue(tooltip.contains("@SubscribeEvent"));
    }
    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.isRegularFile(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
