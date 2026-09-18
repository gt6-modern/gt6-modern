// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.recipe.rule.OtherMassfabRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class OtherMassfabSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test
    void sourceRetainsTwentyEightFixedCallsAndThirteenMaterialLoopShapes() throws Exception {
        var lines = lines();
        assertEquals(28, range(lines, 898, 928).stream().filter(value -> value.contains("RM.Massfab")).count());
        assertEquals(13, range(lines, 971, 986).stream().filter(value -> value.contains("RM.Massfab")).count());
        assertTrue(compact(lines[896]).contains("if(FL.Ender_TE.exists())"));
        assertTrue(compact(lines[968]).contains("mNeutrons+tMaterial.mProtons>0"));
        assertTrue(compact(lines[968]).contains("TD.Atomic.ELEMENT"));
        assertTrue(compact(lines[968]).contains("TD.Atomic.ANTIMATTER"));
        assertTrue(compact(lines[983]).contains("tMaterial.liquid(U,T)"));
        assertTrue(compact(lines[984]).contains("tMaterial.gas(U,T)"));
        assertTrue(compact(lines[985]).contains("tMaterial.plasma(U,T)"));
    }

    private static String[] lines() throws Exception {
        return JavaSourceSanitizer.stripComments(Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference").resolve(OtherMassfabRuleDefinitions.LEGACY_SOURCE))).split("\\R");
    }
    private static List<String> range(String[] lines, int first, int last) {
        return java.util.stream.IntStream.rangeClosed(first, last).mapToObj(line -> lines[line - 1]).toList();
    }
    private static String compact(String value) { return value.replaceAll("\\s+", ""); }
}
