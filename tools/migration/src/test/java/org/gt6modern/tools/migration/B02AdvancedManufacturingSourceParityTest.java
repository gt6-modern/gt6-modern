// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.B02AdvancedManufacturingRecipes;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Source-side contract for the bounded B01 manufacturing inputs; not upstream acquisition evidence. */
class B02AdvancedManufacturingSourceParityTest {
    private static final String TECHNOLOGICAL = "gregtech/items/MultiItemTechnological.java";

    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void publishedFamiliesRetainPinnedSourceCountsAndDurations() throws Exception {
        assertEquals("3703e40308c8c030763fd6297dea8b210d2a77b1", B02AdvancedManufacturingRecipes.LEGACY_COMMIT);
        assertEquals("src/main/java/" + TECHNOLOGICAL, B02AdvancedManufacturingRecipes.LEGACY_SOURCE);
        var source = lines(TECHNOLOGICAL);
        contains(String.join("\n", source.subList(547, 552)), "ANY.SiO2.mToThis", "OP.dust.mat(tMat, 1)",
            "ST.valid(tDust)", "ANY.Plastic.mToThis", "OP.plate.mat(tMt2, 1)");
        family(source, 551, 30000, 64, "RM.Press.addRecipe2", "16, 64", "IL.Circuit_Plate_Empty.get(1)");
        family(source, 575, 30006, 64, "RM.Press.addRecipe2", "16, 64", "IL.Circuit_Plate_Empty.get(1)",
            "IL.Circuit_Wire_Platinum  .get(1)", "IL.Circuit_Plate_Platinum  .get(1)");
        family(source, 616, 30106, 16, "RM.Press.addRecipeX", "16, 16", "OP.wireFine.mat(MT.Pt",
            "OP.wireFine.mat(MT.Signalum, 1)", "OP.plateGemTiny.mat(MT.RedstoneAlloy, 1)", "IL.Circuit_Part_Ultimate");
        family(source, 691, 30206, 64, "RM.Press.addRecipe2", "16, 64", "IL.Circuit_Plate_Platinum",
            "IL.Circuit_Part_Ultimate   .get(4)", "IL.Circuit_Board_Ultimate");
        family(source, 737, 30306, 64, "RM.Bath.addRecipe1", "0, 64", "IL.Circuit_Board_Ultimate",
            "MT.SolderingAlloy  .liquid(U2, T)", "IL.Circuit_Ultimate");
        family(source, 398, 11003, 128, "RM.Canner.addRecipe1", "16, 128", "IL.Comp_Laser_Gas_Empty.get(1)",
            "MT.Ar", ".gas(U, T)", "IL.Comp_Laser_Gas_Ar.get(1)");
        family(source, 399, 11004, 128, "RM.Canner.addRecipe1", "16, 128", "IL.Comp_Laser_Gas_Empty.get(1)",
            "MT.Kr", ".gas(U, T)", "IL.Comp_Laser_Gas_Kr.get(1)");
        family(source, 400, 11005, 128, "RM.Canner.addRecipe1", "16, 128", "IL.Comp_Laser_Gas_Empty.get(1)",
            "MT.Xe", ".gas(U, T)", "IL.Comp_Laser_Gas_Xe.get(1)");
        family(source, 401, 11006, 128, "RM.Canner.addRecipe1", "16, 128", "IL.Comp_Laser_Gas_Empty.get(1)",
            "MT.HeNe    .gas(U, T)", "IL.Comp_Laser_Gas_HeNe.get(1)");
        family(source, 767, 30501, 16, "RM.Press.addRecipe2", "16, 16", "IL.Processor_Crystal_Empty.get(1)",
            "IL.Circuit_Crystal_Diamond .get(1)", "IL.Processor_Crystal_Diamond .get(1)");
        family(source, 768, 30502, 16, "RM.Press.addRecipe2", "16, 16", "IL.Processor_Crystal_Empty.get(1)",
            "IL.Circuit_Crystal_Ruby    .get(1)", "IL.Processor_Crystal_Ruby    .get(1)");
        family(source, 769, 30503, 16, "RM.Press.addRecipe2", "16, 16", "IL.Processor_Crystal_Empty.get(1)",
            "IL.Circuit_Crystal_Emerald .get(1)", "IL.Processor_Crystal_Emerald .get(1)");
        family(source, 770, 30504, 16, "RM.Press.addRecipe2", "16, 16", "IL.Processor_Crystal_Empty.get(1)",
            "IL.Circuit_Crystal_Sapphire.get(1)", "IL.Processor_Crystal_Sapphire.get(1)");
        assertEquals(Set.of(398, 399, 400, 401, 551, 574, 575, 613, 616, 676, 677, 678, 679, 680, 681, 682, 683, 684, 685, 686, 687, 688, 689, 690, 691, 723, 725, 726, 727, 728, 729, 730, 731, 732, 733, 734, 735, 736, 737, 767, 768, 769, 770), B02AdvancedManufacturingRecipes.all().stream()
            .map(r -> Integer.parseInt(r.id().value().path().split("/")[2].substring(7))).collect(Collectors.toSet()));
        assertEquals(List.of(1L, 4L), at(691).itemInputs().stream().map(i -> i.itemCount()).toList());
    }

    @Test void halfMaterialUnitOfMoltenSolderIs72MbButWholeGasUnitIs1000Mb() throws Exception {
        contains(text("gregapi/data/CS.java"), "U2 = U/2", "long L = 144;");
        var fluids = text("gregapi/data/FL.java");
        contains(fluids, "return createMolten(aMaterial, L, aFluidList)", "STATE_GASEOUS, 1000",
            "aMaterial.liquid(make(rFluid, UT.Code.bindInt(aAmountPerUnit)))",
            "aMaterial.gas   (make(rFluid, UT.Code.bindInt(aAmountPerUnit)))");
        contains(text("gregapi/oredict/OreDictMaterial.java"),
            "UT.Code.units(aMaterialAmount, mLiquidUnit, rFluid.amount, aRoundUp)",
            "UT.Code.units(aMaterialAmount, mGasUnit, rFluid.amount, aRoundUp)");
        assertEquals(144 / 2, at(737).fluidInputs().getFirst().amountMb());
        assertEquals("gt6modern:molten_soldering_alloy", at(737).fluidInputs().getFirst().fluidId().toString());
        for (int line : List.of(398, 399, 400, 401)) {
            assertEquals(1000, at(line).fluidInputs().getFirst().amountMb());
        }
        assertEquals("gt6modern:argon", at(398).fluidInputs().getFirst().fluidId().toString());
        assertEquals("gt6modern:krypton", at(399).fluidInputs().getFirst().fluidId().toString());
        assertEquals("gt6modern:xenon", at(400).fluidInputs().getFirst().fluidId().toString());
        assertEquals("gt6modern:helium_neon", at(401).fluidInputs().getFirst().fluidId().toString());
    }

    @Test void craftingPatternsRetainCircuitCableMaterialAndToolSelectors() throws Exception {
        var source = lines(TECHNOLOGICAL);
        contains(source.get(384), "CR.DEF_REV_NCC", "\"CWM\", \"WGx\", \"MTd\"", "MT.DATA.CABLES_01[2]",
            "OD_CIRCUITS[2]", "OP.plate.dat(MT.Ag)", "OP.screw.dat(MT.StainlessSteel)", "OD.blockGlassColorless");
        contains(source.get(411), "CR.DEF_REV", "\"CWR\", \"WIW\", \"PWC\"", "MT.NeodymiumMagnetic",
            "OP.plateCurved.dat(MT.DATA.Electric_T[5])", "OP.stick.dat(MT.DATA.Electric_T[5])",
            "OP.wireGt05.dat(MT.AnnealedCopper)", "MT.DATA.CABLES_01[5]");
        contains(source.get(764), "CR.DEF_REV", "\"CLC\", \"LBL\", \"CLC\"", "OD_CIRCUITS[6]",
            "IL.Circuit_Plate_Platinum", "IL.Comp_Laser_Gas_HeNe");
        var materials = lines("gregapi/data/MT.java");
        contains(materials.get(3633), "OP.cableGt01.dat(ANY.Cu)");
        contains(materials.get(3636), "OP.cableGt01.dat(Pt)");
        contains(materials.get(3690), "Electric_T", "Cr             , Ti      , Ir");
        var crafting = text("gregapi/util/CR.java");
        contains(crafting, "case 'x':", "OreDictToolNames.wirecutter", "case 'd':", "OreDictToolNames.screwdriver",
            "DEF_REV = DEF|REV", "DEF_REV_NCC = DEF_REV|NO_COLLISION_CHECK");
    }

    @Test void drillTipUsesOreProcessingToolHeadBranchWithBothUnmirroredPatterns() throws Exception {
        var source = lines("gregtech/loaders/a/Loader_Tools.java");
        contains(source.get(308), "toolHeadDrill", "OreProcessing_Tool(MININGDRILL_LV", ",F,F,0,0, null, null",
            "\"PVP\", \"PVP\", \"VhV\"", "\"CVC\", \"CVC\", \"VhV\"",
            "plateCurved.dat(ANY.Steel)", "ANTIMATTER.NOT", "MT.Wood.NOT", "typemin(2)");
        var headBranch = String.join("\n", source.subList(513, 575));
        contains(headBranch, "mToolHeadRecipes", "CR.shaped(tStack, CR.DEF_NCC",
            "mToolHeadRecipes[i][0], mToolHeadRecipes[i][1], mToolHeadRecipes[i][2]",
            "'P', aEvent.mMaterial==MT.Wood?OD.plankWood:plate.dat(aEvent.mMaterial)",
            "'C', plateGem.dat(aEvent.mMaterial)", "'V', mSpecialObjectV");
        assertFalse(headBranch.contains("CR.DEF_MIR"));
        contains(String.join("\n", source.subList(405, 451)), "mToolHeadRecipes = aToolHeadRecipes",
            "mSpecialObjectV = aSpecialObjectV", "aEvent.mMaterial.mToolTypes > 0",
            "mCondition.isTrue(aEvent.mMaterial)", "tStack = aEvent.mPrefix.mat(aEvent.mMaterial, 1)");
        contains(lines("gregapi/data/MT.java").get(1718), "TungstenSteel", ".qual(3, 10.0, 5120, 4)");
        contains(text("gregapi/oredict/OreDictMaterial.java"), "mToolTypes = UT.Code.bind2(aType)");
        contains(text("gregapi/oredict/OreDictMaterialCondition.java"), "return aMaterial.mToolTypes >= mMinType");
        var tungstensteel = RuleMaterialProfiles.require(MaterialId.gt6Modern("tungstensteel"));
        assertFalse(tungstensteel.hasProperty("ANTIMATTER"));
        assertFalse(tungstensteel.materialId().equals(MaterialId.gt6Modern("wood")));
        contains(text("gregapi/util/CR.java"), "case 'h':", "OreDictToolNames.hammer", "DEF_NCC = DEF|NO_COLLISION_CHECK");
    }

    private static void family(List<String> source, int line, int output, long ticks, String... tokens) {
        contains(source.get(line - 1), tokens);
        var recipes = B02AdvancedManufacturingRecipes.all().stream()
            .filter(r -> r.id().value().path().contains("source_%04d/".formatted(line))).toList();
        assertFalse(recipes.isEmpty(), "No published source family at " + line);
        for (var recipe : recipes) {
            assertEquals("gt6modern:standalone_multi_item_technological_" + output, recipe.itemOutputs().getFirst().itemId().toString());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(ticks, recipe.durationTicks());
        }
    }
    private static UniversalProcessingRecipe at(int line) {
        return B02AdvancedManufacturingRecipes.all().stream()
            .filter(r -> r.id().value().path().contains("source_%04d/".formatted(line))).findFirst().orElseThrow();
    }
    private static void contains(String source, String... tokens) {
        for (String token : tokens) assertTrue(source.contains(token), token);
    }
    private static List<String> lines(String path) throws Exception {
        return Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/" + path));
    }
    private static String text(String path) throws Exception { return String.join("\n", lines(path)); }
}
