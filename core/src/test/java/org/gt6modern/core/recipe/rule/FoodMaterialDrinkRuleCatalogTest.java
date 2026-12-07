// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodMaterialDrinkRuleCatalog} (zero test references): the Food
 * L746-777 material/form drink, chili-chip and oil/vinegar mixer rows. */
class FoodMaterialDrinkRuleCatalogTest {
    private static UniversalProcessingRecipe at(String marker) {
        return FoodMaterialDrinkRuleCatalog.all().stream()
                .filter(recipe -> recipe.id().value().path().contains(marker))
                .findFirst().orElseThrow(() -> new AssertionError("missing row " + marker));
    }

    @Test
    void everyRowIsAMixerRowWithFullChanceBasis() {
        List<UniversalProcessingRecipe> recipes = FoodMaterialDrinkRuleCatalog.all();
        assertFalse(recipes.isEmpty());
        for (UniversalProcessingRecipe recipe : recipes) {
            assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId());
            assertEquals("mixer/f05_food_l", recipe.id().value().path().substring(0, 16));
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertEquals(recipe.itemOutputs().size(), recipe.outputChances().size());
            for (int chance : recipe.outputChances()) assertEquals(10000, chance);
            assertTrue(recipe.durationTicks() > 0, recipe.id().value().path());
            assertTrue(!recipe.itemInputs().isEmpty() || !recipe.fluidInputs().isEmpty(),
                    "no input: " + recipe.id().value().path());
            assertTrue(!recipe.itemOutputs().isEmpty() || !recipe.fluidOutputs().isEmpty(),
                    "no output: " + recipe.id().value().path());
        }
    }

    @Test
    void chiliChipsRowCombinesChiliWithTheChipItem() {
        UniversalProcessingRecipe chips = at("f05_food_l771");
        assertEquals(2, chips.itemInputs().size());
        var chiliDust = FoodMaterialItems.resolve(MaterialId.gt6Modern("chili"), "dust", 1).orElseThrow();
        assertEquals(FoodMaterialItems.selector(chiliDust), chips.itemInputs().get(0).selector(), "chili payment");
        assertEquals(new RecipeItemSelector.Item(NamespacedId.parse(
                "gt6modern:standalone_multi_item_food_9010"), Map.of()),
                chips.itemInputs().get(1).selector(), "chip item");
        assertEquals(1L, chips.itemInputs().get(1).itemCount());
        assertEquals(1, chips.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_9020"),
                chips.itemOutputs().get(0).itemId());
        assertTrue(chips.fluidInputs().isEmpty());
        assertTrue(chips.fluidOutputs().isEmpty());
        assertEquals(16L, chips.durationTicks());
    }

    @Test
    void idsAreUniqueAndSourcesCoverEveryRecipe() {
        Set<RecipeId> ids = new HashSet<>();
        for (UniversalProcessingRecipe recipe : FoodMaterialDrinkRuleCatalog.all()) {
            assertTrue(ids.add(recipe.id()), "duplicate id " + recipe.id().value().path());
        }
        assertEquals(ids, FoodMaterialDrinkRuleCatalog.sources().keySet());
        assertThrows(UnsupportedOperationException.class,
                () -> FoodMaterialDrinkRuleCatalog.all().clear());
    }

    private static final int EXPECTED_ROWS = 135;
    private static final String EXPECTED_DIGEST =
        "b02386e129da17bdb641d7b4c0c11e3ac1d4ffe333b1a43b09c6834bd447fa67";

    @Test
    void everyRowMatchesTheLockedCanonicalDigest() throws Exception {
        var recipes = FoodMaterialDrinkRuleCatalog.all();
        String canonical = recipes.stream().map(FoodMaterialDrinkRuleCatalogTest::canonical).sorted()
            .collect(java.util.stream.Collectors.joining("\n"));
        byte[] d = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : d) hex.append(String.format("%02x", b));
        assertEquals(EXPECTED_ROWS, recipes.size(), "row count");
        assertEquals(EXPECTED_DIGEST, hex.toString(),
            "every map, duration, energy, input, output, amount and chance is locked by this digest");
    }

    /** id|map|duration|energyType:units|inputs|outputs|fluidIn|fluidOut|chances, sorted with C collation. */
    private static String canonical(UniversalProcessingRecipe r) {
        return r.id().value().path() + "|" + r.recipeMapId().value().path() + "|" + r.durationTicks()
            + "|" + r.energy().energyType().value().path() + ":" + r.energy().unitsPerTick() + "|"
            + parts(r.itemInputs().stream().map(i -> i.selector() + "x" + i.itemCount()).toList()) + "|"
            + parts(r.itemOutputs().stream().map(o -> o.itemId() + "x" + o.itemCount()).toList()) + "|"
            + parts(r.fluidInputs().stream().map(f -> f.fluidId().value().path() + ":" + f.amountMb()).toList()) + "|"
            + parts(r.fluidOutputs().stream().map(f -> f.fluidId().value().path() + ":" + f.amountMb()).toList()) + "|"
            + r.outputChances();
    }

    private static String parts(List<String> values) {
        return values.isEmpty() ? "-" : String.join(",", values);
    }
}
