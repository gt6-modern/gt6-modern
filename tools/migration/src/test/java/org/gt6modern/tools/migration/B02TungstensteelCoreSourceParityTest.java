// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02TungstensteelCoreSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void elevenExactTungstensteelRowsRetainTheirSourceShapesAndMaterialTier()throws Exception{
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={20014,20024,20044,20054,20064,20104,20114,20124,20134,20144,20154};
        int[] lines={1297,1303,1309,1315,1321,1346,1352,1358,1364,1370,1376};
        String[] names={"shredder","crusher","lathe","sifter","buzzsaw","compressor","rolling_mill","roll_bender","roll_former","cluster_mill","wiremill"};
        var shapes=List.of(List.of("GDG","hMw"),List.of("DMD","hSw"),List.of("TDS","dMG"),
            List.of("WxW","RMR","SwS"),List.of("DGS","wMS"),List.of("PPR","wMS"),List.of("Gh","M ","Gw"),
            List.of("wS ","GMG"," Sh"),List.of("wG ","GMG"," Gh"),List.of("SSS","wGh","SMS"),List.of("SGS","wMh"));
        for(int i=0;i<ids.length;i++){
            var row=source.get(lines[i]-1);
            assertTrue(row.contains("aMat = MT.DATA.Kinetic_T[4]"));
            assertTrue(row.contains("NBT_INPUT, 2048"));
            assertTrue(row.matches(".*,[ ]*"+ids[i]+",[ ]*20001,.*"));
            assertTrue(row.contains("\""+String.join("\", \"",shapes.get(i))+"\""));
            if(ids[i]==20064)assertTrue(row.contains("OP.toolHeadBuzzSaw.dat(MT.CobaltBrass)"));
            var recipe=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b02/tungstensteel_"+names[i]+"_"+ids[i]+".json"))).getAsJsonObject();
            assertEquals(Integer.toString(lines[i]),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+ids[i],recipe.getAsJsonObject("result").get("id").getAsString());
            assertFalse(recipe.get("mirrored").getAsBoolean());
        }
        var mt=Files.readString(legacy("gregapi/data/MT.java"));
        assertTrue(mt.matches("(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,\\s*TungstenSteel\\s*,.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
