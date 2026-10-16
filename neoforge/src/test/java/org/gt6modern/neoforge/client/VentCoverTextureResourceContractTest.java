// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;

class VentCoverTextureResourceContractTest {
    @Test void threeOpaqueNonLogoSourceSpritesAreExactCc0Copies() throws Exception {
        Path root = root();
        String[][] files = {
            {"front", "1a900f4d7210e53c4dd9cfd396937112d2030b3e597bca909dda8260cb9eb921"},
            {"back", "3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9"},
            {"sides", "0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689"}
        };
        String provenance = Files.readString(root.resolve("docs/topics/ASSET_PROVENANCE.md"));
        for (String[] file : files) {
            Path path = root.resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/vent/" + file[0] + ".png");
            assertEquals(file[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))));
            assertTrue(provenance.contains(file[1]));
            var image = ImageIO.read(path.toFile());
            assertNotNull(image); assertEquals(16, image.getWidth()); assertEquals(16, image.getHeight());
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                assertEquals(255, image.getRGB(x, y) >>> 24, file[0]);
            }
        }
    }

    @Test void ventVisualIsFixedAndAllThreeFacesAreConsumedWithoutChangingOtherCovers() throws Exception {
        var id = AttachmentId.gt6Modern("cover_vent");
        var initial = VentCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of())));
        assertEquals("vent/front", initial.front()); assertEquals("vent/back", initial.back());
        assertEquals("vent/sides", initial.sides());
        for (String mode : new String[]{"0", "1"}) assertEquals(initial,
            VentCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of("outward", mode, "inverted", mode)))));
        assertNull(VentCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern("cover_drain"), new AttachmentFields(Map.of()))));
        String renderer = Files.readString(root().resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        assertTrue(renderer.contains("VentCoverTexture.plan(visual)"));
        for (String face : new String[]{"front", "back", "sides"}) assertTrue(renderer.contains("texture(vent." + face + "())"));
        assertTrue(renderer.contains("edge < 4"));
    }

    @Test void tooltipUsesThreeUnresolvedTranslationsAndDoesNotOfferFictitiousModes() {
        var lines = VentCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1022"));
        assertEquals(3, lines.size());
        for (var line : lines) assertInstanceOf(TranslatableContents.class, line.getContents());
        var first = (TranslatableContents) lines.getFirst().getContents();
        assertEquals("tooltip.gt6modern.cover.vent.collection", first.getKey());
        assertArrayEquals(new Object[]{256000}, first.getArgs());
        assertTrue(VentCoverTooltips.lines(ResourceLocation.parse("minecraft:stone")).isEmpty());
        assertTrue(VentCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1023")).isEmpty());
    }

    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.exists(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
