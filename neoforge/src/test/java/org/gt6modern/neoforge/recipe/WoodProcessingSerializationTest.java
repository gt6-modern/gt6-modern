// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.WoodBeamProcessingRuleDefinitions;
import org.gt6modern.core.recipe.rule.WoodLogProcessingRuleDefinitions;
import org.junit.jupiter.api.Test;

/** Codec boundary for the source-owned wood Coke Oven output carrier. */
class WoodProcessingSerializationTest {
    @Test
    void everyWoodCokeRecipeRoundTripsWithVanillaCharcoalOutputs() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var recipes = java.util.stream.Stream.concat(
            WoodBeamProcessingRuleDefinitions.all().stream(),
            WoodLogProcessingRuleDefinitions.all().stream())
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.COKE_OVEN))
            .toList();
        var adapter = new ItemStackRecipeAdapter();

        assertEquals(84, recipes.size());
        for (var recipe : recipes) {
            assertTrue(recipe.itemOutputs().stream().allMatch(output ->
                output.itemId().toString().equals("minecraft:charcoal")
                    && output.components().isEmpty()), recipe.id().toString());
            var outputs = recipe.itemOutputs().stream().map(output ->
                adapter.toRecipeInput(new ItemStack(Items.CHARCOAL,
                    Math.toIntExact(output.itemCount())), registries).orElseThrow()).toList();
            var expected = withOutputs(recipe, outputs);
            var id = ResourceLocation.parse(recipe.id().toString());
            assertEquals(expected, UniversalProcessingRecipeJson.decode(id,
                UniversalProcessingRecipeJson.encode(recipe, registries), registries),
                recipe.id().toString());
        }
    }

    private static UniversalProcessingRecipe withOutputs(UniversalProcessingRecipe recipe,
            java.util.List<org.gt6modern.core.recipe.RecipeItemStack> outputs) {
        return new UniversalProcessingRecipe(recipe.id(), recipe.recipeMapId(),
            recipe.itemInputs(), outputs, recipe.outputChances(), recipe.fluidInputs(),
            recipe.fluidOutputs(), recipe.durationTicks(), recipe.energy(),
            recipe.specialValue(), recipe.flags(), recipe.selector(), recipe.energyProfile());
    }
}
