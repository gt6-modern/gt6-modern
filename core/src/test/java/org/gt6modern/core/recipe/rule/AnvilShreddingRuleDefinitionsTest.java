// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link AnvilShreddingRuleDefinitions} (zero test references): the 16
 * pinned shredding branches (Handlers:157-172), their conditions, pulverizing template shape and
 * output arity. */
class AnvilShreddingRuleDefinitionsTest {
    private static final Map<Integer, Integer> EXPECTED_OUTPUTS = Map.ofEntries(
        Map.entry(157, 1), Map.entry(158, 2), Map.entry(159, 2), Map.entry(160, 2),
        Map.entry(161, 1), Map.entry(162, 1), Map.entry(163, 1), Map.entry(164, 1),
        Map.entry(165, 1), Map.entry(166, 2), Map.entry(167, 2), Map.entry(168, 2),
        Map.entry(169, 2), Map.entry(170, 1), Map.entry(171, 1), Map.entry(172, 1));

    @Test
    void hasTheSixteenUniqueShreddingBranches() {
        List<AnvilRuleDefinitions.SourceRule> rules = AnvilShreddingRuleDefinitions.all();
        assertEquals(16, rules.size());
        Set<Integer> lines = new TreeSet<>();
        Set<String> ids = new HashSet<>();
        for (var rule : rules) {
            assertTrue(lines.add(rule.sourceLine()), "duplicate source line " + rule.sourceLine());
            assertTrue(ids.add(rule.template().idPrefix().toString()),
                "duplicate recipe id for line " + rule.sourceLine());
        }
        Set<Integer> expected = new TreeSet<>();
        for (int line = 157; line <= 172; line++) expected.add(line);
        assertEquals(expected, lines);
    }

    @Test
    void everyShreddingRuleUsesTheAnvilMap() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            assertEquals("RM.Anvil.add", rule.legacySymbol(), "line " + rule.sourceLine());
        }
    }

    @Test
    void conditionsFollowTheMortarBranches() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            int line = rule.sourceLine();
            String expected = line == 157 ? "ANTIMATTER.NOT"
                : line == 166 ? "new And(ANTIMATTER.NOT, MORTAR, selfcrush())"
                : "new And(ANTIMATTER.NOT, MORTAR)";
            assertEquals(expected, rule.conditionSource(), "line " + line);
        }
    }

    @Test
    void sourceEntryKeysCarryLineAndSymbolProvenance() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            String key = rule.sourceEntryKey();
            assertTrue(key.startsWith("source/"), key);
            assertTrue(key.contains("#L" + rule.sourceLine() + "#"), key);
            assertTrue(key.contains("#RM.Anvil.add@"), key);
        }
    }

    @Test
    void templatesArePulverizingWithOneKineticUnitSlot() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            var template = rule.template();
            String where = "line " + rule.sourceLine();
            assertEquals(0L, template.durationTicks(), where);
            assertEquals(16L, template.multiplier(), where);
            assertEquals(PrefixRecipeRule.Transform.PULVERIZING, template.transform(), where);
            assertFalse(template.flatFluidCosts(), where);
            assertFalse(template.pulverizedRemains(), where);
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, template.energy().energyType(), where);
            assertEquals(16L, template.energy().unitsPerTick(), where);
            assertEquals(1, template.additionalInputs().size(),
                "shredding rules open one empty slot at " + where);
            assertFalse(template.inputs().isEmpty(), where);
            assertFalse(template.outputs().isEmpty(), where);
            assertTrue(template.chances().isEmpty(),
                "shredding carries no explicit chance overrides at " + where);
        }
    }

    @Test
    void outputArityMatchesTheSourceBranches() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            Integer expected = EXPECTED_OUTPUTS.get(rule.sourceLine());
            assertTrue(expected != null, "unexpected line " + rule.sourceLine());
            assertEquals(expected.intValue(), rule.template().outputs().size(),
                "line " + rule.sourceLine());
        }
    }
}
