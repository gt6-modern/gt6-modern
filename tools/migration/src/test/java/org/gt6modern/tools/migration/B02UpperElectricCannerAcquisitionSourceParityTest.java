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

class B02UpperElectricCannerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void exactThreeUpperElectricCannerSourceRowsRequireCompactPumpsAndUpwardCircuits() throws Exception {
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tech=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(tech.get(49-1)).contains("IL.MOTORS[i].set(addItem(12000+i,"));
        assertTrue(compact(tech.get(50-1)).contains("IL.PUMPS[i].set(addItem(12020+i,"));
        assertTrue(compact(tech.get(419-1)).contains("CR.shaped(IL.PUMPS[i].get(1),CR.DEF_REV,\"TXO\",\"dPw\",\"OMT\",'M',IL.MOTORS[i],'O',OP.ring.dat(ANY.Rubber),'X',OP.rotor.dat(MT.DATA.Electric_T[i]),'T',OP.screw.dat(MT.DATA.Electric_T[i]),'P',OP.plateCurved.dat(MT.DATA.Electric_T[i])"));
        var il=compact(Files.readString(legacy("gregapi/data/IL.java")));
        assertTrue(il.contains("MOTORS={Electric_Motor_ULV,Electric_Motor_LV,Electric_Motor_MV,Electric_Motor_HV,Electric_Motor_EV,Electric_Motor_IV,"));
        var cs=compact(Files.readString(legacy("gregapi/data/CS.java")));
        assertTrue(cs.contains("OD_CIRCUITS={\"gt:circuit0\",\"gt:circuit1\",\"gt:circuit2\",\"gt:circuit3\",\"gt:circuit4\",\"gt:circuit5\",\"gt:circuit6\""));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        assertTrue(mt.contains("CABLES_01={OP.cableGt01.dat(Pb),OP.cableGt01.dat(Sn),OP.cableGt01.dat(ANY.Cu),OP.cableGt01.dat(Au),OP.cableGt01.dat(Al),OP.cableGt01.dat(Pt),"));
        var materials=List.of("stainless_steel","chromium","titanium");
        var names=List.of("hv","ev","iv");
        var pipes=List.of("pipeMedium","pipeLarge","pipeHuge");
        var cables=List.of(28716,29016,29266);
        int[] rows={410,411,412};
        int[] nominal={512,2048,8192};
        for(int i=3;i<=5;i++) {
            int index=i-3,id=20160+i,line=1378+i;
            var source=compact(loader.get(line-1));
            assertTrue(source.contains("aMat=MT.DATA.Electric_T["+i+"]"));
            assertTrue(source.contains(","+id+",20001,aClass,"));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED,TD.Energy.EU"));
            assertTrue(source.contains("NBT_RECIPEMAP,RM.Canner"));
            assertFalse(source.contains("NBT_EFFICIENCY,"));
            assertTrue(source.contains("NBT_INPUT,"+nominal[index]+","));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_B"));
            assertTrue(source.contains("\"wPh\",\"XMX\",\"CPW\",'M',OP.casingMachine.dat(aMat),'X',IL.PUMPS["+i
                +"],'C',OD_CIRCUITS["+i+"],'W',MT.DATA.CABLES_01["+i+"],'P',OP."+pipes.get(index)+".dat(MT.StainlessSteel)"));
            assertTrue(compact(tech.get(rows[index]-1)).contains("CR.shaped(IL.MOTORS["+i+"].get(1),CR.DEF_REV,\"CWR\",\"WIW\",\"PWC\""));
            var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"
                +names.get(index)+"_canner_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("wPh","XMX","CPW"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            var provenance=json.getAsJsonObject("source");
            assertEquals(Integer.toString(line),provenance.get("legacyLines").getAsString());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",provenance.get("legacyPath").getAsString());
            assertEquals("MultiTileEntityBasicMachineElectric",provenance.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+line
                +"#MultiTileEntityBasicMachineElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",provenance.get("sourceEntryKey").getAsString());

            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("w","P","h","X","M","C","W"),key.keySet());
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12020+i),key.getAsJsonObject("X").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:transport/fluid_pipe/"+(26159+i),key.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:transport/electric_cable/"+cables.get(index),key.getAsJsonObject("W").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+i,key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            assertForm(key,"M",materials.get(index),"casing_machine");
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",key.getAsJsonObject("h").get("tool").getAsString());
            var pump=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/"+(12020+i)+".json"))).getAsJsonObject();
            assertEquals(List.of("TXO","dPw","OMT"),pump.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertFalse(pump.get("mirrored").getAsBoolean());
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12020+i),pump.getAsJsonObject("result").get("id").getAsString());
            var keys=pump.getAsJsonObject("key");
            assertEquals("gt6modern:standalone_multi_item_technological_"+(12000+i),keys.getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            assertForm(keys,"O","rubber","ring");
            assertForm(keys,"P",materials.get(index),"plate_curved");
            assertForm(keys,"T",materials.get(index),"screw");
            assertForm(keys,"X",materials.get(index),"rotor");
            assertEquals("craftingToolScrewdriver",keys.getAsJsonObject("d").get("tool").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("419",pump.getAsJsonObject("source").get("legacyLines").getAsString());

            var transport=JsonParser.parseString(Files.readString(root().resolve(
                "migration/generated/energy-transport-cover-catalog.json"))).getAsJsonObject();
            int pipeId=26159+i;
            var nativePipe=transport.getAsJsonArray("transportDefinitions").asList().stream().map(x->x.getAsJsonObject())
                .filter(x->x.get("legacyNumericId").getAsInt()==pipeId).findFirst().orElseThrow();
            assertEquals("gt6modern:transport/fluid_pipe/"+(26159+i),nativePipe.get("id").getAsString());
            assertEquals("gt6modern:stainless_steel",nativePipe.get("materialId").getAsString());
            var nativeCable=transport.getAsJsonArray("transportDefinitions").asList().stream().map(x->x.getAsJsonObject())
                .filter(x->x.get("legacyNumericId").getAsInt()==cables.get(index)).findFirst().orElseThrow();
            assertEquals("gt6modern:transport/electric_cable/"+cables.get(index),nativeCable.get("id").getAsString());
            assertEquals("gt6modern:"+List.of("gold","aluminium","platinum").get(index),nativeCable.get("materialId").getAsString());
        }
        int legal=0;
        var tagFolder=root().resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        for(int tier=1;tier<=8;tier++) {
            var expected=new java.util.ArrayList<String>();
            for(int circuit=30300+tier;circuit<=30306;circuit++)expected.add("gt6modern:standalone_multi_item_technological_"+circuit);
            var actual=circuitMembers(tagFolder,tier);
            assertEquals(expected,actual);
            if(tier>=3&&tier<=5)legal+=actual.size();
        }
        assertEquals(9,legal);
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java"))).contains("getToolDamagePerContainerCraft(){return400;}"));
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(compact(cr).contains("case'h':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.hammer);"));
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
