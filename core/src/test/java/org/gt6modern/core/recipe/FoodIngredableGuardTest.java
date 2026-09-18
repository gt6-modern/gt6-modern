// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodIngredableGuardTest {
    private static final NamespacedId NON_INGREDABLE =
        NamespacedId.parse("gt6modern:recipe/non_ingredable");

    @Test
    void containerBackedRawMeatAndFishDoNotReceiveIngredableOnlyRecipes() {
        var meat = item("example:contained_meat", "listAllmeatraw");
        var fish = item("example:contained_fish", "listAllfishraw");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(meat, fish)));
        assertNoRecipe(index, StarterRecipeMaps.FERMENTER, meat);
        assertNoRecipe(index, StarterRecipeMaps.MORTAR, meat);
        assertNoRecipe(index, StarterRecipeMaps.MORTAR, fish);
        assertNoRecipe(index, StarterRecipeMaps.SQUEEZER, fish);
        assertNoRecipe(index, StarterRecipeMaps.JUICER, fish);
    }

    @Test
    void containerBackedTarAndBeeDropsDoNotReceiveIngredableOnlyRecipes() {
        var tar = item("example:contained_tar", "itemTar");
        var honeydew = item("example:contained_honeydew", "dropHoneydew");
        var royalJelly = item("example:contained_royal_jelly", "dropRoyalJelly");
        var guarded = FoodItemRuleCatalog.expandWithSources(List.of(tar, honeydew, royalJelly));
        assertTrue(guarded.sources().values().stream().noneMatch(source ->
            Set.of("529", "530", "541", "542", "546", "547", "548")
                .contains(source.legacyLines())));

        var eligible = FoodItemRuleCatalog.expandWithSources(List.of(
            item("example:plain_tar", "itemTar", false),
            item("example:plain_honeydew", "dropHoneydew", false),
            item("example:plain_royal_jelly", "dropRoyalJelly", false)));
        for (String line : Set.of("529", "530", "541", "542", "546", "547", "548")) {
            assertTrue(eligible.sources().values().stream()
                .anyMatch(source -> source.legacyLines().equals(line)),
                () -> "Eligible listener source was not expanded: Food" + line);
        }
    }

    @Test
    void preparationOnlyMarkerDoesNotGloballyDiscardUnguardedListeners() {
        // Food523-524 do not call ST.ingredable. The transient eligibility
        // marker must therefore remain branch-local rather than filtering the
        // source registration or becoming an exact ingredient component.
        var propolis = item("example:contained_propolis", "listAllpropolis");
        var expansion = FoodItemRuleCatalog.expandWithSources(List.of(propolis));
        assertTrue(expansion.sources().values().stream()
            .anyMatch(source -> source.legacyLines().equals("523")));
        assertTrue(expansion.sources().values().stream()
            .anyMatch(source -> source.legacyLines().equals("524")));
    }

    private static void assertNoRecipe(UniversalRecipeIndex index, RecipeMapId map, RecipeItemStack input) {
        assertTrue(index.find(map, List.of(input), List.of(),
            org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
        assertTrue(index.find(map, List.of(input), List.of(),
            org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(index.find(map, List.of(input), List.of(),
            org.gt6modern.core.energy.StarterEnergyTypes.HEAT, 16).isEmpty());
    }

    private static RecipeItemStack item(String id, String sourceName) {
        return item(id, sourceName, true);
    }

    private static RecipeItemStack item(String id, String sourceName, boolean nonIngredable) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            nonIngredable
                ? Set.of(FoodCropRuleCatalog.tag(sourceName), NON_INGREDABLE)
                : Set.of(FoodCropRuleCatalog.tag(sourceName)),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
