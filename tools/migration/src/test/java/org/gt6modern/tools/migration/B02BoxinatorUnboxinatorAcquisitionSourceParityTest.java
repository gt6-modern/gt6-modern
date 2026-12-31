// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02BoxinatorUnboxinatorAcquisitionSourceParityTest {
    private static final String[] MATS={"steel_galvanized","aluminium","stainless_steel","chromium","titanium"};
    private static final String LOADER="gregtech/loaders/b/Loader_MultiTileEntities.java";
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void exactTenNonmirroredPhysicalSourceRows()throws Exception{
        var source=Files.readAllLines(legacy(LOADER));
        assertTrue(compact(source.get(1633)).contains("aClass=MultiTileEntityBasicMachineElectric.class;"));
        assertTrue(compact(source.get(1640)).contains("aClass=MultiTileEntityBasicMachineElectric.class;"));
        for(boolean box:new boolean[]{true,false})for(int i=0;i<5;i++){
            int id=(box?20581:20591)+i,line=(box?1635:1642)+i,tier=i+1;
            var row=compact(source.get(line-1));
            assertTrue(row.startsWith("aMat=MT.DATA.Electric_T["+tier+"];"),row);
            assertTrue(row.contains(","+id+",20001,aClass,"));
            assertTrue(row.contains(box?"\"wP\",\"CY\",\"CM\"":"\"Pw\",\"YC\",\"MC\""));
            assertTrue(row.contains("'M',OP.casingMachine.dat(aMat)"));
            assertTrue(row.contains("'P',IL.PISTONS["+tier+"]"));
            assertTrue(row.contains("'Y',IL.CONVEYERS["+tier+"]"));
            assertTrue(row.contains("'C',OD_CIRCUITS["+tier+"]"));
            var p=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+MATS[i]+"_"+(box?"boxinator":"unboxinator")+"_"+id+".json");
            var json=JsonParser.parseString(Files.readString(p)).getAsJsonObject();var src=json.getAsJsonObject("source");
            assertEquals("source/src/main/java/"+LOADER+"#L"+line+"#MultiTileEntityBasicMachineElectric@3703e40308c8c030763fd6297dea8b210d2a77b1",
                src.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(line),src.get("legacyLines").getAsString());
            assertEquals("src/main/java/"+LOADER,src.get("legacyPath").getAsString());
            assertEquals("MultiTileEntityBasicMachineElectric",src.get("legacySymbol").getAsString());
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(box?List.of("wP","CY","CM"):List.of("Pw","YC","MC"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var keys=json.getAsJsonObject("key");assertEquals(Set.of("P","M","Y","C","w"),keys.keySet());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals(tech(12061+i),keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals(tech(12041+i),keys.getAsJsonObject("Y").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("gt6modern:circuit"+tier,keys.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            var casing=keys.getAsJsonObject("M").getAsJsonObject("ingredient");
            assertEquals("neoforge:components",casing.get("type").getAsString());
            assertEquals("gt6modern:form_casing_machine",casing.get("items").getAsString());
            assertEquals("gt6modern:"+MATS[i],casing.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(compact(mt.get(3690)).contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        var il=Files.readAllLines(legacy("gregapi/data/IL.java"));
        assertTrue(compact(il.get(520)).contains("CONVEYERS={Conveyor_Module_ULV,Conveyor_Module_LV,Conveyor_Module_MV,Conveyor_Module_HV,Conveyor_Module_EV,Conveyor_Module_IV,"));
        assertTrue(compact(il.get(521)).contains("PISTONS={Electric_Piston_ULV,Electric_Piston_LV,Electric_Piston_MV,Electric_Piston_HV,Electric_Piston_EV,Electric_Piston_IV,"));
        var cs=Files.readAllLines(legacy("gregapi/data/CS.java"));
        assertTrue(compact(cs.get(165)).contains("OD_CIRCUITS={\"gt:circuit0\",\"gt:circuit1\",\"gt:circuit2\",\"gt:circuit3\",\"gt:circuit4\",\"gt:circuit5\""));
        var tags=root().resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        for(int tier=1;tier<=8;tier++){
            var expected=new ArrayList<String>();for(int id=30300+tier;id<=30306;id++)expected.add(tech(id));
            assertEquals(expected,circuitMembers(tags,tier));
        }
    }

    private static List<String> circuitMembers(Path folder,int tier)throws Exception{
        var result=new ArrayList<String>();
        var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        for(var e:json.getAsJsonArray("values")){
            String id=e.getAsString();
            if(id.startsWith("#")){assertTrue(tier<8);assertEquals("#gt6modern:circuit"+(tier+1),id);result.addAll(circuitMembers(folder,tier+1));}
            else result.add(id);
        }
        return List.copyOf(result);
    }
    private static String tech(int id){return "gt6modern:standalone_multi_item_technological_"+id;}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
