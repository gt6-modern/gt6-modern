// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import javax.imageio.ImageIO;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class KeyLockedSafeAssetsTest {
    private static final List<String> ASSETS = List.of(
        "assets/gt6modern/textures/block/machine/safes/keylocked/colored/back.png:99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b",
        "assets/gt6modern/textures/block/machine/safes/keylocked/colored/front.png:d11c0ac9ace3cb73c353e6a5b1a81fde432b3741e6bb5e96f719814d81afb8a3",
        "assets/gt6modern/textures/block/machine/safes/keylocked/colored/side.png:99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b",
        "assets/gt6modern/textures/block/machine/safes/keylocked/colored_open/back.png:99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b",
        "assets/gt6modern/textures/block/machine/safes/keylocked/colored_open/front.png:cedc82a513a3c8e57ea5788738b75ffa2401da8ecaff61d79d5d7c1c1350e080",
        "assets/gt6modern/textures/block/machine/safes/keylocked/colored_open/side.png:99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b",
        "assets/gt6modern/textures/block/machine/safes/keylocked/overlay/back.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f",
        "assets/gt6modern/textures/block/machine/safes/keylocked/overlay/front.png:7031c2b01051450cc9bc024930f2527d9862f05ed6ace2d5922529c001138646",
        "assets/gt6modern/textures/block/machine/safes/keylocked/overlay/side.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f",
        "assets/gt6modern/textures/block/machine/safes/keylocked/overlay_open/back.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f",
        "assets/gt6modern/textures/block/machine/safes/keylocked/overlay_open/front.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f",
        "assets/gt6modern/textures/block/machine/safes/keylocked/overlay_open/side.png:9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f");
    @Test void twelveExistingNonLogoCc0TexturesRetainThePinnedBytes() throws Exception {
        assertEquals(12, ASSETS.size());
        for (String row : ASSETS) {
            String[] parts = row.split(":");
            try (var stream = getClass().getResourceAsStream("/" + parts[0])) {
                assertNotNull(stream, parts[0]); byte[] bytes = stream.readAllBytes();
                assertEquals(parts[1], HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
                var image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                assertNotNull(image); assertEquals(16, image.getWidth()); assertEquals(16, image.getHeight());
            }
        }
    }
    @Test void everyMaterialHasAllSixDirectionsAndDistinctClosedAndOpenModels() {
        int count = 0;
        for (var entry : org.gt6modern.core.machine.MachineCatalog.loadDefault().entries()) {
            if (!org.gt6modern.neoforge.machine.CatalogKeyLockedSafeRuntime.handles(entry)) continue;
            count++;
            var variants = MachineBlockAssetsProvider.keyLockedSafeBlockstateJson(ResourceLocation.parse(entry.id().toString())).getAsJsonObject("variants");
            assertEquals(12, variants.size());
            for (String direction : List.of("north", "south", "east", "west", "up", "down")) {
                for (String state : List.of("idle", "active")) {
                    var variant = variants.getAsJsonObject("facing=" + direction + ",machine_state=" + state);
                    assertNotNull(variant);
                    assertEquals("gt6modern:block/" + entry.id().path() + (state.equals("active") ? "_open" : ""), variant.get("model").getAsString());
                    if (direction.equals("up")) assertEquals(270, variant.get("x").getAsInt());
                    if (direction.equals("down")) assertEquals(90, variant.get("x").getAsInt());
                }
            }
        }
        assertEquals(60, count);
    }
    @Test void openTextureSelectionAndBaseOnlyTintMatchSource() {
        for (boolean opened : new boolean[]{false, true}) {
            var model = MachineBlockAssetsProvider.keyLockedSafeModel(opened);
            var textures = model.getAsJsonObject("textures");
            for (var texture : textures.entrySet()) {
                String value = texture.getValue().getAsString();
                assertFalse(value.contains("overlay_active"));
                assertTrue(value.contains(opened ? "_open/" : "/colored/") || !opened && value.contains("/overlay/"));
            }
            var elements = model.getAsJsonArray("elements"); assertEquals(2, elements.size());
            for (var face : elements.get(0).getAsJsonObject().getAsJsonObject("faces").entrySet()) assertEquals(0, face.getValue().getAsJsonObject().get("tintindex").getAsInt());
            for (var face : elements.get(1).getAsJsonObject().getAsJsonObject("faces").entrySet()) assertFalse(face.getValue().getAsJsonObject().has("tintindex"));
        }
    }
}
