// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.util.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalMissingItemPublicationTest {
    private static final RegistryAccess REGISTRIES=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    @Test void unknownExactResourceIngredientIsRejectedWithoutReplacingOldIndex() {
        var manager=new UniversalProcessingRecipeManager(new ProcessingRecipeManager(),new FluidProcessingRecipeManager());
        var before=manager.index(REGISTRIES);
        var listener=new UniversalProcessingRecipeReloadListener(manager,REGISTRIES);
        assertThrows(IllegalArgumentException.class,()->listener.reload(Map.of(ResourceLocation.parse("gt6modern:test/missing"),
            JsonParser.parseString(json("missingmod:missing_item")))));
        assertSame(before,manager.index(REGISTRIES));
    }
    @Test void unknownExactJavaIngredientUsesTheSameRegistryValidation() {
        var valid=UniversalProcessingRecipeJson.decode(ResourceLocation.parse("gt6modern:test/missing"),
            JsonParser.parseString(json("minecraft:stick")),REGISTRIES);
        var invalid=new UniversalProcessingRecipe(valid.id(),valid.recipeMapId(),
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse("missingmod:missing_item"),Map.of()),1)),
            valid.itemOutputs(),valid.outputChances(),valid.fluidInputs(),valid.fluidOutputs(),valid.durationTicks(),
            valid.energy(),valid.specialValue(),valid.flags(),valid.selector());
        assertThrows(IllegalArgumentException.class,()->UniversalProcessingRecipeManager.validateDomain(List.of(invalid),REGISTRIES));
    }
    private static String json(String item) {
        return """
            {"schema_version":2,"recipe_map":"gt6modern:mortar",
             "item_inputs":[{"selector":{"kind":"item","id":"%s"},"count":1}],
             "outputs":[{"item":"minecraft:flint","count":1}],
             "duration_ticks":16,"energy_type":"gt6modern:kinetic_push","energy_units_per_tick":16}
            """.formatted(item);
    }
}
