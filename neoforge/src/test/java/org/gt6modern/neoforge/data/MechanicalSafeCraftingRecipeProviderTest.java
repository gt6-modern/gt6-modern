// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.machine.CatalogMechanicalSafeRuntime;
import org.junit.jupiter.api.Test;

class MechanicalSafeCraftingRecipeProviderTest {
    @Test void everyMaterialHasExactlyTheSourceRecipeWithNoToolOrMirrorSubstitution() {
        var recipes = MechanicalSafeCraftingRecipeProvider.recipes();
        assertEquals(60, recipes.size());
        Set<String> results = new HashSet<>();
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!CatalogMechanicalSafeRuntime.handles(entry)) continue;
            var recipe = recipes.get(entry.materialId().substring("gt6modern:".length()));
            assertNotNull(recipe, entry.id().toString());
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals("[\"PGP\",\"GOS\",\"PGP\"]", recipe.getAsJsonArray("pattern").toString());
            assertEquals(entry.id().toString(), recipe.getAsJsonObject("result").get("id").getAsString());
            assertTrue(results.add(entry.id().toString()));
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            var keys = recipe.getAsJsonObject("key");
            assertEquals(Set.of("P", "G", "O", "S"), keys.keySet());
            String[] forms = {"plate_quintuple", "gear_gt_small", "gear_gt", "stick"};
            String[] symbols = {"P", "G", "O", "S"};
            for (int i = 0; i < forms.length; i++) {
                JsonElement ingredient = keys.getAsJsonObject(symbols[i]).get("ingredient");
                JsonArray alternatives = new JsonArray();
                if (ingredient.isJsonArray()) alternatives = ingredient.getAsJsonArray();
                else alternatives.add(ingredient);
                Set<String> materials = new HashSet<>();
                for (JsonElement value : alternatives) {
                    var component = value.getAsJsonObject();
                    assertEquals("neoforge:components", component.get("type").getAsString());
                    assertEquals("gt6modern:form_" + forms[i], component.get("items").getAsString());
                    materials.add(component.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
                }
                assertEquals(entry.legacyId() == 2026
                    ? Set.of("gt6modern:tungsten", "gt6modern:tungsten_sintered") : Set.of(entry.materialId()), materials);
            }
        }
        assertEquals(60, results.size());
    }
}
