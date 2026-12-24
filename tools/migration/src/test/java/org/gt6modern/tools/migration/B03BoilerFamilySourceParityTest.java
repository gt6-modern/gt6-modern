// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;

class B03BoilerFamilySourceParityTest {
    @BeforeAll static void sourceAvailable() { LegacyReferenceAvailability.assumePresent(); }

    @Test void allTwentySixPinnedRowsRetainIdentitiesMaterialsRatesAndFivePlateRecipes() throws Exception {
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={1200,1201,1202,1210,1211,1203,1204,1205,1206,1209,1207,1208,1212};
        int[] outputs={32,40,48,48,56,32,64,192,224,224,256,256,512};
        String[] materials={"MT.Pb","MT.Bi","MT.Bronze","MT.ArsenicCopper","MT.ArsenicBronze",
            "MT.Invar","ANY.Steel","MT.Cr","MT.Ti","MT.Netherite","ANY.W","MT.TungstenSteel","MT.Ultimet"};
        assertTrue(source.get(551).contains("aClass = MultiTileEntityBoilerTank.class"));
        assertTrue(Files.readString(legacy("gregapi/data/CS.java")).contains("public static int STEAM_PER_EU = 2;"));
        for(int strong=0;strong<2;strong++) for(int i=0;i<ids.length;i++) {
            int line=553+i+strong*14, id=ids[i]+strong*50, output=outputs[i]*(strong==0?1:4);
            String declaration=source.get(line-1);
            assertTrue(declaration.contains("aMat = "+materials[i]+";"));
            assertTrue(declaration.matches(".*,[ ]*"+id+",[ ]*1204,.*"));
            assertTrue(declaration.matches(".*NBT_OUTPUT_SU,[ ]*"+(output/2)+"\\*STEAM_PER_EU.*"));
            assertTrue(declaration.contains("\" P \", \"PwP\", \"PhP\""));
            assertTrue(declaration.contains("OP."+(strong==0?"plateDouble":"plateDense")+".dat(aMat)"));
            if(id==1250) assertTrue(declaration.contains("MD.HBM.mLoaded ? OP.plateDense.mat(aMat, 1) : OP.plateDense.dat(aMat)"));
            var recipe=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/boiler_"+id+".json"))).getAsJsonObject();
            assertFalse(recipe.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/boiler_tank/"+id,recipe.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,recipe.getAsJsonObject("result").get("count").getAsInt());
            assertTrue(recipe.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        assertTrue(Files.readString(legacy("gregapi/block/multitileentity/MultiTileEntityRegistry.java"))
            .contains("CR.shaped(getItem(aClassContainer.mID), CR.DEF_REV_NCC, aRecipe)"));
    }

    @Test void pinnedSteelAndTungstenGroupsHaveOnlyTheDeclaredMembers() throws Exception {
        var source=Files.readString(legacy("gregapi/data/ANY.java"));
        assertTrue(source.lines().filter(l->l.stripLeading().startsWith("Steel ") && l.contains(".addReRegistrationToThis(")).findFirst().orElseThrow()
            .contains("addReRegistrationToThis(MT.Steel, MT.Knightmetal, MT.MeteoricSteel)"));
        assertTrue(source.lines().filter(l->l.stripLeading().startsWith("W ") && l.contains(".addReRegistrationToThis(")).findFirst().orElseThrow()
            .contains("addReRegistrationToThis(MT.W, MT.TungstenSintered)"));
    }

    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
