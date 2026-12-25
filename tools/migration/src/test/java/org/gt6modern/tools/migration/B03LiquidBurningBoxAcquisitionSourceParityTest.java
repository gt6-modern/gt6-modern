// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03LiquidBurningBoxAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void allTwentyTwoRowsKeepPinnedPlateCurvedOrLargePipeContracts() throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={1402,1411,1412,1403,1404,1405,1406,1410,1407,1408,1409};
        String[] materials={"MT.Bronze","MT.ArsenicCopper","MT.ArsenicBronze","MT.Invar",
            "ANY.Steel","MT.Cr","MT.Ti","MT.Netherite","ANY.W","MT.TungstenSteel","MT.Ta4HfC5"};
        assertTrue(rows.get(615).contains("aClass = MultiTileEntityGeneratorLiquid.class"));
        for(int dense=0;dense<2;dense++) for(int i=0;i<ids.length;i++) {
            int line=619+i+dense*14,id=ids[i]+dense*50;
            var row=rows.get(line-1);
            assertTrue(row.contains("aMat = "+materials[i]+";"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1104,.*"));
            for(String token:List.of("\"PCP\", \"IwI\", \"BBB\"","'B', Blocks.brick_block",
                "'P', OP."+(dense==0?"plate":"plateQuintuple")+".dat(aMat)",
                "'I', OP."+(dense==0?"plateCurved":"pipeLarge")+".dat(aMat)",
                "'C', OP."+(dense==0?"plateDouble":"plateDense")+".dat(ANY.Cu)"))
                assertTrue(row.contains(token),token);
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/liquid_burning_box_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        for(String group:List.of("MT.Steel, MT.Knightmetal, MT.MeteoricSteel","MT.W, MT.TungstenSintered",
            "MT.Cu, MT.AnnealedCopper")) assertTrue(any.contains("addReRegistrationToThis("+group+")"));
        for(String file:List.of("MultiTileEntityPipeItem.java","MultiTileEntityPipeFluid.java")) {
            var text=Files.readString(legacy("gregapi/tileentity/connectors/"+file));
            assertTrue(text.lines().anyMatch(s->s.contains("setTarget_(OP.pipeLarge")
                &&s.contains("aMat, aRegistry.add")&&s.contains("aID+ 3")));
        }
        assertTrue(Files.readString(legacy("gregapi/util/CR.java"))
            .contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
