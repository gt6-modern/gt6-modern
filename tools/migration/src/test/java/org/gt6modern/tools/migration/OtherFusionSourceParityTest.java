// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.recipe.rule.OtherFusionRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class OtherFusionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test
    void sourceRetainsEighteenSignedCallsAndIndependentSpecialNumbers() throws Exception {
        var lines = lines();
        var calls = range(lines, 949, 966);
        assertEquals(18, calls.size());
        assertTrue(calls.stream().allMatch(value -> value.contains("RM.Fusion.addRecipe1(F,")));
        assertEquals(16, calls.stream().filter(value -> value.contains("-8192")).count());
        assertEquals(2, calls.stream().filter(value -> compact(value).contains("addRecipe1(F,0,")).count());
        assertTrue(calls.stream().allMatch(value -> value.contains(".setSpecialNumber(")));
        assertTrue(compact(lines[965]).contains("FL.array(MT.W.liquid(U,F),MT.He.gas(16*U,F),MT.He_3.gas(24*U,F),MT.T.gas(24*U,F))"));
        assertTrue(compact(lines[965]).contains("dust.mat(MT.Vb,1)"));
    }

    private static String[] lines() throws Exception {
        return JavaSourceSanitizer.stripComments(Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference").resolve(OtherFusionRuleDefinitions.LEGACY_SOURCE))).split("\\R");
    }
    private static List<String> range(String[] lines, int first, int last) {
        return java.util.stream.IntStream.rangeClosed(first, last).mapToObj(line -> lines[line - 1]).toList();
    }
    private static String compact(String value) { return value.replaceAll("\\s+", ""); }
}
