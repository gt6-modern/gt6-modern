// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02SmelterAcquisitionSourceParityTest {
    private static final List<String> TIERS=List.of("steel","invar","titanium","tungsten_carbide");
    private static final List<Integer> PIPES=List.of(26142,26402,26182,26242);
    @BeforeAll static void requireLegacy(){LegacyReferenceAvailability.assumePresent();}

    @Test void fourPinnedHeatTierSourceRowsAndPresentNativePhysicalInputs()throws Exception{
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Heat_T={ANY.Stone,ANY.Steel,Invar,Ti,TungstenCarbide,ANY.W,"));
        var any=Files.readAllLines(legacy("gregapi/data/ANY.java"));
        assertTrue(compact(any.get(119)).contains(".addReRegistrationToThis(MT.Steel,MT.Knightmetal,MT.MeteoricSteel)"));
        assertTrue(compact(any.get(124)).contains(".addReRegistrationToThis(MT.Cu,MT.AnnealedCopper)"));
        var carbon=compact(loader.get(262));var tungsten=compact(loader.get(286));var carbide=compact(loader.get(287));
        assertTrue(carbon.contains("aMat=MT.C;")&&carbon.contains(",1019,1022,aClass,")&&carbon.contains("OP.plate.dat(MT.Graphene)"));
        assertTrue(tungsten.contains("aMat=ANY.W;")&&tungsten.contains(",1024,1022,aClass,")&&tungsten.contains("OP.plate.dat(aMat)"));
        assertTrue(carbide.contains("aMat=MT.Ta4HfC5;")&&carbide.contains(",1043,1022,aClass,")&&carbide.contains("OP.plate.dat(aMat)"));
        int[] nominal={32,128,512,2048};
        for(int i=0;i<4;i++){
            int id=20241+i,line=1431+i,inner=List.of(1024,1019,1019,1043).get(i);
            var source=compact(loader.get(line-1));
            assertTrue(source.contains("aMat=MT.DATA.Heat_T["+(i+1)+"]"));
            assertTrue(source.contains(","+id+",20001,aClass,"));
            assertTrue(source.contains("NBT_RECIPEMAP,RM.Smelter"));
            assertTrue(source.contains("NBT_INPUT,"+nominal[i]+","));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED,TD.Energy.HU")&&source.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_D"));
            assertTrue(source.contains("\"wUh\",\"PMP\",\"BCB\",'M',OP.casingMachine.dat(aMat),'U',aRegistry.getItem("+inner
                +"),'C',OP.plateDouble.dat(ANY.Cu),'B',Blocks.brick_block,'P',OP.pipeMedium.dat(aMat)"));
            var material=MaterialId.gt6Modern(TIERS.get(i));
            assertEquals("gt6modern:transport/fluid_pipe/"+PIPES.get(i),
                CatalogRecipeFormResolver.resolve(material,"pipe_medium",1).orElseThrow().itemId().toString());
            assertTrue(CatalogRecipeFormResolver.resolve(material,"casing_machine",1).isPresent());
            var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"
                +TIERS.get(i)+"_smelter_"+id+".json"))).getAsJsonObject();
            assertEquals(List.of("wUh","PMP","BCB"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertFalse(json.get("mirrored").getAsBoolean());
            var provenance=json.getAsJsonObject("source");
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",provenance.get("legacyPath").getAsString());
            assertEquals(Integer.toString(line),provenance.get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",provenance.get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+line
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",provenance.get("sourceEntryKey").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var keys=json.getAsJsonObject("key");
            assertEquals(Set.of("w","U","h","P","M","B","C"),keys.keySet());
            assertItem(keys,"U","gt6modern:machine/tool_machine/"+inner);
            assertItem(keys,"P","gt6modern:transport/fluid_pipe/"+PIPES.get(i));
            assertItem(keys,"B","minecraft:bricks");
            assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertMaterials(keys,"M",i==0?Set.of("steel","knightmetal","meteoric_steel"):Set.of(TIERS.get(i)),"casing_machine");
            assertMaterials(keys,"C",Set.of("copper","annealed_copper"),"plate_double");
        }
        for(var m:List.of("knightmetal","meteoric_steel")){
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(m),"casing_machine",1).isPresent());
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(m),"pipe_medium",1).isEmpty());
        }
        for(var m:List.of("copper","annealed_copper"))
            assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(m),"plate_double",1).isPresent());
        var cr=compact(Files.readString(legacy("gregapi/util/CR.java")));
        assertTrue(cr.contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        assertTrue(cr.contains("case'h':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.hammer);"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))).contains("getToolDamagePerContainerCraft(){return800;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java"))).contains("getToolDamagePerContainerCraft(){return400;}"));
    }

    private static void assertItem(JsonObject keys,String glyph,String id){
        assertEquals(id,keys.getAsJsonObject(glyph).getAsJsonObject("ingredient").get("item").getAsString());
    }
    private static void assertMaterials(JsonObject keys,String glyph,Set<String> materials,String variant){
        var ingredient=keys.getAsJsonObject(glyph).get("ingredient");
        var actual=new java.util.HashSet<String>();
        var objects=ingredient.isJsonArray()?ingredient.getAsJsonArray().asList():List.of(ingredient);
        for(var object:objects){
            var i=object.getAsJsonObject();assertEquals("neoforge:components",i.get("type").getAsString());
            assertEquals("gt6modern:form_"+variant,i.get("items").getAsString());
            actual.add(i.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
        }
        assertEquals(materials.stream().map(m->"gt6modern:"+m).collect(java.util.stream.Collectors.toSet()),actual);
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
