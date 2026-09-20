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
import org.gt6modern.core.recipe.rule.OtherMiscMixerRuleDefinitions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent fixed-source oracle for Other477-635's 111 direct Mixer calls. */
class OtherMiscMixerSourceParityTest {
    private static final Pattern SOURCE_ID = Pattern.compile("/source_(\\d{4})/");
    private static final List<Integer> CALL_LINES = List.of(
        477, 478, 479, 480, 481, 482, 484, 485, 486, 494,
        497, 498, 499, 502, 503, 504, 506, 507, 508, 511, 512, 513, 516, 517, 518,
        522, 523, 524, 525, 526, 527, 528, 529, 530, 531, 532, 533, 534, 535, 536, 537,
        539, 540, 541, 542, 543, 544, 545, 546, 547, 548, 549, 550, 551, 552, 553, 554,
        556, 557, 559, 560, 561, 562, 564, 565, 567,
        570, 571, 572, 573, 574, 575, 576, 577, 578, 579,
        583, 584, 585, 586, 587, 588, 589, 590, 591,
        596, 597, 598, 599,
        611, 612, 613, 614, 615, 616, 617, 618, 619, 620, 621, 622, 623, 624, 625,
        626, 627, 628, 629, 630, 631, 635);

    @BeforeAll
    static void requireSource() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void sourceContainsExactlyThe111OwnedMixerCalls() throws Exception {
        var lines = sourceLines();
        var actual = new ArrayList<Integer>();
        for (int line = 477; line <= 635; line++) {
            if (lines[line - 1].contains("RM.Mixer")) actual.add(line);
        }
        assertEquals(111, CALL_LINES.size());
        assertEquals(CALL_LINES, actual);
    }

    @Test
    void sourceKeepsAllLoopFamiliesRatiosAndAvailabilityGates() throws Exception {
        var lines = sourceLines();
        assertTrue(compact(lines[474]).contains("for(bytei=0;i<16;i++)"));
        assertTrue(compact(lines[475]).contains("for(FluidStacktDye:DYE_FLUIDS[i])"));
        assertTrue(compact(lines[476]).contains("FL.mul(tDye,3,2,T)"));
        assertTrue(compact(lines[483]).contains("FL.mul(DYE_FLUIDS_CHEMICAL[i],1,9,T)"));
        assertTrue(compact(lines[537]).contains("{MT.NaNO3,MT.KNO3,MT.Niter}"));
        assertTrue(compact(lines[581]).contains("{DYE_FLUIDS_WATER,DYE_FLUIDS_FLOWER,DYE_FLUIDS_CHEMICAL}"));
        assertTrue(compact(lines[609]).contains("{MT.Talc,MT.Redstone}"));
        for (int line : List.of(620, 621, 625, 627, 630)) {
            assertTrue(compact(lines[line - 2]).endsWith("if(FL." + optionalFluid(line) + ".exists())"),
                "missing gate before source line " + line);
        }
        assertTrue(compact(lines[565]).equals("if(FL.Mana_TE.exists())"));
        assertTrue(compact(lines[634]).contains("addRecipe2(F,16,64"));
    }

    @Test
    void definitionsUseOnlyActiveSourceCallsAndDoNotInventUnavailableFluids() {
        var recipes = OtherMiscMixerRuleDefinitions.all();
        var sourceLines = recipes.stream().map(recipe -> {
            var matcher = SOURCE_ID.matcher(recipe.id().toString());
            assertTrue(matcher.find(), recipe.id().toString());
            return Integer.parseInt(matcher.group(1));
        }).collect(java.util.stream.Collectors.toSet());
        assertTrue(Set.copyOf(CALL_LINES).containsAll(sourceLines));
        assertTrue(sourceLines.contains(635), "F is aOptimize=false, not a disabled recipe flag");
        var fluids = CompleteFluidCatalog.loadDefault();
        assertEquals(fluids.resolveLegacyName("Mana_TE").isPresent(), sourceLines.contains(567));
        for (var gate : List.of(new Gate(620, "plantoil"), new Gate(621, "canolaoil"),
                new Gate(625, "liquid_light_oil_2"), new Gate(627, "hotcrudeoil"),
                new Gate(630, "liquid_heavy_oil_2"))) {
            assertEquals(fluids.resolveLegacyName(gate.legacyName()).isPresent(), sourceLines.contains(gate.line()),
                gate.legacyName());
        }
    }

    private static String optionalFluid(int line) {
        return switch (line) {
            case 620 -> "Oil_Plant";
            case 621 -> "Oil_Canola";
            case 625 -> "Oil_Light2";
            case 627 -> "Oil_HotCrude";
            case 630 -> "Oil_Heavy2";
            default -> throw new IllegalArgumentException("not optional: " + line);
        };
    }

    private static String[] sourceLines() throws Exception {
        Path source = Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference")
            .resolve(OtherMiscMixerRuleDefinitions.LEGACY_SOURCE);
        return JavaSourceSanitizer.stripComments(Files.readString(source)).split("\\R");
    }

    private static String compact(String value) {
        return value.replaceAll("\\s+", "");
    }

    private record Gate(int line, String legacyName) {}
}
