// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import javax.imageio.ImageIO;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;

class DrainCoverTextureResourceContractTest {
    @Test void threeOpaqueNonLogoSourceSpritesAreExactCc0Copies() throws Exception {
        Path root = root();
        String[][] files = {
            {"front", "ea558072582225073d8199f12fa0e4a0b62c9da87f50108207431689b3667393"},
            {"back", "3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9"},
            {"sides", "0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689"}
        };
        String provenance = Files.readString(root.resolve("docs/assets/ASSET_PROVENANCE.md"));
        for (String[] file : files) {
            Path path = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/" + file[0] + ".png");
            assertEquals(file[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))));
            assertTrue(provenance.contains(file[1]));
            var image = ImageIO.read(path.toFile());
            assertNotNull(image); assertEquals(16, image.getWidth()); assertEquals(16, image.getHeight());
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                assertEquals(255, image.getRGB(x, y) >>> 24, file[0]);
            }
        }
    }

    @Test void drainVisualIsFixedAndAllThreeFacesAreConsumedWithoutChangingOtherCovers() throws Exception {
        var id = AttachmentId.gt6Modern("cover_drain");
        var initial = DrainCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of())));
        assertEquals("drain/front", initial.front()); assertEquals("drain/back", initial.back());
        assertEquals("drain/sides", initial.sides());
        for (String mode : new String[]{"0", "1"}) assertEquals(initial,
            DrainCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", mode, "inverted", mode)))));
        assertNull(DrainCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_vent"), new AttachmentFields(Map.of()))));
        String renderer = Files.readString(root().resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertTrue(renderer.contains("DrainCoverTexture.plan(visual)"));
        for (String face : new String[]{"front", "back", "sides"}) assertTrue(renderer.contains("texture(drain." + face + "())"));
        String branch = renderer.substring(renderer.indexOf("} else if (DrainCoverTexture.plan(visual) != null)"),
            renderer.indexOf("} else if (PumpCoverTexture.plan(visual) != null)"));
        assertTrue(branch.contains("texture(drain.front()), 1, packedLight, packedOverlay"));
        assertTrue(branch.contains("poseStack.translate(0, 0, -0.01F)"));
        assertTrue(branch.contains("poseStack.mulPose(Axis.YP.rotationDegrees(180))"));
        assertTrue(branch.contains("texture(drain.back()), 0, packedLight, packedOverlay"));
        assertTrue(branch.contains("renderVentEdges(poseStack, buffers, texture(drain.sides()), packedLight, packedOverlay)"));
        assertTrue(renderer.contains("edge < 4"));
    }

    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.exists(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
