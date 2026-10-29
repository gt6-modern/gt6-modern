// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02ElectricalInstrumentAcquisitionSourceParityTest {
    @BeforeAll static void sourceAvailable(){LegacyReferenceAvailability.assumePresent();}
    @Test void distinctSourceShapesMetalsAndTinWireRemainLiteral() throws Exception {
        var random=lines("gregtech/items/MultiItemRandomTools.java");
        has(random.get(530),"addItem(10003","TOOL_electrometer");
        has(random.get(535),"CR.DEF_REV","\"TXT\", \"PCP\", \"TdT\"","OP.wireFine   .dat(ANY.Cu","OP.plate.dat(MT.SteelGalvanized)","OP.screw.dat(MT.SteelGalvanized)","OD_CIRCUITS[1]");
        var tech=lines("gregtech/items/MultiItemTechnological.java");
        has(tech.get(55),"IL.SENSORS[i]","addItem(12140+i");
        has(tech.get(447),"IL.SENSORS[1]","CR.DEF_REV","\"P Q\", \"PS \", \"CPP\"","OP.gem.dat(ANY.SiO2)","MT.DATA.WIRES_01[1]","MT.DATA.Electric_T[1]","OD_CIRCUITS[1]");
        var mt=lines("gregapi/data/MT.java");has(mt.get(3596),"OP.wireGt01.dat(Sn)");has(mt.get(3690),"{TinAlloy , SteelGalvanized");
        var driver=String.join("\n",lines("gregtech/items/tools/machine/GT_Tool_Screwdriver.java"));has(driver,"getToolDamagePerContainerCraft()","return 400;");
        checkRecipe("handheld_electrometer",List.of("TXT","PCP","TdT"),"536","standalone_multi_item_random_tools_10003");
        checkRecipe("compact_lv_sensor",List.of("P Q","PS ","CPP"),"448","standalone_multi_item_technological_12141");
    }
    @Test void higherTierCircuitsRemainLegalWithoutInventingLowerTierManufacture() throws Exception {
        var tech=lines("gregtech/items/MultiItemTechnological.java");var aliases=lines("gregapi/load/LoaderOreDictReRegistrations.java");
        for(int tier=1;tier<=6;tier++) {
            has(tech.get(698+tier),"addItem("+(30300+tier),"OD_CIRCUITS["+tier+"]");
            has(aliases.get(373+tier),"OD_CIRCUITS["+tier+"]","OD_CIRCUITS["+(tier-1)+"]");
            var tag=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/tags/item/circuit"+tier+".json"))).getAsJsonObject();
            String circuit="gt6modern:standalone_multi_item_technological_"+(30300+tier);
            assertTrue(tag.getAsJsonArray("values").asList().stream().anyMatch(v->v.getAsString().equals(circuit)));
        }
        has(tech.get(736),"IL.Circuit_Ultimate","IL.Circuit_Board_Ultimate","MT.SolderingAlloy");
    }
    private static void checkRecipe(String name,List<String> rows,String line,String output)throws Exception {
        var r=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+name+".json"))).getAsJsonObject();
        assertEquals(rows,r.getAsJsonArray("pattern").asList().stream().map(v->v.getAsString()).toList());assertFalse(r.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:"+output,r.getAsJsonObject("result").get("id").getAsString());assertEquals(line,r.getAsJsonObject("source").get("legacyLines").getAsString());
        assertTrue(r.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    private static void has(String actual,String...tokens){for(var t:tokens)assertTrue(actual.contains(t),t);}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static List<String> lines(String p)throws Exception{return Files.readAllLines(root().resolve("legacy-reference/src/main/java/"+p));}
}
