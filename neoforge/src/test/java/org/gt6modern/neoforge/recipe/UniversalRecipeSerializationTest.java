// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipeSerializationTest {
    @Test
    void realItemCatalystAndComponentRemovalRoundTripWithAllRecipeFlags() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var id = ResourceLocation.parse("gt6modern:f08/universal_resource");
        var json = JsonParser.parseString("""
            {"schema_version":2, "recipe_map":"gt6modern:mortar",
             "item_inputs":[{"selector":{"kind":"item","id":"minecraft:stick","components":{}},"count":0}],
             "outputs":[{"item":"minecraft:apple","count":1,"components":{"minecraft:custom_name":"Kept"},"removed_components":["minecraft:food"]}],
             "output_chances":[5000], "fluid_inputs":[], "fluid_outputs":[],
             "duration_ticks":3, "energy_type":"gt6modern:kinetic_push", "energy_units_per_tick":16,
             "special_value":2,
             "flags":{"needs_empty_output":true,"no_nbt_checks":false,"can_be_buffered":false}}
            """);
        var recipe = UniversalProcessingRecipeJson.decode(id, json, registries);
        assertEquals(0, recipe.itemInputs().getFirst().itemCount());
        assertEquals(5000, recipe.outputChances().getFirst());
        assertEquals(2, recipe.specialValue());
        assertTrue(recipe.flags().needsEmptyOutput());
        assertTrue(recipe.itemOutputs().getFirst().componentPatch().removed()
            .contains(NamespacedId.parse("minecraft:food")));
        assertEquals(recipe, UniversalProcessingRecipeJson.decode(id,
            UniversalProcessingRecipeJson.encode(recipe, registries), registries));
    }
}
