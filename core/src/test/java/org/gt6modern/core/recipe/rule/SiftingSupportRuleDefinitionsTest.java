// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link SiftingSupportRuleDefinitions} (zero test references): the single
 * explicitly approved F02 Sifting rule (Handlers62 only, not the neighbouring Crusher domain). */
class SiftingSupportRuleDefinitionsTest {
    private static AnvilRuleDefinitions.SourceRule rule() {
        List<AnvilRuleDefinitions.SourceRule> rules = SiftingSupportRuleDefinitions.all();
        assertEquals(1, rules.size(), "only one approved Sifting rule");
        return rules.get(0);
    }

    @Test
    void exactlyOneApprovedRuleAtHandlers62() {
        AnvilRuleDefinitions.SourceRule rule = rule();
        assertEquals(62, rule.sourceLine());
        assertEquals("RM.Sifting.add", rule.legacySymbol());
        assertEquals("ANTIMATTER.NOT", rule.conditionSource());
    }

    @Test
    void templateIdentityAndMapAreSiftingNotCrusher() {
        PrefixRecipeRule template = rule().template();
        assertEquals(RecipeId.gt6Modern("forming/handlers_62"), template.idPrefix());
        assertEquals(RecipeMapId.gt6Modern("sifting"), template.map());
        assertFalse(template.map().value().path().contains("crusher"),
                "the explicitly approved support must not spill into the Crusher domain");
    }

    @Test
    void formAmountsAndEmptyCarriers() {
        PrefixRecipeRule template = rule().template();
        assertEquals(1, template.inputs().size());
        assertEquals("pebbles", template.inputs().get(0).formPath());
        assertEquals(1L, template.inputs().get(0).count());
        assertEquals(1, template.outputs().size());
        assertEquals("dust", template.outputs().get(0).formPath());
        assertEquals(3L, template.outputs().get(0).count());
        assertTrue(template.additionalInputs().isEmpty());
        assertTrue(template.additionalOutputs().isEmpty());
        assertTrue(template.chances().isEmpty());
        assertTrue(template.fluidInputsPerUnit().isEmpty());
        assertTrue(template.fluidOutputsPerUnit().isEmpty());
    }

    @Test
    void timingEnergyAndFlagsArePinned() {
        PrefixRecipeRule template = rule().template();
        assertEquals(0L, template.durationTicks());
        assertEquals(512L, template.multiplier());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, template.energy().energyType());
        assertEquals(16L, template.energy().unitsPerTick());
        assertFalse(template.flatFluidCosts());
        assertFalse(template.pulverizedRemains());
        assertEquals(PrefixRecipeRule.Transform.IDENTITY, template.transform());
    }
    private static RuleMaterialProfile profile(Set<String> properties) {
        MaterialId id = MaterialId.gt6Modern("test_material");
        RuleMaterialTarget self = new RuleMaterialTarget(id, new MaterialAmount(1));
        return new RuleMaterialProfile(id, 0, 0L, 0L, 1.0, properties, self, self, self, self, self);
    }

    @Test
    void antimatterExclusionIsExecutableNotJustProse() {
        Predicate<RuleMaterialProfile> condition = rule().template().condition();
        assertTrue(condition.test(profile(Set.of("STONE"))), "an ordinary material is sifted");
        assertFalse(condition.test(profile(Set.of("ANTIMATTER"))), "antimatter is excluded");
        assertFalse(condition.test(profile(Set.of("ANTIMATTER", "STONE"))),
                "a material carrying ANTIMATTER is excluded regardless of other properties");
    }
}
