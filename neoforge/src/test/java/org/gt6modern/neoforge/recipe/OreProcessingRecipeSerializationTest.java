// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonElement;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.neoforge.data.StarterProcessingRecipeProvider;
import org.junit.jupiter.api.Test;

class OreProcessingRecipeSerializationTest {
    private static final List<String> ORE_PATH_PREFIXES = List.of(
        "crusher/", "shredder/", "sluice/", "centrifuge/", "bath/ore_"
    );

    @Test
    void everyPublishedOreProcessingRecipeRoundTrips() {
        List<ProcessingRecipe> recipes = StarterProcessingRecipeProvider.all().stream()
            .filter(recipe -> ORE_PATH_PREFIXES.stream()
                .anyMatch(prefix -> recipe.id().value().path().startsWith(prefix)))
            .toList();
        assertFalse(recipes.isEmpty());

        for (ProcessingRecipe recipe : recipes) {
            JsonElement encoded = ProcessingRecipeJson.encode(recipe);
            ResourceLocation resourceId = ResourceLocation.fromNamespaceAndPath(
                recipe.id().value().namespace(),
                recipe.id().value().path()
            );
            assertEquals(
                recipe,
                ProcessingRecipeJson.decode(resourceId, encoded),
                recipe.id().toString()
            );
        }
    }
}
