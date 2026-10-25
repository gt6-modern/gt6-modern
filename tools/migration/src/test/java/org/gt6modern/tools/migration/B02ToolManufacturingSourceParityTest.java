// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02ToolManufacturingSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }
    @Test void bootstrapAndIronHeadPreserveSourcePatternsAndEligibility() throws Exception {
        var source = lines("gregtech/loaders/a/Loader_Tools.java");
        assertTrue(source.get(278).contains("ANY.Stone.mToThis"));
        var stone = source.get(284);
        for (var token : List.of("HARDHAMMER", "CR.DEF_MIR", "\"XX \", \"XXS\", \"XX \"", "rockGt.dat(tRock)"))
            assertTrue(stone.contains(token), token);
        var head = source.get(326);
        for (var token : List.of("toolHeadHammer", "HARDHAMMER", "\"II \", \"IIh\", \"II \"",
                "ANTIMATTER.NOT", "MT.Wood.NOT", "COATED.NOT", "new Nor(WOOD, BOUNCY, STRETCHY)"))
            assertTrue(head.contains(token), token);
        var iron = RuleMaterialProfiles.require(MaterialId.gt6Modern("iron"));
        for (var property : List.of("ANTIMATTER", "COATED", "WOOD", "BOUNCY", "STRETCHY"))
            assertFalse(iron.hasProperty(property), property);
        assertTrue(source.get(332).contains("AdvancedCraftingTool(HARDHAMMER"));
        var handles = String.join("\n", lines("gregapi/recipes/AdvancedCraftingTool.java"));
        assertTrue(handles.contains("mHandleMaterial"));
        assertTrue(handles.contains("mReRegistrations"));
    }
    @Test void wearAndDurabilityAreDerivedFromPinnedMaterialAndToolStats() throws Exception {
        var materials = lines("gregapi/data/MT.java");
        assertTrue(materials.get(581).replace(" ", "").contains(".qual(3,6.0,256,2)"));
        assertTrue(materials.get(1630).replace(" ", "").contains(".qual(1,2.0,16,1)"));
        assertEquals(256, RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("iron")));
        assertEquals(16, RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("stone")));
        var hammer = String.join("\n", lines("gregtech/items/tools/early/GT_Tool_HardHammer.java"));
        assertTrue(hammer.contains("getToolDamagePerContainerCraft"));
        assertTrue(hammer.contains("return 400;"));
        assertTrue(lines("gregapi/item/multiitem/MultiItemTool.java").get(181).contains("mToolDurability"));
    }
    private static List<String> lines(String path) throws Exception {
        return Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/" + path));
    }
}
