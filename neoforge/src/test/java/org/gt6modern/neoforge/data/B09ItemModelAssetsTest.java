// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * B10 follow-up to the #416 sweep: a real client run of qa/run-visual-qa.sh on
 * main 5225fea55 logged "Unable to load model" for the eight B09 items below. They were
 * registered (three standalone arrows in Gt6ArrowItems, five KEYS_CHEAP dungeon keys in
 * DungeonKeyItems) but StarterItemModelProvider never emitted item models for them.
 */
class B09ItemModelAssetsTest {
    /** Item id -> expected layer0 texture. */
    private static Map<String, String> expectedItems() {
        Map<String, String> items = new LinkedHashMap<>();
        items.put("dungeon_key_brass", "gt6modern:item/dungeon/dungeon_key_brass");
        items.put("dungeon_key_bronze", "gt6modern:item/dungeon/dungeon_key_bronze");
        items.put("dungeon_key_iron", "gt6modern:item/dungeon/dungeon_key_iron");
        items.put("dungeon_key_lead", "gt6modern:item/dungeon/dungeon_key_lead");
        items.put("dungeon_key_tin", "gt6modern:item/dungeon/dungeon_key_tin");
        items.put("wooden_arrow", "gt6modern:item/material_family/arrowgtwood_v1");
        items.put("plastic_arrow", "gt6modern:item/material_family/arrowgtplastic_v1");
        items.put("potion_arrow", "minecraft:item/spectral_arrow");
        return items;
    }

    @Test
    void theEightRegisteredB09ItemsHaveItemModelsWithPackagedLayers() throws IOException {
        for (var entry : expectedItems().entrySet()) {
            String id = entry.getKey();
            JsonObject model = loadJson("/assets/gt6modern/models/item/" + id + ".json");
            assertEquals("minecraft:item/generated", model.get("parent").getAsString(), id);
            JsonObject textures = model.getAsJsonObject("textures");
            assertEquals(entry.getValue(), textures.get("layer0").getAsString(), id + " layer0");
            assertFalse(model.toString().contains("iron_pickaxe"), id + " must not be a pickaxe placeholder");
            for (var layer : textures.entrySet()) {
                String ref = layer.getValue().getAsString();
                if (ref.startsWith("gt6modern:")) {
                    String png = "/assets/gt6modern/textures/" + ref.substring("gt6modern:".length()) + ".png";
                    assertNotNull(getClass().getResourceAsStream(png), id + " " + layer.getKey() + " -> " + png);
                }
            }
        }
    }

    @Test
    void woodenAndPlasticArrowsLayerTheImportedShaftOverlayOverTheirMaterialMask() throws IOException {
        JsonObject wooden = loadJson("/assets/gt6modern/models/item/wooden_arrow.json").getAsJsonObject("textures");
        assertEquals("gt6modern:item/material_family/arrowgtwood_v1", wooden.get("layer0").getAsString());
        assertEquals("gt6modern:item/material_family/arrowgtwood_overlay_v1", wooden.get("layer1").getAsString());
        JsonObject plastic = loadJson("/assets/gt6modern/models/item/plastic_arrow.json").getAsJsonObject("textures");
        assertEquals("gt6modern:item/material_family/arrowgtplastic_v1", plastic.get("layer0").getAsString());
        assertEquals("gt6modern:item/material_family/arrowgtplastic_overlay_v1", plastic.get("layer1").getAsString());
        assertEquals("minecraft:item/spectral_arrow",
            loadJson("/assets/gt6modern/models/item/potion_arrow.json")
                .getAsJsonObject("textures").get("layer0").getAsString());
    }

    private static JsonObject loadJson(String resource) throws IOException {
        try (InputStream in = B09ItemModelAssetsTest.class.getResourceAsStream(resource)) {
            assertTrue(in != null, "missing generated resource " + resource);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
