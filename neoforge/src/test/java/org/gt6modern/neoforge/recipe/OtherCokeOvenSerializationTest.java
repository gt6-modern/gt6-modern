// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.UniversalRecipeMatcher;
import org.gt6modern.core.recipe.rule.OtherCokeOvenRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

/** Platform boundary for the source-shaped Other775-815 CokeOven family. */
class OtherCokeOvenSerializationTest {
    @Test
    void everyDefinitionRoundTripsThroughTheReloadCodec() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var adapter = new ItemStackRecipeAdapter();
        var materialComponent = NamespacedId.parse("gt6modern:material_id");
        for (var recipe : OtherCokeOvenRuleDefinitions.all39()) {
            var id = ResourceLocation.parse(recipe.id().toString());
            var decoded = UniversalProcessingRecipeJson.decode(id,
                UniversalProcessingRecipeJson.encode(recipe, registries), registries);
            assertEquals(recipe.id(), decoded.id());
            assertEquals(recipe.recipeMapId(), decoded.recipeMapId(), recipe.id().toString());
            assertEquals(recipe.itemInputs(), decoded.itemInputs(), recipe.id().toString());
            assertEquals(recipe.outputChances(), decoded.outputChances(), recipe.id().toString());
            assertEquals(recipe.fluidInputs(), decoded.fluidInputs(), recipe.id().toString());
            assertEquals(recipe.fluidOutputs(), decoded.fluidOutputs(), recipe.id().toString());
            assertEquals(recipe.durationTicks(), decoded.durationTicks(), recipe.id().toString());
            assertEquals(recipe.energy(), decoded.energy(), recipe.id().toString());
            assertEquals(recipe.specialValue(), decoded.specialValue(), recipe.id().toString());
            assertEquals(recipe.flags(), decoded.flags(), recipe.id().toString());
            assertEquals(recipe.selector(), decoded.selector(), recipe.id().toString());
            assertEquals(recipe.itemOutputs().size(), decoded.itemOutputs().size(), recipe.id().toString());
            for (int slot = 0; slot < recipe.itemOutputs().size(); slot++) {
                var expected = recipe.itemOutputs().get(slot);
                var actual = decoded.itemOutputs().get(slot);
                assertEquals(expected.itemId(), actual.itemId(), recipe.id() + " slot " + slot);
                assertEquals(expected.itemCount(), actual.itemCount(), recipe.id() + " slot " + slot);
                assertEquals(expected.components().get(materialComponent),
                    actual.components().get(materialComponent), recipe.id() + " slot " + slot);
                var live = adapter.toMinecraftOutput(actual, registries);
                assertEquals(ResourceLocation.parse(expected.itemId().toString()),
                    BuiltInRegistries.ITEM.getKey(live.getItem()), recipe.id() + " slot " + slot);
                assertEquals(expected.itemCount(), live.getCount(), recipe.id() + " slot " + slot);
                assertEquals(expected.components().get(materialComponent),
                    "\"" + live.get(Gt6DataComponents.MATERIAL_ID.get()) + "\"",
                    recipe.id() + " slot " + slot);
            }
        }
    }

    @Test
    void everyDefinitionMatchesAnIndependentlyConstructedReachableItemStack() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var adapter = new ItemStackRecipeAdapter();
        for (var recipe : OtherCokeOvenRuleDefinitions.all39()) {
            ItemStack stack = actualInput(recipe);
            var input = adapter.toRecipeInput(stack, registries).orElseThrow();
            assertTrue(UniversalRecipeMatcher.match(recipe, List.of(input), List.of()).isPresent(),
                recipe.id().toString());
        }
    }

    private static ItemStack actualInput(UniversalProcessingRecipe recipe) {
        var ingredient = recipe.itemInputs().getFirst();
        int count = Math.toIntExact(ingredient.itemCount());
        return switch (ingredient.selector()) {
            case RecipeItemSelector.CatalogMaterial selector -> MaterialFormStacks.create(
                selector.materialId(), selector.formPath(), count);
            case RecipeItemSelector.Item selector -> {
                assertEquals("gt6modern:f04/other/coke_oven/source_0775", recipe.id().toString());
                assertEquals("minecraft:coal", selector.itemId().toString());
                yield new ItemStack(Items.COAL, count);
            }
            default -> throw new AssertionError("Non-reachable CokeOven selector " + ingredient.selector());
        };
    }
}
