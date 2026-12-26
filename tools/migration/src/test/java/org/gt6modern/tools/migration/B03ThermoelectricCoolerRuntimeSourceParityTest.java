// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class B03ThermoelectricCoolerRuntimeSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void sourceCoolerIdentityRateDualThermalPacketAndModeContract()throws Exception{
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(loader.get(983).contains("aClass = MultiTileEntityCoolerElectric.class"));
        int[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++){
            var row=loader.get(984+i);int id=10161+i;
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10161,.*"),row);
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+inputs[i]+",\\s*NBT_OUTPUT,\\s*"+inputs[i]/4+",.*"),row);
            assertTrue(row.contains("NBT_WASTE_ENERGY, T, NBT_ENERGY_ACCEPTED, TD.Energy.EU, NBT_ENERGY_EMITTED, TD.Energy.CU, NBT_ENERGY_EMITTED_2, TD.Energy.HU"));
            assertFalse(row.contains("NBT_MULTIPLIER"));
        }
        var cooler=Files.readString(legacy("gregtech/tileentity/energy/converters/MultiTileEntityCoolerElectric.java"));
        assertTrue(cooler.contains("extends TileEntityBase11Twotypes"));
        var base=Files.readString(legacy("gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java"));
        assertTrue(base.contains("emitsAnyLowerSize() ? 1 : tOutput / 2, tOutput, tOutput * 2"));
        assertTrue(base.contains("public boolean emitsAnyLowerSize() {return F;}"));
        assertTrue(base.contains("aNBT.hasKey(NBT_MULTIPLIER) ? aNBT.getLong(NBT_MULTIPLIER) : 1"));
        var twin=Files.readString(legacy("gregapi/tileentity/energy/TileEntityBase11Twotypes.java"));
        for(var token:new String[]{"aNBT.getLong(NBT_OUTPUT) / 2, aNBT.getLong(NBT_OUTPUT), aNBT.getLong(NBT_OUTPUT) * 2",
            "mConverter.doTwinType(aTimer, this, mFacing, OPOS[mFacing], mMode, mEnergyOUT2)",
            "return !ALONG_AXIS[aSide][mFacing]","return aSide == mFacing","return aSide == OPOS[mFacing]"})assertTrue(twin.contains(token),token);
        var converter=Files.readString(legacy("gregapi/tileentity/behavior/TE_Behavior_Energy_Converter.java"));
        assertTrue(converter.contains("mSizeIrrelevant = TD.Energy.ALL_SIZE_IRRELEVANT.contains(mEnergyOUT.mType)"));
        var method=converter.substring(converter.indexOf("public boolean doTwinType"));
        for(var token:new String[]{"UT.Code.units(mStorage.mEnergy, mEnergyIN.mRec, mEnergyOUT.mRec, F)",
            "Math.min(tOutput, UT.Code.units(mEnergyOUT.mMax, 16, 16-aMode, F))","tOutput >= mEnergyOUT.mMin",
            "tOutput > mEnergyOUT.mMax","emitEnergyToSide(mEnergyOUT.mType, aSide1, 1, tOutput*mMultiplier, aEmitter)",
            "TD.Energy.ALL_SIZE_IRRELEVANT.contains(aEnergyOUT.mType)",
            "emitEnergyToSide(aEnergyOUT.mType, aSide2, 1, tOutput*mMultiplier, aEmitter)",
            "mStorage.mEnergy = Math.max(0, mStorage.mEnergy-UT.Code.units(mEnergyIN.mMax, 16, 16-aMode, T))"})assertTrue(method.contains(token),token);
        String td=Files.readString(legacy("gregapi/data/TD.java"));
        assertTrue(td.lines().anyMatch(line->line.contains("ALL_SIZE_IRRELEVANT")&&line.contains("HU")&&line.contains("CU")));
    }
    private static Path legacy(String p){return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/").resolve(p);}
}
