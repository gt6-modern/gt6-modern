// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class FluidProcessingRecipeSerializationTest {
    private static final ResourceLocation BRONZE_ID = id("mixer/molten_bronze");

    @Test
    void exactStarterRecipeLoadsAndRoundTrips() {
        var decoded = FluidProcessingRecipeJson.decode(BRONZE_ID, validBronzeJson());
        JsonElement encoded = FluidProcessingRecipeJson.encode(decoded);

        assertEquals(StarterFluidProcessingRecipes.MOLTEN_BRONZE, decoded);
        assertEquals(decoded, FluidProcessingRecipeJson.decode(BRONZE_ID, encoded));
    }

    @Test
    void unknownFluidFailsWithResourceContext() {
        JsonElement invalid = JsonParser.parseString(
            validBronzeJson().toString().replace("molten_tin", "not_registered")
        );

        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> FluidProcessingRecipeJson.decode(BRONZE_ID, invalid)
        );
        assertTrue(failure.getMessage().contains(BRONZE_ID.toString()));
        assertTrue(failure.getMessage().contains("not_registered"));
    }

    @Test
    void reloadIsDeterministicAndKeepsPreviousStateWhenDecodeFails() {
        FluidProcessingRecipeManager manager = new FluidProcessingRecipeManager();
        FluidProcessingRecipeReloadListener listener =
            new FluidProcessingRecipeReloadListener(manager);

        listener.reload(Map.of(BRONZE_ID, validBronzeJson()));
        assertEquals(1, manager.recipes().size());
        assertEquals(
            StarterFluidProcessingRecipes.MOLTEN_BRONZE,
            manager.index().find(
                StarterRecipeMaps.MIXER,
                2,
                java.util.List.of(
                    new FluidVolume(StarterFluids.MOLTEN_TIN, 1),
                    new FluidVolume(StarterFluids.MOLTEN_COPPER, 3)
                ),
                StarterEnergyTypes.KINETIC_ROTATION,
                16
            ).orElseThrow()
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> listener.reload(Map.of(BRONZE_ID, JsonParser.parseString("{}")))
        );
        assertEquals(StarterFluidProcessingRecipes.MOLTEN_BRONZE, manager.recipes().getFirst());
    }

    private static JsonElement validBronzeJson() {
        return JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:mixer",
              "selector": 2,
              "fluid_inputs": [
                {"fluid": "gt6modern:molten_copper", "amount_mb": 3},
                {"fluid": "gt6modern:molten_tin", "amount_mb": 1}
              ],
              "fluid_outputs": [
                {"fluid": "gt6modern:molten_bronze", "amount_mb": 4}
              ],
              "duration_ticks": 4,
              "energy_type": "gt6modern:kinetic_rotation",
              "energy_units_per_tick": 16
            }
            """);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("gt6modern", path);
    }
}
