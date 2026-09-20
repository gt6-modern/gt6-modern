// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.recipe.rule.OtherEarlyMachineRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent fixed-source inventory for the bounded Other early-machine slice. */
class OtherEarlyMachineSourceParityTest {
    private static final Pattern DIRECT = Pattern.compile("RM\\.(\\w+)\\s*\\.addRecipe(?:1|2|X)\\(");
    private static final List<Integer> LASER_LINES = List.of(149, 151, 153, 154,
        158, 159, 160, 161, 162, 163, 164, 165, 166);
    private static final List<Integer> EARLY_LINES = List.of(
        226, 227, 231, 233, 234, 235, 236, 237, 238,
        240, 241, 242, 243, 244, 245, 247, 249,
        253, 254, 257, 258, 261, 262, 265, 266, 269, 270, 273, 274,
        277, 278, 281, 282, 285, 286, 289, 290, 293, 294, 297, 298, 301, 302,
        306, 307, 308, 311, 312, 315, 316, 317, 318, 319, 322, 323,
        327, 329, 331, 333, 335, 337, 339, 341, 343, 345, 347, 349, 351);

    @BeforeAll
    static void requireSource() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void sourceContainsExactlyTheOwnedThirteenPlusSixtyEightCalls() throws Exception {
        var lines = sourceLines();
        assertEquals(LASER_LINES, directLines(lines, 147, 167));
        assertEquals(EARLY_LINES, directLines(lines, 225, 395));
        assertEquals(13, LASER_LINES.size());
        assertEquals(68, EARLY_LINES.size());

        var owned = new ArrayList<Integer>(LASER_LINES);
        owned.addAll(EARLY_LINES);
        assertEquals(81, owned.size());
        assertEquals(Set.copyOf(owned), OtherEarlyMachineRuleDefinitions.OWNED_SOURCE_LINES);
        assertFalse(owned.stream().anyMatch(line -> line >= 53 && line <= 105));
        assertFalse(owned.stream().anyMatch(line -> line >= 106 && line <= 145));
        assertFalse(owned.stream().anyMatch(line -> line >= 396));
    }

    @Test
    void sourceKeepsAllCallbacksLoopsConditionsAndLiteralUnitFamilies() throws Exception {
        var lines = sourceLines();
        assertTrue(compact(lines[146]).contains("addListener(DYE_OREDICTS_LENS[DYE_INDEX_Green]"));
        assertTrue(compact(lines[147]).contains("ANY.Diamond.mToThis"));
        assertTrue(compact(lines[149]).contains("ANY.Emerald.mToThis"));
        assertTrue(compact(lines[151]).contains("ANY.Sapphire.mToThis")
            && compact(lines[151]).contains("tMat!=MT.Ruby"));
        assertTrue(compact(lines[155]).contains("addListener(DYE_OREDICTS_LENS[DYE_INDEX_Red]"));
        assertTrue(compact(lines[156]).contains("ANY.Cu.mToThis"));

        assertTrue(compact(lines[224]).equals("if(FL.Turpentine.exists()){"));
        assertTrue(compact(lines[225]).startsWith("if(FL.Resin.exists())"));
        assertTrue(compact(lines[226]).startsWith("if(FL.Resin_Spruce.exists())"));
        assertTrue(compact(lines[229]).equals("for(FluidStacktWater:FL.waters(1000)){"));
        assertTrue(compact(lines[250]).contains("ANY.Clay.mToThis")
            && compact(lines[250]).contains("ANY.SiO2.mToThis"));
        assertTrue(compact(lines[313]).contains("ANY.Stone.mToThis")
            && compact(lines[313]).contains("ANY.Calcite.mToThis")
            && compact(lines[313]).contains("tRock!=MT.Concrete")
            && compact(lines[313]).contains("!tRock.mReRegistrations.contains(ANY.Calcite)")
            && compact(lines[313]).contains("ANY.Ash.mToThis"));
        assertTrue(compact(lines[320]).contains("ANY.Iron.mToThis"));
        assertTrue(compact(lines[305]).contains("OM.dust(MT.Indigo,U9)")
            && compact(lines[305]).contains("FL.mul(tWater,L,1000,T)")
            && compact(lines[305]).contains("FL.make(\"indigo\",L)"));
        assertTrue(compact(lines[306]).contains("OM.dust(MT.Indigo,U4)")
            && compact(lines[306]).contains("9*L/4"));
        assertTrue(compact(lines[307]).contains("OM.dust(MT.Indigo)")
            && compact(lines[307]).contains("9*L"));
        assertTrue(compact(lines[326]).contains("MT.Asphalt.liquid(U,T)"));
    }

    @Test
    void onlyTheTwoForeignResinRowsAreConditionallyUnavailable() {
        var fluids = CompleteFluidCatalog.loadDefault();
        assertTrue(fluids.resolveLegacyName("resin").isEmpty());
        assertTrue(fluids.resolveLegacyName("spruceresin").isEmpty());
        assertTrue(fluids.resolveLegacyName("turpentine").isEmpty());
        assertEquals(Set.of(226, 227), OtherEarlyMachineRuleDefinitions.CONDITIONAL_UNAVAILABLE_SOURCE_LINES);
        assertEquals(OtherEarlyMachineRuleDefinitions.OWNED_SOURCE_LINES.stream()
                .filter(line -> !Set.of(226, 227).contains(line))
                .filter(line -> !OtherEarlyMachineRuleDefinitions.GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES.contains(line))
                .collect(java.util.stream.Collectors.toSet()),
            OtherEarlyMachineRuleDefinitions.REACHABLE_SOURCE_LINES);
    }

    @Test
    void gt6OwnedBlockRowsRemainTrackedSeparatelyWithExactDyeMetadata() throws Exception {
        assertEquals(Set.of(322, 323, 327, 329, 331, 333, 335, 337, 339, 341, 343, 345, 347, 349, 351),
            OtherEarlyMachineRuleDefinitions.GT6_VARIANT_OUTPUT_PENDING_SOURCE_LINES);
        assertEquals(Set.of(322, 323), OtherEarlyMachineRuleDefinitions.CONCRETE_OUTPUT_BY_SOURCE_LINE.keySet());
        var source = sourceLines();
        assertTrue(source[321].contains("BlocksGT.ConcreteReinforced")
            && source[321].contains("DYE_INDEX_LightGray"));
        assertTrue(source[322].contains("BlocksGT.Concrete")
            && source[322].contains("DYE_INDEX_LightGray"));
        assertEquals("gray", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(327));
        assertEquals("white", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(329));
        assertEquals("black", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(331));
        assertEquals("gray", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(333));
        assertEquals("lightgray", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(335));
        assertEquals("lightblue", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(337));
        assertEquals("lime", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(339));
        assertEquals("green", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(341));
        assertEquals("red", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(343));
        assertEquals("yellow", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(345));
        assertEquals("orange", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(347));
        assertEquals("pink", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(349));
        assertEquals("brown", OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.get(351));

        for (var entry : OtherEarlyMachineRuleDefinitions.ASPHALT_COLOR_BY_SOURCE_LINE.entrySet()) {
            String sourceToken = switch (entry.getValue()) {
                case "lightgray" -> "DYE_INDEX_LightGray";
                case "lightblue" -> "DYE_INDEX_LightBlue";
                default -> "DYE_INDEX_" + Character.toUpperCase(entry.getValue().charAt(0))
                    + entry.getValue().substring(1);
            };
            assertTrue(source[entry.getKey() - 1].contains(sourceToken),
                "source line " + entry.getKey() + " must keep " + sourceToken);
        }
    }

    private static List<Integer> directLines(String[] source, int first, int last) {
        var result = new ArrayList<Integer>();
        for (int line = first; line <= last; line++) {
            if (DIRECT.matcher(source[line - 1]).find()) result.add(line);
        }
        return List.copyOf(result);
    }

    private static String[] sourceLines() throws Exception {
        Path source = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference")
            .resolve(OtherEarlyMachineRuleDefinitions.LEGACY_SOURCE);
        return JavaSourceSanitizer.stripComments(Files.readString(source)).split("\\R");
    }

    private static String compact(String value) {
        return value.replaceAll("\\s+", "");
    }
}
