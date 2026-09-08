// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.LegacyShape;
import org.gt6modern.core.recipe.rule.MaterialFormConversionRule.PrefixConversion;
import org.junit.jupiter.api.Test;

/** Locks the D086 minimal prefix x material-set DSL for the 64 T120 source calls. */
class HandlerCraftingRuleCatalogTest {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();

    @Test
    void catalogOwnsExactlyTheSixtyFourPinnedSourceLines() {
        List<MaterialFormConversionRule> rules = HandlerCraftingRuleCatalog.rules();
        assertEquals(64, rules.size());
        assertEquals(64, rules.stream().map(MaterialFormConversionRule::id).distinct().count());
        assertEquals(64, rules.stream().map(MaterialFormConversionRule::legacySourceLine).distinct().count());
        assertTrue(rules.stream().allMatch(rule ->
            rule.legacySourcePath().equals(HandlerCraftingRuleCatalog.LEGACY_SOURCE)));
        assertTrue(rules.stream().noneMatch(MaterialFormConversionRule::autoCraftable));
        assertEquals(26, rules.stream().filter(rule ->
            rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_1_TO_Y).count());
        assertEquals(38, rules.stream().filter(rule ->
            rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_X_TO_Y).count());

        Set<Integer> expected = java.util.stream.IntStream.rangeClosed(552, 612)
            .filter(line -> line != 575)
            .boxed()
            .collect(Collectors.toSet());
        expected.addAll(Set.of(615, 616, 624, 625));
        assertEquals(expected, rules.stream()
            .map(MaterialFormConversionRule::legacySourceLine)
            .collect(Collectors.toSet()));
    }

    @Test
    void directTaggedAndWirePlansPreservePinnedCountsAndDirections() {
        Map<Integer, MaterialFormConversionRule> rules = HandlerCraftingRuleCatalog.rules().stream()
            .collect(Collectors.toMap(MaterialFormConversionRule::legacySourceLine, Function.identity()));

        assertEquals(
            List.of(new PrefixConversion("ore_raw", 1, "gem", 1)),
            rules.get(552).resolvePrefixConversions(CONTENT)
        );
        assertEquals(
            List.of(new PrefixConversion("ingot", 9, "block_ingot", 1)),
            rules.get(587).resolvePrefixConversions(CONTENT)
        );

        List<PrefixConversion> standard = rules.get(615).resolvePrefixConversions(CONTENT);
        assertEquals(59, standard.size());
        assertTrue(standard.contains(new PrefixConversion("ore", 1, "ore_raw", 1)));
        assertTrue(standard.contains(new PrefixConversion("ore_netherrack", 1, "ore_raw", 1)));
        assertFalse(standard.stream().anyMatch(conversion -> conversion.inputForm().equals("ore_raw")));

        assertEquals(3, rules.get(616).resolvePrefixConversions(CONTENT).size());
        assertTrue(rules.get(616).resolvePrefixConversions(CONTENT).contains(
            new PrefixConversion("ore_dense", 1, "ore_raw", 2)
        ));

        List<PrefixConversion> packedWires = rules.get(624).resolvePrefixConversions(CONTENT);
        assertEquals(27, packedWires.size());
        assertTrue(packedWires.contains(new PrefixConversion("wire_gt01", 9, "wire_gt09", 1)));
        assertFalse(packedWires.contains(new PrefixConversion("wire_gt01", 10, "wire_gt10", 1)));

        List<PrefixConversion> unpackedWires = rules.get(625).resolvePrefixConversions(CONTENT);
        assertEquals(34, unpackedWires.size());
        assertTrue(unpackedWires.contains(new PrefixConversion("wire_gt16", 1, "wire_gt01", 16)));
    }

    @Test
    void expansionUsesTheExactInputOutputVariantIntersection() {
        MaterialFormConversionRule ingotToNuggets = HandlerCraftingRuleCatalog.rules().stream()
            .filter(rule -> rule.legacySourceLine() == 560)
            .findFirst()
            .orElseThrow();
        Set<MaterialId> expected = CONTENT.variants().entrySet().stream()
            .filter(entry -> entry.getValue().containsAll(Set.of("ingot", "nugget")))
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet());
        var expanded = ingotToNuggets.expand(CONTENT);
        assertEquals(expected.size(), expanded.size());
        assertEquals(expected, expanded.stream()
            .map(MaterialFormConversionRule.ExpandedConversion::materialId)
            .collect(Collectors.toSet()));
        assertTrue(expanded.stream().allMatch(recipe ->
            recipe.inputCount() == 1 && recipe.outputCount() == 9));
    }

    @Test
    void runtimeAddsExactlyTheSevenUnambiguousDirectOneToYFamilies() {
        Map<Integer, PrefixConversion> conversions = HandlerCraftingRuleCatalog.runtimeRules().stream()
            .filter(rule -> rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_1_TO_Y)
            .collect(Collectors.toMap(
                MaterialFormConversionRule::legacySourceLine,
                rule -> rule.resolvePrefixConversions(CONTENT).getFirst()
            ));

        assertEquals(Map.of(
            562, new PrefixConversion("billet", 1, "nugget", 6),
            565, new PrefixConversion("dust_tiny", 1, "dust_div72", 8),
            566, new PrefixConversion("dust_small", 1, "dust_div72", 18),
            567, new PrefixConversion("block_raw", 1, "ore_raw", 9),
            572, new PrefixConversion("block_gem", 1, "gem", 9),
            573, new PrefixConversion("block_plate", 1, "plate", 9),
            574, new PrefixConversion("block_plate_gem", 1, "plate_gem", 9)
        ), conversions);
        assertEquals(45, HandlerCraftingRuleCatalog.runtimeRules().size());
    }

    @Test
    void everyDirectOneToYPrefixWithMultipleSourceOutputsRemainsExcluded() {
        Set<String> ambiguousInputs = Set.of(
            "ore_raw", "crushed", "crushed_purified", "crushed_centrifuged",
            "ingot", "dust", "block_dust", "block_ingot"
        );

        Set<String> runtimeOneToYInputs = HandlerCraftingRuleCatalog.runtimeRules().stream()
            .filter(rule -> rule.legacyShape() == LegacyShape.ADVANCED_CRAFTING_1_TO_Y)
            .flatMap(rule -> rule.resolvePrefixConversions(CONTENT).stream())
            .map(PrefixConversion::inputForm)
            .collect(Collectors.toSet());

        assertTrue(java.util.Collections.disjoint(ambiguousInputs, runtimeOneToYInputs));
        assertFalse(runtimeOneToYInputs.stream().anyMatch(input -> input.startsWith("wire_gt")));
    }

    @Test
    void rawGemAndPlatePackingPairsConserveOneBlockWorthOfMaterial() {
        Map<Integer, PrefixConversion> conversions = HandlerCraftingRuleCatalog.rules().stream()
            .filter(rule -> Set.of(567, 572, 573, 604, 606, 607).contains(rule.legacySourceLine()))
            .collect(Collectors.toMap(
                MaterialFormConversionRule::legacySourceLine,
                rule -> rule.resolvePrefixConversions(CONTENT).getFirst()
            ));

        assertConservingRoundTrip(conversions.get(604), conversions.get(567));
        assertConservingRoundTrip(conversions.get(606), conversions.get(572));
        assertConservingRoundTrip(conversions.get(607), conversions.get(573));
    }

    @Test
    void invalidPlansFailClosed() {
        assertThrows(IllegalArgumentException.class, () -> new PrefixConversion(
            "ingot", 0, "nugget", 9
        ));
        var missingForm = new MaterialFormConversionRule(
            "missing-form",
            HandlerCraftingRuleCatalog.LEGACY_SOURCE,
            1,
            LegacyShape.ADVANCED_CRAFTING_X_TO_Y,
            new MaterialFormConversionRule.Direct(new PrefixConversion(
                "not_a_form", 1, "nugget", 1
            )),
            MaterialFormConversionRule.MaterialSetPolicy.REGISTERED_INPUT_AND_OUTPUT,
            false
        );
        assertThrows(IllegalStateException.class, () -> missingForm.expand(CONTENT));
    }


    private static void assertConservingRoundTrip(PrefixConversion pack, PrefixConversion unpack) {
        assertEquals(pack.outputForm(), unpack.inputForm());
        assertEquals(pack.inputForm(), unpack.outputForm());
        assertEquals(pack.inputCount() * unpack.inputCount(), pack.outputCount() * unpack.outputCount());
    }
}
