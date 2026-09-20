// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.junit.jupiter.api.Test;

class OreDictionaryLensDomainTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final List<String> WHITE_LENS_MATERIALS =
        List.of("zirconium", "glass", "dilithium");
    private static final List<Integer> SOURCE_LINES = List.of(75, 76, 77, 78);
    private static final List<String> CATALYST_IDS = List.of(
        "minecraft:stone",
        "gt6modern:standalone_multi_item_random_tools_6000",
        "gt6modern:standalone_multi_item_random_tools_6001",
        "gt6modern:standalone_multi_item_random_tools_6002");
    private static final List<String> OUTPUT_IDS = List.of(
        "minecraft:chiseled_stone_bricks",
        "minecraft:chiseled_stone_bricks",
        "gt6modern:basalt_bricks",
        "gt6modern:basalt_bricks");
    private static final List<Long> DURATIONS = List.of(64L, 128L, 128L, 128L);

    @Test
    void fixedWhiteLensSourcesPublishAllTwelveLaserEngraverRecipes() {
        var adapter = new ItemStackRecipeAdapter();
        var recipes = OreDictionaryProcessingDomain.prepare(REGISTRIES);

        for (String material : WHITE_LENS_MATERIALS) {
            RecipeItemStack lens = adapter.toRecipeInput(MaterialFormStacks.create(
                MaterialId.gt6Modern(material), "lens", 1), REGISTRIES).orElseThrow();
            List<UniversalProcessingRecipe> materialRecipes = recipes.stream()
                .filter(recipe -> recipe.id().value().path().startsWith("oredict/lens_fur/"))
                .filter(recipe -> recipe.itemInputs().size() == 2)
                .filter(recipe -> recipe.itemInputs().get(1).selector().matches(lens))
                .sorted(java.util.Comparator.comparingInt(OreDictionaryLensDomainTest::sourceLine))
                .toList();

            assertEquals(SOURCE_LINES, materialRecipes.stream()
                .map(OreDictionaryLensDomainTest::sourceLine).toList(), material);
            for (int index = 0; index < SOURCE_LINES.size(); index++) {
                UniversalProcessingRecipe recipe = materialRecipes.get(index);
                assertEquals(RecipeMapId.gt6Modern("laser_engraver"), recipe.recipeMapId(), material);
                assertEquals(16, recipe.energy().unitsPerTick(), material);
                assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType(), material);
                assertEquals(DURATIONS.get(index).longValue(), recipe.durationTicks(), material);
                assertEquals(index == 0 ? 1 : 0,
                    recipe.itemInputs().getFirst().itemCount(), material);
                assertEquals(0, recipe.itemInputs().get(1).itemCount(), material);
                assertEquals(NamespacedId.parse(CATALYST_IDS.get(index)),
                    itemSelector(recipe).itemId(), material);
                assertEquals(1, recipe.itemOutputs().size(), material);
                assertEquals(1, recipe.itemOutputs().getFirst().itemCount(), material);
                assertEquals(NamespacedId.parse(OUTPUT_IDS.get(index)),
                    recipe.itemOutputs().getFirst().itemId(), material);
                assertTrue(recipe.fluidInputs().isEmpty(), material);
                assertTrue(recipe.fluidOutputs().isEmpty(), material);
            }
        }

        long fixedLensRecipeCount = recipes.stream()
            .filter(recipe -> recipe.id().value().path().startsWith("oredict/lens_fur/"))
            .filter(recipe -> SOURCE_LINES.contains(sourceLine(recipe)))
            .count();
        assertEquals(12, fixedLensRecipeCount);
    }

    private static RecipeItemSelector.Item itemSelector(UniversalProcessingRecipe recipe) {
        return (RecipeItemSelector.Item) recipe.itemInputs().getFirst().selector();
    }

    private static int sourceLine(UniversalProcessingRecipe recipe) {
        return Integer.parseInt(recipe.id().value().path().split("/")[2]);
    }
}
