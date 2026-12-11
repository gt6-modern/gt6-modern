// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link MaterialBathRuleDefinitions} (zero test references): the Handlers661-728
 * Bath rows. The row set is catalog/fluid-derived (Mana rows appear only when the real fluid exists),
 * so the test pins the row contract, provenance line ranges and the fluid-input shape (one source
 * fluid in, no fluid outputs). */
class MaterialBathRuleDefinitionsTest {
    private static List<MaterialTransformationRuleDefinitions.SourceRule> all() {
        return MaterialBathRuleDefinitions.all();
    }

    private static boolean isPinnedBathLine(int line) {
        return line >= 661 && line <= 669 // wood treatment oils + fish/whale oil
            || line >= 680 && line <= 690 // mana rows (conditional) + astral family
            || Set.of(692, 694, 695, 696).contains(line) // midasium / holy-water rows
            || line >= 698 && line <= 709 // fiery pairs (L and L+1)
            || line >= 715 && line <= 718 // gilded iron + fiery iron
            || line >= 722 && line <= 725 // galvanized steel + fiery steel
            || line == 728; // netherized diamond
    }

    @Test
    void rowsUseTheBathTemplateContract() {
        List<MaterialTransformationRuleDefinitions.SourceRule> rules = all();
        assertEquals(EXPECTED_ROW_COUNT, rules.size(), "the bath row set must not drift");
        for (MaterialTransformationRuleDefinitions.SourceRule rule : rules) {
            assertTrue(isPinnedBathLine(rule.sourceLine()), "unexpected bath line " + rule.sourceLine());
            assertEquals("RM.Bath.add", rule.legacySymbol());
            MaterialRecipeRule template = rule.template();
            assertEquals("bath", template.map().value().path());
            assertEquals(144L, template.durationPerUnit());
            assertEquals(0L, template.energy().unitsPerTick());
            assertTrue(template.additionalInputs().isEmpty());
            assertTrue(template.fluidOutputsPerUnit().isEmpty());
            assertEquals(1, template.fluidInputsPerUnit().size(),
                    "L" + rule.sourceLine() + " must consume exactly the source fluid");
            assertNotEquals(template.inputMaterial(), template.outputMaterial(),
                    "bath must transform the material: L" + rule.sourceLine());
        }
    }

    @Test
    void ruleIdsAreUniqueAndTheListIsImmutable() {
        Set<String> ids = new HashSet<>();
        for (MaterialTransformationRuleDefinitions.SourceRule rule : all()) {
            assertTrue(ids.add(rule.template().idPrefix().value().path()),
                    "duplicate bath rule id: " + rule.template().idPrefix().value().path());
        }
        assertThrows(UnsupportedOperationException.class, () -> all().clear());
    }

    private static final int EXPECTED_ROW_COUNT = 1148;

    /** SHA-256 of the canonical row dump, one row per line, sorted, '\n'-joined:
     * {@code sourceLine|inputMaterial|outputMaterial|fluidId:amountMb|durationPerUnit},
     * sorted with C collation. Recompute with
     * {@code ... | LC_ALL=C sort | awk '{printf "%s%s", (NR>1?"\n":""), $0}' | sha256sum}. */
    private static final String EXPECTED_DIGEST =
        "44668439bf89be44d719bb7101d3daaeb647a51f7a7a994f2c0cbb7bb306a142";

    @Test
    void everyRowMatchesTheLockedCanonicalDigest() throws Exception {
        String canonical = all().stream()
            .map(rule -> {
                var fluid = rule.template().fluidInputsPerUnit().get(0);
                return rule.sourceLine() + "|" + idText(rule.template().inputMaterial()) + "|"
                    + idText(rule.template().outputMaterial()) + "|" + nsText(fluid.fluidId().value()) + ":"
                    + fluid.amountMb() + "|" + rule.template().durationPerUnit();
            })
            .sorted()
            .collect(java.util.stream.Collectors.joining("\n"));
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte value : digest) hex.append(String.format("%02x", value));
        assertEquals(EXPECTED_ROW_COUNT, all().size(), "row count");
        assertEquals(EXPECTED_DIGEST, hex.toString(),
            "every source line, material expansion, fluid, amount and duration is locked by this digest");
    }

    private static String idText(MaterialId material) {
        return material.value().namespace() + ":" + material.value().path();
    }

    private static String nsText(NamespacedId value) {
        return value.namespace() + ":" + value.path();
    }

    @Test
    void representativeRowsCarryTheirExactLegacyTuple() {
        var oakSeedOil = all().stream()
            .filter(rule -> rule.sourceLine() == 661
                && rule.template().inputMaterial().equals(MaterialId.gt6Modern("acacia")))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing L661 acacia row"));
        assertEquals(144L, oakSeedOil.template().durationPerUnit());
        assertEquals(1, oakSeedOil.template().fluidInputsPerUnit().size());
        assertEquals(100L, oakSeedOil.template().fluidInputsPerUnit().get(0).amountMb());
        assertEquals("seed_oil", oakSeedOil.template().fluidInputsPerUnit().get(0).fluidId().value().path());
    }
}
