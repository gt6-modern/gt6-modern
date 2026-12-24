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
    @Test void steelFormingTierMatchesPinnedSourceFamilyPatternsAndSides() throws Exception {
        var source = lines("gregtech/loaders/b/Loader_MultiTileEntities.java");
        assertSteelMachine(source, 1344, 20102, "KU", "SBIT_L", "\"PPR\", \"wMS\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'P', OP.plateQuintuple.dat(aMat)",
            "'S', OP.spring.dat(aMat)", "'R', OP.stick.dat(aMat)");
        assertSteelMachine(source, 1350, 20112, "RU", "SBIT_B", "\"Gh\", \"M \", \"Gw\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'G', OP.gearGt.dat(aMat)");
        assertSteelMachine(source, 1356, 20122, "RU", "SBIT_B", "\"wS \", \"GMG\", \" Sh\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'G', OP.gearGt.dat(aMat)", "'S', OP.gearGtSmall.dat(aMat)");
        assertSteelMachine(source, 1362, 20132, "RU", "SBIT_B", "\"wG \", \"GMG\", \" Gh\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'G', OP.gearGt.dat(aMat)");
        assertSteelMachine(source, 1368, 20142, "RU", "SBIT_B", "\"SSS\", \"wGh\", \"SMS\"",
            "'M', OP.casingMachineQuadruple.dat(aMat)", "'G', OP.gearGt.dat(aMat)", "'S', OP.gearGtSmall.dat(aMat)");
        assertSteelMachine(source, 1374, 20152, "RU", "SBIT_B", "\"SGS\", \"wMh\"",
            "'M', OP.casingMachine.dat(aMat)", "'G', OP.gearGt.dat(aMat)", "'S', OP.gearGtSmall.dat(aMat)");
        var members = RuleMaterialProfiles.members("Steel").stream()
            .map(profile -> profile.materialId().toString()).collect(java.util.stream.Collectors.toSet());
        assertEquals(java.util.Set.of("gt6modern:steel", "gt6modern:knightmetal", "gt6modern:meteoric_steel"), members);
        assertTrue(lines("gregapi/data/MT.java").get(3689).contains("ANY.Steel"));
    }

    @Test void steelOreWoodTierMatchesPinnedSourceFamilyPatternsAndSides() throws Exception {
        var source = lines("gregtech/loaders/b/Loader_MultiTileEntities.java");
        assertSteelMachine(source, 1295, 20012, "RU", "SBIT_L|SBIT_R", "\"GDG\", \"hMw\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'G', OP.gearGt.dat(aMat)", "'D', OP.plateGem.dat(ANY.Diamond)");
        assertSteelMachine(source, 1301, 20022, "KU", "SBIT_B", "\"DMD\", \"hSw\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'S', OP.spring.dat(aMat)", "'D', OP.gem.dat(ANY.Diamond)",
            "NBT_PARALLEL, 8", "NBT_PARALLEL_DURATION, T");
        assertSteelMachine(source, 1307, 20042, "RU", "SBIT_D", "\"TDS\", \"dMG\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'T', OP.screw.dat(aMat)", "'G', OP.gearGt.dat(aMat)",
            "'S', OP.gearGtSmall.dat(aMat)", "'D', OP.plateGemTiny.dat(ANY.Diamond)");
        assertSteelMachine(source, 1313, 20052, "KU", "SBIT_B", "\"WxW\", \"RMR\", \"SwS\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'S', OP.spring.dat(aMat)", "'W', OP.wireFine.dat(aMat)",
            "'R', OP.stick.dat(aMat)", "NBT_PARALLEL, 8", "NBT_PARALLEL_DURATION, T");
        assertSteelMachine(source, 1319, 20062, "RU", "SBIT_B", "\"DGS\", \"wMS\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'S', OP.gearGtSmall.dat(aMat)",
            "'D', OP.dust.dat(ANY.Diamond)", "'G', OP.toolHeadBuzzSaw.dat(MT.CobaltBrass)",
            "NBT_TANK_SIDE_IN, SBIT_U|SBIT_D");
    }

    @Test void steelFinishingWashTierMatchesPinnedSourceGroupsAndSides() throws Exception {
        var source = lines("gregtech/loaders/b/Loader_MultiTileEntities.java");
        assertSteelMachine(source, 1331, 20082, "RU", "SBIT_D", "\"Gw\", \"SM\", \"Gh\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'G', OP.gearGt.dat(aMat)", "'S', OP.stickLong.dat(aMat)",
            "NBT_PARALLEL,  2", "NBT_PARALLEL_DURATION, T");
        assertSteelMachine(source, 1465, 20292, "RU", "SBIT_B", "\"PPP\", \"RGR\", \"GMG\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'R', OP.rotor.dat(aMat)", "'G', OP.gearGt.dat(aMat)",
            "'P', OP.plateDouble.dat(aMat)", "NBT_TANK_SIDE_IN, SBIT_L|SBIT_U", "NBT_TANK_SIDE_OUT, SBIT_R|SBIT_D");
        assertSteelMachine(source, 1590, 20512, "RU", "SBIT_U", "\"SGS\", \"XXX\", \"wMh\"",
            "'M', OP.casingMachineDouble.dat(aMat)", "'S', OP.gearGtSmall.dat(aMat)", "'G', OP.gearGt.dat(aMat)", "'X', OD.sandstone");
        assertSteelMachine(source, 1616, 20552, "RU", "SBIT_B", "\"RPG\", \"wMG\"",
            "'M', OP.casingMachine.dat(aMat)", "'G', OP.gearGtSmall.dat(aMat)", "'R', OP.rotor.dat(MT.StainlessSteel)",
            "'P', OP.pipeMedium   .dat(MT.StainlessSteel)", "NBT_TANK_SIDE_IN, SBIT_U|SBIT_D");
        assertTrue(source.get(1614).contains("'P', OP.pipeSmall    .dat(MT.StainlessSteel)"));
    }

    private static void assertSteelMachine(List<String> source, int line, int id, String energy, String side,
            String pattern, String... parts) {
        var definition = source.get(line - 1);
        for (String token : List.of("MT.DATA.Kinetic_T[2]", ", " + id + ",", "NBT_INPUT,  128",
                "NBT_ENERGY_ACCEPTED, TD.Energy." + energy, "NBT_ENERGY_ACCEPTED_SIDES, " + side, pattern))
            assertTrue(definition.contains(token), id + ": " + token);
        for (String part : parts) assertTrue(definition.contains(part), id + ": " + part);
    }

    private static List<String> lines(String path) throws Exception {
        return Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/" + path));
    }
}
