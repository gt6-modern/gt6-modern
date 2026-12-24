// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.List;
import org.gt6modern.core.machine.LiquidBurningBox;
import org.junit.jupiter.api.*;

class B03GasBurningBoxSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void pinnedGasRowsAndFuelSemanticsMatchAllTwentyTwoSourceDefinitions()throws Exception{
        var rows=Files.readAllLines(source("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={1602,1611,1612,1603,1604,1605,1606,1610,1607,1608,1609};
        for(int dense=0;dense<2;dense++)for(int i=0;i<ids.length;i++){
            int id=ids[i]+dense*50,line=649+i+dense*14;
            var d=LiquidBurningBox.definition(id).orElseThrow();
            String row=rows.get(line-1);
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1104,.*"));
            assertTrue(row.matches(".*NBT_EFFICIENCY,[ ]*"+d.efficiency()+",[ ]*NBT_OUTPUT,[ ]*"+d.rate()+",.*"));
            assertTrue(row.contains("NBT_FUELMAP, FM.Burn")&&row.contains("NBT_ENERGY_EMITTED, TD.Energy.HU"));
        }
        var legacy=Files.readString(source("gregtech/tileentity/energy/generators/MultiTileEntityGeneratorGas.java"));
        for(String expected:List.of("extends MultiTileEntityGeneratorLiquid","FL.gas(aFluidToFill)",
            "mBurning && !aOnOff","mBurning = F; mCooldown = 0","setAdjacentOnOff","setStateOnOff"))assertTrue(legacy.contains(expected),expected);
    }
    private static Path source(String p){return Path.of(System.getProperty("gt6modern.repoRoot"),"legacy-reference/src/main/java",p);}
}
