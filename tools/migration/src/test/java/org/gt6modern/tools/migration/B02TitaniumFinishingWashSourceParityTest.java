// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02TitaniumFinishingWashSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void fourExactTitaniumRowsRetainTheirSourceShapesAndMaterialTier()throws Exception{
        verifyRows("titanium",0,3,512,4,"Large");
    }
    @Test void fourExactTungstensteelRowsRetainTheirSourceShapesMaterialTierAndTools()throws Exception{
        verifyRows("tungstensteel",1,4,2048,8,"Huge");
        var source=Files.readString(legacy("gregapi/data/MT.java"));
        assertTrue(source.matches("(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,\\s*TungstenSteel\\s*,.*"));
        assertTrue(Files.readString(legacy("gregapi/util/CR.java"))
            .contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
        assertTrue(Files.readString(legacy("gregapi/util/CR.java"))
            .contains("case 'h': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.hammer"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java")).contains("400"));
    }
    private static void verifyRows(String tier,int offset,int kinetic,int packet,int parallel,String pipeSize)throws Exception{
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={20083+offset,20293+offset,20513+offset,20553+offset};
        int[] lines={1332+offset,1466+offset,1591+offset,1617+offset};
        String[] names={"centrifuge","sluice","sanding_machine","pressure_washer"};
        var shapes=List.of(List.of("Gw","SM","Gh"),List.of("PPP","RGR","GMG"),
            List.of("SGS","XXX","wMh"),List.of("RPG","wMG"));
        String[] sides={"D","B","U","B"};
        for(int i=0;i<ids.length;i++){
            var row=source.get(lines[i]-1);
            assertTrue(row.contains("aMat = MT.DATA.Kinetic_T["+kinetic+"]"));
            assertTrue(row.matches(".*,[ ]*"+ids[i]+",[ ]*20001,.*"));
            assertTrue(row.contains("\""+String.join("\", \"",shapes.get(i))+"\""));
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+packet+",.*NBT_ENERGY_ACCEPTED, TD.Energy.RU,.*"));
            assertTrue(row.contains("NBT_ENERGY_ACCEPTED_SIDES, SBIT_"+sides[i]));
            if(i==0)assertTrue(row.matches(".*NBT_PARALLEL,\\s*"+parallel+", NBT_PARALLEL_DURATION, T.*"));
            if(i==2)assertTrue(row.contains("OD.sandstone"));
            if(i==3){
                assertTrue(row.contains("OP.rotor.dat(MT.StainlessSteel)"));
                assertTrue(row.matches(".*OP.pipe"+pipeSize+"\\s*\\.dat\\(MT.StainlessSteel\\).*"));
            }
            var recipe=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+tier+"_"+names[i]+"_"+ids[i]+".json"))).getAsJsonObject();
            assertEquals(Integer.toString(lines[i]),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+ids[i],recipe.getAsJsonObject("result").get("id").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
        }
        var mt=Files.readString(legacy("gregapi/data/MT.java"));
        assertTrue(mt.matches("(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
