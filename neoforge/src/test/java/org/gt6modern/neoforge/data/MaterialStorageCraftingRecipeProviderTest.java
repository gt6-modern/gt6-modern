// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.machine.MaterialStorageVariant;
import org.junit.jupiter.api.Test;

class MaterialStorageCraftingRecipeProviderTest {
    @Test void complete120RecipesKeepSourceFormsCountsToolsAndIndependentTungstenAlternatives() {
        var recipes = MaterialStorageCraftingRecipeProvider.recipes(); assertEquals(120, recipes.size());
        Set<String> results = new HashSet<>();
        for (var variant : MaterialStorageVariant.all()) {
            var entry = variant.entry();
            var recipe = recipes.get((variant.bookshelf() ? "material_bookshelf/" : "material_bottle_crate/") + variant.materialId().value().path());
            assertNotNull(recipe, entry.id().toString());
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(variant.bookshelf() ? "[\"PTP\",\"sdh\",\"PTP\"]" : "[\"CdC\",\"TCT\"]", recipe.get("pattern").toString());
            assertEquals(entry.id().toString(), recipe.getAsJsonObject("result").get("id").getAsString());
            assertTrue(results.add(entry.id().toString()));
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            assertEquals(Integer.toString(entry.sourceLine()), recipe.getAsJsonObject("source").get("legacyLines").getAsString());
            var keys = recipe.getAsJsonObject("key");
            assertEquals(variant.bookshelf() ? Set.of("P", "T", "s", "d", "h") : Set.of("C", "T", "d"), keys.keySet());
            assertEquals("craftingToolScrewdriver", keys.getAsJsonObject("d").get("tool").getAsString());
            if (variant.bookshelf()) {
                assertEquals("craftingToolSaw", keys.getAsJsonObject("s").get("tool").getAsString());
                assertEquals("craftingToolHardHammer", keys.getAsJsonObject("h").get("tool").getAsString());
            }
            for (String symbol : variant.bookshelf() ? new String[]{"P", "T"} : new String[]{"C", "T"}) {
                JsonElement ingredient = keys.getAsJsonObject(symbol).get("ingredient");
                JsonArray alternatives = new JsonArray();
                if (ingredient.isJsonArray()) alternatives = ingredient.getAsJsonArray(); else alternatives.add(ingredient);
                Set<String> materials = new HashSet<>();
                String form = symbol.equals("P") ? "plate" : symbol.equals("C") ? "casing_small" : "screw";
                for (var candidate : alternatives) {
                    var component = candidate.getAsJsonObject();
                    assertEquals("neoforge:components", component.get("type").getAsString());
                    assertEquals("gt6modern:form_" + form, component.get("items").getAsString());
                    materials.add(component.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                }
                assertEquals("ANY.W".equals(entry.materialExpression()) ? Set.of("gt6modern:tungsten", "gt6modern:tungsten_sintered") : Set.of(entry.materialId()), materials);
            }
        }
    }
}
