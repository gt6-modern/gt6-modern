// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.rule.RuleMaterialTarget;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link MetalWorkingRuleDefinitions} (zero test references): the 62 pinned
 * wire/bending/cluster/former/lathe/sharpening templates. Because a silent edit here changes
 * the manufacturing chain, the table shape and representative rows are pinned. */
class MetalWorkingRuleDefinitionsTest {
    private static List<MetalWorkingRuleDefinitions.SourceRule> all() {
        return MetalWorkingRuleDefinitions.all();
    }

    private static MetalWorkingRuleDefinitions.SourceRule ruleAt(int line) {
        return all().stream().filter(rule -> rule.sourceLine() == line).findFirst()
                .orElseThrow(() -> new AssertionError("no rule at line " + line));
    }

    private static String mapPath(MetalWorkingRuleDefinitions.SourceRule rule) {
        return rule.template().map().value().path();
    }

    @Test
    void tableHas62RulesSortedBySourceLineWithSingleInputOutput() {
        List<MetalWorkingRuleDefinitions.SourceRule> rules = all();
        assertEquals(62, rules.size());
        for (int i = 1; i < rules.size(); i++) {
            assertTrue(rules.get(i - 1).sourceLine() < rules.get(i).sourceLine(),
                    "rules must be sorted by source line");
        }
        for (MetalWorkingRuleDefinitions.SourceRule rule : rules) {
            assertEquals(1, rule.template().inputs().size(), "one input at L" + rule.sourceLine());
            assertEquals(1, rule.template().outputs().size(), "one output at L" + rule.sourceLine());
            assertEquals(16L, rule.template().energy().unitsPerTick(), "L" + rule.sourceLine());
            assertEquals(PrefixRecipeRule.Transform.IDENTITY, rule.template().transform());
            assertEquals(List.of(10000), rule.template().chances().subList(0, 1));
        }
    }

    @Test
    void wiremillHardAndEasyRowsHaveLegacyAsymmetricTiming() {
        MetalWorkingRuleDefinitions.SourceRule hard = ruleAt(287);
        assertEquals("wiremill", mapPath(hard));
        assertEquals("RM.Wiremill.add", hard.legacySymbol());
        assertEquals("stick", hard.template().inputs().get(0).formPath());
        assertEquals(1L, hard.template().inputs().get(0).count());
        assertEquals("wire_fine", hard.template().outputs().get(0).formPath());
        assertEquals(4L, hard.template().outputs().get(0).count());
        assertEquals(0L, hard.template().durationTicks());
        assertEquals(128L, hard.template().multiplier());
        assertFalse(hard.template().pulverizedRemains());
        assertTrue(hard.conditionSource().contains("tEasyWorkable.NOT"));

        MetalWorkingRuleDefinitions.SourceRule easy = ruleAt(292);
        assertEquals(8L, easy.template().durationTicks());
        assertEquals(0L, easy.template().multiplier());
        assertTrue(easy.conditionSource().contains("tEasyWorkable"));
        assertFalse(easy.conditionSource().contains("tEasyWorkable.NOT"));
    }

    @Test
    void sharpeningRowCarriesDualChancesAndPulverizedRemains() {
        MetalWorkingRuleDefinitions.SourceRule rule = ruleAt(396);
        assertEquals("sharpening", mapPath(rule));
        assertEquals("nugget", rule.template().inputs().get(0).formPath());
        assertEquals("round", rule.template().outputs().get(0).formPath());
        assertEquals(256L, rule.template().multiplier());
        assertTrue(rule.template().pulverizedRemains());
        assertEquals(List.of(10000, 7500), rule.template().chances());
    }

    @Test
    void toolHeadRulesCoverAllThirteenHeads() {
        String[] heads = {"arrow", "saw", "chisel", "sword", "pickaxe", "shovel", "spade",
            "universal_spade", "axe", "axe_double", "hoe", "sense", "plow"};
        for (int index = 0; index < heads.length; index++) {
            MetalWorkingRuleDefinitions.SourceRule rule = ruleAt(403 + index);
            assertEquals("sharpening", mapPath(rule));
            assertEquals("tool_head_raw_" + heads[index], rule.template().inputs().get(0).formPath());
            assertEquals("tool_head_" + heads[index], rule.template().outputs().get(0).formPath());
            assertEquals(0L, rule.template().durationTicks());
            assertEquals(16L, rule.template().multiplier());
            assertEquals(List.of(10000), rule.template().chances());
            assertEquals("ANTIMATTER.NOT", rule.conditionSource());
        }
    }

    @Test
    void legacyEasyWorkableAndSmithableGatingIsExecuted() {
        var hard = ruleAt(287).template().condition();
        var easy = ruleAt(292).template().condition();
        assertTrue(hard.test(profile(Set.of("SMITHABLE"))),
            "L287 accepts a smithable, not-easy material");
        assertFalse(hard.test(profile(Set.of("SMITHABLE", "FURNACE"))),
            "L287 must reject a FURNACE-easy material");
        assertFalse(hard.test(profile(Set.of("SMITHABLE", "SOFT"))),
            "L287 must reject a SOFT-easy material");
        assertFalse(hard.test(profile(Set.of())), "L287 requires SMITHABLE");
        assertFalse(hard.test(profile(Set.of("SMITHABLE", "COATED"))), "L287 rejects COATED");
        assertFalse(hard.test(profile(Set.of("SMITHABLE", "ANTIMATTER"))), "L287 rejects ANTIMATTER");
        assertTrue(easy.test(profile(Set.of("SMITHABLE", "FURNACE"))),
            "L292 accepts a FURNACE material");
        assertTrue(easy.test(profile(Set.of("SMITHABLE", "SOFT"))),
            "L292 accepts a SOFT material");
        assertFalse(easy.test(profile(Set.of("SMITHABLE"))), "L292 rejects a not-easy material");
        assertFalse(easy.test(profile(Set.of("SMITHABLE", "FURNACE", "COATED"))),
            "L292 rejects COATED");
    }

    private static RuleMaterialProfile profile(Set<String> properties) {
        MaterialId id = MaterialId.gt6Modern("metalworking_probe");
        RuleMaterialTarget target = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(id, 0, 0L, 0L, 1.0, properties, target, target, target, target, target);
    }
}
