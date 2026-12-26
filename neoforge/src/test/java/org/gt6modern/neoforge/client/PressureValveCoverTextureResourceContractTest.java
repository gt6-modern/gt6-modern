// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentVisual;
import org.junit.jupiter.api.Test;

class PressureValveCoverTextureResourceContractTest {
    @Test void twoStaticNonLogoSpritesAreExactCc0Copies() throws Exception {
        String[][] files = {
            {"front", "c387e4fdee1e12821557f20e469168b38b0d173416bf94054bea6867c61f5f5e"},
            {"side", "edb1753aff88e8694a099f7803a285cf43aaf8bb75c2959f3e6f87c62ec51255"}
        };
        String provenance = Files.readString(root().resolve("docs/assets/ASSET_PROVENANCE.md"));
        for (String[] file : files) {
            Path png = root().resolve("neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pressurevalve/" + file[0] + ".png");
            assertEquals(file[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(png))));
            assertTrue(provenance.contains(file[1]));
            var image = ImageIO.read(png.toFile());
            assertNotNull(image);
            assertEquals(16, image.getWidth()); assertEquals(16, image.getHeight());
            assertTrue(image.getColorModel().hasAlpha());
            assertEquals(4, image.getColorModel().getNumComponents());
            assertFalse(Files.exists(Path.of(png + ".mcmeta")));
        }
    }

    @Test void onlyExactValveIdentityGetsFixedArtRegardlessOfGenericFields() {
        var id = AttachmentId.gt6Modern("cover_pressure_valve");
        var initial = PressureValveCoverTexture.plan(new AttachmentVisual(id, new AttachmentFields(Map.of())));
        assertEquals("pressurevalve/front", initial.front());
        assertEquals("pressurevalve/side", initial.side());
        for (String mode : List.of("0", "1", "invalid")) {
            assertEquals(initial, PressureValveCoverTexture.plan(new AttachmentVisual(id,
                new AttachmentFields(Map.of("outward", mode, "inverted", mode)))));
        }
        for (String other : List.of("cover_vent", "cover_drain", "cover_pump_lv")) {
            assertNull(PressureValveCoverTexture.plan(new AttachmentVisual(AttachmentId.gt6Modern(other), new AttachmentFields(Map.of()))));
        }
    }

    @Test void rendererUsesSharedCuboidWithOneFrontFourHolderFacesAndNoBasePanel() throws Exception {
        String renderer = Files.readString(root().resolve("neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java"));
        int start = renderer.indexOf("var valve = PressureValveCoverTexture.plan(visual);");
        int panel = renderer.indexOf("transformPanel(poseStack, direction);", start);
        assertTrue(start >= 0 && panel > start);
        String branch = renderer.substring(start, panel);
        assertTrue(branch.contains("renderPressureValve("));
        assertTrue(branch.contains("continue;"));
        assertFalse(branch.contains("renderLayer("));
        String helper = renderer.substring(renderer.indexOf("private static void renderPressureValve("),
            renderer.indexOf("private static void renderValveFace("));
        assertTrue(helper.contains("TransportAttachmentGeometry.valve(direction).bounds()"));
        assertTrue(helper.contains("bounds, direction, texture(valve.front())"));
        assertTrue(helper.contains("for (Direction face : Direction.values())"));
        assertTrue(helper.contains("face.getAxis() != direction.getAxis()"));
        assertTrue(helper.contains("bounds, face, texture(valve.side())"));
        assertFalse(helper.contains("BASE"));
        assertFalse(helper.contains("getOpposite()"));
        // Preserve block-coordinate UV cropping on the 4×4 cross-section and 8-deep holder.
        assertTrue(renderer.contains("(uCenter - width / 2) * du"));
        assertTrue(renderer.contains("(vCenter - height / 2) * dv"));
    }

    @Test void fourUnresolvedTooltipKeysHaveBothLocalesAndNoInventedModeControls() throws Exception {
        var lines = PressureValveCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_2000"));
        assertEquals(4, lines.size());
        // D211 (#393 phase 1): the translation data was split by domain out of StarterTranslations
        // into Starter*Translations.java sibling classes; scan all of them so the contract follows
        // the moved text instead of one hard-coded file.
        Path dataDir = root().resolve("neoforge/src/main/java/org/gt6modern/neoforge/data");
        StringBuilder joined = new StringBuilder();
        try (var files = Files.list(dataDir)) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString();
                if (name.startsWith("Starter") && name.endsWith("Translations.java")) {
                    joined.append(Files.readString(file)).append('\n');
                }
            }
        }
        String translations = joined.toString();
        assertTrue(translations.contains("pressure_valve.full_only"),
            "translation sources were not found next to StarterTranslations.java");
        List<String> suffixes = List.of("full_only", "tank_priority", "gas_exhaust", "controller");
        for (int i = 0; i < lines.size(); i++) {
            var contents = assertInstanceOf(TranslatableContents.class, lines.get(i).getContents());
            String key = "tooltip.gt6modern.cover.pressure_valve." + suffixes.get(i);
            assertEquals(key, contents.getKey());
            assertEquals(0, contents.getArgs().length);
            assertTrue(translations.contains("translations.put(\"" + key + "\", locale.equals(ZH_CN)"));
        }
        assertTrue(translations.contains("refusal never falls back to exhaust"));
        assertTrue(translations.contains("loaded space without a tank or collision"));
        for (String item : List.of("minecraft:stone", "gt6modern:standalone_multi_item_technological_1022", "gt6modern:standalone_multi_item_technological_2001")) {
            assertTrue(PressureValveCoverTooltips.lines(ResourceLocation.parse(item)).isEmpty());
        }
    }

    private static Path root() {
        Path path = Path.of("").toAbsolutePath();
        while (path != null && !Files.exists(path.resolve("AGENTS.md"))) path = path.getParent();
        assertNotNull(path); return path;
    }
}
