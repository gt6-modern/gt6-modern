// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.gt6modern.core.machine.OtherLateSpecialtyRuleDefinitions;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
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

    @Test
    void redstoneAlloyCrystalVariantsKeepExactSeedGasMoltenYieldAndDuration() throws Exception {
        String[] lines = sourceLines(OtherLateSpecialtyRuleDefinitions.LEGACY_SOURCE);
        assertEquals("RM.CrystallisationCrucible.addRecipe1(T,16,72000,OM.dust(MT.RedstoneAlloy,U9),FL.array(tFluid,MT.RedstoneAlloy.liquid(35*U9,T)),NF,bouleGt.mat(MT.RedstoneAlloy,1));",
            lines[684].replaceAll("\\s+", ""));
        assertEquals("RM.CrystallisationCrucible.addRecipe1(T,16,648000,OM.dust(MT.RedstoneAlloy),FL.array(FL.mul(tFluid,9),MT.RedstoneAlloy.liquid(35*U,T)),NF,bouleGt.mat(MT.RedstoneAlloy,9));",
            lines[688].replaceAll("\\s+", ""));
        var recipes = OtherLateSpecialtyRuleDefinitions.all().stream()
            .filter(recipe -> recipe.id().toString().contains("/source_0685/")
                || recipe.id().toString().contains("/source_0689/")).toList();
        assertEquals(12, recipes.size());
        var material = MaterialId.gt6Modern("redstone_alloy");
        for (String gas : List.of("helium", "neon", "argon", "krypton", "xenon", "radon")) {
            for (int line : List.of(685, 689)) {
                boolean bulk = line == 689;
                var recipe = recipes.stream().filter(candidate -> candidate.id().toString().equals(
                    "gt6modern:f04/other/late/source_%04d/%s".formatted(line, gas))).findFirst().orElseThrow();
                assertEquals(StarterRecipeMaps.CRYSTALLISATION_CRUCIBLE, recipe.recipeMapId());
                assertEquals(bulk ? 648000 : 72000, recipe.durationTicks());
                assertEquals(16, recipe.energy().unitsPerTick());
                assertEquals(0, recipe.selector());
                var seed = CatalogRecipeFormResolver.resolve(material, bulk ? "dust" : "dust_tiny", 1).orElseThrow();
                assertEquals(1, recipe.itemInputs().size());
                assertEquals(1, recipe.itemInputs().getFirst().itemCount());
                assertTrue(recipe.itemInputs().getFirst().selector().matches(seed, false));
                assertEquals(List.of(CatalogRecipeFormResolver.resolve(material, "boule_gt", bulk ? 9 : 1).orElseThrow()), recipe.itemOutputs());
                assertEquals(List.of(10000), recipe.outputChances());
                assertEquals(List.of(fluid(gas, FluidPhase.GAS, bulk ? 9000 : 1000),
                    fluid("redstone_alloy", FluidPhase.LIQUID, bulk ? 5040 : 560)), recipe.fluidInputs());
                assertEquals(List.of(), recipe.fluidOutputs());
            }
        }
    }

    @Test
    void redstoneAlloyWaterCuttersKeepExactOutputsIncludingTinyDustResidue() throws Exception {
        String[] lines = sourceLines("src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java");
        assertEquals("RM.Cutter.add(newRecipeMapHandlerPrefix(bouleGt,1,FL.mul(tFluids[i],tMultiplier[i]*3*16,1000,T),32,tMultiplier[i]*3*16,0,NF,plateGem,4,NI,NI,T,T,F,tConditionM));",
            lines[643].replaceAll("\\s+", ""));
        assertEquals("RM.Cutter.add(newRecipeMapHandlerPrefix(plateGem,1,FL.mul(tFluids[i],tMultiplier[i]*4*16,1000,T),32,tMultiplier[i]*4*16,0,NF,plateGemTiny,8,NI,NI,F,T,F,tConditionM));",
            lines[636].replaceAll("\\s+", ""));
        var material = MaterialId.gt6Modern("redstone_alloy");
        for (int line : List.of(644, 637)) {
            var recipe = FormingRuleCatalog.all().stream().filter(candidate -> candidate.id().toString().equals(
                "gt6modern:forming/handlers_" + line + "/water/redstone_alloy")).findFirst().orElseThrow();
            boolean boule = line == 644;
            var input = CatalogRecipeFormResolver.resolve(material, boule ? "boule_gt" : "plate_gem", 1).orElseThrow();
            assertEquals(StarterRecipeMaps.CUTTER, recipe.recipeMapId());
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(1, recipe.itemInputs().getFirst().itemCount());
            assertTrue(recipe.itemInputs().getFirst().selector().matches(input, false));
            var outputs = new ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
            outputs.add(CatalogRecipeFormResolver.resolve(material, boule ? "plate_gem" : "plate_gem_tiny", boule ? 4 : 8).orElseThrow());
            if (!boule) outputs.add(CatalogRecipeFormResolver.resolve(material, "dust_tiny", 1).orElseThrow());
            assertEquals(outputs, recipe.itemOutputs());
            assertEquals(boule ? List.of(10000) : List.of(10000, 10000), recipe.outputChances());
            assertEquals(List.of(new FluidVolume(org.gt6modern.core.fluid.FluidId.parse("minecraft:water"), boule ? 192 : 256)), recipe.fluidInputs());
            assertEquals(List.of(), recipe.fluidOutputs());
            assertEquals(boule ? 192 : 256, recipe.durationTicks());
            assertEquals(32, recipe.energy().unitsPerTick());
            assertEquals(org.gt6modern.core.energy.StarterEnergyTypes.KINETIC_ROTATION, recipe.energy().energyType());
        }
    }

    private static String[] sourceLines(String path) throws Exception {
        return JavaSourceSanitizer.stripComments(Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference").resolve(path))).split("\\R");
    }

    private static FluidVolume fluid(String material, FluidPhase phase, long amount) {
        var entry = CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.materialId().equals("gt6modern:" + material) && candidate.phase() == phase)
            .findFirst().orElseThrow();
        return new FluidVolume(entry.id(), amount);
    }

}
