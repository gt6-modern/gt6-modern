// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03SolidMetalBurningBoxAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void allTwentySixPinnedRowsRetainExactOwnCopperBrickAndWrenchContracts() throws Exception {
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={1100,1101,1102,1111,1112,1103,1104,1105,1106,1110,1107,1108,1109};
        String[] materials={"MT.Pb","MT.Bi","MT.Bronze","MT.ArsenicCopper","MT.ArsenicBronze",
            "MT.Invar","ANY.Steel","MT.Cr","MT.Ti","MT.Netherite","ANY.W","MT.TungstenSteel","MT.Ta4HfC5"};
        assertTrue(source.get(520).contains("aClass = MultiTileEntityGeneratorMetal.class"));
        for(int dense=0;dense<2;dense++) for(int i=0;i<ids.length;i++) {
            int line=522+i+dense*14, id=ids[i]+dense*50;
            String row=source.get(line-1);
            assertTrue(row.contains("aMat = "+materials[i]+";"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*1104,.*"));
            for(String token:List.of("\"PCP\", \"PwP\", \"BBB\"", "'B', Blocks.brick_block",
                "'P', OP."+(dense==0?"plate":"plateQuintuple")+".dat(aMat)",
                "'C', OP."+(dense==0?"plateDouble":"plateDense")+".dat(ANY.Cu)"))
                assertTrue(row.contains(token),token);
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/solid_metal_burning_box_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/burning_box_generator/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        assertGroup(any,"Steel","MT.Steel, MT.Knightmetal, MT.MeteoricSteel");
        assertGroup(any,"W","MT.W, MT.TungstenSintered");
        assertGroup(any,"Cu","MT.Cu, MT.AnnealedCopper");
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        var wrench=Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"));
        assertTrue(wrench.contains("800"));
    }
    private static void assertGroup(String source,String name,String expected) {
        assertTrue(source.lines().filter(l->l.stripLeading().startsWith(name+" ") && l.contains(".addReRegistrationToThis("))
            .findFirst().orElseThrow().contains("addReRegistrationToThis("+expected+")"));
    }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
