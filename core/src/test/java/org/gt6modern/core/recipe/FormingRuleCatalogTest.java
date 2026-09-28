// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FormingRuleCatalogTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final NamespacedId MATERIAL = NamespacedId.parse("gt6modern:material_id");

    @Test
    void rollingAllocatesOneCopperIngotAndEmitsOneCopperPlate() {
        var index = index(profile(Set.of("SMITHABLE", "FURNACE", "SOFT"), 0));
        var match = index.find(StarterRecipeMaps.ROLLING_MILL,
            List.of(stack("ingot", "copper", 2)), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow();
        assertEquals(1, match.itemAllocations().size());
        assertEquals(1, match.itemAllocations().getFirst().consumedCount());
        assertEquals(0, match.itemAllocations().getFirst().slotIndex());
        assertEquals(16, match.recipe().durationTicks());
        assertTrue(match.recipe().flags().noNBTChecks(),
            "Recipe942-945 marks plain legacy prefix inputs as no-NBT-checks; modern material components remain required");
        RecipeItemStack result = match.recipe().itemOutputs().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:form_plate"), result.itemId());
        assertEquals(1, result.itemCount());
        assertEquals("\"gt6modern:copper\"", result.componentPatch().added().get(MATERIAL));
    }

    @Test
    void sameItemWithTinComponentCannotSpendCopperRecipeInput() {
        var index = index(profile(Set.of("SMITHABLE", "FURNACE"), 0));
        assertTrue(index.find(StarterRecipeMaps.ROLLING_MILL,
            List.of(stack("ingot", "tin", 1)), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.ROLLING_MILL,
            List.of(stack("ingot", "copper", 1)), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 15).isEmpty());
    }

    @Test
    void hardRollingRoundsFractionalUnitCostsUpAndHonoursToolQuality() {
        // Handlers L262: nugget=U/9, multiplier256, quality2 => ceil(768/9)=86.
        var match = index(profile(Set.of("SMITHABLE"), 2)).find(
            StarterRecipeMaps.ROLLING_MILL, List.of(stack("nugget", "copper", 1)),
            List.of(), StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow();
        assertEquals(86, match.recipe().durationTicks());
        assertEquals(NamespacedId.parse("gt6modern:form_plate_tiny"),
            match.recipe().itemOutputs().getFirst().itemId());
    }

    @Test
    void coatedAndNonSmithableProfilesNeverObtainRollingRecipes() {
        for (Set<String> properties : List.of(Set.of("FURNACE"),
            Set.of("SMITHABLE", "FURNACE", "COATED"),
            Set.of("SMITHABLE", "FURNACE", "ANTIMATTER"))) {
            assertTrue(index(profile(properties, 0)).find(StarterRecipeMaps.ROLLING_MILL,
                List.of(stack("ingot", "copper", 1)), List.of(),
                StarterEnergyTypes.KINETIC_ROTATION, 16).isEmpty());
        }
    }

    /**
     * P1 (2026-09-27 review): the canonicalization is a retained-heap fix, but no gate can see
     * it — {@code core/build.gradle:71} and {@code neoforge/build.gradle:352} run every test
     * worker with {@code -Xmx3g}, so both the pre-PR 763 MiB snapshot and the canonicalized one
     * pass. This enforces the structural-sharing contract itself — one instance per equal value —
     * which is deterministic and independent of any heap limit.
     */
    @Test
    void canonicalizedSnapshotSharesOneInstancePerEqualValue() {
        List<UniversalProcessingRecipe> recipes = FormingRuleCatalog.all();
        assertTrue(recipes.size() > 1000, "material-expanded forming snapshot: " + recipes.size());

        assertSharedInstances("recipe ids", recipes.stream().map(UniversalProcessingRecipe::id));
        assertSharedInstances("recipe id values", recipes.stream().map(recipe -> recipe.id().value()));
        assertSharedInstances("recipe map ids", recipes.stream().map(UniversalProcessingRecipe::recipeMapId));
        assertSharedInstances("energies", recipes.stream().map(UniversalProcessingRecipe::energy));
        assertSharedInstances("flags", recipes.stream().map(UniversalProcessingRecipe::flags));
        assertSharedInstances("item inputs", recipes.stream().flatMap(recipe -> recipe.itemInputs().stream()));
        assertSharedInstances("item input selectors", recipes.stream()
            .flatMap(recipe -> recipe.itemInputs().stream()).map(RecipeIngredient::selector));
        assertSharedInstances("item outputs", recipes.stream().flatMap(recipe -> recipe.itemOutputs().stream()));
        assertSharedInstances("item output patches", recipes.stream()
            .flatMap(recipe -> recipe.itemOutputs().stream()).map(RecipeItemStack::componentPatch));
        // No fluid inputs/outputs in the forming snapshot today; the empty-stream guard below
        // would trip on them, so they are asserted once the catalog produces any.
        assertSharedInstances("non-empty item input lists", recipes.stream()
            .map(UniversalProcessingRecipe::itemInputs).filter(list -> !list.isEmpty()));
        assertSharedInstances("non-empty item output lists", recipes.stream()
            .map(UniversalProcessingRecipe::itemOutputs).filter(list -> !list.isEmpty()));
        assertSharedInstances("non-empty chance lists", recipes.stream()
            .map(UniversalProcessingRecipe::outputChances).filter(list -> !list.isEmpty()));
    }

    /**
     * Identity is asserted only on the value objects the canonicalizer retains. The nested
     * collections of {@code RecipeItemStack}, {@code RecipeComponentPatch} and
     * {@code RecipeItemSelector.Item/Tag} are re-normalised inside their compact constructors
     * ({@code unmodifiableMap(new TreeMap<>(...))}, {@code Map.copyOf}), so every construction
     * legitimately yields a fresh instance and identity there is not part of the contract. They
     * must however stay stable per retained instance, i.e. no defensive copy per accessor call.
     */
    @Test
    void nestedCollectionsStayStablePerRetainedInstance() {
        List<RecipeItemStack> outputs = FormingRuleCatalog.all().stream()
            .flatMap(recipe -> recipe.itemOutputs().stream())
            .limit(200)
            .toList();
        assertTrue(!outputs.isEmpty(), "no output stacks to check");
        for (RecipeItemStack stack : outputs) {
            assertSame(stack.components(), stack.components(), "components() must not copy per call");
            assertSame(stack.tags(), stack.tags(), "tags() must not copy per call");
            assertSame(stack.componentPatch().added(), stack.componentPatch().added(),
                "patch added() must not copy per call");
            assertSame(stack.componentPatch().removed(), stack.componentPatch().removed(),
                "patch removed() must not copy per call");
        }
    }

    /** Every equal value must be the same instance; identity and equality cardinalities must match. */
    private static <T> void assertSharedInstances(String label, java.util.stream.Stream<T> values) {
        Set<T> byIdentity = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        Set<T> byEquality = new java.util.HashSet<>();
        values.forEach(value -> {
            if (value != null) {
                byIdentity.add(value);
                byEquality.add(value);
            }
        });
        assertTrue(!byEquality.isEmpty(), label + ": no values to check");
        assertEquals(byEquality.size(), byIdentity.size(),
            label + ": equal values must be one shared canonical instance (distinct instances "
                + byIdentity.size() + " vs distinct values " + byEquality.size() + ")");
    }

    private static UniversalRecipeIndex index(RuleMaterialProfile profile) {
        return new UniversalRecipeIndex(FormingRuleCatalog.rollingMill(
            CompleteContentCatalog.loadDefault(), List.of(profile)));
    }

    private static RuleMaterialProfile profile(Set<String> properties, int quality) {
        RuleMaterialTarget self = new RuleMaterialTarget(COPPER, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(COPPER, quality, 1357, 2835, 8.96,
            properties, self, self, self, self);
    }

    private static RecipeItemStack stack(String form, String material, long count) {
        Map<NamespacedId, String> components = Map.of(MATERIAL, "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
