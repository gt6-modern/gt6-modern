// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02ThermometerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }
    @Test void literalThermometerPatternAndMercuryRegistrationsMatchPinnedSource() throws Exception {
        var tools=lines("gregtech/items/MultiItemRandomTools.java");
        assertTrue(tools.get(527).contains("addItem(10000"));
        var source=tools.get(533);
        for(var token:List.of("CR.DEF_REV", "\" GD\", \"GQG\", \"PG \"", "OP.plate.dat(ANY.Cu)",
                "OP.plate.dat(MT.Glass)", "DYE_OREDICTS[DYE_INDEX_Red]", "OD.itemQuicksilver")) assertTrue(source.contains(token),token);
        var registrations=lines("gregapi/load/LoaderOreDictReRegistrations.java");
        var forms=List.of("oreRaw","gemFlawless","gem","dust","ingot","plate","plateGem","crystal");
        for(int i=0;i<forms.size();i++) {
            assertTrue(registrations.get(491+i).contains("\""+forms.get(i)+"Mercury\""));
            assertTrue(registrations.get(491+i).contains("OD.itemQuicksilver"));
        }
        var recipe=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b02/handheld_thermometer.json"))).getAsJsonObject();
        assertEquals(List.of(" GD","GQG","PG "),recipe.getAsJsonArray("pattern").asList().stream().map(e->e.getAsString()).toList());
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:standalone_multi_item_random_tools_10000",recipe.getAsJsonObject("result").get("id").getAsString());
        assertEquals("534",recipe.getAsJsonObject("source").get("legacyLines").getAsString());
        assertTrue(recipe.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    @Test void mercuryBottleIsQuicksilverAndReturnsVanillaBottleAtStack64() throws Exception {
        var bottles=lines("gregtech/items/MultiItemBottles.java");
        assertTrue(bottles.get(398).contains("addItem(32765"));assertTrue(bottles.get(398).contains("OD.itemQuicksilver"));
        assertTrue(bottles.get(419).contains("return IL.Bottle_Empty.get(1)"));
        assertTrue(bottles.get(424).contains("ST.meta_(aStack) >= 32000 ? 64"));
        assertTrue(lines("gregapi/load/LoaderItemList.java").get(752).contains("IL.Bottle_Empty"));
        assertTrue(lines("gregapi/load/LoaderItemList.java").get(752).contains("Items.glass_bottle"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static List<String> lines(String path)throws Exception{return Files.readAllLines(root().resolve("legacy-reference/src/main/java/"+path));}
}
