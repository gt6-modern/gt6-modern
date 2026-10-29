// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02AdvancedCraftingTableAcquisitionSourceParityTest {
    @BeforeAll static void sourceAvailable(){LegacyReferenceAvailability.assumePresent();}
    @Test void leadIdentityRecipeAndRetainedStackCompatibilityAreExplicit() throws Exception {
        var machines=lines("gregtech/loaders/b/Loader_MultiTileEntities.java");
        has(machines.get(135),"5000+aID","MultiTileEntityAdvancedCraftingTable",", 16,", "\"PdP\", \"TWT\", \"PCP\"", "OP.screw.dat(aMat)","OP.plate.dat(aMat)","OD.craftingWorkBench","OD.craftingChest");
        has(machines.get(185),"MT.Pb",",    0,");
        var registry=lines("gregapi/block/multitileentity/MultiTileEntityRegistry.java");
        has(registry.get(147),"int aStackSize");has(registry.get(207),"CR.DEF_REV_NCC");
        var items=lines("gregapi/load/LoaderItemData.java");has(items.get(695),"OD.craftingWorkBench","Blocks.crafting_table");
        has(items.get(2577),"OD.craftingChest","Blocks.chest");has(items.get(2578),"OD.craftingChest","Blocks.trapped_chest");
        check("lead_advanced_crafting_table",List.of("PdP","TWT","PCP"),"136","gt6modern:machine/tool_machine/5000181");
        var catalog=Files.readString(root().resolve("migration/generated/machine-catalog.json"));
        assertTrue(catalog.contains("gt6modern:machine/tool_machine/5000181"));
    }
    @Test void leadPartsUseExistingSourceProcessingAndToolCosts() throws Exception {
        has(lines("gregtech/loaders/c/Loader_Recipes_Handlers.java").get(417),"stick", "\"X \"", "\" f\"");
        var processing=lines("gregtech/loaders/b/Loader_OreProcessing.java");
        has(processing.get(163),"stick2bolt","( 2,","\"s \"", "\" S\"");
        has(processing.get(164),"bolt2screw","( 1,","\"fX\"", "\"X \"");
        check("lead_stick",List.of("X "," f"),"418","gt6modern:form_stick");
        check("lead_bolt",List.of("s "," S"),"164","gt6modern:form_bolt");
        check("lead_screw",List.of("fX","X "),"165","gt6modern:form_screw");
        for(var tool:List.of("File","Saw","Screwdriver")) {
            var source=String.join("\n",lines("gregtech/items/tools/"+(tool.equals("File")?"crafting":tool.equals("Saw")?"early":"machine")+"/GT_Tool_"+tool+".java"));
            has(source,"getToolDamagePerContainerCraft()","return "+(tool.equals("Saw")?100:400)+";");
        }
    }
    private static void check(String name,List<String> rows,String line,String output)throws Exception {
        var r=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+name+".json"))).getAsJsonObject();
        assertEquals(rows,r.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());assertFalse(r.get("mirrored").getAsBoolean());
        assertEquals(output,r.getAsJsonObject("result").get("id").getAsString());assertEquals(line,r.getAsJsonObject("source").get("legacyLines").getAsString());
        assertTrue(r.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    private static void has(String actual,String...tokens){for(var t:tokens)assertTrue(actual.contains(t),t);}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static List<String> lines(String p)throws Exception{return Files.readAllLines(root().resolve("legacy-reference/src/main/java/"+p));}
}
