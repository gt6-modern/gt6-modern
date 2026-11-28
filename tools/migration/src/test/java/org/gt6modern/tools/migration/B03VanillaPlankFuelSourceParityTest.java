// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B03VanillaPlankFuelSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }
    @Test void originalWoodPlanksHaveSourceFuelAndAshRules() throws Exception {
        var woods = source("gregapi/load/LoaderWoodDictionary.java");
        for (var name : List.of("MT.WOODS.Oak", "MT.WOODS.Spruce", "MT.WOODS.Birch", "MT.WOODS.Jungle", "MT.WOODS.Acacia", "MT.WOODS.DarkOak"))
            assertTrue(woods.contains(name), name);
        var plank = source("gregapi/wooddict/PlankEntry.java");
        assertTrue(plank.contains("new OreDictItemData(mMaterialPlank, U)"));
        var materials = source("gregapi/data/MT.java");
        assertTrue(materials.contains(".setBurning(Ash, U9)"));
        var fuel = source("gregapi/util/ST.java");
        assertTrue(fuel.contains("if (tBlock.getMaterial() == Material.wood) return 300"));
        var map = source("gregapi/recipes/maps/RecipeMapFurnaceFuel.java");
        for (var fragment : List.of("ST.fuel(aInputs[0])", "FL.Lava.make(0)", "TD.Properties.EXPLOSIVE", "ST.container(aInputs[0], T)", "mTargetBurning", "OM.dust", "tFuelValue * EU_PER_FURNACE_TICK"))
            assertTrue(map.contains(fragment), fragment);
    }
    private static String source(String path) throws Exception {
        return Files.readString(Path.of(System.getProperty("gt6modern.repoRoot"), "legacy-reference/src/main/java", path));
    }
}
