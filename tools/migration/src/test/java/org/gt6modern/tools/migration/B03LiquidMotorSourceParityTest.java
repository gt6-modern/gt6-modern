// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B03LiquidMotorSourceParityTest {
    @BeforeAll static void sourceAvailable(){LegacyReferenceAvailability.assumePresent();}
    private static String source(String path)throws Exception{return Files.readString(Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/"+path));}
    @Test void eightLoaderRowsHaveExactRatesAndEngineFuelMap()throws Exception{
        var text=source("gregtech/loaders/b/Loader_MultiTileEntities.java");int[] ids={9147,9146,9145,9148,9149,9197,9198,9199};int[] rates={16,16,24,32,64,128,256,512};
        for(int i=0;i<ids.length;i++){int id=ids[i];var line=text.lines().filter(l->l.contains("Diesel Engine (")&&l.contains(",  "+id+",")).findFirst().orElseThrow();
            assertTrue(line.contains("NBT_FUELMAP, FM.Engine"));assertTrue(line.contains("NBT_EFFICIENCY, 10000"));
            assertTrue(line.matches(".*NBT_OUTPUT,\\s*"+rates[i]+",.*"));assertTrue(line.contains("TD.Energy.RU"));}
    }
    @Test void motorSourceEmitsBeforeBurningAndRetainsWasteAndTankRules()throws Exception{
        var text=source("gregtech/tileentity/energy/generators/MultiTileEntityMotorLiquid.java");
        assertTrue(text.indexOf("mEnergy -= mRate")<text.indexOf("if (mEnergy < mRate * 2 && !mStopped)"));
        assertTrue(text.contains("setCapacity(mRate * 10)"));assertTrue(text.contains("mTanks[1].canFillAll(tRecipe.mFluidOutputs[0])"));
        assertTrue(text.contains("UT.Code.units(tRecipe.getAbsoluteTotalPower(), 10000, mEfficiency, F)"));
        assertTrue(text.contains("if (mActivity.mData == 0) mTanks[0].setEmpty()"));
        assertTrue(text.contains("mTanks[mTanks[1].has() ? 1 : 0].drain"));
        assertTrue(text.contains("FL.gas(mTanks[1]) && !WD.hasCollide"));
    }
    @Test void activityUsesSixtyFourBitHistoryAndStoppedVisualState()throws Exception{
        var text=source("gregapi/tileentity/behavior/TE_Behavior_Active_Trinary.java");
        assertTrue(text.contains("public long mData"));assertTrue(text.contains("mData <<= 1"));assertTrue(text.contains("if (mActive) mData |= 1"));
        assertTrue(text.contains("mData == 0 || aStopped"));assertTrue(text.contains("mData == ~0L"));
    }
}
