// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.RecipeItemSelector;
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

    /** line|map|condition class|inputs (form,units,count)|outputs|scrap count, transcribed from the
     * pinned legacy handler lines at commit 3703e40308c8c030763fd6297dea8b210d2a77b1. */
    private static final List<String> EXPECTED = List.of(
        "175|anvil|METAL|ingot,1/1,1;ingot,1/1,1|ingot_double,2/1,1|0",
        "176|anvil|METAL|ingot,1/1,1;ingot_double,2/1,1|ingot_triple,3/1,1|0",
        "177|anvil|METAL|ingot,1/1,1;ingot_triple,3/1,1|ingot_quadruple,4/1,1|0",
        "178|anvil|METAL|ingot,1/1,1;ingot_quadruple,4/1,1|ingot_quintuple,5/1,1|0",
        "179|anvil|METAL|ingot_double,2/1,1;ingot_double,2/1,1|ingot_quadruple,4/1,1|0",
        "180|anvil|METAL|ingot_double,2/1,1;ingot_triple,3/1,1|ingot_quintuple,5/1,1|0",
        "181|anvil|METAL|plate,1/1,1;plate,1/1,1|plate_double,2/1,1|0",
        "182|anvil|METAL|plate,1/1,1;plate_double,2/1,1|plate_triple,3/1,1|0",
        "183|anvil|METAL|plate,1/1,1;plate_triple,3/1,1|plate_quadruple,4/1,1|0",
        "184|anvil|METAL|plate,1/1,1;plate_quadruple,4/1,1|plate_quintuple,5/1,1|0",
        "185|anvil|METAL|plate_double,2/1,1;plate_double,2/1,1|plate_quadruple,4/1,1|0",
        "186|anvil|METAL|plate_double,2/1,1;plate_triple,3/1,1|plate_quintuple,5/1,1|0",
        "187|anvil|METAL|stick,1/2,1;stick,1/2,1|stick_long,1/1,1|0",
        "188|anvil|ANTI|ring,1/4,2;ring,1/4,2|chain,1/1,1|0",
        "191|anvil|METAL|chunk_gt,1/4,1|plate_tiny,1/9,1|1",
        "192|anvil|METAL|ingot,1/1,1|plate_steamcraft,2/3,1|3",
        "193|anvil|METAL|ingot_double,2/1,1|plate,1/1,1|9",
        "194|anvil|METAL|ingot_triple,3/1,1|plate_double,2/1,1|9",
        "195|anvil|METAL|ingot_quadruple,4/1,1|plate_triple,3/1,1|9",
        "196|anvil|METAL|ingot_quintuple,5/1,1|plate_quadruple,4/1,1|9",
        "197|anvil|METAL|plate,1/1,1|casing_small,1/2,1|4",
        "198|anvil|METAL|plate_curved,1/1,1|plate,1/1,1|0",
        "199|anvil|METAL|casing_small,1/2,1|rail_gt,1/4,2|0",
        "200|anvil|ANTI|gem_legendary,8/1,1|gem_exquisite,4/1,2|0",
        "201|anvil|ANTI|gem_exquisite,4/1,1|gem_flawless,2/1,2|0",
        "202|anvil|ANTI|gem_flawless,2/1,1|gem,1/1,2|0",
        "203|anvil|ANTI|gem,1/1,1|gem_flawed,1/2,2|0",
        "204|anvil|ANTI|gem_flawed,1/2,1|gem_chipped,1/4,2|0",
        "205|anvil|ANTI|gem_chipped,1/4,1|dust_small,1/4,1|0",
        "208|anvil_bend_big|BEND|plate,1/1,1|plate_curved,1/1,1|0",
        "209|anvil_bend_big|BEND|stick,1/2,1|spring_small,1/4,1|2",
        "210|anvil_bend_big|BEND|stick_long,1/1,1|spring,1/1,1|0",
        "213|anvil_bend_small|BEND_FORGE|plate,1/1,1|foil,1/4,2|4",
        "214|anvil_bend_small|BEND|stick,1/2,1|ring,1/4,1|2"
        );

    @Test
    void everyLinePinsItsMapInputsOutputsAndScraps() {
        var actual = AnvilRuleDefinitions.all().stream()
            .collect(Collectors.toMap(AnvilRuleDefinitions.SourceRule::sourceLine, rule -> rule));
        assertEquals(EXPECTED.size(), actual.size(), "expected-table and catalog line counts differ");
        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            int line = Integer.parseInt(cells[0]);
            var rule = actual.get(line);
            assertTrue(rule != null, "missing anvil rule for line " + line);
            String where = "line " + line;
            assertEquals(RecipeMapId.parse("gt6modern:" + cells[1]), rule.template().map(),
                "recipe map routing at " + where);
            assertEquals(cells[3], describe(rule.template().inputs()), "inputs at " + where);
            long scraps = Long.parseLong(cells[5]);
            assertEquals(expectedOutputs(cells[4], scraps), describe(rule.template().outputs()),
                "outputs at " + where);
            int expectedOutputCount = expectedOutputs(cells[4], scraps).split(";").length;
            assertEquals(expectedOutputCount, rule.template().chances().size(),
                "one chance per output at " + where);
            if (line <= 188) {
                assertEquals(0, rule.template().additionalInputs().size(),
                    "combine rule has no empty slot at " + where);
            } else {
                assertEquals(1, rule.template().additionalInputs().size(),
                    "single rule adds one empty slot at " + where);
                RecipeIngredient slot = rule.template().additionalInputs().get(0);
                assertTrue(slot.selector() instanceof RecipeItemSelector.EmptySlot,
                    "the extra slot must be the explicit empty slot at " + where);
            }
        }
    }

    @Test
    void provenanceKeysNameThePinnedCommit() {
        for (var rule : AnvilRuleDefinitions.all()) {
            // Literal path and commit: reusing FormingRuleCatalog constants here would let a wrong
            // source path or commit pass, which is exactly what the provenance key exists to catch.
            assertEquals("source/src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java"
                + "#L" + rule.sourceLine() + "#" + rule.legacySymbol()
                + "@3703e40308c8c030763fd6297dea8b210d2a77b1",
                rule.sourceEntryKey(), "provenance key for line " + rule.sourceLine());
        }
    }

    @Test
    void conditionClassesExecuteAgainstMaterialProfiles() {
        var anti = ruleAt(188).template().condition();
        var metal = ruleAt(175).template().condition();
        var bend = ruleAt(208).template().condition();
        var bendForge = ruleAt(213).template().condition();

        assertTrue(anti.test(profile(Set.of(), true)), "ANTI accepts a plain material");
        assertFalse(anti.test(profile(Set.of("ANTIMATTER"), true)), "ANTI rejects ANTIMATTER");

        assertTrue(metal.test(profile(Set.of("SMITHABLE"), true)), "METAL accepts a forgeable smithable");
        assertFalse(metal.test(profile(Set.of(), true)), "METAL requires SMITHABLE");
        assertFalse(metal.test(profile(Set.of("SMITHABLE", "COATED"), true)), "METAL rejects COATED");
        assertFalse(metal.test(profile(Set.of("SMITHABLE", "FLAMMABLE"), true)),
            "METAL rejects FLAMMABLE");
        assertFalse(metal.test(profile(Set.of("SMITHABLE"), false)),
            "METAL requires a self-forging material");

        assertTrue(bend.test(profile(Set.of("SMITHABLE"), false)), "BEND accepts a plain smithable");
        assertFalse(bend.test(profile(Set.of(), false)), "BEND requires SMITHABLE");
        assertFalse(bend.test(profile(Set.of("SMITHABLE", "ANTIMATTER"), false)),
            "BEND rejects ANTIMATTER");

        assertTrue(bendForge.test(profile(Set.of("SMITHABLE"), true)),
            "BEND_FORGE accepts a forgeable smithable");
        assertFalse(bendForge.test(profile(Set.of("SMITHABLE"), false)),
            "BEND_FORGE requires self-forge");
        assertFalse(bendForge.test(profile(Set.of("SMITHABLE", "COATED"), true)),
            "BEND_FORGE rejects COATED");
    }

    private static AnvilRuleDefinitions.SourceRule ruleAt(int line) {
        return AnvilRuleDefinitions.all().stream()
            .filter(rule -> rule.sourceLine() == line)
            .findFirst()
            .orElseThrow(() -> new AssertionError("no anvil rule at line " + line));
    }

    private static String describe(List<PrefixRecipeRule.FormAmount> amounts) {
        List<String> parts = new ArrayList<>();
        for (var amount : amounts) {
            parts.add(amount.formPath() + "," + ratio(amount.sourceUnits())
                + "," + amount.count());
        }
        return String.join(";", parts);
    }

    private static String expectedOutputs(String declared, long scraps) {
        if (scraps == 0) return declared;
        return declared + ";scrap_gt,1/9," + scraps;
    }

    private static String ratio(long units) {
        long whole = MaterialAmount.UNITS_PER_WHOLE;
        for (int denominator = 1; denominator <= 16; denominator++) {
            for (int numerator = 1; numerator <= 16; numerator++) {
                if (whole * numerator / denominator == units && whole * numerator % denominator == 0) {
                    return numerator + "/" + denominator;
                }
            }
        }
        return units + "/" + whole;
    }

    private static RuleMaterialProfile profile(Set<String> properties, boolean selfForging) {
        MaterialId id = MaterialId.gt6Modern("anvil_probe");
        var whole = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        var none = new RuleMaterialTarget(MaterialId.gt6Modern("anvil_absent"), MaterialAmount.ZERO);
        return new RuleMaterialProfile(id, 0, 0L, 0L, 1.0, properties,
            selfForging ? whole : none, none, none, none, none);
    }
}
