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
