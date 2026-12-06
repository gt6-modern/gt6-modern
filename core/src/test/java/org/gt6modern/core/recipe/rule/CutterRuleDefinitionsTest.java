// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CutterRuleDefinitions} (zero test references): the source
 * Handlers 633-652 cutter domain. Four fluids x twenty form rows; the line mapping and the
 * 640-643 energy tier are gameplay-relevant, so they are pinned. */
class CutterRuleDefinitionsTest {
    private static final int FIRST_LINE = 633;
    private static final int LAST_LINE = 652;

    @Test
    void producesEightyRulesWithUniqueRecipeIds() {
        List<AnvilRuleDefinitions.SourceRule> rules = CutterRuleDefinitions.all();
        assertEquals(80, rules.size());
        Set<Object> ids = new HashSet<>();
        for (AnvilRuleDefinitions.SourceRule rule : rules) {
            assertTrue(ids.add(rule.template().idPrefix()), "duplicate cutter recipe id");
        }
        assertEquals(80, ids.size());
    }

    @Test
    void everyRuleWiresSymbolConditionAndEnergyTier() {
        for (AnvilRuleDefinitions.SourceRule rule : CutterRuleDefinitions.all()) {
            assertTrue(rule.sourceLine() >= FIRST_LINE && rule.sourceLine() <= LAST_LINE,
                "line " + rule.sourceLine());
            assertEquals("RM.Cutter.add", rule.legacySymbol());
            assertEquals("tConditionM", rule.conditionSource());
            assertEquals(StarterEnergyTypes.KINETIC_ROTATION, rule.template().energy().energyType());
            long expected = rule.sourceLine() >= 640 && rule.sourceLine() <= 643 ? 96L : 32L;
            assertEquals(expected, rule.template().energy().unitsPerTick(),
                "energy tier for line " + rule.sourceLine());
        }
    }

    @Test
    void eachLineAppearsOncePerFluid() {
        Map<Integer, Integer> perLine = new HashMap<>();
        for (AnvilRuleDefinitions.SourceRule rule : CutterRuleDefinitions.all()) {
            perLine.merge(rule.sourceLine(), 1, Integer::sum);
        }
        assertEquals(20, perLine.size());
        for (int line = FIRST_LINE; line <= LAST_LINE; line++) {
            assertEquals(4, perLine.get(line), "line " + line + " must appear once per fluid");
        }
    }

    @Test
    void everyRuleHasPositiveDurationAndOneFluidInput() {
        for (AnvilRuleDefinitions.SourceRule rule : CutterRuleDefinitions.all()) {
            assertTrue(rule.template().durationTicks() > 0L, "duration for line " + rule.sourceLine());
            List<org.gt6modern.core.fluid.FluidVolume> fluids = rule.template().fluidInputsPerUnit();
            assertEquals(1, fluids.size(), "fluid inputs for line " + rule.sourceLine());
            assertTrue(fluids.get(0).amountMb() > 0L);
            assertFalse(rule.template().outputs().isEmpty(), "outputs for line " + rule.sourceLine());
        }
    }
}
