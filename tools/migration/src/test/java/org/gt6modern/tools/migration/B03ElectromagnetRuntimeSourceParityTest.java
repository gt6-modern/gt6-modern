// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class B03ElectromagnetRuntimeSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void fiveSourceRatesAndActualBipolarContractArePinned()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(863).contains("aClass = MultiTileEntityMagnetElectric.class"));
        int[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++){
            var row=rows.get(864+i);int id=10031+i;
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10031,.*"));
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+inputs[i]+",\\s*NBT_OUTPUT,\\s*"+inputs[i]/2+",.*"));
            assertTrue(row.contains("NBT_WASTE_ENERGY, T, NBT_ENERGY_ACCEPTED, TD.Energy.EU, NBT_ENERGY_EMITTED, TD.Energy.MU"));
        }
        var magnet=Files.readString(legacy("gregtech/tileentity/energy/converters/MultiTileEntityMagnetElectric.java"));
        assertTrue(magnet.contains("extends TileEntityBase11Bipolar"));
        var base=Files.readString(legacy("gregapi/tileentity/energy/TileEntityBase11Bipolar.java"));
        assertTrue(base.contains("mConverter.doBipolar(aTimer, this, mFacing, OPOS[mFacing], mMode)"));
        assertTrue(base.contains("return !ALONG_AXIS[aSide][mFacing]"));
        assertTrue(base.contains("return  ALONG_AXIS[aSide][mFacing]"));
        var converter=Files.readString(legacy("gregapi/tileentity/behavior/TE_Behavior_Energy_Converter.java"));
        var bipolar=converter.substring(converter.indexOf("public boolean doBipolar("),converter.indexOf("public boolean doTwinType("));
        assertTrue(bipolar.contains("UT.Code.units(mStorage.mEnergy, mEnergyIN.mRec, mEnergyOUT.mRec, F)"));
        assertTrue(bipolar.contains("UT.Code.units(mEnergyOUT.mMax, 16, 16-aMode, F)"));
        assertTrue(bipolar.contains("aSidePos, tOutput, mMultiplier, aEmitter"));
        assertTrue(bipolar.contains("aSideNeg,-tOutput, mMultiplier, aEmitter"));
        assertEquals(1,bipolar.split("if \\(mWasteEnergy\\) mStorage.mEnergy =",-1).length-1);
        assertTrue(bipolar.contains("UT.Code.units(mEnergyIN.mMax, 16, 16-aMode, T)"));
        var td=Files.readAllLines(legacy("gregapi/data/TD.java"));
        assertTrue(td.get(123).contains("TagData.createTagData(\"ENERGY.MAGNETIC\", \"MU\""));
        assertTrue(td.get(204).contains("MU"));
        assertTrue(td.get(216).contains("MU"));
    }
    private static Path legacy(String p){return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/"+p);}
}
