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
import java.util.TreeSet;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CompressorRuleDefinitions} (zero test references): the source
 * Handlers217-244 compressor domain. The two eight-row blocks, the 217/226 line mapping and the
 * easy/non-easy duration split are gameplay-relevant, so they are pinned here. */
class CompressorRuleDefinitionsTest {
    private static final int HARD_FIRST_LINE = 217;
    private static final int EASY_FIRST_LINE = 226;
    private static final int ROW_COUNT = 8;

    @Test
    void producesSixteenRulesWithUniqueRecipeIds() {
        List<AnvilRuleDefinitions.SourceRule> rules = CompressorRuleDefinitions.all();
        assertEquals(2 * ROW_COUNT, rules.size());
        Set<Object> ids = new HashSet<>();
        for (AnvilRuleDefinitions.SourceRule rule : rules) {
            assertTrue(ids.add(rule.template().idPrefix()), "duplicate compressor recipe id");
        }
        assertEquals(2 * ROW_COUNT, ids.size());
    }

    @Test
    void linesAreTheTwoEightRowBlocks() {
        Set<Integer> expected = new TreeSet<>();
        for (int offset = 0; offset < ROW_COUNT; offset++) {
            expected.add(HARD_FIRST_LINE + offset);
            expected.add(EASY_FIRST_LINE + offset);
        }
        Map<Integer, Integer> perLine = new HashMap<>();
        for (AnvilRuleDefinitions.SourceRule rule : CompressorRuleDefinitions.all()) {
            perLine.merge(rule.sourceLine(), 1, Integer::sum);
        }
        assertEquals(expected, perLine.keySet());
        for (int line : expected) {
            assertEquals(1, perLine.get(line), "line " + line + " must appear once");
        }
    }

    @Test
    void everyRuleWiresSymbolConditionAndKineticPush() {
        for (AnvilRuleDefinitions.SourceRule rule : CompressorRuleDefinitions.all()) {
            assertEquals("RM.Compressor.add", rule.legacySymbol());
            String condition = rule.conditionSource();
            assertTrue(condition.contains("ANTIMATTER"), "condition for line " + rule.sourceLine());
            boolean dustRow = rule.sourceLine() == HARD_FIRST_LINE
                || rule.sourceLine() == EASY_FIRST_LINE;
            assertTrue(condition.startsWith(dustRow ? "new Nor(" : "new And("),
                "condition family for line " + rule.sourceLine());
            assertEquals(StarterEnergyTypes.KINETIC_PUSH, rule.template().energy().energyType());
            assertEquals(16L, rule.template().energy().unitsPerTick(),
                "energy for line " + rule.sourceLine());
        }
    }

    @Test
    void hardBlockHasZeroDurationAndEasyBlockIsPositive() {
        for (AnvilRuleDefinitions.SourceRule rule : CompressorRuleDefinitions.all()) {
            long duration = rule.template().durationTicks();
            if (rule.sourceLine() >= EASY_FIRST_LINE && rule.sourceLine() < EASY_FIRST_LINE + ROW_COUNT) {
                assertTrue(duration > 0L, "easy duration for line " + rule.sourceLine());
            } else {
                assertEquals(0L, duration, "hard duration for line " + rule.sourceLine());
            }
        }
    }

    @Test
    void everyRuleHasItemOutputsAndNoFluidInputs() {
        for (AnvilRuleDefinitions.SourceRule rule : CompressorRuleDefinitions.all()) {
            assertFalse(rule.template().outputs().isEmpty(),
                "outputs for line " + rule.sourceLine());
            assertTrue(rule.template().fluidInputsPerUnit().isEmpty(),
                "compressor must not consume fluid, line " + rule.sourceLine());
        }
    }
}
