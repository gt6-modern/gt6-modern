// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.machine.LiquidBurningBox;
import org.junit.jupiter.api.*;

class B03LiquidBurningBoxSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void pinnedLiquidRowsAndFuelSemanticsMatchAllTwentyTwoSourceDefinitions()throws Exception{
        var rows=Files.readAllLines(source("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={1402,1411,1412,1403,1404,1405,1406,1410,1407,1408,1409};
        for(int dense=0;dense<2;dense++)for(int i=0;i<ids.length;i++){
            int id=ids[i]+dense*50,line=619+i+dense*14;
            var d=LiquidBurningBox.definition(id).orElseThrow();
            String row=rows.get(line-1);
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1104,.*"));
            assertTrue(row.matches(".*NBT_EFFICIENCY,[ ]*"+d.efficiency()+",[ ]*NBT_OUTPUT,[ ]*"+d.rate()+",.*"));
            assertTrue(row.contains("NBT_FUELMAP, FM.Burn")&&row.contains("NBT_ENERGY_EMITTED, TD.Energy.HU"));
        }
        var legacy=Files.readString(source("gregtech/tileentity/energy/generators/MultiTileEntityGeneratorLiquid.java"));
        for(String expected:List.of("mTank.setCapacity(mRate * 10)","mEnergy -= mRate","mEnergy < mRate * 2",
            "mCooldown = 100","!FL.gas(aFluidToFill)","mBurning || mCooldown > 0 ? null : mTank",
            "return mTank.drain(aMaxDrain, aDoDrain)","SIDES_TOP[aSide]"))assertTrue(legacy.contains(expected),expected);
    }
    private static Path source(String p){return Path.of(System.getProperty("gt6modern.repoRoot"),"legacy-reference/src/main/java",p);}
}
