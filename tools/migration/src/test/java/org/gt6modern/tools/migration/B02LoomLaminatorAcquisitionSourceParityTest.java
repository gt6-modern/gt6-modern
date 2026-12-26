// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02LoomLaminatorAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void eightRowsKeepPinnedLoomLaminatorTiersShapesAndEnergyContracts() throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var kinetic=List.of("bronze","steel","titanium","tungstensteel");
        var heat=List.of("steel","invar","titanium","tungsten_carbide");
        int[] packet={32,128,512,2048};
        for(int i=0;i<4;i++){
            String loom=check(rows,1412+i,20211+i,kinetic.get(i)+"_loom",
                List.of("MT.DATA.Kinetic_T["+(i+1)+"]","\"ShS\", \"GMG\", \"SwS\"",
                    "'M', OP.casingMachine.dat(aMat)","'G', OP.gearGt.dat(aMat)","'S', OP.stickLong.dat(aMat)",
                    "NBT_ENERGY_ACCEPTED, TD.Energy.RU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_L|SBIT_R","NBT_RECIPEMAP, RM.Loom"));
            assertTrue(loom.matches(".*NBT_INPUT,\\s*"+packet[i]+",.*"));
            String lam=check(rows,1532+i,20391+i,heat.get(i)+"_laminator",
                List.of("MT.DATA.Heat_T["+(i+1)+"]","\"SwS\", \"GMG\", \"SCS\"",
                    "'M', OP.casingMachine.dat(aMat)","'G', OP.gearGtSmall.dat(aMat)","'S', OP.stick.dat(aMat)",
                    "'C', OP.plateDouble.dat(ANY.Cu)","NBT_ENERGY_ACCEPTED, TD.Energy.HU",
                    "NBT_ENERGY_ACCEPTED_SIDES, SBIT_D","NBT_RECIPEMAP, RM.Laminator"));
            assertTrue(lam.matches(".*NBT_INPUT,\\s*"+packet[i]+",.*"));
        }
        var mt=Files.readString(legacy("gregapi/data/MT.java"));
        assertTrue(mt.matches("(?s).*Heat_T\\s*=\\s*\\{ANY.Stone,\\s*ANY.Steel\\s*,\\s*Invar\\s*,\\s*Ti\\s*,\\s*TungstenCarbide\\s*,.*"));
        assertTrue(mt.matches("(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,\\s*TungstenSteel\\s*,.*"));
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        assertTrue(any.contains("addReRegistrationToThis(MT.Steel, MT.Knightmetal, MT.MeteoricSteel)"));
        assertTrue(any.contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'h': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.hammer"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java")).contains("return 400;"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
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
