// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02ElectricLoomAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void exactFiveElectricLoomSourceRowsRequireCompactMotorsNotConverterHosts() throws Exception {
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tech=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(tech.get(49-1)).contains("IL.MOTORS[i].set(addItem(12000+i,"));
        var il=compact(Files.readString(legacy("gregapi/data/IL.java")));
        assertTrue(il.contains("MOTORS={Electric_Motor_ULV,Electric_Motor_LV,Electric_Motor_MV,Electric_Motor_HV,Electric_Motor_EV,Electric_Motor_IV,"));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        var materials=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        int[] rows={407,409,410,411,412};
        for(int i=1;i<=5;i++) {
            int id=20360+i,line=1510+i;
            var source=compact(loader.get(line-1));
            assertTrue(source.contains("aMat=MT.DATA.Electric_T["+i+"]"));
            assertTrue(source.contains(","+id+",20001,aClass,"));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED,TD.Energy.EU"));
            assertTrue(source.contains("NBT_RECIPEMAP,RM.Loom"));
            assertTrue(source.contains("\"ShS\",\"GMG\",\"SwS\",'M',OP.casingMachine.dat(aMat),'G',IL.MOTORS["+i+"],'S',OP.stickLong.dat(aMat)"));
            assertTrue(compact(tech.get(rows[i-1]-1)).contains("CR.shaped(IL.MOTORS["+i+"].get(1),CR.DEF_REV,"));
            if(i==1) assertTrue(compact(tech.get(408-1)).contains("CR.shaped(IL.MOTORS[1].get(1),CR.DEF,"));
            var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"
                +materials.get(i-1)+"_electric_loom_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("ShS","GMG","SwS"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var key=json.getAsJsonObject("key");
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12000+i),key.getAsJsonObject("G").getAsJsonObject("ingredient").get("item").getAsString());
            for(var symbol:List.of("M","S")) {
                var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
                assertEquals("gt6modern:form_"+(symbol.equals("M")?"casing_machine":"stick_long"),ingredient.get("items").getAsString());
                assertEquals("gt6modern:"+materials.get(i-1),ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            }
            assertEquals("craftingToolHardHammer",key.getAsJsonObject("h").get("tool").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
        }
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(compact(cr).contains("case'h':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.hammer);"));
        assertTrue(compact(cr).contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java"))).contains("getToolDamagePerContainerCraft(){return400;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))).contains("getToolDamagePerContainerCraft(){return800;}"));
    }

    private static String compact(String source) { return source.replaceAll("\\s+",""); }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
