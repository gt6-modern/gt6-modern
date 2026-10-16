// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.machine.MaterialHopperVariant;
import org.junit.jupiter.api.Test;

class HopperCraftingRecipeProviderTest {
    @Test void everySourceRecipeUsesExactPatternFiniteChestsAndRealToolRemainders() {
        var recipes = HopperCraftingRecipeProvider.recipes();
        assertEquals(120, recipes.size());
        Set<String> outputs = new HashSet<>();
        for (var variant : MaterialHopperVariant.all()) {
            var entry = variant.entry();
            String id = entry.id().toString();
            var recipe = recipes.get((variant.queue() ? "queue_hopper/" : "material_hopper/") + variant.materialId().value().path());
            assertNotNull(recipe, id);
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(variant.queue() ? "[\"PCP\",\"XCX\",\"wXh\"]" : "[\"PwP\",\"XCX\",\" Xh\"]", recipe.get("pattern").toString());
            assertEquals(id, recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            assertTrue(outputs.add(id));
            var source = recipe.getAsJsonObject("source");
            assertEquals(variant.queue() ? "146" : "145", source.get("legacyLines").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", source.get("legacyPath").getAsString());
            assertEquals("source/" + source.get("legacyPath").getAsString() + "#L" + entry.sourceLine()
                + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
            var keys = recipe.getAsJsonObject("key");
            assertEquals(Set.of("P", "X", "C", "w", "h"), keys.keySet());
            assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer", keys.getAsJsonObject("h").get("tool").getAsString());
            Set<String> chests = new HashSet<>();
            for (var chest : keys.getAsJsonObject("C").getAsJsonArray("ingredient")) {
                assertEquals(Set.of("item"), chest.getAsJsonObject().keySet());
                assertTrue(chests.add(chest.getAsJsonObject().get("item").getAsString()));
            }
            assertEquals(Set.of("minecraft:chest", "minecraft:trapped_chest"), chests);
            for (var form : Map.of("P", "plate", "X", "plate_curved").entrySet()) {
                var ingredient = keys.getAsJsonObject(form.getKey()).get("ingredient");
                JsonArray alternatives = new JsonArray();
                if (ingredient.isJsonArray()) alternatives = ingredient.getAsJsonArray(); else alternatives.add(ingredient);
                Set<String> materials = new HashSet<>();
                for (var alternative : alternatives) {
                    var component = alternative.getAsJsonObject();
                    assertEquals("neoforge:components", component.get("type").getAsString());
                    assertEquals("gt6modern:form_" + form.getValue(), component.get("items").getAsString());
                    assertEquals(Set.of("gt6modern:material_id"), component.getAsJsonObject("components").keySet());
                    assertTrue(materials.add(component.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
                }
                assertEquals(entry.legacyId() % 100 == 26 ? Set.of("gt6modern:tungsten", "gt6modern:tungsten_sintered") : Set.of(entry.materialId()), materials);
            }
        }
        assertEquals(120, outputs.size());
    }
}
