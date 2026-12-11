// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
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

    @Test
    void externalInputsSelectTheLegacyBlocks() {
        assertEquals(16, CompressorRuleDefinitions.all(Optional.empty(), Optional.empty()).size(),
            "neither external input: only the two eight-row blocks");

        List<AnvilRuleDefinitions.SourceRule> ic2 =
            CompressorRuleDefinitions.all(Optional.of(stack("gt6modern:ic2_plantball")), Optional.empty());
        assertEquals(20, ic2.size(), "IC2 plantball adds the 236-239 block");
        assertBlock(ic2, 236, "plants from IC2 are gated by ANTIMATTER.NOT",
            "gt6modern:ic2_plantball");

        List<AnvilRuleDefinitions.SourceRule> hbm =
            CompressorRuleDefinitions.all(Optional.empty(), Optional.of(stack("gt6modern:hbm_biomass")));
        assertEquals(20, hbm.size(), "HBM biomass adds the 241-244 block");
        assertBlock(hbm, 241, "plants from HBM are gated by ANTIMATTER.NOT",
            "gt6modern:hbm_biomass");

        List<AnvilRuleDefinitions.SourceRule> both = CompressorRuleDefinitions.all(
            Optional.of(stack("gt6modern:ic2_plantball")),
            Optional.of(stack("gt6modern:hbm_biomass")));
        assertEquals(20, both.size(), "IC2 wins when both compatibility inputs exist");
        assertBlock(both, 236, "IC2 block is emitted when both are present",
            "gt6modern:ic2_plantball");
        assertFalse(both.stream().anyMatch(rule -> rule.sourceLine() == 241),
            "the 241 block must not be emitted when IC2 is present");
    }

    @Test
    void predicatesGateOnMaterialProperties() {
        var hardWorkable = ruleAt(218).template().condition();
        var easyWorkable = ruleAt(227).template().condition();
        assertTrue(hardWorkable.test(profile(Set.of())), "L218 accepts a plain material");
        assertFalse(hardWorkable.test(profile(Set.of("FURNACE"))),
            "L218 must reject a FURNACE-easy material");
        assertFalse(hardWorkable.test(profile(Set.of("SOFT"))),
            "L218 must reject a SOFT-easy material");
        assertFalse(hardWorkable.test(profile(Set.of("ANTIMATTER"))), "L218 rejects ANTIMATTER");
        assertFalse(hardWorkable.test(profile(Set.of("COATED"))), "L218 rejects COATED");
        assertTrue(easyWorkable.test(profile(Set.of("FURNACE"))), "L227 accepts FURNACE");
        assertTrue(easyWorkable.test(profile(Set.of("SOFT"))), "L227 accepts SOFT");
        assertFalse(easyWorkable.test(profile(Set.of())), "L227 rejects a not-easy material");

        var hardDust = ruleAt(217).template().condition();
        var easyDust = ruleAt(226).template().condition();
        assertTrue(hardDust.test(profile(Set.of())), "L217 accepts a plain dust material");
        assertFalse(hardDust.test(profile(Set.of("ANTIMATTER"))), "L217 rejects ANTIMATTER");
        assertFalse(hardDust.test(profile(Set.of("COATED"))), "L217 rejects COATED");
        assertFalse(hardDust.test(profile(Set.of("LAYERED"))), "L217 rejects LAYERED");
        assertFalse(hardDust.test(profile(MaterialId.gt6Modern("ice"), Set.of())),
            "L217 rejects the ice material even without properties");
        assertFalse(hardDust.test(profile(Set.of("GEMS", "TRANSPARENT", "CRYSTAL"))),
            "L217 rejects gem crystals");
        assertTrue(hardDust.test(profile(Set.of("GEMS"))),
            "L217 accepts a gem without the crystal trio");
        assertTrue(easyDust.test(profile(Set.of("FURNACE"))), "L226 accepts FURNACE dust");
        assertFalse(easyDust.test(profile(Set.of())), "L226 rejects not-easy dust");
    }

    private static AnvilRuleDefinitions.SourceRule ruleAt(int line) {
        return CompressorRuleDefinitions.all().stream()
            .filter(rule -> rule.sourceLine() == line)
            .findFirst()
            .orElseThrow(() -> new AssertionError("no compressor rule at line " + line));
    }

    private static void assertBlock(List<AnvilRuleDefinitions.SourceRule> rules, int firstLine,
                                    String gatedMessage, String expectedOutputId) {
        String[] plants = {"plant_gt_berry", "plant_gt_blossom", "plant_gt_twig", "plant_gt_wart"};
        long[] counts = {16, 8, 4, 8};
        for (int offset = 0; offset < plants.length; offset++) {
            int line = firstLine + offset;
            var rule = rules.stream()
                .filter(candidate -> candidate.sourceLine() == line)
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing external block line " + line));
            assertTrue(rule.conditionSource().contains("ANTIMATTER.NOT"), gatedMessage);
            assertEquals(plants[offset], rule.template().inputs().get(0).formPath(),
                "input form for line " + line);
            assertEquals(counts[offset], rule.template().inputs().get(0).count(),
                "input count for line " + line);
            assertEquals(1, rule.template().additionalOutputs().size(),
                "external block emits exactly one item output, line " + line);
            assertEquals(expectedOutputId, rule.template().additionalOutputs().get(0).itemId().toString(),
                "the legacy external item is carried through, line " + line);
            assertEquals(16L, rule.template().durationTicks(), "duration for line " + line);
        }
    }

    private static RecipeItemStack stack(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RuleMaterialProfile profile(Set<String> properties) {
        return profile(MaterialId.gt6Modern("compressor_probe"), properties);
    }

    private static RuleMaterialProfile profile(MaterialId id, Set<String> properties) {
        var target = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(id, 0, 0L, 0L, 1.0, properties,
            target, target, target, target, target);
    }
}
