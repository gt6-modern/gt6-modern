// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.regex.Pattern;
import org.gt6modern.core.recipe.rule.VanillaFixedMachineRuleDefinitions;
import org.junit.jupiter.api.Test;

class VanillaFixedMachineSourceParityTest {
    private static final Pattern CALL = Pattern.compile("RM\\.(?:Bath|Centrifuge|Chisel|Compressor|Crusher|Electrolyzer|Extruder|Freezer|Hammer|Injector|Juicer|Lathe|Loom|Mixer|Mortar|RollBender|Sharpening|Shredder|Slicer|Squeezer)\\s*\\.addRecipe\\w*|RM\\.(?:biomass|boxunbox|glowstone|ic2_compressor|ic2_extractor|moss|pack|pulverizing|sawing|smash|unbox)\\b");

    @Test
    void ownsTheReviewedCompleteProcessingPartition() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var lines = Files.readAllLines(Path.of("..", "..", "legacy-reference")
            .resolve(VanillaFixedMachineRuleDefinitions.LEGACY_SOURCE));
        var actual = new LinkedHashSet<Integer>();
        for (int i = 0; i < lines.size(); i++) {
            if (CALL.matcher(lines.get(i)).find() && !(i + 1 >= 777 && i + 1 <= 798)) actual.add(i + 1);
        }
        assertEquals(VanillaFixedMachineRuleDefinitions.OWNED_SOURCE_LINES, actual);
        assertEquals(373, actual.size());
        assertEquals(java.util.Set.of(429, 430, 436, 437, 443, 444, 450, 451, 457, 458,
            712, 713, 714, 930, 931, 932,
            913, 914, 915, 916, 917, 918, 919, 920, 921, 922, 923, 924, 925, 926, 927, 934),
            VanillaFixedMachineRuleDefinitions.CONDITIONAL_EXTERNAL_SOURCE_LINES);
        assertEquals(java.util.Set.of(534, 557, 561, 566, 571, 591, 592),
            VanillaFixedMachineRuleDefinitions.DEPRECATED_CARRIER_SOURCE_LINES);
        assertEquals(java.util.Set.of(884),
            VanillaFixedMachineRuleDefinitions.UNAVAILABLE_FLUID_SOURCE_LINES);
        assertEquals(java.util.Set.of(679, 685, 698),
            VanillaFixedMachineRuleDefinitions.UNAVAILABLE_EXTERNAL_ITEM_SOURCE_LINES);
        var classified = new LinkedHashSet<Integer>(VanillaFixedMachineRuleDefinitions.REACHABLE_SOURCE_LINES);
        classified.addAll(VanillaFixedMachineRuleDefinitions.CONDITIONAL_EXTERNAL_SOURCE_LINES);
        classified.addAll(VanillaFixedMachineRuleDefinitions.DEPRECATED_CARRIER_SOURCE_LINES);
        classified.addAll(VanillaFixedMachineRuleDefinitions.UNAVAILABLE_FLUID_SOURCE_LINES);
        classified.addAll(VanillaFixedMachineRuleDefinitions.UNAVAILABLE_EXTERNAL_ITEM_SOURCE_LINES);
        assertEquals(373, classified.size(), "source classifications must be disjoint and exhaustive");
        assertEquals(actual, classified);
    }
}
