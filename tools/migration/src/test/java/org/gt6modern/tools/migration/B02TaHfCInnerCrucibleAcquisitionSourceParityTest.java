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
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02TaHfCInnerCrucibleAcquisitionSourceParityTest {
    @BeforeAll static void requireLegacy(){LegacyReferenceAvailability.assumePresent();}
    @Test void pinnedExactTaHfCInnerSourceAndExistingHighestSmelterDependency()throws Exception{
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var source=compact(loader.get(287));
        assertTrue(source.contains("aMat=MT.Ta4HfC5;")&&source.contains(",1043,1022,aClass,")
            &&source.contains("\"PhP\",\"PwP\",\"PPP\",'P',OP.plate.dat(aMat)"));
        var downstream=compact(loader.get(1433));
        assertTrue(downstream.contains("aMat=MT.DATA.Heat_T[4]")&&downstream.contains(",20244,20001,aClass,")
            &&downstream.contains("\"wUh\",\"PMP\",\"BCB\",'M',OP.casingMachine.dat(aMat),'U',aRegistry.getItem(1043)"));
        var plate=CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern("tantalum_hafnium_carbide"),"plate",1).orElseThrow();
        assertFalse(plate.components().isEmpty());
        var cr=compact(Files.readString(legacy("gregapi/util/CR.java")));
        assertTrue(cr.contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        assertTrue(cr.contains("case'h':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.hammer);"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))).contains("getToolDamagePerContainerCraft(){return800;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java"))).contains("getToolDamagePerContainerCraft(){return400;}"));
        var json=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/tantalum_hafnium_carbide_inner_crucible_1043.json"))).getAsJsonObject();
        assertFalse(json.get("mirrored").getAsBoolean());
        assertEquals(List.of("PhP","PwP","PPP"),json.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
        assertEquals("gt6modern:machine/tool_machine/1043",json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
        assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L288#MultiTileEntitySmeltery@3703e40308c8c030763fd6297dea8b210d2a77b1",json.getAsJsonObject("source").get("sourceEntryKey").getAsString());
        var keys=json.getAsJsonObject("key");assertEquals(Set.of("P","h","w"),keys.keySet());
        assertEquals("craftingToolHardHammer",keys.getAsJsonObject("h").get("tool").getAsString());
        assertEquals("craftingToolWrench",keys.getAsJsonObject("w").get("tool").getAsString());
        var ingredient=keys.getAsJsonObject("P").getAsJsonObject("ingredient");
        assertEquals("neoforge:components",ingredient.get("type").getAsString());
        assertEquals("gt6modern:form_plate",ingredient.get("items").getAsString());
        assertEquals("gt6modern:tantalum_hafnium_carbide",ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
