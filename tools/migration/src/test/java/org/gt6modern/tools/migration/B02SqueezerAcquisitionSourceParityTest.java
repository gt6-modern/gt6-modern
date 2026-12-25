// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02SqueezerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fourExactSqueezerRowsRetainSourceTierShapePortsAndPayment()throws Exception{
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var materials=List.of("bronze","steel","titanium","tungstensteel");
        int[] packet={32,128,512,2048},parallel={4,8,16,32};
        for(int i=0;i<materials.size();i++){
            int id=20071+i,line=1324+i;
            var row=source.get(line-1);
            assertTrue(row.contains("aMat = MT.DATA.Kinetic_T["+(i+1)+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*20001,.*"));
            for(String token:List.of("\"RS\", \"PM\", \"Pw\"","'M', OP.casingMachineDouble.dat(aMat)",
                "'P', OP.plateTriple.dat(aMat)","'S', OP.spring.dat(aMat)","'R', OP.stick.dat(aMat)",
                "NBT_ENERGY_ACCEPTED, TD.Energy.KU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_U",
                "NBT_TANK_SIDE_OUT, SBIT_D","NBT_TANK_SIDE_AUTO_OUT, SIDE_BOTTOM"))
                assertTrue(row.contains(token),token);
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+packet[i]+",.*NBT_PARALLEL,\\s*"+parallel[i]+", NBT_PARALLEL_DURATION, T.*"));
            var recipe=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+materials.get(i)+"_squeezer_"+id+".json"))).getAsJsonObject();
            assertEquals(Integer.toString(line),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,recipe.getAsJsonObject("result").get("id").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
        }
        assertTrue(Files.readString(legacy("gregapi/data/MT.java"))
            .matches("(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,\\s*TungstenSteel\\s*,.*"));
        assertTrue(Files.readString(legacy("gregapi/data/ANY.java")).contains("addReRegistrationToThis(MT.Steel, MT.Knightmetal, MT.MeteoricSteel)"));
        assertTrue(Files.readString(legacy("gregapi/util/CR.java"))
            .contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
        assertTrue(Files.readAllLines(legacy("gregtech/loaders/c/Loader_Recipes_OreDict.java")).get(124)
            .matches(".*RM.Squeezer\\s*\\.addRecipe1\\(T, 16,\\s*64,.*FL.Slime_Green.make\\(250\\), ZL_IS\\);"));
    }

    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
