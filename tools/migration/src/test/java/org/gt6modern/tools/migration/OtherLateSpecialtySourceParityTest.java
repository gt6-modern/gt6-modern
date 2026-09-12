// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.gt6modern.core.recipe.rule.OtherLateSpecialtyRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class OtherLateSpecialtySourceParityTest {
    private static final List<Integer> EXPECTED = List.of(638, 673, 674, 677, 678, 680,
        683, 684, 685, 686, 687, 688, 689, 690, 692, 693, 695, 696, 697, 698, 699, 700,
        701, 702, 703, 704, 705, 706, 767, 768, 769, 770, 771, 773, 913, 930);

    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test
    void everySelectedSourceCallHasAtLeastOneReachableModernRecipe() throws Exception {
        String[] lines = JavaSourceSanitizer.stripComments(Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference").resolve(OtherLateSpecialtyRuleDefinitions.LEGACY_SOURCE))).split("\\R");
        var actual = new ArrayList<Integer>();
        for (int line = 1; line <= lines.length; line++) {
            if (EXPECTED.contains(line) && lines[line - 1].contains("RM.")
                    && lines[line - 1].contains("addRecipe")) actual.add(line);
        }
        assertEquals(EXPECTED, actual);
        assertTrue(lines[671].contains("i < 16"));
        assertTrue(lines[681].contains("MT.He.gas") && lines[681].contains("MT.Rn.gas"));
        assertTrue(lines[765].contains("i < 16") && lines[771].contains("ANY.Steel"));

        var producedLines = new LinkedHashSet<Integer>();
        for (var recipe : OtherLateSpecialtyRuleDefinitions.all()) {
            String id = recipe.id().toString();
            int marker = id.indexOf("source_");
            producedLines.add(Integer.parseInt(id.substring(marker + 7, marker + 11)));
        }
        assertEquals(new LinkedHashSet<>(EXPECTED), producedLines);
    }
}
