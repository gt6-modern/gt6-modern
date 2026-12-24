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
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={20083,20293,20513,20553};
        int[] lines={1332,1466,1591,1617};
        String[] names={"centrifuge","sluice","sanding_machine","pressure_washer"};
        var shapes=List.of(List.of("Gw","SM","Gh"),List.of("PPP","RGR","GMG"),
            List.of("SGS","XXX","wMh"),List.of("RPG","wMG"));
        String[] sides={"D","B","U","B"};
        for(int i=0;i<ids.length;i++){
            var row=source.get(lines[i]-1);
            assertTrue(row.contains("aMat = MT.DATA.Kinetic_T[3]"));
            assertTrue(row.matches(".*,[ ]*"+ids[i]+",[ ]*20001,.*"));
            assertTrue(row.contains("\""+String.join("\", \"",shapes.get(i))+"\""));
            assertTrue(row.matches(".*NBT_INPUT,\\s*512,.*NBT_ENERGY_ACCEPTED, TD.Energy.RU,.*"));
            assertTrue(row.contains("NBT_ENERGY_ACCEPTED_SIDES, SBIT_"+sides[i]));
            if(ids[i]==20083)assertTrue(row.matches(".*NBT_PARALLEL,\\s*4, NBT_PARALLEL_DURATION, T.*"));
            if(ids[i]==20513)assertTrue(row.contains("OD.sandstone"));
            if(ids[i]==20553){
                assertTrue(row.contains("OP.rotor.dat(MT.StainlessSteel)"));
                assertTrue(row.matches(".*OP.pipeLarge\\s*\\.dat\\(MT.StainlessSteel\\).*"));
            }
            var recipe=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b02/titanium_"+names[i]+"_"+ids[i]+".json"))).getAsJsonObject();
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
