// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03ElectromagnetAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void fiveMagnetSourceRowsPinIndependentMaterialsWidthsAndToolCosts()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(863).contains("aClass = MultiTileEntityMagnetElectric.class"));
        var wires=List.of("wireGt01.dat(ANY.Cu","wireGt02.dat(ANY.Cu","wireGt04.dat(MT.AnnealedCopper","wireGt08.dat(MT.AnnealedCopper","wireGt16.dat(MT.AnnealedCopper");
        for(int i=0;i<5;i++){
            int line=865+i,id=10031+i;var row=rows.get(line-1);
            assertTrue(row.contains("MT.DATA.Electric_T["+(i+1)+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10031,.*"));
            for(var token:List.of("\"CxC\", \"CMC\", \"CwC\"","'M', OP.casingMachine.dat(aMat)",wires.get(i)))
                assertTrue(row.contains(token),token);
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/electromagnet_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java")).get(3690);
        assertTrue(mt.matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,.*"));
        assertTrue(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var cr=Files.readAllLines(legacy("gregapi/util/CR.java"));
        assertTrue(cr.get(357).contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(cr.get(358).contains("case 'x': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wirecutter"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_WireCutter.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 800;.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
