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
import org.gt6modern.core.recipe.rule.OtherImplosionRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent fixed-source oracle for the 36 ImplosionCompressor calls in Other709-764. */
class OtherImplosionSourceParityTest {
    private static final Pattern SOURCE_ID = Pattern.compile("/source_(\\d{4})/");
    private static final List<Integer> CALL_LINES = List.of(
        711, 712, 713, 714, 717, 718, 719, 720, 723, 724, 725, 726,
        729, 730, 731, 732, 735, 736, 737, 738, 741, 742, 743, 744,
        747, 748, 749, 750, 753, 754, 755, 756, 759, 760, 761, 762);

    @BeforeAll
    static void requireSource() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void sourceContainsExactlyNineFourSelectorFamilies() throws Exception {
        var lines = sourceLines();
        var actual = new ArrayList<Integer>();
        for (int line = 709; line <= 764; line++) {
            if (lines[line - 1].contains("RM.ImplosionCompressor.addRecipeX(")) actual.add(line);
        }
        assertEquals(CALL_LINES, actual);
        for (int family = 0; family < 9; family++) {
            for (int selector = 0; selector < 4; selector++) {
                String call = compact(lines[CALL_LINES.get(family * 4 + selector) - 1]);
                long dust = new long[] {1, 1, 2, 4}[selector];
                long explosive = new long[] {1, 1, 4, 8}[selector];
                String form = new String[] {"plateGem", "gem", "gemFlawless", "gemExquisite"}[selector];
                assertTrue(call.contains("addRecipeX(T,0,256,"), call);
                assertTrue(call.contains("dust.mat(tMat," + dust + ")"), call);
                assertTrue(explosive == 1 ? call.contains(",tTNT,ST.tag(" + selector + ")")
                    : call.contains("ST.mul(" + explosive + ",tTNT),ST.tag(" + selector + ")"), call);
                assertTrue(call.contains(form + ".mat(tOutput,1)"), call);
            }
        }
    }

    @Test
    void sourceRetainsEightAnyGroupsFourteenExplicitMaterialsAndFiveConditionalExplosives() throws Exception {
        var lines = sourceLines();
        assertEquals(List.of("Diamond", "Sapphire", "Emerald", "Amethyst", "Garnet", "Jasper",
                "TigerEye", "Aventurine"),
            List.of(710, 716, 722, 728, 734, 740, 746, 752).stream()
                .map(line -> anyGroup(compact(lines[line - 1]))).toList());
        String array = compact(lines[757]);
        for (String symbol : List.of("Spinel", "BalasRuby", "Topaz", "BlueTopaz", "Tanzanite",
                "Zanite", "Amazonite", "Alexandrite", "Opal", "OnyxRed", "OnyxBlack", "Peridot",
                "Dioptase", "Craponite")) {
            assertTrue(array.contains("MT." + symbol), symbol);
        }
        String explosives = compact(lines[708]);
        assertTrue(explosives.contains("ST.make(Blocks.tnt,8,W)"));
        assertTrue(explosives.contains("IL.IC2_ITNT.get(4)"));
        assertTrue(explosives.contains("IL.Boomstick.get(12)"));
        assertTrue(explosives.contains("IL.Dynamite.get(2)"));
        assertTrue(explosives.contains("IL.Dynamite_Strong.get(1)"));
    }

    @Test
    void reachableDefinitionsRetainEverySourceCallAndOnlyTheOwnedExplosive() {
        var recipes = OtherImplosionRuleDefinitions.all();
        assertTrue(!recipes.isEmpty());
        assertEquals(Set.copyOf(CALL_LINES), recipes.stream().map(recipe -> {
            var matcher = SOURCE_ID.matcher(recipe.id().toString());
            assertTrue(matcher.find(), recipe.id().toString());
            return Integer.parseInt(matcher.group(1));
        }).collect(java.util.stream.Collectors.toSet()));
        assertTrue(recipes.stream().allMatch(recipe -> recipe.itemInputs().size() == 2
            && recipe.itemInputs().get(1).selector() instanceof org.gt6modern.core.recipe.RecipeItemSelector.Item item
            && item.itemId().toString().equals("minecraft:tnt")));
    }

    private static String[] sourceLines() throws Exception {
        Path source = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference")
            .resolve(OtherImplosionRuleDefinitions.LEGACY_SOURCE);
        return JavaSourceSanitizer.stripComments(Files.readString(source)).split("\\R");
    }

    private static String anyGroup(String line) {
        var matcher = Pattern.compile("ANY\\.([A-Za-z0-9_]+)\\.mToThis").matcher(line);
        assertTrue(matcher.find(), line);
        return matcher.group(1);
    }

    private static String compact(String value) {
        return value.replaceAll("\\s+", "");
    }
}
