// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B03HotFluidGeneratorSourceParityTest {
    @BeforeAll static void sourceAvailable() { LegacyReferenceAvailability.assumePresent(); }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static String source(String path) throws Exception {
        return Files.readString(root().resolve("legacy-reference/src/main/java/" + path));
    }
    @Test void eightLoaderRowsSpecifyHeatAndExactRateEfficiencyAndMaterial() throws Exception {
        var loader = source("gregtech/loaders/b/Loader_MultiTileEntities.java");
        int[] ids = {9103, 9107, 9108, 9109, 9153, 9157, 9158, 9159};
        int[] rates = {16, 128, 128, 256, 64, 512, 512, 1024};
        String[] materials = {"MT.Invar", "ANY.W", "MT.TungstenSteel", "MT.Ta4HfC5"};
        var rows = loader.lines().filter(l -> l.contains("Heat Exchanger (")).toList();
        assertEquals(8, rows.size());
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            var row = rows.stream().filter(l -> l.contains(",  " + id + ",")).findFirst().orElseThrow();
            assertTrue(row.contains("aMat = " + materials[i % 4] + ";"));
            assertTrue(row.contains("NBT_FUELMAP, FM.Hot"));
            assertTrue(row.contains("TD.Energy.HU"));
            assertTrue(row.matches(".*NBT_OUTPUT,\\s*" + rates[i] + ",.*"));
            assertTrue(row.matches(".*NBT_EFFICIENCY,\\s*" + (i % 4 == 2 ? 9000 : 10000) + ",.*"));
        }
    }
    @Test void hotSourceRetainsPartialHeatSoftOutputGateAndFrontByproductWithoutSwitch() throws Exception {
        var hot = source("gregtech/tileentity/energy/generators/MultiTileEntityGeneratorHotFluid.java");
        assertTrue(hot.indexOf("mEnergy -= Math.min(mRate, mEnergy)") < hot.indexOf("if (mEnergy < mRate * 2)"));
        assertTrue(hot.contains("emitEnergyToNetwork(mEnergyTypeEmitted, 1, Math.min(mRate, mEnergy), this)"));
        assertTrue(hot.contains("mTanks[0].setCapacity(mRate * 10)"));
        assertTrue(hot.contains("if (!mTanks[1].has(mRate * 20))"));
        assertTrue(hot.contains("new FluidTankGT(1000), new FluidTankGT()"));
        assertTrue(source("gregapi/fluid/FluidTankGT.java").contains("public FluidTankGT() {mCapacity = Long.MAX_VALUE;}"));
        assertTrue(hot.contains("UT.Code.units(tRecipe.getAbsoluteTotalPower(), 10000, mEfficiency, F)"));
        assertTrue(hot.contains("FL.move(mTanks[1], getAdjacentTank(mFacing))"));
        assertTrue(hot.contains("if (mActivity.mData == 0) mTanks[0].setEmpty()"));
        assertTrue(hot.contains("mTanks[mTanks[1].has() ? 1 : 0].drain"));
        assertTrue(hot.contains("SIDES_BOTTOM_HORIZONTAL"));
        assertTrue(hot.contains("return SIDES_TOP[aSide] && super.isEnergyEmittingTo"));
        assertTrue(hot.contains("box(0, 0, 0, 1, 0.875, 1)"));
        assertTrue(hot.contains("Math.min(10.0F, mRate / 10.0F)"));
        assertFalse(hot.contains("ITileEntitySwitchableOnOff"));
        assertFalse(hot.contains("mStopped"));
    }
    @Test void blazeNoOutputDeclarationRemainsReviewedAbsenceRatherThanNewFuel() throws Exception {
        var fuels = source("gregtech/loaders/b/Loader_Fuels.java");
        assertTrue(fuels.lines().anyMatch(l -> l.contains("FM.Hot") && l.contains("FL.Blaze.make(1)") && l.contains("NF, ZL_IS")));
        assertTrue(source("gregapi/data/FM.java").lines().anyMatch(l -> l.contains(", Hot") && l.endsWith("T, T, T, F, T, F, F)")));
        assertTrue(source("gregapi/recipes/Recipe.java").contains("mNeedsOutputs && aRecipe.mOutputs.length + aRecipe.mFluidOutputs.length <= 0"));
        var reviewed = Files.readString(root().resolve("migration/reviewed/batch-021-fuels.json"));
        assertTrue(reviewed.contains("FM.Hot Blaze row has NF output"));
        assertTrue(reviewed.contains("F06-S2"));
        var resolution = Files.readString(root().resolve("migration/resolutions/020-t128-recipes-fuels.json"));
        assertTrue(resolution.contains("FM.Hot Blaze row has NF output"));
    }
}
