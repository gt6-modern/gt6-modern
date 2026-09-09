// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.junit.jupiter.api.Test;

class ItemToFluidRecipeSerializationTest {
    private static final ResourceLocation ID = ResourceLocation.parse("gt6modern:f08/item_to_fluid");

    @Test
    void pureFluidOutputLoadsRoundTripsAndReloadsTransactionally() {
        JsonElement source = JsonParser.parseString("""
            {
              "recipe_map": "gt6modern:crusher",
              "input": {"material": "gt6modern:iron", "form": "gt6modern:ore", "count": 1},
              "item_inputs": [{"material": "gt6modern:iron", "form": "gt6modern:ore", "count": 1}],
              "outputs": [], "output_chances": [],
              "fluid_outputs": [{"fluid": "gt6modern:steam", "amount_mb": 750}],
              "duration_ticks": 48, "kinetic_power_per_tick": 16
            }
            """);
        ProcessingRecipe decoded = ProcessingRecipeJson.decode(ID, source);
        assertTrue(decoded.outputs().isEmpty());
        assertEquals(750, decoded.fluidOutputs().getFirst().amountMb());
        assertEquals(decoded, ProcessingRecipeJson.decode(ID, ProcessingRecipeJson.encode(decoded)));
        ProcessingRecipeManager manager = new ProcessingRecipeManager();
        ProcessingRecipeReloadListener listener = new ProcessingRecipeReloadListener(manager);
        listener.reload(Map.of(ID, source));
        source.getAsJsonObject().remove("fluid_outputs");
        assertThrows(IllegalArgumentException.class, () -> listener.reload(Map.of(ID, source)));
        assertEquals(decoded, manager.recipes().getFirst());
    }
}
