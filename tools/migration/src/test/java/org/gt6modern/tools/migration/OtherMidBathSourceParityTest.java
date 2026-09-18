// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.gt6modern.core.recipe.rule.OtherMidBathRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent oracle for Loader_Recipes_Other L396-476's active machine calls. */
class OtherMidBathSourceParityTest {
    private static final Pattern DIRECT = Pattern.compile("RM\\.(\\w+)\\s*\\.addRecipe(?:1|2|X)\\(");
    private static final List<Integer> ACTIVE = List.of(
        420, 424, 426, 427, 428, 429, 430, 431, 432, 433, 434, 435,
        439, 440, 441, 442, 450, 451, 452, 453, 455, 456, 457, 458,
        461, 462, 463, 467, 468, 469, 470, 471, 472);

    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void ownsExactlyTheThirtyThreeActiveMachineCalls() throws Exception {
        String[] source = sourceLines();
        var actual = new ArrayList<Integer>();
        for (int line = 396; line <= 476; line++) {
            if (DIRECT.matcher(source[line - 1]).find()) actual.add(line);
        }
        assertEquals(ACTIVE, actual);
        assertEquals(Set.copyOf(ACTIVE), OtherMidBathRuleDefinitions.OWNED_SOURCE_LINES);
    }

    @Test void sourceLocksSelectorsFluidFractionsAndStateLoops() throws Exception {
        String[] source = sourceLines();
        assertTrue(compact(source[419]).contains("Items.paper,1,W")
            && compact(source[419]).contains("Shape_Slicer_Grid.get(0)")
            && compact(source[419]).contains("plateTiny.mat(MT.Paper,9)"));
        assertTrue(compact(source[422]).equals("if(FL.Mana_TE.exists()){"));
        assertTrue(compact(source[423]).contains("Blocks.dirt,1,1")
            && compact(source[423]).contains("Blocks.dirt,1,2"));
        assertTrue(compact(source[427]).contains("Blocks.dirt,1,2")
            && compact(source[427]).contains("Blocks.mycelium,1,0"));
        assertTrue(compact(source[429]).contains("Blocks.stained_glass,1,W")
            && compact(source[429]).contains("Blocks.sand,1,0"));
        assertTrue(compact(source[438]).contains("Items.paper,2,W")
            && compact(source[438]).contains("ST.tag(2)")
            && compact(source[438]).contains("FL.Glue.make(125)"));
        assertTrue(compact(source[441]).contains("Items.paper,5,W")
            && compact(source[441]).contains("ST.tag(5)")
            && compact(source[441]).contains("FL.Glue.make(500)"));
        assertTrue(compact(source[448]).contains("for(bytei=0;i<16;i++)")
            && compact(source[448]).contains("DYE_FLUIDS[i]"));
        assertTrue(compact(source[449]).contains("BlocksGT.CFoam")
            && compact(source[449]).contains("FL.mul(tDye,1,24,T)"));
        assertTrue(compact(source[454]).contains("BlocksGT.CFoam")
            && compact(source[454]).contains("mSlabs[0]")
            && compact(source[454]).contains("FL.mul(tDye,1,48,T)"));
        assertTrue(compact(source[456]).contains("BlocksGT.Concrete")
            && compact(source[456]).contains("mSlabs[0]")
            && compact(source[456]).contains("FL.mul(tDye,1,48,T)"));
        assertTrue(compact(source[457]).contains("BlocksGT.ConcreteReinforced")
            && compact(source[457]).contains("mSlabs[0]")
            && compact(source[457]).contains("FL.mul(tDye,1,48,T)"));
        assertTrue(compact(source[459]).contains("tRegistry!=null")
            && compact(source[459]).contains("j<16"));
        assertTrue(compact(source[460]).contains("getItem(32452+j)")
            && compact(source[460]).contains("FL.mul(tDye,1,144,T)")
            && compact(source[460]).contains("getItem(32452+i)"));
        assertTrue(compact(source[461]).contains("getItem(32468+j)")
            && compact(source[461]).contains("getItem(32468+i)"));
        assertTrue(compact(source[462]).contains("getItem(32484+j)")
            && compact(source[462]).contains("getItem(32484+i)"));
        assertTrue(compact(source[466]).contains("DYE_INDEX_Green")
            && compact(source[466]).contains("BlocksGT.Grass,1,0"));
        assertTrue(compact(source[471]).contains("DYE_INDEX_Brown")
            && compact(source[471]).contains("BlocksGT.Grass,1,5"));
    }

    private static String[] sourceLines() throws Exception {
        Path source = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference")
            .resolve(OtherMidBathRuleDefinitions.LEGACY_SOURCE);
        return JavaSourceSanitizer.stripComments(Files.readString(source)).split("\\R");
    }

    private static String compact(String value) { return value.replaceAll("\\s+", ""); }
}
