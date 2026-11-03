// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;

class B03BrickBurningBoxSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void sourceDefinesBrickRecipeFuelEfficiencyAndSharedSolidSemantics() throws Exception {
        var source=lines("gregtech/loaders/b/Loader_MultiTileEntities.java").get(518);
        for(var value:List.of("1199", "MT.Brick", "NBT_EFFICIENCY,  2500", "NBT_OUTPUT,  16", "FM.Furnace", "\"BBB\", \"BBB\", \"BFB\"", "OP.ingot.dat(MT.Brick)", "OD.craftingFirestarter")) assertTrue(source.contains(value),value);
        var brick=String.join("\n",lines("gregtech/tileentity/energy/generators/MultiTileEntityGeneratorBrick.java"));
        assertTrue(brick.contains("extends MultiTileEntityGeneratorSolid"));
        var solid=String.join("\n",lines("gregtech/tileentity/energy/generators/MultiTileEntityGeneratorSolid.java"));
        for(var value:List.of("mEnergy -= mRate", "mEnergy < mRate * 2", "mOutput1 == null", "WD.oxygen", "TOOL_igniter", "TOOL_extinguisher", "SIDES_TOP[aSide]")) assertTrue(solid.contains(value),value);
        var furnace=String.join("\n",lines("gregapi/recipes/maps/RecipeMapFurnaceFuel.java"));
        assertTrue(furnace.contains("tFuelValue * EU_PER_FURNACE_TICK"));
        var data=String.join("\n",lines("gregapi/load/LoaderItemData.java"));
        assertTrue(data.contains("OD.craftingFirestarter               , ST.make(Items.fire_charge"));
        assertTrue(data.contains("OD.craftingFirestarter               , ST.make(Items.flint_and_steel"));
    }
    private static List<String> lines(String path)throws Exception{return Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"),"legacy-reference/src/main/java",path));}
}
