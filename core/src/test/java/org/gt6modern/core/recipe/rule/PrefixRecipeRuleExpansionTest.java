// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Expansion-branch coverage for {@link PrefixRecipeRule} that the existing two tests do not reach:
 * the condition and INVALID_MATERIAL gates, the chance fallback, fluid-cost scaling and the
 * pulverized-remainder output. */
class PrefixRecipeRuleExpansionTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    private static final RuleMaterialTarget SELF =
            new RuleMaterialTarget(COPPER, MaterialAmount.ONE_WHOLE);

    private static RuleMaterialProfile profile(int toolQuality, String... properties) {
        return new RuleMaterialProfile(COPPER, toolQuality, 0, 0, 1.0, Set.of(properties),
                SELF, SELF, SELF, SELF);
    }

    private static PrefixRecipeRule.FormAmount form(String path, long units, long count) {
        return new PrefixRecipeRule.FormAmount(path, units, count);
    }

    private static PrefixRecipeRule rule(List<PrefixRecipeRule.FormAmount> inputs,
            List<PrefixRecipeRule.FormAmount> outputs, List<Integer> chances,
            List<FluidVolume> fluidInputsPerUnit, boolean flatFluidCosts, boolean pulverizedRemains,
            long multiplier) {
        return new PrefixRecipeRule(RecipeId.gt6Modern("f08/test"), RecipeMapId.gt6Modern("anvil"),
                inputs, outputs, List.of(), List.of(), chances, fluidInputsPerUnit, List.of(),
                64, multiplier, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 64),
                flatFluidCosts, pulverizedRemains, PrefixRecipeRule.Transform.IDENTITY,
                material -> material.hasProperty("SMITHABLE"));
    }

    private static Optional<RecipeItemStack> resolve(MaterialId material, String form, long count) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\"");
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
                Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty()));
    }

    @Test
    void constructorRejectsNegativeMultiplierAndInvalidFormAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> rule(List.of(form("ingot", 1, 1)), List.of(), List.of(), List.of(), false, false, -1));
        assertThrows(IllegalArgumentException.class, () -> new PrefixRecipeRule.FormAmount(" ", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new PrefixRecipeRule.FormAmount("ingot", 1, -1));
    }

    @Test
    void conditionAndInvalidMaterialGateTheExpansion() {
        var rule = rule(List.of(form("ingot", 1, 1)), List.of(form("ingot_double", 2, 1)),
                List.of(), List.of(), false, false, 1);
        assertTrue(rule.expand(profile(1), PrefixRecipeRuleExpansionTest::resolve, RuleMaterialProfiles::require)
                .isEmpty(), "the SMITHABLE condition rejects a plain profile");
        assertTrue(rule.expand(profile(1, "SMITHABLE", "INVALID_MATERIAL"),
                PrefixRecipeRuleExpansionTest::resolve, RuleMaterialProfiles::require).isEmpty(),
                "INVALID_MATERIAL wins over a satisfied condition");
        assertTrue(rule.expand(profile(1, "SMITHABLE"), PrefixRecipeRuleExpansionTest::resolve,
                RuleMaterialProfiles::require).isPresent());
    }

    @Test
    void chanceListFallsBackToFullChanceForMissingOrNonPositiveEntries() {
        var recipe = rule(List.of(form("ingot", 1, 1)),
                List.of(form("plate", 1, 1), form("scrap", 1, 1)), List.of(0, 5000),
                List.of(), false, false, 1)
                .expand(profile(1, "SMITHABLE"), PrefixRecipeRuleExpansionTest::resolve,
                        RuleMaterialProfiles::require).orElseThrow();
        assertEquals(List.of(10000, 5000), recipe.outputChances());

        var missingEntry = rule(List.of(form("ingot", 1, 1)),
                List.of(form("plate", 1, 1), form("scrap", 1, 1)), List.of(5000),
                List.of(), false, false, 1)
                .expand(profile(1, "SMITHABLE"), PrefixRecipeRuleExpansionTest::resolve,
                        RuleMaterialProfiles::require).orElseThrow();
        assertEquals(List.of(5000, 10000), missingEntry.outputChances(),
                "an output without a declared chance entry gets the full chance");
    }

    @Test
    void fluidCostsScaleWithToolQualityUnlessFlat() {
        var fluid = List.of(new FluidVolume(FluidId.gt6Modern("lubricant"), 100));
        var scaled = rule(List.of(form("ingot", 1, 1)), List.of(form("plate", 1, 1)), List.of(),
                fluid, false, false, 1)
                .expand(profile(3, "SMITHABLE"), PrefixRecipeRuleExpansionTest::resolve,
                        RuleMaterialProfiles::require).orElseThrow();
        assertEquals(400L, scaled.fluidInputs().get(0).amountMb(), "(1 + toolQuality) * 100");
        var flat = rule(List.of(form("ingot", 1, 1)), List.of(form("plate", 1, 1)), List.of(),
                fluid, true, false, 1)
                .expand(profile(3, "SMITHABLE"), PrefixRecipeRuleExpansionTest::resolve,
                        RuleMaterialProfiles::require).orElseThrow();
        assertEquals(100L, flat.fluidInputs().get(0).amountMb());
    }

    @Test
    void pulverizedRemainderAddsTheResidualDustOutput() {
        var recipe = rule(List.of(form("ingot", MaterialAmount.UNITS_PER_WHOLE, 1)),
                List.of(form("dust", 1, 1)), List.of(), List.of(), false, true, 1)
                .expand(profile(1, "SMITHABLE"), PrefixRecipeRuleExpansionTest::resolve,
                        RuleMaterialProfiles::require).orElseThrow();
        assertEquals(2, recipe.itemOutputs().size(), "explicit output plus residual dust");
        assertEquals(2, recipe.outputChances().size());
        assertEquals(NamespacedId.parse("gt6modern:form_dust_div72"),
                recipe.itemOutputs().get(1).itemId(), "a sub-whole remainder resolves through dust_div72");
        assertEquals(64L, recipe.itemOutputs().get(1).itemCount(),
                "the residual is one whole minus the consumed dust amount, expressed in dust_div72 units");
    }
}
