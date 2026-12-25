// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.fuel.StarterFuelMaps;
import org.gt6modern.core.machine.FluidBedBurningBox;
import org.junit.jupiter.api.*;

class B03FluidBedBurningBoxSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void exactTwentySixSourceRatesAndRules()throws Exception{
        var rows=Files.readAllLines(source("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={9000,9001,9002,9011,9012,9003,9004,9005,9006,9010,9007,9008,9009};
        for(int dense=0;dense<2;dense++)for(int i=0;i<ids.length;i++){
            int id=ids[i]+dense*50,line=678+i+dense*14;
            var d=FluidBedBurningBox.definition(id).orElseThrow();
            String row=rows.get(line-1);
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1104,.*"));
            assertTrue(row.matches(".*NBT_EFFICIENCY,[ ]*"+d.efficiency()+",[ ]*NBT_OUTPUT,[ ]*"+d.rate()+",.*"));
            assertTrue(row.contains("NBT_FUELMAP, FM.FluidBed")&&row.contains("NBT_ENERGY_EMITTED, TD.Energy.HU"));
            assertEquals(Math.max(648,d.rate()),d.capacity());
        }
        assertEquals(26,java.util.stream.IntStream.range(8900,9200).filter(FluidBedBurningBox::supports).count());
        assertEquals(37,StarterFuelMaps.FLUID_BED.entries().size());
        var pet=Files.readAllLines(source("gregapi/data/MT.java")).get(1529-1);
        assertTrue(pet.matches(".*PetCoke\\s*=\\s*coal\\s*\\(\\s*8390, \"Petroleum Coke\".*"),pet);
        var legacy=Files.readString(source("gregtech/tileentity/energy/generators/MultiTileEntityGeneratorFluidBed.java"));
        for(String expected:List.of("Math.max(mRecipes.mMaxFluidInputSize, mRate)","mEnergy -= mRate",
            "mEnergy < mRate * 2","addStackToSlot(1, mOutput1)","mOutput1 == null", "mTank.AS_ARRAY, slot(0)",
            "isRecipeInputEqual(T, F, mTank.AS_ARRAY, slot(0))","mEnergy < mRate) mBurning = F",
            "return mBurning ? null : mTank","aSide == mFacing ? ZL_INTEGER : ACCESSABLE_SLOTS",
            "aSlot == 0 && aSide != mFacing","aSlot == 1 && aSide != mFacing","SIDES_TOP[aSide]"))
            assertTrue(legacy.contains(expected),expected);
    }
    private static Path source(String p){return Path.of(System.getProperty("gt6modern.repoRoot"),"legacy-reference/src/main/java",p);}
}
