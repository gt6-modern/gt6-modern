// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02ElectricSlicerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void exactFiveElectricSlicerSourceRowsRequireCompactPistonsConveyorsAndUpwardCircuits() throws Exception {
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tech=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(tech.get(49-1)).contains("IL.MOTORS[i].set(addItem(12000+i,"));
        assertTrue(compact(tech.get(51-1)).contains("IL.CONVEYERS[i].set(addItem(12040+i,"));
        assertTrue(compact(tech.get(52-1)).contains("IL.PISTONS[i].set(addItem(12060+i,"));
        assertTrue(compact(tech.get(420-1)).contains("CR.shaped(IL.CONVEYERS[i].get(1),CR.DEF_REV,\"RRR\",\"MCM\",\"RRR\",'M',IL.MOTORS[i],'C',MT.DATA.CABLES_01[i],'R',OP.plate.dat(ANY.Rubber)"));
        assertTrue(compact(tech.get(421-1)).contains("CR.shaped(IL.PISTONS[i].get(1),CR.DEF_REV,\"TPP\",\"dSS\",\"TMG\",'M',IL.MOTORS[i]"));
        var il=compact(Files.readString(legacy("gregapi/data/IL.java")));
        assertTrue(il.contains("MOTORS={Electric_Motor_ULV,Electric_Motor_LV,Electric_Motor_MV,Electric_Motor_HV,Electric_Motor_EV,Electric_Motor_IV,"));
        var cs=compact(Files.readString(legacy("gregapi/data/CS.java")));
        assertTrue(cs.contains("OD_CIRCUITS={\"gt:circuit0\",\"gt:circuit1\",\"gt:circuit2\",\"gt:circuit3\",\"gt:circuit4\",\"gt:circuit5\",\"gt:circuit6\""));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        var materials=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        int[] rows={407,409,410,411,412};
        int[] nominal={32,128,512,2048,8192};
        for(int i=1;i<=5;i++) {
            int id=20380+i,line=1524+i;
            var source=compact(loader.get(line-1));
            assertTrue(source.contains("aMat=MT.DATA.Electric_T["+i+"]"));
            assertTrue(source.contains(","+id+",20001,aClass,"));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED,TD.Energy.EU"));
            assertTrue(source.contains("NBT_RECIPEMAP,RM.Slicer"));
            assertFalse(source.contains("NBT_EFFICIENCY,"));
            assertTrue(source.contains("NBT_INPUT,"+nominal[i-1]+","));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_B"));
            assertFalse(source.contains("NBT_PARALLEL,"));
            assertTrue(source.contains("\"PRw\",\"YMC\",'M',OP.casingMachine.dat(aMat),'P',IL.PISTONS["+i
                +"],'Y',IL.CONVEYERS["+i+"],'C',OD_CIRCUITS["+i+"],'R',OP.stick.dat(aMat)"));
            assertTrue(compact(tech.get(rows[i-1]-1)).contains("CR.shaped(IL.MOTORS["+i+"].get(1),CR.DEF_REV,\"CWR\",\"WIW\",\"PWC\""));
            if(i==1) assertTrue(compact(tech.get(408-1)).contains("CR.shaped(IL.MOTORS[1].get(1),CR.DEF,\"CWR\",\"WIW\",\"PWC\""));
            var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"
                +materials.get(i-1)+"_electric_slicer_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("PRw","YMC"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            var provenance=json.getAsJsonObject("source");
            assertEquals(Integer.toString(line),provenance.get("legacyLines").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",provenance.get("legacyPath").getAsString());
            assertEquals("MultiTileEntityBasicMachine",provenance.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+line
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",provenance.get("sourceEntryKey").getAsString());

            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("P","R","w","Y","M","C"),key.keySet());
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12060+i),key.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12040+i),key.getAsJsonObject("Y").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+i,key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            assertForm(key,"M",materials.get(i-1),"casing_machine");
            assertForm(key,"R",materials.get(i-1),"stick");
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            var conveyor=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/"+(12040+i)+".json"))).getAsJsonObject();
            assertEquals(List.of("RRR","MCM","RRR"),conveyor.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertFalse(conveyor.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12040+i),conveyor.getAsJsonObject("result").get("id").getAsString());
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12000+i),conveyor.getAsJsonObject("key")
                .getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            assertForm(conveyor.getAsJsonObject("key"),"R","rubber","plate");
            assertEquals("420",conveyor.getAsJsonObject("source").get("legacyLines").getAsString());
            var cable="gt6modern:transport/electric_cable/"+List.of(28066,28366,28716,29016,29266).get(i-1);
            assertTrue(conveyor.getAsJsonObject("key").getAsJsonObject("C").getAsJsonArray("ingredient").asList().stream()
                .anyMatch(value->value.getAsJsonObject().get("item").getAsString().equals(cable)));
        }
        int legal=0;
        var tagFolder=root().resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        for(int tier=1;tier<=8;tier++) {
            var expected=new java.util.ArrayList<String>();
            for(int circuit=30300+tier;circuit<=30306;circuit++)expected.add("gt6modern:standalone_multi_item_technological_"+circuit);
            var actual=circuitMembers(tagFolder,tier);
            assertEquals(expected,actual);
            if(tier<=5)legal+=actual.size();
        }
        assertEquals(20,legal);
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(compact(cr).contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))).contains("getToolDamagePerContainerCraft(){return800;}"));
    }

    private static List<String> circuitMembers(Path folder,int tier) throws Exception {
        var result=new java.util.ArrayList<String>();
        var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for(var element:json.getAsJsonArray("values")) {
            String id=element.getAsString();
            if(id.startsWith("#")) {
                assertEquals("#gt6modern:circuit"+(tier+1),id);
                assertTrue(tier<8);
                result.addAll(circuitMembers(folder,tier+1));
            }else result.add(id);
        }
        return List.copyOf(result);
    }

    private static void assertForm(JsonObject key,String symbol,String material,String form) {
        var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
        assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }

    private static String compact(String source) { return source.replaceAll("\\s+",""); }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
