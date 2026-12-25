// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03FluidBedBurningBoxAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void allTwentySixFluidBedRowsKeepPinnedTwoBricksCurvedPlatesAndRotor() throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={9000,9001,9002,9011,9012,9003,9004,9005,9006,9010,9007,9008,9009};
        String[] materials={"MT.Pb","MT.Bi","MT.Bronze","MT.ArsenicCopper","MT.ArsenicBronze","MT.Invar",
            "ANY.Steel","MT.Cr","MT.Ti","MT.Netherite","ANY.W","MT.TungstenSteel","MT.Ta4HfC5"};
        assertTrue(rows.get(676).contains("aClass = MultiTileEntityGeneratorFluidBed.class"));
        for(int dense=0;dense<2;dense++) for(int i=0;i<ids.length;i++) {
            int line=678+i+dense*14,id=ids[i]+dense*50;
            var row=rows.get(line-1);
            assertTrue(row.contains("aMat = "+materials[i]+";"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1104,.*"));
            for(String token:List.of("\"PCP\", \"UwU\", \"BXB\"","'B', Blocks.brick_block",
                "'P', OP."+(dense==0?"plate":"plateQuintuple")+".dat(aMat)",
                "'U', OP.plateCurved.dat(aMat)", "'X', OP.rotor.dat(aMat)",
                "'C', OP."+(dense==0?"plateDouble":"plateDense")+".dat(ANY.Cu)"))
                assertTrue(row.contains(token),token);
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/fluid_bed_burning_box_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        for(String group:List.of("MT.Steel, MT.Knightmetal, MT.MeteoricSteel","MT.W, MT.TungstenSintered",
            "MT.Cu, MT.AnnealedCopper")) assertTrue(any.contains("addReRegistrationToThis("+group+")"));
        assertTrue(Files.readString(legacy("gregapi/util/CR.java"))
            .contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
