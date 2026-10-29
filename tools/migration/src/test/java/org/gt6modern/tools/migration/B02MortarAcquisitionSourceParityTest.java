// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02MortarAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }
    @Test void goldRodAndPinFollowLiteralMaterialsFlagsWearAndScraps() throws Exception {
        contains(lines("gregtech/loaders/c/Loader_Recipes_Handlers.java").get(417),"stick", "OreProcessing_CraftFrom( 1", "ingot", "ANTIMATTER.NOT", "COATED.NOT");
        var tools=lines("gregtech/loaders/a/Loader_Tools.java");
        contains(tools.get(249),"MT.Au");
        contains(tools.get(250),"ROLLING_PIN, tMaterial, tMaterial", "CR.DEF_MIR", "\"  S\", \" I \", \"S f\"");
        contains(tools.get(140),"setMaterialAmount(2*U", "OreDictToolNames.rollingpin");
        contains(String.join("\n",lines("gregtech/items/tools/crafting/GT_Tool_RollingPin.java")),"getToolDamagePerContainerCraft() {\n\t\treturn 50;");
        contains(lines("gregapi/item/multiitem/tools/ToolStats.java").get(186),"1+RNGSUS.nextInt(1+(int)(4*mMaterialAmount/U))");
        assertRecipe("gold_stick",List.of("X "," f"),false,418);
        assertRecipe("gold_rolling_pin",List.of("  S"," I ","S f"),true,251);
        var state=recipe("gold_rolling_pin").getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("gt6modern:tool_state");
        assertEquals("gt6modern:gold",state.get("primary_material").getAsString());
        assertEquals("gt6modern:gold",state.get("secondary_material").getAsString());
    }
    @Test void bowlReclaimFurnaceAndMortarPreserveExactRegisteredIdentities() throws Exception {
        var items=lines("gregtech/items/MultiItemRandomTools.java");
        contains(items.get(118),"addItem(995", "Items.clay_ball, 5", "CR.DEF_NCC");
        contains(items.get(131),"IL.Ceramic_Bowl_Raw", "\"k R\", \"C C\", \"CCC\"", "OD.itemClay", "OreDictToolNames.rollingpin");
        contains(lines("gregapi/load/LoaderItemData.java").get(531),"OD.itemClay", "Items.clay_ball");
        var machines=lines("gregtech/loaders/b/Loader_MultiTileEntities.java");
        contains(machines.get(2176),"32706", "MultiTileEntityMixingBowl", "RM.add_smelting(IL.Ceramic_Bowl_Raw.get(1), IL.Ceramic_Bowl.get(1), F, F, T)");
        contains(machines.get(2178),"32735", "MultiTileEntityMortar", "\"P\", \"B\"", "IL.Ceramic_Bowl", "OP.ingot.dat(ANY.Iron)");
        contains(lines("gregapi/block/multitileentity/MultiTileEntityRegistry.java").get(207),"CR.DEF_REV_NCC");
        contains(lines("gregapi/data/ANY.java").get(118),"MT.Fe, MT.WroughtIron, MT.IronCast, MT.IronCompressed, MT.PigIron, MT.MeteoricIron, MT.Meteorite, MT.Enori, MT.Steel, MT.Knightmetal, MT.MeteoricSteel");
        assertRecipe("clay_bowl",List.of("k R","C C","CCC"),false,132);
        assertRecipe("mortar",List.of("P","B"),false,2179);
        assertEquals(5,recipe("clay_bowl_reclaim").getAsJsonObject("result").get("count").getAsInt());
        for(String kind:List.of("smelting","blasting")) {
            var fired=recipe("ceramic_bowl_"+kind);
            assertEquals("minecraft:"+kind,fired.get("type").getAsString());
            assertEquals("2177",fired.getAsJsonObject("source").get("legacyLines").getAsString());
        }
    }
    private static void assertRecipe(String name,List<String> rows,boolean mirrored,int line)throws Exception {
        var r=recipe(name);assertEquals(rows,r.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
        assertEquals(mirrored,r.get("mirrored").getAsBoolean());
        assertEquals(""+line,r.getAsJsonObject("source").get("legacyLines").getAsString());
        assertTrue(r.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static List<String> lines(String path)throws Exception{return Files.readAllLines(root().resolve("legacy-reference/src/main/java/"+path));}
    private static JsonObject recipe(String name)throws Exception{return JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+name+".json"))).getAsJsonObject();}
    private static void contains(String text,String...tokens){for(String token:tokens)assertTrue(text.contains(token),token);}
}
