// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02UpperElectricNanofabAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void exactUpperSourceRowsAndRealCompactDependencies() throws Exception {
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tech=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(loader.get(1561)).contains("aClass=MultiTileEntityBasicMachine.class;"));
        assertTrue(compact(tech.get(54)).contains("IL.EMITTERS[i].set(addItem(12120+i,"));
        assertTrue(compact(tech.get(55)).contains("IL.SENSORS[i].set(addItem(12140+i,"));
        assertTrue(compact(tech.get(388)).contains("IL.Comp_Laser_Gas_Ar.set(addItem(11003,"));
        assertTrue(compact(tech.get(389)).contains("IL.Comp_Laser_Gas_Kr.set(addItem(11004,"));
        assertTrue(compact(tech.get(390)).contains("IL.Comp_Laser_Gas_Xe.set(addItem(11005,"));
        assertTrue(compact(tech.get(762)).contains("IL.Processor_Crystal_Sapphire.set(addItem(30504,"));
        for(int i=0;i<3;i++) {
            var gas=List.of("Ar","Kr","Xe").get(i);
            assertTrue(compact(tech.get(397+i)).contains("RM.Canner.addRecipe1(T,16,128,IL.Comp_Laser_Gas_Empty.get(1),MT."
                +gas+".gas(U,T),NF,IL.Comp_Laser_Gas_"+gas+".get(1));"));
        }
        assertTrue(compact(tech.get(769)).contains("RM.Press.addRecipe2(T,F,F,F,T,16,16,IL.Processor_Crystal_Empty.get(1),IL.Circuit_Crystal_Sapphire.get(1),IL.Processor_Crystal_Sapphire.get(1));"));
        var names=List.of("mv","hv","ev","iv");
        var materials=List.of("aluminium","stainless_steel","chromium","titanium");
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        int[] nominal={128,512,2048,8192};
        var folder=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02");
        for(int tier=2;tier<=5;tier++){
            int i=tier-2,id=20440+tier,line=1562+tier;
            var source=compact(loader.get(line-1));
            assertTrue(source.contains("aMat=MT.DATA.Electric_T["+tier+"]"));
            assertTrue(source.contains(","+id+",20001,aClass,"));
            assertTrue(source.contains("NBT_INPUT,"+nominal[i]+","));
            assertTrue(source.contains("NBT_TEXTURE,\"nanofab\",NBT_ENERGY_ACCEPTED,TD.Energy.EU,NBT_RECIPEMAP,RM.Nanofab"));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_B"));
            assertTrue(source.contains("\"KAX\",\"ZMY\",\"CSC\",'M',OP.casingMachine.dat(aMat),'C',OD_CIRCUITS[6],'A',IL.Comp_Laser_Gas_Ar,'K',IL.Comp_Laser_Gas_Kr,'X',IL.Comp_Laser_Gas_Xe,'S',IL.Processor_Crystal_Sapphire,'Y',IL.EMITTERS["+tier+"],'Z',IL.SENSORS["+tier+"]"));
            var json=JsonParser.parseString(Files.readString(folder.resolve(names.get(i)+"_nanofab_"+id+".json"))).getAsJsonObject();
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",json.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(List.of("KAX","ZMY","CSC"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("K","A","X","Z","M","Y","C","S"),key.keySet());
            assertEquals("gt6modern:"+materials.get(i),key.getAsJsonObject("M").getAsJsonObject("ingredient")
                .getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            assertEquals("gt6modern:form_casing_machine",key.getAsJsonObject("M").getAsJsonObject("ingredient").get("items").getAsString());
            assertEquals("gt6modern:circuit6",key.getAsJsonObject("C").getAsJsonObject("ingredient").get("tag").getAsString());
            for(var row:java.util.Map.of("A",11003,"K",11004,"X",11005,"Y",12120+tier,"Z",12140+tier,"S",30504).entrySet())
                assertEquals(techId(row.getValue()),key.getAsJsonObject(row.getKey()).getAsJsonObject("ingredient").get("item").getAsString());
            for(boolean emitter:new boolean[]{true,false}){
                int part=(emitter?12120:12140)+tier,sourceLine=(emitter?436:447)+tier;
                var kind=emitter?"EMITTERS":"SENSORS";
                assertTrue(compact(tech.get(sourceLine-1)).contains("CR.shaped(IL."+kind+"["+tier+"].get(1),CR.DEF_REV,"));
                var upstream=JsonParser.parseString(Files.readString(folder.resolve("compact_"+names.get(i)+"_"+(emitter?"emitter_":"sensor_")+part+".json"))).getAsJsonObject();
                assertEquals(techId(part),upstream.getAsJsonObject("result").get("id").getAsString());
                assertEquals(Integer.toString(sourceLine),upstream.getAsJsonObject("source").get("legacyLines").getAsString());
                assertEquals("IL."+kind+"["+tier+"]",upstream.getAsJsonObject("source").get("legacySymbol").getAsString());
                assertFalse(upstream.get("mirrored").getAsBoolean());
            }
        }
    }

    @Test void exactSourceL825NaturalDurationSelectorAndOnlyCurrentPhysicalCircuit6() throws Exception {
        var other=Files.readAllLines(legacy("gregtech/loaders/c/Loader_Recipes_Other.java"));
        assertTrue(compact(other.get(824)).contains("RM.Nanofab.addRecipe2(T,16,256,ST.tag(1),dust.mat(MT.C,1),plate.mat(MT.Graphene,1));"));
        var tags=root().resolve("neoforge/src/generated/resources/data/gt6modern/tags/item");
        assertEquals(List.of(techId(30306),"#gt6modern:circuit7"),tagValues(tags,6));
        assertEquals(List.of("#gt6modern:circuit8"),tagValues(tags,7));
        assertEquals(List.of(),tagValues(tags,8));
    }
    private static List<String> tagValues(Path folder,int tier)throws Exception{
        var json=JsonParser.parseString(Files.readString(folder.resolve("circuit"+tier+".json"))).getAsJsonObject();
        assertFalse(json.get("replace").getAsBoolean());
        return json.getAsJsonArray("values").asList().stream().map(e->e.getAsString()).toList();
    }
    private static String techId(int id){return "gt6modern:standalone_multi_item_technological_"+id;}
    private static String compact(String source){return source.replaceAll("\\s+","");}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
