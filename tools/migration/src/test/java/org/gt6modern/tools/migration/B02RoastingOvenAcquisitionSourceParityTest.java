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

class B02RoastingOvenAcquisitionSourceParityTest {
    private static final String[] MATS={"steel","invar","titanium","tungsten_carbide"};
    private static final int[] PIPES={26142,26402,26182,26242};
    private static final String LOADER="gregtech/loaders/b/Loader_MultiTileEntities.java";
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void exactFourPhysicalSourceRows()throws Exception{
        var lines=Files.readAllLines(legacy(LOADER));
        for(int i=0;i<4;i++){
            int id=20171+i,line=1386+i;
            String row=compact(lines.get(line-1));
            assertTrue(row.startsWith("aMat=MT.DATA.Heat_T["+(i+1)+"];"),row);
            assertTrue(row.contains(","+id+",20001,aClass,"));
            assertTrue(row.contains("\"wPh\",\"PMP\",\"BCB\""));
            assertTrue(row.contains("'M',OP.casingMachine.dat(aMat)"));
            assertTrue(row.contains("'C',OP.plateDouble.dat(ANY.Cu)"));
            assertTrue(row.contains("'B',Blocks.brick_block"));
            assertTrue(row.contains("'P',OP.pipeMedium.dat(aMat)"));
            var p=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+MATS[i]+"_roasting_oven_"+id+".json");
            var json=JsonParser.parseString(Files.readString(p)).getAsJsonObject();var src=json.getAsJsonObject("source");
            assertEquals("source/src/main/java/"+LOADER+"#L"+line+"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",
                src.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(line),src.get("legacyLines").getAsString());
            assertEquals("src/main/java/"+LOADER,src.get("legacyPath").getAsString());
            assertEquals("MultiTileEntityBasicMachine",src.get("legacySymbol").getAsString());
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("wPh","PMP","BCB"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var keys=json.getAsJsonObject("key");assertEquals(Set.of("P","M","C","B","w","h"),keys.keySet());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("gt6modern:transport/fluid_pipe/"+PIPES[i],keys.getAsJsonObject("P").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("minecraft:bricks",keys.getAsJsonObject("B").getAsJsonObject("ingredient").get("item").getAsString());
            typedKey(keys,"M","casing_machine",i==0?Set.of("steel","knightmetal","meteoric_steel"):Set.of(MATS[i]));
            typedKey(keys,"C","plate_double",Set.of("copper","annealed_copper"));
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(compact(mt.get(3688)).contains("Heat_T={ANY.Stone,ANY.Steel,Invar,Ti,TungstenCarbide,"));
        var any=Files.readAllLines(legacy("gregapi/data/ANY.java"));
        assertTrue(compact(any.get(119)).contains("addReRegistrationToThis(MT.Steel,MT.Knightmetal,MT.MeteoricSteel)"));
        assertTrue(compact(any.get(124)).contains("addReRegistrationToThis(MT.Cu,MT.AnnealedCopper)"));
    }
    private static void typedKey(com.google.gson.JsonObject keys,String key,String form,Set<String> family){
        var bound=keys.getAsJsonObject(key);assertEquals(Set.of("ingredient"),bound.keySet());
        var e=bound.get("ingredient");var entries=e.isJsonArray()?e.getAsJsonArray().asList():List.of(e);
        var found=new java.util.HashSet<String>();
        for(var entry:entries){
            var ingredient=entry.getAsJsonObject();assertEquals("neoforge:components",ingredient.get("type").getAsString());
            assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
            assertTrue(found.add(ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString()));
        }
        assertEquals(family.stream().map(x->"gt6modern:"+x).collect(java.util.stream.Collectors.toSet()),found);
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
