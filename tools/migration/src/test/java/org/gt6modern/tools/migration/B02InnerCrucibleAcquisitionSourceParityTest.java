// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02InnerCrucibleAcquisitionSourceParityTest {
    private static final Set<String> QUARTZ=Set.of("blaze_quartz","certus_quartz","charged_certus_quartz","elven_quartz","fluix",
        "lavender_quartz","mana_quartz","milky_quartz","quartz_black","quartzite","red_quartz","smokey_quartz","sunny_quartz","void_quartz");
    @BeforeAll static void requireLegacy(){LegacyReferenceAvailability.assumePresent();}
    @Test void pinnedSourceRowsPhysicalQuartzFamilyAndTools()throws Exception{
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var quartz=compact(loader.get(261));var iridium=compact(loader.get(283));
        assertTrue(quartz.contains("aMat=ANY.Quartz;")&&quartz.contains(",1018,1022,aClass,")&&quartz.contains("\"BhB\",\"ByB\",\"BBB\",'B',OP.gem.dat(ANY.Quartz)"));
        assertTrue(iridium.contains("aMat=MT.Ir;")&&iridium.contains(",1039,1022,aClass,")&&iridium.contains("\"PhP\",\"PwP\",\"PPP\",'P',OP.plate.dat(aMat)"));
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java"));
        assertTrue(compact(mt.get(178)).contains("ANY.Quartz"));
        for(int i=1552;i<1566;i++)assertTrue(compact(mt.get(i)).contains("=quartz("));
        assertTrue(compact(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(130)).contains(".addReRegistrationToThis(MT.STONES.Quartzite)"));
        var typed=new java.util.HashSet<String>();
        for(var member:RuleMaterialProfiles.members("Quartz")){
            var id=member.materialId();
            CatalogRecipeFormResolver.resolve(id,"gem",1).filter(s->!s.components().isEmpty()).ifPresent(s->typed.add(id.value().path()));
        }
        assertEquals(QUARTZ,typed);
        assertTrue(CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("iridium"),"plate",1).isPresent());
        var cr=compact(Files.readString(legacy("gregapi/util/CR.java")));
        assertTrue(cr.contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        assertTrue(cr.contains("case'h':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.hammer);"));
        assertTrue(cr.contains("case'y':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.chisel);"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))).contains("getToolDamagePerContainerCraft(){return800;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java"))).contains("getToolDamagePerContainerCraft(){return400;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_Chisel.java"))).contains("getToolDamagePerContainerCraft(){return400;}"));
        String[] names={"quartz_inner_crucible_1018","iridium_inner_crucible_1039"};
        int[] ids={1018,1039},lines={262,284};
        for(int i=0;i<2;i++){
            var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+names[i]+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(i==0?List.of("BhB","ByB","BBB"):List.of("PhP","PwP","PPP"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
            assertEquals("gt6modern:machine/tool_machine/"+ids[i],json.getAsJsonObject("result").get("id").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+lines[i]
                +"#MultiTileEntitySmeltery@3703e40308c8c030763fd6297dea8b210d2a77b1",json.getAsJsonObject("source").get("sourceEntryKey").getAsString());
            var keys=json.getAsJsonObject("key");
            assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
            assertEquals(i==0?"craftingToolChisel":"craftingToolWrench",keys.getAsJsonObject(i==0?"y":"w").get("tool").getAsString());
        }
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
