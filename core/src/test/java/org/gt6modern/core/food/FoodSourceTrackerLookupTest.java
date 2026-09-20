// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodSourceTrackerLookupTest {
    @Test
    void redAppleUsesItsSourceDefinitionAndUnknownItemHasNoOverlay() {
        var apple = stack("minecraft:apple", "cropAppleRed", "cropApple");
        assertEquals(Optional.of(new FoodTrackerState.Values(0, 0, 0, 8, 0, 0)),
            FoodSourceTrackerLookup.find(apple));
        assertTrue(FoodSourceTrackerLookup.find(stack("minecraft:bread")).isEmpty());
    }

    @Test
    void foodLoaderTrackerRulesPreserveEveryFoodsGtPutValue() {
        assertValues("foodCheese", 0, 0, 8, 0, 8, 0);
        assertValues("foodSilkentofu", 0, 0, 4, 4, 0, 0);
        assertValues("dustTofu", 0, 0, 4, 4, 0, 0);
        assertValues("foodFirmtofu", 0, 0, 4, 4, 0, 0);
        assertValues("ingotTofu", 0, 0, 4, 4, 0, 0);
        assertValues("foodCaramel", 0, 0, 0, 24, 0, 0);
        assertValues("foodTaffy", 0, 0, 0, 16, 8, 0);
        assertValues("foodScrapmeat", 0, 0, 4, 0, 12, 0);
        assertValues("listAllfishcooked", 0, 0, 0, 0, 12, 0);
        assertValues("listAllribraw", 0, 0, 0, 0, 24, 0);
        assertValues("listAllribcooked", 0, 0, 0, 0, 24, 0);
        assertValues("listAllbeefraw", 0, 0, 0, 0, 16, 0);
        assertValues("listAllbeefcooked", 0, 0, 0, 0, 16, 0);
        assertValues("listAllchickenraw", 0, 0, 0, 0, 12, 0);
        assertValues("listAllchickencooked", 0, 0, 0, 0, 12, 0);
        assertValues("listAllmuttonraw", 0, 0, 0, 0, 16, 0);
        assertValues("listAllmuttoncooked", 0, 0, 0, 0, 16, 0);
        assertValues("listAllporkraw", 0, 0, 0, 0, 16, 0);
        assertValues("listAllporkcooked", 0, 0, 0, 0, 16, 0);
        assertValues("listAllrabbitraw", 0, 0, 0, 0, 12, 0);
        assertValues("listAllrabbitcooked", 0, 0, 0, 0, 12, 0);
        assertValues("listAllturkeyraw", 0, 0, 0, 0, 20, 0);
        assertValues("listAllturkeycooked", 0, 0, 0, 0, 20, 0);
        assertValues("listAllcrabyraw", 0, 0, 0, 0, 12, 0);
        assertValues("listAllcrabcooked", 0, 0, 0, 0, 12, 0);
        assertValues("listAllratraw", 0, 0, 0, 0, 12, 0);
        assertValues("listAllratcooked", 0, 0, 0, 0, 12, 0);
        assertValues("listAllturtleraw", 0, 0, 0, 0, 16, 0);
        assertValues("listAllturtlecooked", 0, 0, 0, 0, 16, 0);
        assertValues("listAllostrichraw", 0, 0, 0, 0, 16, 0);
        assertValues("listAllostrichcooked", 0, 0, 0, 0, 16, 0);
        assertValues("listAllvenisonraw", 0, 0, 0, 0, 16, 0);
        assertValues("listAllvenisoncooked", 0, 0, 0, 0, 16, 0);
        assertValues("listAlltitanraw", 8, 0, 0, 0, 16, 0);
        assertValues("listAlltitancooked", 8, 0, 0, 0, 16, 0);
        assertValues("listAllhamraw", 0, 0, 0, 0, 24, 0);
        assertValues("listAllhamcooked", 0, 0, 0, 0, 24, 0);
        assertValues("listAllhorseraw", 0, 0, 0, 0, 12, 0);
        assertValues("listAllhorsecooked", 0, 0, 0, 0, 12, 0);
        assertValues("listAlldograw", 0, 0, 0, 0, 12, 0);
        assertValues("listAlldogcooked", 0, 0, 0, 0, 12, 0);
        assertValues("foodBaconraw", 0, 0, 0, 0, 6, 0);
        assertValues("foodBaconcooked", 0, 0, 0, 0, 6, 0);
        assertValues("listAllhydraraw", 0, 0, 20, 0, 40, 0);
        assertValues("listAllhydracooked", 0, 0, 20, 0, 40, 0);
    }

    @Test
    void cornRulesAndSourceOrderPreservePutIfAbsentSemantics() {
        assertValues("cropCorn", 0, 0, 0, 4, 0, 0);
        assertValues("cropDevilishMaize", 0, 0, 0, 4, 0, 0);
        assertEquals(Optional.of(new FoodTrackerState.Values(0, 0, 0, 8, 0, 0)),
            FoodSourceTrackerLookup.find(stack("example:overlap", "cropAppleRed", "listAllbeefraw")));
    }

    @Test
    void foodMeatSubstitutesAndGtOwnedRegistrationsAreExcluded() {
        assertTrue(FoodSourceTrackerLookup.find(
            stack("example:substitute", "listAllbeefraw", "listAllmeatsubstitute")).isEmpty());
        assertTrue(FoodSourceTrackerLookup.find(
            stack("gt6modern:owned_food", "listAllbeefraw")).isEmpty());
    }

    private static void assertValues(String name, int alcohol, int caffeine, int dehydration,
            int sugar, int fat, int radiation) {
        assertEquals(Optional.of(new FoodTrackerState.Values(
            alcohol, caffeine, dehydration, sugar, fat, radiation)),
            FoodSourceTrackerLookup.find(stack("example:" + name.toLowerCase(java.util.Locale.ROOT), name)), name);
    }

    private static RecipeItemStack stack(String id, String... names) {
        var tags = java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag)
            .collect(java.util.stream.Collectors.toSet());
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.copyOf(tags), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
