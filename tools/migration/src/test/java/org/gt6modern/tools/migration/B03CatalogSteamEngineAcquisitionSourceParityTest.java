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

class B03CatalogSteamEngineAcquisitionSourceParityTest {
    private static final int[] IDS={1300,1301,1302,1312,1313,1309,1303,1310,1304,1311,1305,1306,1307,1308};
    private static final String[] SOURCE_MATS={"MT.Pb","MT.TinAlloy","MT.Bronze","MT.ArsenicCopper","MT.ArsenicBronze","MT.Brass","MT.Invar","MT.IronWood","ANY.Steel","MT.FierySteel","MT.Cr","MT.Ti","ANY.W","MT.TungstenSteel"};
    private static final String[] MODERN_MATS={"lead","tin_alloy","bronze","arsenic_copper","arsenic_bronze","brass","invar","ironwood","steel","fiery_steel","chromium","titanium","tungsten","tungstensteel"};
    private static final String LOADER="gregtech/loaders/b/Loader_MultiTileEntities.java";
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void exactAll28PhysicalAcquisitionRows()throws Exception{
        var lines=Files.readAllLines(legacy(LOADER));
        assertTrue(compact(lines.get(582)).contains("aClass=MultiTileEntityEngineSteam.class;"));
        for(int strong=0;strong<=1;strong++)for(int i=0;i<IDS.length;i++){
            int id=IDS[i]+strong*50,line=(strong==0?584:599)+i;
            String row=compact(lines.get(line-1));
            assertTrue(row.startsWith("aMat="+SOURCE_MATS[i]+";"),row);
            assertTrue(row.contains(","+id+",1304,aClass,"));
            assertTrue(row.contains("\"PhP\",\"SIS\",\"PwP\""));
            assertTrue(row.contains("'S',OP.stick.dat(aMat)"));
            assertTrue(row.contains(strong==0?"'I',OP.springSmall.dat(aMat)":"'I',OP.spring.dat(aMat)"));
            if(id==1350)assertTrue(row.contains("'P',MD.HBM.mLoaded?OP.plateDense.mat(aMat,1):OP.plateDense.dat(aMat)"));
            else assertTrue(row.contains(strong==0?"'P',OP.plateDouble.dat(aMat)":"'P',OP.plateDense.dat(aMat)"));
            var p=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/catalog_steam_engine_"+id+".json");
            var json=JsonParser.parseString(Files.readString(p)).getAsJsonObject();var src=json.getAsJsonObject("source");
            assertEquals("source/src/main/java/"+LOADER+"#L"+line+"#MultiTileEntityEngineSteam@3703e40308c8c030763fd6297dea8b210d2a77b1",
                src.get("sourceEntryKey").getAsString());
            assertEquals(Integer.toString(line),src.get("legacyLines").getAsString());
            assertEquals("src/main/java/"+LOADER,src.get("legacyPath").getAsString());
            assertEquals("MultiTileEntityEngineSteam",src.get("legacySymbol").getAsString());
            assertEquals("gt6modern:source_crafting",json.get("type").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("PhP","SIS","PwP"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertEquals("gt6modern:machine/steam_engine/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var keys=json.getAsJsonObject("key");assertEquals(Set.of("P","S","I","h","w"),keys.keySet());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            var family=i==8?Set.of("steel","knightmetal","meteoric_steel"):i==12?Set.of("tungsten","tungsten_sintered"):Set.of(MODERN_MATS[i]);
            typedKey(keys,"P",strong==0?"plate_double":"plate_dense",family);
            typedKey(keys,"S","stick",family);typedKey(keys,"I",strong==0?"spring_small":"spring",family);
        }
        var any=Files.readAllLines(legacy("gregapi/data/ANY.java"));
        assertTrue(compact(any.get(119)).contains("addReRegistrationToThis(MT.Steel,MT.Knightmetal,MT.MeteoricSteel)"));
        assertTrue(compact(any.get(132)).contains("addReRegistrationToThis(MT.W,MT.TungstenSintered)"));
    }
    private static void typedKey(com.google.gson.JsonObject keys,String key,String form,Set<String> family){
        var bound=keys.getAsJsonObject(key);
        assertEquals(Set.of("ingredient"),bound.keySet());var e=bound.get("ingredient");
        var entries=e.isJsonArray()?e.getAsJsonArray().asList():List.of(e);var found=new java.util.HashSet<String>();
        for(var entry:entries){
            var ingredient=entry.getAsJsonObject();
            assertEquals("neoforge:components",ingredient.get("type").getAsString());
            assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
            var id=ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString();
            assertTrue(found.add(id));
        }
        assertEquals(family.stream().map(x->"gt6modern:"+x).collect(java.util.stream.Collectors.toSet()),found);
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
