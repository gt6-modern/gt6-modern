// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.machine.MaterialChestLockerVariant;
import org.junit.jupiter.api.Test;

class ChestLockerCraftingRecipeProviderTest {
    @Test void complete180RecipesKeepSourceFormsCountsToolsAndIndependentTungstenAlternatives() {
        var recipes = ChestLockerCraftingRecipeProvider.recipes(); assertEquals(180, recipes.size());
        Set<String> results = new HashSet<>();
        for (var variant : MaterialChestLockerVariant.all()) {
            var entry = variant.entry();
            var recipe = recipes.get((variant.woodChest() ? "reinforced_wood_chest/" : variant.metalChest() ? "material_chest/" : "material_locker/") + variant.materialId().value().path());
            assertNotNull(recipe, entry.id().toString());
            assertEquals("gt6modern:source_crafting", recipe.get("type").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(variant.woodChest() ? "[\"sSw\",\"RCR\",\"SSS\"]" : variant.metalChest() ? "[\"sPw\",\"RSR\",\"PPP\"]" : "[\"SdS\",\"LCL\",\"TMT\"]", recipe.get("pattern").toString());
            assertEquals(entry.id().toString(), recipe.getAsJsonObject("result").get("id").getAsString());
            assertTrue(results.add(entry.id().toString()));
            assertEquals(1, recipe.getAsJsonObject("result").get("count").getAsInt());
            var source = recipe.getAsJsonObject("source");
            assertEquals(Integer.toString(entry.sourceLine()), source.get("legacyLines").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java", source.get("legacyPath").getAsString());
            assertEquals("source/" + source.get("legacyPath").getAsString() + "#L" + entry.sourceLine()
                + "#aRegistry.add@3703e40308c8c030763fd6297dea8b210d2a77b1", source.get("sourceEntryKey").getAsString());
            var keys = recipe.getAsJsonObject("key");
            assertEquals(variant.woodChest() ? Set.of("C", "R", "S", "s", "w") : variant.metalChest() ? Set.of("P", "R", "S", "s", "w") : Set.of("S", "T", "M", "C", "L", "d"), keys.keySet());
            Map<String, String> forms;
            if (variant.chest()) {
                assertEquals("craftingToolSaw", keys.getAsJsonObject("s").get("tool").getAsString());
                assertEquals("craftingToolWrench", keys.getAsJsonObject("w").get("tool").getAsString());
                if (variant.woodChest()) {
                    var alternatives = keys.getAsJsonObject("C").getAsJsonArray("ingredient");
                    assertEquals(2, alternatives.size()); Set<String> allowed = new HashSet<>();
                    for (var value : alternatives) { assertEquals(Set.of("item"), value.getAsJsonObject().keySet()); allowed.add(value.getAsJsonObject().get("item").getAsString()); }
                    assertEquals(Set.of("minecraft:chest", "minecraft:trapped_chest"), allowed);
                    forms = Map.of("R", "ring", "S", "stick");
                } else forms = Map.of("P", "plate", "R", "ring", "S", "stick");
            } else {
                assertEquals("craftingToolScrewdriver", keys.getAsJsonObject("d").get("tool").getAsString());
                assertEquals("minecraft:leather", keys.getAsJsonObject("L").getAsJsonObject("ingredient").get("item").getAsString());
                int offset = entry.legacyId() - 7300;
                assertEquals("gt6modern:machine/storage_item/" + (offset == 0 ? "0177" : offset),
                    keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("item").getAsString());
                assertEquals(Set.of("item"), keys.getAsJsonObject("C").getAsJsonObject("ingredient").keySet(), "No chest tag or ANY.W chest substitute");
                forms = Map.of("S", "stick", "T", "screw", "M", "casing_machine");
            }
            for (var form : forms.entrySet()) {
                JsonElement ingredient = keys.getAsJsonObject(form.getKey()).get("ingredient");
                JsonArray alternatives = new JsonArray();
                if (ingredient.isJsonArray()) alternatives = ingredient.getAsJsonArray(); else alternatives.add(ingredient);
                Set<String> materials = new HashSet<>();
                for (var candidate : alternatives) {
                    var component = candidate.getAsJsonObject();
                    assertEquals("neoforge:components", component.get("type").getAsString());
                    assertEquals("gt6modern:form_" + form.getValue(), component.get("items").getAsString());
                    assertTrue(materials.add(component.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
                }
                assertEquals("ANY.W".equals(entry.materialExpression()) ? Set.of("gt6modern:tungsten", "gt6modern:tungsten_sintered") : Set.of(entry.materialId()), materials);
            }
        }
    }
}
