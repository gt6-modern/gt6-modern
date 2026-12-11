// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link MaterialTransformationRuleDefinitions} (zero test references): the
 * source material-transformation rows. One row is static (L658 neodymium polarizer); the rest are
 * derived from the catalog's Fe/Steel members, so the test pins the static row, the pinned source
 * lines/maps, and the pair/derivation invariants rather than a brittle total. */
class MaterialTransformationRuleDefinitionsTest {
    private static List<MaterialTransformationRuleDefinitions.SourceRule> all() {
        return MaterialTransformationRuleDefinitions.all();
    }

    private static long countAt(int line) {
        return all().stream().filter(rule -> rule.sourceLine() == line).count();
    }

    private static String mapPath(MaterialTransformationRuleDefinitions.SourceRule rule) {
        return rule.template().map().value().path();
    }

    @Test
    void staticNeodymiumPolarizerRowIsPinned() {
        MaterialTransformationRuleDefinitions.SourceRule rule = all().stream()
                .filter(candidate -> candidate.sourceLine() == 658)
                .findFirst().orElseThrow(() -> new AssertionError("missing L658 rule"));
        assertEquals("polarizer", mapPath(rule));
        assertEquals("RM.Polarizer.add", rule.legacySymbol());
        assertEquals(MaterialId.gt6Modern("neodymium"), rule.template().inputMaterial());
        assertEquals(MaterialId.gt6Modern("neodymium_magnetic"), rule.template().outputMaterial());
        assertEquals(144L, rule.template().durationPerUnit());
        assertEquals(128L, rule.template().energy().unitsPerTick());
        assertEquals(MaterialTransformationRuleDefinitions.CONDITION_SOURCE, rule.conditionSource());
    }

    @Test
    void rowsUseOnlyPinnedSourceLinesAndMaps() {
        List<MaterialTransformationRuleDefinitions.SourceRule> rules = all();
        assertFalse(rules.isEmpty());
        for (MaterialTransformationRuleDefinitions.SourceRule rule : rules) {
            assertTrue(Set.of(658, 713, 714, 721).contains(rule.sourceLine()),
                    "unexpected source line " + rule.sourceLine());
            String expectedMap = rule.sourceLine() == 713 ? "freezer" : "polarizer";
            assertEquals(expectedMap, mapPath(rule), "L" + rule.sourceLine());
            assertEquals(144L, rule.template().durationPerUnit());
            assertTrue(rule.template().additionalInputs().isEmpty());
            assertTrue(rule.template().fluidInputsPerUnit().isEmpty());
            assertTrue(rule.template().fluidOutputsPerUnit().isEmpty());
        }
    }

    @Test
    void freezeAndPolarizeRowsPairOverTheSameFeMembers() {
        long freezerRows = countAt(713);
        long polarizerRows = countAt(714);
        assertTrue(freezerRows > 0, "the catalog has Fe members");
        assertEquals(freezerRows, polarizerRows, "each Fe member gets both a freezer and a polarizer row");
        assertTrue(countAt(721) > 0, "the catalog has Steel members");
    }

    @Test
    void ruleIdsAreUniqueAndTheListIsImmutable() {
        Set<String> ids = new HashSet<>();
        for (MaterialTransformationRuleDefinitions.SourceRule rule : all()) {
            assertTrue(ids.add(rule.template().idPrefix().value().path()),
                    "duplicate rule id: " + rule.template().idPrefix().value().path());
        }
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }

    /** sourceLine|input|output|energyType:unitsPerTick|durationPerUnit|map, one row per derived
     * transformation; hard-coded so the expected values do not come from the implementation. */
    private static final List<String> EXPECTED = List.of(
        "658|gt6modern:neodymium|gt6modern:neodymium_magnetic|electricity:128|144|polarizer",
        "713|gt6modern:cast_iron|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:enori|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:iron_compressed|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:iron|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:meteoric_iron|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:meteorite|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:pig_iron|gt6modern:frozen_iron|electricity:128|144|freezer",
        "713|gt6modern:wrought_iron|gt6modern:frozen_iron|electricity:128|144|freezer",
        "714|gt6modern:cast_iron|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:enori|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:iron_compressed|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:iron|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:meteoric_iron|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:meteorite|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:pig_iron|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "714|gt6modern:wrought_iron|gt6modern:iron_magnetic|electricity:16|144|polarizer",
        "721|gt6modern:knightmetal|gt6modern:steel_magnetic|electricity:16|144|polarizer",
        "721|gt6modern:meteoric_steel|gt6modern:steel_magnetic|electricity:16|144|polarizer",
        "721|gt6modern:steel|gt6modern:steel_magnetic|electricity:16|144|polarizer"
        );

    @Test
    void everyDerivedRowMatchesTheExpectedTupleSet() {
        var actual = MaterialTransformationRuleDefinitions.all().stream()
            .map(rule -> rule.sourceLine() + "|" + rule.template().inputMaterial() + "|"
                + rule.template().outputMaterial() + "|"
                + rule.template().energy().energyType().value().path() + ":"
                + rule.template().energy().unitsPerTick() + "|"
                + rule.template().durationPerUnit() + "|" + rule.template().map().value().path())
            .sorted().toList();
        assertEquals(EXPECTED.stream().sorted().toList(), actual,
            "every derived row keeps its source line, input, output, energy, duration and map");
    }
}
