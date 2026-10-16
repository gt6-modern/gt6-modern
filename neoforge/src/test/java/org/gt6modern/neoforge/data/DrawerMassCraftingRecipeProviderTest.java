// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.machine.MaterialDrawerMassVariant;
import org.junit.jupiter.api.Test;

class DrawerMassCraftingRecipeProviderTest {
    @Test void all120RecipesKeepSameMaterialChestExactPatternsSourceToolsAndPerSlotAnyWAlternatives() {
        var recipes = DrawerMassCraftingRecipeProvider.recipes(); assertEquals(120, recipes.size());
        Set<String> results = new HashSet<>();
        for (var variant : MaterialDrawerMassVariant.all()) {
            var entry = variant.entry(); String id = entry.id().toString();
            var recipe = recipes.get((variant.drawer() ? "material_drawer/" : "standard_mass_storage/") + variant.materialId().value().path());
            assertNotNull(recipe, id);
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString(), id);
            assertFalse(recipe.get("mirrored").getAsBoolean(), id);
            assertEquals(variant.drawer() ? "[\"CTC\",\"TdT\",\"CTC\"]" : "[\"TCT\",\"wMd\",\"TCT\"]", recipe.get("pattern").toString(), id);
            assertEquals(id, recipe.getAsJsonObject("result").get("id").getAsString());
            assertTrue(results.add(id));
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt(), id);
            var source = recipe.getAsJsonObject("source");
            assertEquals(variant.drawer() ? "140" : "141", source.get("legacyLines").getAsString(), id);
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", source.get("legacyPath").getAsString(), id);
            assertEquals("aRegistry.add", source.get("legacySymbol").getAsString(), id);
            assertEquals("source/" + source.get("legacyPath").getAsString() + "#L" + entry.sourceLine()
                + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString(), id);
            var keys = recipe.getAsJsonObject("key");
            assertEquals(variant.drawer() ? Set.of("C", "T", "d") : Set.of("C", "T", "M", "w", "d"), keys.keySet(), id);
            assertEquals("craftingToolScrewdriver", keys.getAsJsonObject("d").get("tool").getAsString(), id);
            if (variant.standardMassStorage()) assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString(), id);
            var chest = keys.getAsJsonObject("C").getAsJsonObject("ingredient");
            int offset = entry.legacyId() - (variant.drawer() ? 4000 : 6000);
            assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? "0177" : Integer.toString(offset)), chest.get("item").getAsString(), id);
            assertEquals(Set.of("item"), chest.keySet(), "Only one exact metal Chest, no wood/tag/ANY.W substitute: " + id);
            Map<String, String> forms = variant.drawer() ? Map.of("T", "screw") : Map.of("T", "screw", "M", "casing_machine");
            for (var form : forms.entrySet()) {
                JsonElement ingredient = keys.getAsJsonObject(form.getKey()).get("ingredient");
                JsonArray alternatives = new JsonArray();
                if (ingredient.isJsonArray()) alternatives = ingredient.getAsJsonArray(); else alternatives.add(ingredient);
                Set<String> materials = new HashSet<>();
                for (var candidate : alternatives) {
                    var component = candidate.getAsJsonObject();
                    assertEquals("neoforge:components", component.get("type").getAsString(), id);
                    assertEquals("gt6modern:form_" + form.getValue(), component.get("items").getAsString(), id);
                    assertEquals(Set.of("gt6modern:material_id"), component.getAsJsonObject("components").keySet(), id);
                    assertTrue(materials.add(component.getAsJsonObject("components").get("gt6modern:material_id").getAsString()), id);
                }
                assertEquals(offset == 26 ? Set.of("gt6modern:tungsten", "gt6modern:tungsten_sintered") : Set.of(entry.materialId()), materials, id);
            }
        }
        assertEquals(120, results.size());
    }
}
