// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.machine.ElectricHeaterActivity;
import org.junit.jupiter.api.*;

class B03ElectricHeaterSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void pinnedHeaterRowsAndActivityContactSourceContract()throws Exception{
        var rows=Files.readAllLines(source("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        long[] input={32,128,512,2048,8192};
        for(int i=0;i<input.length;i++){
            int id=10001+i;String row=rows.get(817+i-1);
            assertTrue(ElectricHeaterActivity.supports(id,"MultiTileEntityHeaterElectric"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10001,.*"),row);
            assertTrue(row.matches(".*NBT_INPUT,[ ]*"+input[i]+",[ ]*NBT_OUTPUT,[ ]*"+input[i]/2+",.*"),row);
            assertTrue(row.contains("NBT_WASTE_ENERGY, T")&&row.contains("NBT_ENERGY_ACCEPTED, TD.Energy.EU")
                &&row.contains("NBT_ENERGY_EMITTED, TD.Energy.HU"));
        }
        var heater=Files.readString(source("gregtech/tileentity/energy/converters/MultiTileEntityHeaterElectric.java"));
        assertTrue(heater.contains("if (mActivity.mState>0) UT.Entities.applyHeatDamage(aEntity, Math.min(10.0F, mConverter.mEnergyOUT.mRec / 10.0F))"));
        var converter=Files.readString(source("gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java"));
        for(String expr:List.of("mActivity.mActive = mConverter.doConversion","mActivity.check(mStopped)",
            "mActivity.save(aNBT)","return aSide != mFacing","return aSide == mFacing"))
            assertTrue(converter.contains(expr),expr);
        var behavior=Files.readString(source("gregapi/tileentity/behavior/TE_Behavior_Energy_Converter.java"));
        for(String expr:List.of("mCanEmitEnergy = (tOutput >= mEnergyOUT.mMin)","return mOverloaded = T","return mCanEmitEnergy"))
            assertTrue(behavior.contains(expr),expr);
        var trinary=Files.readString(source("gregapi/tileentity/behavior/TE_Behavior_Active_Trinary.java"));
        for(String expr:List.of("mData <<= 1","if (mActive) mData |= 1","mData == 0 || aStopped","mData == ~0L"))
            assertTrue(trinary.contains(expr),expr);
        // Pinned save is a read, not a write; intended modern persistence differs (D200).
        String save=trinary.substring(trinary.indexOf("public void save"),trinary.indexOf("public boolean check"));
        assertTrue(save.contains("mActive = aNBT.getBoolean(NBT_ACTIVE)"));
        assertTrue(save.contains("mData = aNBT.getLong(NBT_ACTIVE_DATA)"));
        assertFalse(save.contains("setBoolean"));assertFalse(save.contains("setLong"));
    }
    private static Path source(String p){return Path.of(System.getProperty("gt6modern.repoRoot"),"legacy-reference/src/main/java",p);}
}
