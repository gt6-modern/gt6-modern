// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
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

    /** line|input form|outputs (form:count), transcribed from the pinned legacy Handlers:157-172. */
    private static final List<String> EXPECTED = List.of(
        "157|rock_gt|dust_small:9",
        "158|chunk|dust:2,dust_tiny:1",
        "159|rubble|dust:2,dust_tiny:1",
        "160|pebbles|dust:2,dust_tiny:1",
        "161|clump|dust:1",
        "162|reduced|dust:1",
        "163|crystalline|dust:1",
        "164|clean_gravel|dust:1",
        "165|cluster|dust:3",
        "166|ore_raw|crushed:1,crushed_tiny:6",
        "167|crushed|dust:1,dust_div72:9",
        "168|crushed_purified|dust:1,dust_div72:18",
        "169|crushed_centrifuged|dust:1,dust_div72:27",
        "170|crushed_tiny|dust_div72:9",
        "171|crushed_purified_tiny|dust_div72:10",
        "172|crushed_centrifuged_tiny|dust_div72:11"
        );

    @Test
    void everyBranchPinsItsInputAndOutputs() {
        var actual = AnvilShreddingRuleDefinitions.all().stream()
            .collect(Collectors.toMap(AnvilRuleDefinitions.SourceRule::sourceLine, rule -> rule));
        assertEquals(EXPECTED.size(), actual.size(), "expected table and catalog differ in size");
        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            int line = Integer.parseInt(cells[0]);
            var template = actual.get(line).template();
            String where = "line " + line;
            assertEquals(1, template.inputs().size(), "one shredded input at " + where);
            assertEquals(cells[1], template.inputs().get(0).formPath(), "input form at " + where);
            assertEquals(1L, template.inputs().get(0).count(), "one item per shred at " + where);
            assertEquals(cells[2], describe(template.outputs()), "outputs at " + where);
        }
        assertEquals(-1L, actual.get(166).template().inputs().get(0).sourceUnits(),
            "OP:133 keeps mAmount=-1 for ore_raw, which MaterialAmount cannot express");
    }

    @Test
    void theExtraSlotIsTheExplicitEmptySlot() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            RecipeIngredient slot = rule.template().additionalInputs().get(0);
            assertTrue(slot.selector() instanceof RecipeItemSelector.EmptySlot,
                "shredding slot must be the explicit empty slot at line " + rule.sourceLine());
        }
    }

    @Test
    void provenanceKeysNameThePinnedCommit() {
        for (var rule : AnvilShreddingRuleDefinitions.all()) {
            assertEquals("source/" + FormingRuleCatalog.LEGACY_SOURCE + "#L" + rule.sourceLine()
                + "#" + rule.legacySymbol() + "@" + FormingRuleCatalog.LEGACY_COMMIT,
                rule.sourceEntryKey(), "provenance key for line " + rule.sourceLine());
        }
    }

    @Test
    void conditionsExecuteAgainstMaterialProfiles() {
        var mortarOnly = ruleAt(158).template().condition();
        assertTrue(mortarOnly.test(profile(Set.of("MORTAR"), true)),
            "L158 accepts a mortar material");
        assertFalse(mortarOnly.test(profile(Set.of(), true)), "L158 requires MORTAR");
        assertFalse(mortarOnly.test(profile(Set.of("MORTAR", "ANTIMATTER"), true)),
            "L158 rejects ANTIMATTER");

        var noneRequired = ruleAt(157).template().condition();
        assertTrue(noneRequired.test(profile(Set.of(), true)), "L157 needs no MORTAR");
        assertFalse(noneRequired.test(profile(Set.of("ANTIMATTER"), true)),
            "L157 rejects ANTIMATTER");

        var selfCrush = ruleAt(166).template().condition();
        assertTrue(selfCrush.test(profile(Set.of("MORTAR"), true)),
            "L166 accepts a mortar material that crushes to itself");
        assertFalse(selfCrush.test(profile(Set.of("MORTAR"), false)),
            "L166 rejects a material that crushes into something else");
        assertFalse(selfCrush.test(profile(Set.of(), true)), "L166 requires MORTAR");
        assertFalse(selfCrush.test(profile(Set.of("MORTAR", "ANTIMATTER"), true)),
            "L166 rejects ANTIMATTER");
    }

    private static AnvilRuleDefinitions.SourceRule ruleAt(int line) {
        return AnvilShreddingRuleDefinitions.all().stream()
            .filter(rule -> rule.sourceLine() == line)
            .findFirst()
            .orElseThrow(() -> new AssertionError("no shredding rule at line " + line));
    }

    private static String describe(List<PrefixRecipeRule.FormAmount> amounts) {
        List<String> parts = new ArrayList<>();
        for (var amount : amounts) parts.add(amount.formPath() + ":" + amount.count());
        return String.join(",", parts);
    }

    private static RuleMaterialProfile profile(Set<String> properties, boolean selfCrushing) {
        MaterialId id = MaterialId.gt6Modern("shred_probe");
        var whole = new RuleMaterialTarget(id, MaterialAmount.ONE_WHOLE);
        var none = new RuleMaterialTarget(MaterialId.gt6Modern("shred_absent"), MaterialAmount.ZERO);
        return new RuleMaterialProfile(id, 0, 0L, 0L, 1.0, properties,
            none, none, none, none, selfCrushing ? whole : none);
    }
}
