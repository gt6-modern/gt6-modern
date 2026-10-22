// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.junit.jupiter.api.Test;

class CustomGearboxAssetsTest {
    @Test void predicateSelectsExactlyThirteenTrueBoxesAndRejectsEveryAxleAndNeighbor() {
        var entries = MachineCatalog.loadDefault().entries();
        var expected = Set.of(24779,24789,24799,24809,24819,24829,24839,24849,24859,24869,24879,24889,24899);
        var boxes = entries.stream().filter(CustomGearboxAssets::handles).toList();
        assertEquals(13, boxes.size());
        assertEquals(expected, boxes.stream().map(e -> e.legacyId()).collect(Collectors.toSet()));
        for (var entry : entries) {
            if (!expected.contains(entry.legacyId())) {
                assertFalse(CustomGearboxAssets.handles(entry), entry.id().toString());
                assertThrows(IllegalArgumentException.class, () -> CustomGearboxAssets.model(entry));
            }
        }
    }

    @Test void eachBoxHasOneVariantOneItemAndAllDynamicSpritesWithoutGlobalTint() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!CustomGearboxAssets.handles(entry)) continue;
            var id = ResourceLocation.parse(entry.id().toString());
            String path = "gt6modern:block/" + id.getPath();
            var variants = CustomGearboxAssets.blockstate(id).getAsJsonObject("variants");
            assertEquals(1, variants.size()); assertEquals(path, variants.getAsJsonObject("").get("model").getAsString());
            assertEquals(path, CustomGearboxAssets.item(id).get("parent").getAsString());
            var model = CustomGearboxAssets.model(entry); var textures = model.getAsJsonObject("textures");
            for (String name : new String[]{"gearbox","gearbox_axle","gear","gear_clockwise","gear_counterclockwise"}) {
                assertEquals(CustomGearboxAssets.TEXTURE_ROOT + name, textures.get(name).getAsString());
            }
            var faces = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
            assertEquals(6, faces.size());
            for (var face : faces.entrySet()) {
                var value = face.getValue().getAsJsonObject();
                assertFalse(value.has("tintindex"));
                assertTrue(value.getAsJsonObject("neoforge_data").get("color").getAsString().matches("[0-9A-F]{8}"));
            }
        }
    }

    @Test void sixImportedResourcesHaveSourceFrameSizesAndOneTickAnimation() throws Exception {
        String root = "/assets/gt6modern/textures/block/machine/gearbox/";
        for (String name : new String[]{"gearbox_axle", "gear", "gear_clockwise", "gear_counterclockwise"}) {
            try (var stream = getClass().getResourceAsStream(root + name + ".png")) {
                assertNotNull(stream, name); var image = javax.imageio.ImageIO.read(stream);
                assertNotNull(image); assertEquals(16, image.getWidth());
                assertEquals(name.contains("clockwise") ? 64 : 16, image.getHeight());
            }
            if (name.contains("clockwise")) {
                try (var stream = getClass().getResourceAsStream(root + name + ".png.mcmeta")) {
                    assertNotNull(stream, name + ".png.mcmeta");
                    var json = com.google.gson.JsonParser.parseString(new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                    assertEquals(1, json.getAsJsonObject().getAsJsonObject("animation").get("frametime").getAsInt());
                }
            }
        }
    }
}
