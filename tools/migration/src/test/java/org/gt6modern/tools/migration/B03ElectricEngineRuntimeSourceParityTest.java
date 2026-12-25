// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class B03ElectricEngineRuntimeSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void sourceEngineRatesAndIndependentPaidPistonContractArePinned()throws Exception {
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(loader.get(831).contains("aClass = MultiTileEntityEngineElectric.class"));
        int[] inputs={32,128,512,2048,8192};
        for(int i=0;i<inputs.length;i++){
            var row=loader.get(832+i);int id=10011+i;
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1304,.*"));
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+inputs[i]+",\\s*NBT_OUTPUT,\\s*"+inputs[i]/2+",.*"));
            assertTrue(row.contains("NBT_WASTE_ENERGY, T, NBT_ENERGY_ACCEPTED, TD.Energy.EU, NBT_ENERGY_EMITTED, TD.Energy.KU"));
        }
        var engine=Files.readString(legacy("gregtech/tileentity/energy/converters/MultiTileEntityEngineElectric.java"));
        for(var token:new String[]{
            "mEmitsEnergy = F, mStopped = F, mActive = F", "mState = 15, mPiston = 0", "mEnergy = 0, mInput = 32, mOutput = 16",
            "if (mActive && aTimer%(32-mState)==0) {mPiston+=1; mPiston&=3;}",
            "long tOutput = (mOutput * (mState + 1)) / 16",
            "tInput = ((mInput * (mState + 1)) / 16) + ((mInput * (mState + 1)) % 16 == 0 ? 0 : 1)",
            "mActive = (mEnergy >= tInput)", "mPiston > 1 ? -tOutput : tOutput, 1, this", "mEnergy -= tInput",
            "(tInput/aSize) + (tInput%aSize!=0?1:0)", "aSide == OPOS[mFacing]", "aSide == mFacing",
            "if (mState != 15) aNBT.setByte(NBT_MODE, mState)", "aNBT.setByte(NBT_PISTON, mPiston)",
            "UT.NBT.setNumber(aNBT, NBT_ENERGY, mEnergy)", "UT.NBT.setBoolean(aNBT, NBT_ACTIVE, mActive)",
            "UT.NBT.setBoolean(aNBT, NBT_ACTIVE_ENERGY, mEmitsEnergy)", "UT.NBT.setBoolean(aNBT, NBT_STOPPED, mStopped)"
        })assertTrue(engine.contains(token),token);
        var root=Files.readString(legacy("gregapi/tileentity/base/TileEntityBase01Root.java"));
        assertTrue(root.contains("Math.abs(aSize) >= getEnergySizeInputMin (aEnergyType, aSide) ? doInject (aEnergyType, aSide, aSize, aAmount, aDoInject ) : aAmount : 0"));
        assertTrue(root.contains("return getEnergySizeInputRecommended(aEnergyType, aSide) / 2;"));
        assertTrue(root.contains("return getEnergySizeInputRecommended(aEnergyType, aSide) * 2;"));
        var localTimer=Files.readString(legacy("gregapi/tileentity/base/TileEntityBase02AdjacentTEBuffer.java"));
        assertTrue(localTimer.contains("protected long mTimer = 0;"));assertTrue(localTimer.contains("mTimer++;"));
        var ticking=Files.readString(legacy("gregapi/tileentity/base/TileEntityBase03TicksAndSync.java"));
        assertTrue(ticking.indexOf("super.updateEntity();")<ticking.indexOf("onTick(mTimer, tIsServerSide)"));
    }
    private static Path legacy(String p){return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java/"+p);}
}
