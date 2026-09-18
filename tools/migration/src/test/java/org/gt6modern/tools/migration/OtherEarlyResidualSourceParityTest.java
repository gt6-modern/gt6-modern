// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.recipe.rule.OtherEarlyResidualRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent fixed-source oracle for the 28 residual Other109-218 calls. */
class OtherEarlyResidualSourceParityTest {
    private static final Pattern SOURCE_ID = Pattern.compile("/source_(\\d{4})/");
    private static final List<Integer> CALL_LINES = List.of(
        109, 110, 111, 114, 115, 116, 117, 122, 123, 126, 127,
        139, 185, 186, 187, 189, 190, 193, 196, 199, 202, 204,
        207, 209, 212, 214, 217, 218);
    private static final Set<Integer> EXCLUDED = Set.of(
        129, 130, 142, 149, 151, 153, 154, 158, 159, 160, 161, 162, 163, 164, 165, 166,
        170, 171, 175, 178, 181, 183, 184);

    @BeforeAll
    static void requireSource() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void sourceKeepsTheExact28OwnedCallSitesAndTheirMachineFamilies() throws Exception {
        var lines = sourceLines();
        assertEquals(28, CALL_LINES.size());
        assertEquals(CALL_LINES, List.copyOf(OtherEarlyResidualRuleDefinitions.OWNED_SOURCE_LINES).stream()
            .sorted().toList());
        for (int line : CALL_LINES) {
            String compact = compact(lines[line - 1]);
            assertTrue(compact.contains(expectedToken(line)), "source line " + line + ": " + compact);
        }
        assertTrue(EXCLUDED.stream().noneMatch(OtherEarlyResidualRuleDefinitions.OWNED_SOURCE_LINES::contains));
    }

    @Test
    void sourcePreservesListenerLoopsMaterialFractionsAndSelectors() throws Exception {
        var lines = sourceLines();
        assertTrue(compact(lines[134]).contains("for(bytei=0;i<16;i++)"));
        assertTrue(compact(lines[137]).contains("FL.waters(L)"));
        assertTrue(compact(lines[138]).contains("FL.mul(DYE_FLUIDS_WATER[aIndex],3,2,F)"));
        assertTrue(compact(lines[184]).contains("FL.Latex.make(L/2)"));
        assertTrue(compact(lines[186]).contains("FL.Latex.make(L)")
            && compact(lines[186]).contains("FL.Glue.make(250)"));
        assertTrue(compact(lines[192]).contains("OM.dust(MT.Basalz,U9)"));
        assertTrue(compact(lines[198]).contains("ST.tag(10)"));
        assertTrue(compact(lines[201]).contains("MT.Glyceryl.fluid(U9,T)"));
        assertTrue(compact(lines[206]).contains("MT.Glyceryl.fluid(U4,T)"));
        assertTrue(compact(lines[211]).contains("MT.Glyceryl.fluid(U,T)"));
        assertTrue(compact(lines[216]).contains("ST.amount(8,aEvent.mStack)"));
    }

    @Test
    void sourceConstantsFixDyeLatexAndDistilledWaterVolumes() throws Exception {
        var constants = sourceLines("src/main/java/gregapi/data/CS.java");
        assertTrue(compact(constants[128]).contains("publicstaticfinallongL=144;"));
        var fluids = sourceLines("src/main/java/gregtech/loaders/a/Loader_Fluids.java");
        assertTrue(compact(fluids[120]).contains("DYE_FLUIDS_WATER[i]")
            && compact(fluids[120]).contains("FL.create(\"dye.watermixed.\"")
            && compact(fluids[120]).endsWith(",L));"));
        var fluidHelpers = sourceLines("src/main/java/gregapi/data/FL.java");
        assertTrue(compact(fluidHelpers[686]).contains("waters(longaWater)"));
        assertTrue(compact(fluidHelpers[687]).contains("waters(longaWater,longaDistilled)"));
        assertTrue(compact(fluidHelpers[687]).contains("waters(aWater,aDistilled,aWater)"));
        assertTrue(compact(fluidHelpers[688]).contains("FL.DistW.make(aDistilled)"));
    }

    @Test
    void definitionsAreLimitedToOwnedSourceLines() {
        for (var recipe : OtherEarlyResidualRuleDefinitions.all()) {
            var matcher = SOURCE_ID.matcher(recipe.id().toString());
            assertTrue(matcher.find(), recipe.id().toString());
            assertTrue(OtherEarlyResidualRuleDefinitions.OWNED_SOURCE_LINES.contains(
                Integer.parseInt(matcher.group(1))), recipe.id().toString());
        }
    }

    private static String expectedToken(int line) {
        if (Set.of(109, 110, 111, 114, 115, 116, 117, 122, 139, 189, 193, 196, 202, 207, 212)
                .contains(line)) return "RM.Mixer";
        if (Set.of(123, 126, 127).contains(line)) return "RM.Injector";
        return switch (line) {
            case 185 -> "RM.Juicer";
            case 186 -> "RM.Squeezer";
            case 187 -> "RM.Centrifuge";
            case 190 -> "RM.Laminator";
            case 199, 217, 218 -> "RM.Loom";
            case 204, 209, 214 -> "RM.Bath";
            default -> throw new IllegalArgumentException("unexpected line " + line);
        };
    }

    private static String[] sourceLines() throws Exception {
        return sourceLines(OtherEarlyResidualRuleDefinitions.LEGACY_SOURCE);
    }

    private static String[] sourceLines(String relativePath) throws Exception {
        Path source = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference")
            .resolve(relativePath);
        return JavaSourceSanitizer.stripComments(Files.readString(source)).split("\\R");
    }

    private static String compact(String value) {
        return value.replaceAll("\\s+", "");
    }
}
