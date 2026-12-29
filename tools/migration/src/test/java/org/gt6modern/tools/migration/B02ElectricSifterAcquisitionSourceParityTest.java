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

class B02ElectricSifterAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void exactFiveElectricSifterSourceRowsRequireCompactPistonsEarnedFromCompactMotors() throws Exception {
        var loader=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tech=Files.readAllLines(legacy("gregtech/items/MultiItemTechnological.java"));
        assertTrue(compact(tech.get(49-1)).contains("IL.MOTORS[i].set(addItem(12000+i,"));
        assertTrue(compact(tech.get(52-1)).contains("IL.PISTONS[i].set(addItem(12060+i,"));
        var pistonSource=compact(tech.get(421-1));
        assertTrue(pistonSource.contains("CR.shaped(IL.PISTONS[i].get(1),CR.DEF_REV,\"TPP\",\"dSS\",\"TMG\""));
        for (var token : List.of("'M',IL.MOTORS[i]","'P',OP.plate.dat(MT.DATA.Electric_T[i])",
            "'S',OP.stick.dat(MT.DATA.Electric_T[i])","'G',OP.gearGtSmall.dat(MT.DATA.Electric_T[i])",
            "'T',OP.screw.dat(MT.DATA.Electric_T[i])")) assertTrue(pistonSource.contains(token),token);

        var il=compact(Files.readString(legacy("gregapi/data/IL.java")));
        assertTrue(il.contains("MOTORS={Electric_Motor_ULV,Electric_Motor_LV,Electric_Motor_MV,Electric_Motor_HV,Electric_Motor_EV,Electric_Motor_IV,"));
        assertTrue(il.contains("PISTONS={Electric_Piston_ULV,Electric_Piston_LV,Electric_Piston_MV,Electric_Piston_HV,Electric_Piston_EV,Electric_Piston_IV,"));
        var mt=compact(Files.readString(legacy("gregapi/data/MT.java")));
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        var materials=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        int[] rows={407,409,410,411,412};
        var generated=root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02");

        for (int i=1;i<=5;i++) {
            int id=20370+i,line=1517+i;
            var source=compact(loader.get(line-1));
            assertTrue(source.contains("aMat=MT.DATA.Electric_T["+i+"]"));
            assertTrue(source.contains(","+id+",20001,aClass,"));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED,TD.Energy.EU"));
            assertTrue(source.contains("NBT_RECIPEMAP,RM.Sifting"));
            assertTrue(source.contains("NBT_EFFICIENCY,5000"));
            assertTrue(source.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_B"));
            assertTrue(source.contains("\"WxW\",\"RMR\",\"SwS\",'M',OP.casingMachineDouble.dat(aMat),'S',IL.PISTONS["+i
                +"],'W',OP.wireFine.dat(aMat),'R',OP.stick.dat(aMat)"));
            assertTrue(compact(tech.get(rows[i-1]-1)).contains("CR.shaped(IL.MOTORS["+i+"].get(1),CR.DEF_REV,\"CWR\",\"WIW\",\"PWC\""));
            var piston=JsonParser.parseString(Files.readString(generated.resolve("advanced/tier"+i+"_piston.json"))).getAsJsonObject();
            assertFalse(piston.get("mirrored").getAsBoolean());
            assertEquals(List.of("TPP","dSS","TMG"),piston.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertEquals("421",piston.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals(techId(12060+i),piston.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,piston.getAsJsonObject("result").get("count").getAsInt());
            assertEquals(techId(12000+i),piston.getAsJsonObject("key").getAsJsonObject("M").getAsJsonObject("ingredient").get("item").getAsString());
            assertEquals("craftingToolScrewdriver",piston.getAsJsonObject("key").getAsJsonObject("d").get("tool").getAsString());

            var material=materials.get(i-1);
            var json=JsonParser.parseString(Files.readString(generated.resolve(material+"_electric_sifter_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(List.of("WxW","RMR","SwS"),json.getAsJsonArray("pattern").asList().stream().map(x->x.getAsString()).toList());
            assertEquals("src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java",json.getAsJsonObject("source").get("legacyPath").getAsString());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("MultiTileEntityBasicMachine",json.getAsJsonObject("source").get("legacySymbol").getAsString());
            assertEquals("source/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L"+line
                +"#MultiTileEntityBasicMachine@3703e40308c8c030763fd6297dea8b210d2a77b1",
                json.getAsJsonObject("source").get("sourceEntryKey").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals(1,json.getAsJsonObject("result").get("count").getAsInt());
            var key=json.getAsJsonObject("key");
            assertEquals(Set.of("W","x","R","M","S","w"),key.keySet());
            assertEquals(techId(12060+i),key.getAsJsonObject("S").getAsJsonObject("ingredient").get("item").getAsString());
            for (var symbol : List.of("M","W","R")) {
                var ingredient=key.getAsJsonObject(symbol).getAsJsonObject("ingredient");
                var form=switch(symbol) {
                    case "M" -> "casing_machine_double";
                    case "W" -> "wire_fine";
                    case "R" -> "stick";
                    default -> throw new AssertionError(symbol);
                };
                assertEquals("gt6modern:form_"+form,ingredient.get("items").getAsString());
                assertEquals("gt6modern:"+material,ingredient.getAsJsonObject("components").get("gt6modern:material_id").getAsString());
            }
            assertEquals("craftingToolWireCutter",key.getAsJsonObject("x").get("tool").getAsString());
            assertEquals("craftingToolWrench",key.getAsJsonObject("w").get("tool").getAsString());
        }
        var cr=compact(Files.readString(legacy("gregapi/util/CR.java")));
        assertTrue(cr.contains("case'x':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wirecutter);"));
        assertTrue(cr.contains("case'w':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.wrench);"));
        assertTrue(cr.contains("case'd':tRecipeList.add(c);tRecipeList.add(OreDictToolNames.screwdriver);"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_WireCutter.java")))
            .contains("getToolDamagePerContainerCraft(){return400;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")))
            .contains("getToolDamagePerContainerCraft(){return800;}"));
        assertTrue(compact(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Screwdriver.java")))
            .contains("getToolDamagePerContainerCraft(){return400;}"));
    }

    private static String techId(int id) { return "gt6modern:standalone_multi_item_technological_"+id; }
    private static String compact(String source) { return source.replaceAll("\\s+",""); }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
