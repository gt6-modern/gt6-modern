// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;
import org.gt6modern.core.recipe.rule.WoodBeamFireproofingRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent fixed-source oracle for the canonical F04 beam fireproofing subset. */
class WoodBeamFireproofingSourceParityTest {
    private static final String SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Woods.java";
    private static final Map<Integer, Integer> EXPECTED = Map.ofEntries(
        Map.entry(53, 4), Map.entry(54, 4), Map.entry(55, 4), Map.entry(56, 4), Map.entry(57, 4), Map.entry(58, 1),
        Map.entry(66, 4), Map.entry(67, 4), Map.entry(68, 4), Map.entry(69, 4), Map.entry(70, 4), Map.entry(71, 1),
        Map.entry(77, 4), Map.entry(78, 4), Map.entry(79, 4), Map.entry(80, 4), Map.entry(81, 4), Map.entry(82, 1));

    @BeforeAll
    static void requireLegacy() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void everyCanonicalBeamCallRetainsItsSourceLineAndSupportedVariantCount() throws Exception {
        var source = JavaSourceSanitizer.stripComments(Files.readString(legacy().resolve(SOURCE))).split("\\R");
        for (int line : EXPECTED.keySet()) {
            assertTrue(source[line - 1].contains(line < 74 ? "RM.Laminator" : "RM.Bath"), "source line " + line);
            assertTrue(source[line - 1].contains("BlocksGT.Beam"), "source beam identity " + line);
            assertTrue(source[line - 1].contains("FireProof"), "source fireproof output " + line);
        }

        var counts = new java.util.HashMap<Integer, Integer>();
        var linePattern = Pattern.compile("/source_(\\d{4})(?:/|$)");
        for (var recipe : WoodBeamFireproofingRuleDefinitions.all()) {
            var match = linePattern.matcher(recipe.id().toString());
            assertTrue(match.find(), "Every beam fireproofing recipe retains its exact source line");
            counts.merge(Integer.parseInt(match.group(1)), 1, Integer::sum);
        }
        assertEquals(EXPECTED, counts);
        assertEquals(63, WoodBeamFireproofingRuleDefinitions.all().size());
    }

    private static Path legacy() {
        return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference");
    }
}
