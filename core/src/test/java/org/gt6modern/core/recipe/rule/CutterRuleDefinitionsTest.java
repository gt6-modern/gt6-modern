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
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.PrefixRecipeRule.FormAmount;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link CutterRuleDefinitions}: the source Handlers 633-652 cutter domain.
 * The row table below is transcribed from the pinned legacy source
 * ({@code Loader_Recipes_Handlers.java:633-652}) rather than from the production arrays, so a
 * dropped or transposed row, count, fluid multiplier or energy tier fails the test. */
class CutterRuleDefinitionsTest {
    private static final int FIRST_LINE = 633;
    private static final int LAST_LINE = 652;
    /** Legacy {@code tMultiplier} per {@code tFluids} slot (Handlers:629). */
    private static final long[] FLUID_MULTIPLIERS = {4, 4, 3, 1};
    private static final String[] LEGACY_FLUID_NAMES = {"water", "spectral_dew", "ic2distilledwater", "lubricant"};

    private record Row(int line, String input, String output, long outputCount, long factor) {}

    private static Row row(int line, String input, String output, long count, long factor) {
        return new Row(line, input, output, count, factor);
    }

    private static final List<Row> ROWS = List.of(
            row(633, "blockSolid", "plate", 8, 7),
            row(634, "stickLong", "stick", 2, 1),
            row(635, "stick", "bolt", 4, 3),
            row(636, "plate", "plateTiny", 8, 4),
            row(637, "plateGem", "plateGemTiny", 8, 4),
            row(638, "gemChipped", "plateGemTiny", 2, 1),
            row(639, "gemFlawed", "plateGemTiny", 4, 2),
            row(640, "gem", "plateGem", 1, 1),
            row(641, "gemFlawless", "plateGem", 2, 1),
            row(642, "gemExquisite", "plateGem", 4, 3),
            row(643, "gemLegendary", "plateGem", 8, 7),
            row(644, "bouleGt", "plateGem", 4, 3),
            row(645, "ingotDouble", "ingot", 2, 1),
            row(646, "ingotTriple", "ingot", 3, 2),
            row(647, "ingotQuadruple", "ingot", 4, 3),
            row(648, "ingotQuintuple", "ingot", 5, 4),
            row(649, "plateDouble", "plate", 2, 1),
            row(650, "plateTriple", "plate", 3, 2),
            row(651, "plateQuadruple", "plate", 4, 3),
            row(652, "plateQuintuple", "plate", 5, 4)
    );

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
    void everyRulePinsItsLegacyFormCountsFluidAndDuration() {
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        CompleteFluidCatalog fluids = CompleteFluidCatalog.loadDefault();
        for (AnvilRuleDefinitions.SourceRule rule : CutterRuleDefinitions.all()) {
            Row expected = ROWS.get(rule.sourceLine() - FIRST_LINE);
            String where = "line " + rule.sourceLine();

            String inputPath = legacyFormPath(content, expected.input());
            assertEquals(List.of(new FormAmount(inputPath, RuleMaterialProfiles.formAmount(inputPath), 1)),
                rule.template().inputs(), where + " input form");

            List<FormAmount> outputs = rule.template().outputs();
            assertEquals(1, outputs.size(), where + " output arity");
            assertEquals(legacyFormPath(content, expected.output()), outputs.get(0).formPath(),
                where + " output form");
            assertEquals(expected.outputCount(), outputs.get(0).count(), where + " output count");

            List<FluidVolume> inputFluids = rule.template().fluidInputsPerUnit();
            assertEquals(1, inputFluids.size(), where + " fluid arity");
            int fluidSlot = fluidSlot(fluids, inputFluids.get(0).fluidId());
            long expectedAmount = FLUID_MULTIPLIERS[fluidSlot] * expected.factor() * 16L;
            assertEquals(expectedAmount, inputFluids.get(0).amountMb(), where + " fluid amount");
            assertEquals(expectedAmount, rule.template().durationTicks(), where + " duration");

            String id = rule.template().idPrefix().value().toString();
            assertTrue(id.contains("handlers_" + rule.sourceLine() + "/"), where + " recipe id: " + id);
        }
    }

    @Test
    void legacyConditionRejectsAntimatterAndCoatedMaterials() {
        var condition = CutterRuleDefinitions.all().get(0).template().condition();
        assertTrue(condition.test(profile(Set.of("STONE"))), "plain material must cut");
        assertFalse(condition.test(profile(Set.of("ANTIMATTER"))), "ANTIMATTER must be rejected");
        assertFalse(condition.test(profile(Set.of("COATED"))), "COATED must be rejected");
        assertFalse(condition.test(profile(Set.of("ANTIMATTER", "STONE"))),
            "a single excluded property must reject the material");
    }

    private static RuleMaterialProfile profile(Set<String> properties) {
        MaterialId id = MaterialId.gt6Modern("cutter_probe");
        RuleMaterialTarget target = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        return new RuleMaterialProfile(id, 0, 0L, 0L, 1.0, properties, target, target, target, target, target);
    }

    private static int fluidSlot(CompleteFluidCatalog fluids, FluidId id) {
        if (id.equals(org.gt6modern.core.fluid.StarterFluids.WATER)) {
            return 0;
        }
        for (int slot = 1; slot < LEGACY_FLUID_NAMES.length; slot++) {
            Optional<FluidId> resolved = fluids.resolveLegacyName(LEGACY_FLUID_NAMES[slot])
                .map(entry -> entry.id());
            if (resolved.isPresent() && resolved.get().equals(id)) {
                return slot;
            }
        }
        throw new AssertionError("unexpected cutter fluid " + id);
    }

    private static String legacyFormPath(CompleteContentCatalog content, String legacyId) {
        return content.forms().stream().filter(entry -> entry.legacyId().equals(legacyId))
            .findFirst().orElseThrow(() -> new AssertionError("unknown legacy form " + legacyId))
            .path();
    }
}
