// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.recipe.rule.OtherReplicatorRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class OtherReplicatorSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test
    void sourceRetainsFourteenCallsAndBothOptionalExistenceGates() throws Exception {
        var lines = lines();
        var calls = range(lines, 912, 946).stream().filter(value -> value.contains("RM.Replicator")).toList();
        assertEquals(14, calls.size());
        assertTrue(compact(lines[896]).contains("if(FL.Ender_TE.exists())"));
        assertTrue(compact(lines[932]).contains("if(FL.Redstone_TE.exists())"));
        assertEquals(2, calls.stream().filter(value -> value.contains("FL.Ender")).count());
        assertEquals(12, calls.stream().filter(value -> value.contains("FL.Redstone")).count());
        assertEquals(List.of(0, 1, 2, 3, 4, 5), range(lines, 941, 946).stream()
            .map(value -> Integer.parseInt(value.substring(value.indexOf("ST.tag(") + 7,
                value.indexOf(')', value.indexOf("ST.tag("))))).toList());
    }

    private static String[] lines() throws Exception {
        return JavaSourceSanitizer.stripComments(Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference").resolve(OtherReplicatorRuleDefinitions.LEGACY_SOURCE))).split("\\R");
    }
    private static List<String> range(String[] lines, int first, int last) {
        return java.util.stream.IntStream.rangeClosed(first, last).mapToObj(line -> lines[line - 1]).toList();
    }
    private static String compact(String value) { return value.replaceAll("\\s+", ""); }
}
