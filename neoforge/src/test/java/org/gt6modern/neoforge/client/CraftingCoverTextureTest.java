// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import javax.imageio.ImageIO;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;

class CraftingCoverTextureTest {
    @Test void exactIdentityUsesSixDesignsAndAllOldLegalModes() {
        var id = AttachmentId.gt6Modern("cover_crafting");
        for (int mode = 0; mode <= 15; mode++) {
            var visual = new AttachmentVisual(id, new AttachmentFields(Map.of(
                "mode", Integer.toString(mode), "signal", "15", "inverted", "1", "outward", "0")));
            assertEquals("crafting/" + mode % 6, CraftingCoverTexture.surface(visual));
            assertEquals(Integer.toString(mode), visual.fields().require("mode"));
        }
        assertNull(CraftingCoverTexture.surface(new AttachmentVisual(
            AttachmentId.gt6Modern("cover_drain"), AttachmentFields.empty())));
        assertThrows(IllegalArgumentException.class, () -> CraftingCoverTexture.surface(new AttachmentVisual(
            id, AttachmentFields.of("mode", "16"))));
    }

    @Test void sixNonLogoCc0PngsMatchPinnedSourceBytes() throws Exception {
        String[] hashes = {
            "d403c86476790756560098c83ab374be268510434f88669f66b31e7cde22a59a",
            "de6041061387bca2ce6ed8311b9d85991eb2ac26fa15680741c630896cb93f0e",
            "68afeb0d8480a3ddb6d87c736aa3b318467ee0d948b05d1c90cb4018cd75ae71",
            "2d922a270ed96eb7abc49eab430d97f17d6759dc70d9feddb80a8a59682b7930",
            "60830229d1ef87c741441208aee6ed170c6f83a7b1157ebf0eca02000dc02610",
            "aefb4d2a826f3014ed730b29c52c8232e9f275edb2d69aa43234cc14f16ef5dd"
        };
        for (int design = 0; design < hashes.length; design++) {
            String path = "/assets/gt6modern/textures/block/legacy/cover/crafting/" + design + ".png";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path);
                byte[] bytes = stream.readAllBytes();
                assertEquals(hashes[design], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
                var image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                assertNotNull(image); assertEquals(16, image.getWidth()); assertEquals(16, image.getHeight());
            }
        }
    }

    @Test void actualRendererAndItemModelSourcesConsumeExactCraftingArt() throws Exception {
        var root = java.nio.file.Path.of("").toAbsolutePath();
        while (root != null && !java.nio.file.Files.exists(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"))) root = root.getParent();
        assertNotNull(root);
        String renderer = java.nio.file.Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertTrue(renderer.contains("CraftingCoverTexture.surface(visual)"));
        assertTrue(renderer.contains("texture(crafting), 1"));
        assertTrue(renderer.contains("renderVentEdges(poseStack, buffers, BASE"));
        String model = java.nio.file.Files.readString(root.resolve("neoforge/src/main/java/org/gt6modern/neoforge/data/StarterItemModelProvider.java"));
        assertTrue(model.contains("legacyIdentity.equals(\"MultiItemTechnological:1001\")"));
        assertTrue(model.contains("item/legacy/standalone/gt.multiitem.technological/1001"));
        try (var item = getClass().getResourceAsStream("/assets/gt6modern/textures/item/legacy/standalone/gt.multiitem.technological/1001.png")) {
            assertNotNull(item); assertNotNull(ImageIO.read(item));
        }
        String provenance = java.nio.file.Files.readString(root.resolve("docs/assets/ASSET_PROVENANCE.md"));
        assertTrue(provenance.contains("B04 Crafting Cover1001 six world designs"));
        assertTrue(provenance.contains("d403c86476790756560098c83ab374be268510434f88669f66b31e7cde22a59a"));
    }
}
