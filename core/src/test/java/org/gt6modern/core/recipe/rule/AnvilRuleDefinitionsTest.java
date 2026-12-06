// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link AnvilRuleDefinitions} (zero test references): the 34 non-shredding
 * anvil source branches, their map split, shared template shape and provenance keys. */
class AnvilRuleDefinitionsTest {
    private static final Set<Integer> EXPECTED_LINES = expectedLines();

    private static Set<Integer> expectedLines() {
        Set<Integer> lines = new TreeSet<>();
        for (int line = 175; line <= 188; line++) lines.add(line);
        for (int line = 191; line <= 205; line++) lines.add(line);
        lines.add(208);
        lines.add(209);
        lines.add(210);
        lines.add(213);
        lines.add(214);
        return lines;
    }

    @Test
    void hasTheThirtyFourUniqueSourceBranches() {
        List<AnvilRuleDefinitions.SourceRule> rules = AnvilRuleDefinitions.all();
        assertEquals(34, rules.size());
        Set<Integer> lines = new TreeSet<>();
        Set<String> ids = new HashSet<>();
        for (var rule : rules) {
            assertTrue(lines.add(rule.sourceLine()), "duplicate source line " + rule.sourceLine());
            assertTrue(ids.add(rule.template().idPrefix().toString()),
                "duplicate recipe id for line " + rule.sourceLine());
        }
        assertEquals(EXPECTED_LINES, lines);
    }

    @Test
    void linesSplitAcrossTheThreeAnvilMaps() {
        for (var rule : AnvilRuleDefinitions.all()) {
            int line = rule.sourceLine();
            String expected = line >= 213 ? "RM.AnvilBendSmall.add"
                : line >= 208 ? "RM.AnvilBendBig.add"
                : "RM.Anvil.add";
            assertEquals(expected, rule.legacySymbol(), "line " + line);
        }
    }

    @Test
    void sourceEntryKeysCarryLineAndSymbolProvenance() {
        for (var rule : AnvilRuleDefinitions.all()) {
            String key = rule.sourceEntryKey();
            assertTrue(key.startsWith("source/"), key);
            assertTrue(key.contains("#L" + rule.sourceLine() + "#"), key);
            assertTrue(key.contains("#" + rule.legacySymbol() + "@"), key);
        }
    }

    @Test
    void templatesShareTheAnvilShape() {
        for (var rule : AnvilRuleDefinitions.all()) {
            var template = rule.template();
            String where = "line " + rule.sourceLine();
            assertEquals(0L, template.durationTicks(), where);
            assertEquals(64L, template.multiplier(), where);
            assertEquals(PrefixRecipeRule.Transform.IDENTITY, template.transform(), where);
            assertFalse(template.flatFluidCosts(), where);
            assertFalse(template.pulverizedRemains(), where);
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, template.energy().energyType(), where);
            assertEquals(64L, template.energy().unitsPerTick(), where);
            assertFalse(template.inputs().isEmpty(), where);
            assertFalse(template.outputs().isEmpty(), where);
            assertEquals(template.outputs().size(), template.chances().size(),
                "chance count must match output count at " + where);
        }
    }

    @Test
    void thresholdRuleAloneUsesOneItemAndTheRestAddAScrapSlot() {
        for (var rule : AnvilRuleDefinitions.all()) {
            int line = rule.sourceLine();
            var extra = rule.template().additionalInputs();
            if (line <= 188) {
                assertEquals(0, extra.size(), "combine rule " + line + " has no extra slot");
            } else {
                assertEquals(1, extra.size(), "single rule " + line + " adds an empty slot");
            }
        }
    }
}
