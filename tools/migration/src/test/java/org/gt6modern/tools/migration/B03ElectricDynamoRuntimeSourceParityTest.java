// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class B03ElectricDynamoRuntimeSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void sourceDynamoRatesRearSignedScalarAndTransientRejectedEdge()throws Exception{
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(loader.get(944).contains("aClass = MultiTileEntityDynamoElectric.class"));
        int[] inputs={32,128,512,2048,8192},outputs={22,88,352,1408,5632};
        for(int i=0;i<inputs.length;i++){
            var row=loader.get(945+i);int id=10111+i;
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10111,.*"),row);
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+inputs[i]+",\\s*NBT_OUTPUT,\\s*"+outputs[i]+",.*"),row);
            assertTrue(row.contains("NBT_WASTE_ENERGY, T, NBT_ENERGY_ACCEPTED, TD.Energy.RU, NBT_ENERGY_EMITTED, TD.Energy.EU"));
            assertFalse(row.contains("NBT_MULTIPLIER"));
        }
        var dynamo=Files.readString(legacy("gregtech/tileentity/energy/converters/MultiTileEntityDynamoElectric.java"));
        assertTrue(dynamo.contains("extends TileEntityBase10EnergyConverter"));
        assertTrue(dynamo.contains("isInput (byte aSide) {return mFacing == OPOS[aSide];}"));
        assertTrue(dynamo.contains("isOutput(byte aSide) {return mFacing == aSide;}"));
        var base=Files.readString(legacy("gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java"));
        assertTrue(base.contains("mStopped = F, mNegativeInput = F, oNegativeInput = F"));
        assertTrue(base.contains("mNegativeInput && TD.Energy.ALL_NEGATIVE_ALLOWED.contains(mEnergyIN.mType) && TD.Energy.ALL_NEGATIVE_ALLOWED.contains(mEnergyOUT.mType)"));
        assertTrue(base.contains("if (aDoInject) mNegativeInput = (aSize < 0);"));
        assertTrue(base.indexOf("if (aDoInject) mNegativeInput = (aSize < 0);")<base.indexOf("long tConsumed = mConverter.mEnergyIN.doInject(aSize, aAmount, aDoInject);"));
        var persistence=base.substring(base.indexOf("public void readFromNBT2"),base.indexOf("public void readEnergyBehavior"));
        assertFalse(persistence.contains("mNegativeInput"));assertTrue(persistence.contains("writeEnergyBehavior(aNBT)"));
        assertTrue(base.contains("aNBT.hasKey(NBT_MULTIPLIER) ? aNBT.getLong(NBT_MULTIPLIER) : 1"));
        var stats=Files.readString(legacy("gregapi/tileentity/behavior/TE_Behavior_Energy_Stats.java"));
        assertTrue(stats.contains("mStorage == null || mStorage.mEnergy >= mStorage.mCapacity) return 0"));
        var td=Files.readString(legacy("gregapi/data/TD.java"));
        assertTrue(td.lines().anyMatch(line->line.contains("ALL_NEGATIVE_ALLOWED")&&line.contains("RU")&&line.contains("EU")));
        var converter=Files.readString(legacy("gregapi/tileentity/behavior/TE_Behavior_Energy_Converter.java"));
        var method=converter.substring(converter.indexOf("public boolean doConversion"),converter.indexOf("public boolean doBipolar"));
        for(var token:new String[]{"UT.Code.units(mStorage.mEnergy, mEnergyIN.mRec, mEnergyOUT.mRec, F)",
            "Math.min(tOutput, UT.Code.units(mEnergyOUT.mMax, 16, 16-aMode, F))","tOutput >= mEnergyOUT.mMin",
            "aNegative ? -tOutput*mFactor : tOutput*mFactor, mMultiplier",
            "mStorage.mEnergy = Math.max(0, mStorage.mEnergy-UT.Code.units(mEnergyIN.mMax, 16, 16-aMode, T))"})assertTrue(method.contains(token),token);
    }
    private static Path legacy(String p){return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/").resolve(p);}
}
