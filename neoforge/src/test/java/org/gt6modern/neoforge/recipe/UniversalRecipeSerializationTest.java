// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalRecipeSerializationTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    @Test
    void realItemCatalystAndComponentRemovalRoundTripWithAllRecipeFlags() {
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
        var recipe = UniversalProcessingRecipeJson.decode(id, json, REGISTRIES);
        assertEquals(0, recipe.itemInputs().getFirst().itemCount());
        assertEquals(5000, recipe.outputChances().getFirst());
        assertEquals(2, recipe.specialValue());
        assertTrue(recipe.flags().needsEmptyOutput());
        assertTrue(recipe.itemOutputs().getFirst().componentPatch().removed()
            .contains(NamespacedId.parse("minecraft:food")));
        assertEquals(recipe, UniversalProcessingRecipeJson.decode(id,
            UniversalProcessingRecipeJson.encode(recipe, REGISTRIES), REGISTRIES));
    }

    @Test
    void nativeZeroChanceRoundTripsWithoutNormalization() {
        var id = ResourceLocation.parse("gt6modern:f08/native_zero_chance");
        var json = JsonParser.parseString("""
            {"schema_version":2,"recipe_map":"gt6modern:mortar",
             "item_inputs":[{"selector":{"kind":"item","id":"minecraft:stick","components":{}},"count":1}],
             "outputs":[{"item":"minecraft:apple","count":1}],
             "output_chances":[0], "fluid_inputs":[], "fluid_outputs":[],
             "duration_ticks":3, "energy_type":"gt6modern:kinetic_push",
             "energy_units_per_tick":16}
            """);
        var recipe = UniversalProcessingRecipeJson.decode(id, json, REGISTRIES);
        assertEquals(0, recipe.outputChances().getFirst(),
            "native 0 must not be normalized at the JSON boundary");
        assertEquals(recipe, UniversalProcessingRecipeJson.decode(id,
            UniversalProcessingRecipeJson.encode(recipe, REGISTRIES), REGISTRIES));
    }

    @Test
    void semanticOutputCountMaySpanMultipleActualStacks() {
        var id = ResourceLocation.parse("gt6modern:f08/oversize_descriptor");
        var recipe = UniversalProcessingRecipeJson.decode(id, JsonParser.parseString(
            json("minecraft:wooden_shovel", 9, "")), REGISTRIES);
        assertEquals(9, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(recipe, UniversalProcessingRecipeJson.decode(id,
            UniversalProcessingRecipeJson.encode(recipe, REGISTRIES), REGISTRIES));
    }

    @Test
    void semanticStackCountsDoNotRelaxOutputIdentityValidation() {
        var id = ResourceLocation.parse("gt6modern:f08/oversize_negative");
        assertThrows(IllegalArgumentException.class, () -> UniversalProcessingRecipeJson.decode(
            id, JsonParser.parseString(json("missingmod:missing_item", 9, "")), REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> UniversalProcessingRecipeJson.decode(
            id, JsonParser.parseString(json("minecraft:wooden_shovel", 9,
                ",\"components\":{\"minecraft:damage\":\"bad\"}")), REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> UniversalProcessingRecipeJson.decode(
            id, JsonParser.parseString(json("minecraft:wooden_shovel", 9,
                ",\"material_form\":{\"material\":\"gt6modern:copper\",\"form\":\"gt6modern:dust\"}")), REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> UniversalProcessingRecipeJson.decode(
            id, JsonParser.parseString(json("minecraft:wooden_shovel", 0, "")), REGISTRIES));
        assertThrows(IllegalArgumentException.class, () -> UniversalProcessingRecipeJson.decode(
            id, JsonParser.parseString(json("minecraft:wooden_shovel", -1, "")), REGISTRIES));
    }

    @Test
    void startupAndProductionEnergyProfileRoundTripsWithoutChangingLegacyEnergyInput() {
        var id = ResourceLocation.parse("gt6modern:f08/fusion_profile");
        var json = JsonParser.parseString("""
            {"schema_version":2,"recipe_map":"gt6modern:fusion","selector":1,
             "item_inputs":[{"selector":{"kind":"item","id":"minecraft:stick"},"count":1}],
             "outputs":[{"item":"minecraft:apple","count":1}],
             "duration_ticks":730,"energy_type":"gt6modern:electricity","energy_units_per_tick":0,
             "special_value":95682560,
             "energy_profile":{"special_value_is_startup_energy":true,
               "production":{"energy_type":"gt6modern:electricity","units_per_tick":8192}}}
            """);
        var recipe = UniversalProcessingRecipeJson.decode(id, json, REGISTRIES);
        assertEquals(0, recipe.energy().unitsPerTick());
        assertEquals(95682560, recipe.specialValue());
        assertTrue(recipe.energyProfile().specialValueIsStartupEnergy());
        assertEquals(8192, recipe.energyProfile().production().orElseThrow().unitsPerTick());
        assertEquals(recipe, UniversalProcessingRecipeJson.decode(id,
            UniversalProcessingRecipeJson.encode(recipe, REGISTRIES), REGISTRIES));
    }

    private static String json(String item, int count, String extraOutputFields) {
        return """
            {"schema_version":2,"recipe_map":"gt6modern:extruder",
             "item_inputs":[{"selector":{"kind":"item","id":"minecraft:stick"},"count":1}],
             "outputs":[{"item":"%s","count":%d%s}],
             "duration_ticks":16,"energy_type":"gt6modern:electricity","energy_units_per_tick":16}
            """.formatted(item, count, extraOutputFields);
    }
}
