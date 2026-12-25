// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02OvenPressExtruderAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void sevenHigherRowsKeepPinnedSourceTiersShapesAndEnergyContracts() throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var heat=List.of("invar","titanium","tungsten_carbide");
        int[] heatPacket={128,512,2048};
        for(int i=0;i<3;i++){
            String row=check(rows,1289+i,20002+i,heat.get(i)+"_oven",
                List.of("MT.DATA.Heat_T["+(i+2)+"]","\"wMh\", \"BCB\"",
                    "'M', OP.casingMachine.dat(aMat)","'C', OP.plateDouble.dat(ANY.Cu)","'B', Blocks.brick_block",
                    "NBT_ENERGY_ACCEPTED, TD.Energy.HU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_D","NBT_RECIPEMAP, RM.Furnace"));
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+heatPacket[i]+",.*"));
        }
        var kinetic=List.of("titanium","tungstensteel");
        var extruders=List.of("titanium","tungsten_carbide");
        int[] packets={512,2048},parallel={16,32};
        for(int i=0;i<2;i++){
            String press=check(rows,1427+i,20233+i,kinetic.get(i)+"_press",
                List.of("MT.DATA.Kinetic_T["+(i+3)+"]","\"RS\", \"PM\", \"Pw\"",
                    "'M', OP.casingMachine.dat(aMat)","'P', OP.plateDouble.dat(aMat)","'S', OP.spring.dat(aMat)","'R', OP.stick.dat(aMat)",
                    "NBT_ENERGY_ACCEPTED, TD.Energy.KU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_U","NBT_RECIPEMAP, RM.Press"));
            assertTrue(press.matches(".*NBT_INPUT,\\s*"+packets[i]+",.*NBT_PARALLEL,\\s*"+parallel[i]+", NBT_PARALLEL_DURATION, T.*"));
            String extrusion=check(rows,1408+i,20203+i,extruders.get(i)+"_extruder",
                List.of("MT.DATA.Heat_T["+(i+3)+"]","\"GPw\", \"PMS\", \"GPD\"",
                    "'M', OP.casingMachineDouble.dat(aMat)","'S', OP.toolHeadBuzzSaw.dat(MT.TungstenCarbide",
                    "'D', OP.dust.dat(ANY.Diamond)","'G', OP.gearGt.dat(aMat)",
                    "NBT_ENERGY_ACCEPTED, TD.Energy.HU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_D","NBT_RECIPEMAP, RM.Extruder"));
            assertTrue(extrusion.matches(".*NBT_INPUT,\\s*"+packets[i]+",.*'P', OP.plate"+(i==0?"Triple":"Quadruple")+"\\s*\\.dat\\(MT.TungstenCarbide\\).*"));
        }
        var mt=Files.readString(legacy("gregapi/data/MT.java"));
        assertTrue(mt.matches("(?s).*Heat_T\\s*=\\s*\\{ANY.Stone,\\s*ANY.Steel\\s*,\\s*Invar\\s*,\\s*Ti\\s*,\\s*TungstenCarbide\\s*,.*"));
        assertTrue(mt.matches("(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,\\s*TungstenSteel\\s*,.*"));
        assertTrue(Files.readAllLines(legacy("gregapi/data/MT.java")).get(207).contains(".put(ANY.Diamond"));
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        assertTrue(any.contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        assertTrue(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(96).contains("addReRegistrationToThis(MT.Diamantine)"));
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'h': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.hammer"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java")).contains("return 400;"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
        assertTrue(Files.readAllLines(legacy("gregtech/loaders/b/Loader_OreProcessing.java")).get(145).contains("toolHeadBuzzSaw"));
        assertTrue(Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java")).get(550)
            .contains("16, 64, OP.plate.mat(tMt2, 1), tDust, IL.Circuit_Plate_Empty.get(1)"));
        assertTrue(Files.readAllLines(legacy("gregtech/loaders/c/Loader_Recipes_Handlers.java")).get(762)
            .contains("IL.Shape_Extruder_Gear"));
    }

    private static String check(List<String> rows,int line,int id,String name,List<String> tokens) throws Exception {
        String row=rows.get(line-1);
        assertTrue(row.matches(".*,[ ]*"+id+",[ ]*20001,.*"));
        for(String token:tokens)assertTrue(row.contains(token),token);
        var j=JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+name+"_"+id+".json"))).getAsJsonObject();
        assertEquals(Integer.toString(line),j.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("gt6modern:machine/basic_processing/"+id,j.getAsJsonObject("result").get("id").getAsString());
        assertFalse(j.get("mirrored").getAsBoolean());
        return row;
    }

    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
