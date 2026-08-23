// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.KineticPowerRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class ProcessingRecipeSerializationTest {
    private static final ResourceLocation IRON_ID = id("crusher/iron_ore");

    @Test
    void validStarterRecipeLoadsAndRoundTrips() {
        ProcessingRecipe decoded = ProcessingRecipeJson.decode(IRON_ID, validIronJson());
        JsonElement encoded = ProcessingRecipeJson.encode(decoded);

        assertEquals(starterIronRecipe(), decoded);
        assertEquals(decoded, ProcessingRecipeJson.decode(IRON_ID, encoded));
    }

    @Test
    void invalidRecipeNamesItsResourceAndProblem() {
        JsonElement invalid = JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:crusher",
              "input": {"material": "gt6modern:iron", "form": "gt6modern:ore", "count": 0},
              "outputs": [{"material": "gt6modern:iron", "form": "gt6modern:crushed", "count": 2}],
              "duration_ticks": 384,
              "kinetic_power_per_tick": 16
            }
            """);

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> ProcessingRecipeJson.decode(IRON_ID, invalid)
        );
        assertTrue(failure.getMessage().contains(IRON_ID.toString()));
        assertTrue(
            failure.getMessage().contains("outside of range"),
            failure::getMessage
        );
    }

    @Test
    void reloadIsDeterministicAndTransactional() {
        ProcessingRecipeManager manager = new ProcessingRecipeManager();
        ProcessingRecipeReloadListener listener = new ProcessingRecipeReloadListener(manager);
        Map<ResourceLocation, JsonElement> resources = Map.of(IRON_ID, validIronJson());

        listener.reload(resources);
        assertEquals(starterIronRecipe(), manager.recipes().getFirst());
        assertEquals(starterIronRecipe(), manager.index().find(
            StarterRecipeMaps.CRUSHER,
            starterIronRecipe().input(),
            16
        ).orElseThrow());

        listener.reload(resources);
        assertEquals(1, manager.recipes().size());
        assertEquals(starterIronRecipe(), manager.recipes().getFirst());

        JsonElement invalid = JsonParser.parseString("{}" );
        assertThrows(
            IllegalArgumentException.class,
            () -> listener.reload(Map.of(IRON_ID, invalid))
        );
        assertEquals(starterIronRecipe(), manager.recipes().getFirst());
    }

    @Test
    void generalizedAutoclaveRecipeRoundTripsWithChancesAndFluids() {
        ResourceLocation resourceId = id("autoclave/bauxite_koh_dust");
        ProcessingRecipe decoded = ProcessingRecipeJson.decode(resourceId, validAutoclaveJson());
        JsonElement encoded = ProcessingRecipeJson.encode(decoded);

        assertEquals(StarterRecipeMaps.AUTOCLAVE, decoded.recipeMapId());
        assertTrue(decoded.hasChanceOutputs());
        assertEquals(5000, decoded.outputChanceBasisPoints(1));
        assertEquals(0, decoded.energy().unitsPerTick());
        assertEquals(
            "gt6modern:steam",
            decoded.fluidInputs().getFirst().fluidId().toString()
        );
        assertEquals(48000, decoded.fluidInputs().getFirst().amountMb());
        assertEquals(1050, decoded.fluidOutputs().getFirst().amountMb());
        assertEquals(2, decoded.itemInputs().size());
        assertEquals(decoded, ProcessingRecipeJson.decode(resourceId, encoded));

        // A chance above 10000 basis points is rejected with the resource named.
        JsonElement invalid = JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:autoclave",
              "input": {"material": "gt6modern:bauxite", "form": "gt6modern:dust", "count": 1},
              "item_inputs": [
                {"material": "gt6modern:bauxite", "form": "gt6modern:dust", "count": 1},
                {"material": "gt6modern:potassium_hydroxide", "form": "gt6modern:small_dust", "count": 6}
              ],
              "outputs": [{"material": "gt6modern:potassium_aluminate", "form": "gt6modern:dust", "count": 2}],
              "output_chances": [10001],
              "fluid_inputs": [{"fluid": "gt6modern:steam", "amount_mb": 48000}],
              "fluid_outputs": [{"fluid": "gt6modern:distilled_water", "amount_mb": 1050}],
              "duration_ticks": 1500,
              "kinetic_power_per_tick": 0,
              "energy_type": "gt6modern:electricity",
              "energy_units_per_tick": 0
            }
            """);
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> ProcessingRecipeJson.decode(resourceId, invalid)
        );
        assertTrue(failure.getMessage().contains(resourceId.toString()));
    }

    @Test
    void generalizedCokeOvenRecipeRoundTripsWithAnEmptyFluidInputSide() {
        // T127G/D087: CokeOven rows consume no fluid input; the empty side is encoded by
        // omitting the field entirely (the non-empty-list codec validation) and decodes
        // back to an empty list without loss.
        ResourceLocation resourceId = id("coke_oven/coal_nugget");
        JsonElement json = JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:coke_oven",
              "input": {"material": "gt6modern:coal", "form": "gt6modern:nugget", "count": 9},
              "item_inputs": [
                {"material": "gt6modern:coal", "form": "gt6modern:nugget", "count": 9}
              ],
              "outputs": [
                {"material": "gt6modern:coal_coke", "form": "gt6modern:ingot", "count": 1}
              ],
              "output_chances": [10000],
              "fluid_outputs": [{"fluid": "gt6modern:creosote", "amount_mb": 500}],
              "duration_ticks": 3600,
              "kinetic_power_per_tick": 0,
              "energy_type": "gt6modern:electricity",
              "energy_units_per_tick": 0
            }
            """
        );
        ProcessingRecipe decoded = ProcessingRecipeJson.decode(resourceId, json);
        assertEquals(StarterRecipeMaps.COKE_OVEN, decoded.recipeMapId());
        assertTrue(decoded.fluidInputs().isEmpty());
        assertEquals(
            "gt6modern:creosote",
            decoded.fluidOutputs().getFirst().fluidId().toString()
        );
        assertEquals(500, decoded.fluidOutputs().getFirst().amountMb());

        JsonElement encoded = ProcessingRecipeJson.encode(decoded);
        assertTrue(
            !encoded.getAsJsonObject().has("fluid_inputs"),
            "the empty fluid input side is encoded by omission"
        );
        assertEquals(decoded, ProcessingRecipeJson.decode(resourceId, encoded));
    }

    private static JsonElement validAutoclaveJson() {
        return JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:autoclave",
              "input": {"material": "gt6modern:bauxite", "form": "gt6modern:dust", "count": 1},
              "item_inputs": [
                {"material": "gt6modern:bauxite", "form": "gt6modern:dust", "count": 1},
                {"material": "gt6modern:potassium_hydroxide", "form": "gt6modern:small_dust", "count": 6}
              ],
              "outputs": [
                {"material": "gt6modern:potassium_aluminate", "form": "gt6modern:dust", "count": 2},
                {"material": "gt6modern:ilmenite", "form": "gt6modern:crushed_centrifuged_tiny", "count": 2},
                {"material": "gt6modern:rutile", "form": "gt6modern:crushed_centrifuged_tiny", "count": 1}
              ],
              "output_chances": [10000, 5000, 5000],
              "fluid_inputs": [{"fluid": "gt6modern:steam", "amount_mb": 48000}],
              "fluid_outputs": [{"fluid": "gt6modern:distilled_water", "amount_mb": 1050}],
              "duration_ticks": 1500,
              "kinetic_power_per_tick": 0,
              "energy_type": "gt6modern:electricity",
              "energy_units_per_tick": 0
            }
            """);
    }

    private static JsonElement validIronJson() {
        return JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:crusher",
              "input": {"material": "gt6modern:iron", "form": "gt6modern:ore", "count": 1},
              "outputs": [{"material": "gt6modern:iron", "form": "gt6modern:crushed", "count": 2}],
              "duration_ticks": 384,
              "kinetic_power_per_tick": 16
            }
            """);
    }

    private static ProcessingRecipe starterIronRecipe() {
        return new ProcessingRecipe(
            RecipeId.gt6Modern("crusher/iron_ore"),
            StarterRecipeMaps.CRUSHER,
            new MaterialFormStack(new MaterialFormVariant(
                StarterMaterials.IRON, StarterMaterialForms.ORE
            ), 1),
            java.util.List.of(new MaterialFormStack(new MaterialFormVariant(
                StarterMaterials.IRON, StarterMaterialForms.CRUSHED
            ), 2)),
            384,
            new KineticPowerRequirement(16)
        );
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }
}
