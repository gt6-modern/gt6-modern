// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B03ElectricHeaterAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void fiveHeaterSourceRowsPinIndependentMaterialsWidthsAndToolCost()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(rows.get(815).contains("aClass = MultiTileEntityHeaterElectric.class"));
        var wires=List.of("wireGt01.dat(ANY.Cu","wireGt02.dat(MT.Constantan","wireGt04.dat(MT.Kanthal","wireGt08.dat(MT.Nichrome","wireGt16.dat(MT.SiC");
        for(int i=0;i<5;i++){
            int line=817+i,id=10001+i;var row=rows.get(line-1);
            assertTrue(row.contains("MT.DATA.Electric_T["+(i+1)+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*10001,.*"));
            for(var token:List.of("\"TCT\", \"CMC\", \"TCd\"","'M', OP.casingMachineDouble.dat(aMat)","'T', OP.screw.dat(aMat)",wires.get(i)))
                assertTrue(row.contains(token),token);
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b03/electric_heater_"+id+".json"))).getAsJsonObject();
            assertFalse(json.get("mirrored").getAsBoolean());
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/energy_converter/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertTrue(json.getAsJsonObject("source").get("sourceEntryKey").getAsString()
                .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var mt=Files.readAllLines(legacy("gregapi/data/MT.java")).get(3690);
        assertTrue(mt.matches(".*Electric_T\\s*=\\s*\\{TinAlloy\\s*,\\s*SteelGalvanized\\s*,\\s*Al\\s*,\\s*StainlessSteel\\s*,\\s*Cr\\s*,\\s*Ti\\s*,.*"));
        assertTrue(Files.readAllLines(legacy("gregapi/data/ANY.java")).get(124).contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        assertTrue(Files.readString(legacy("gregapi/util/CR.java"))
            .contains("case 'd': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.screwdriver"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Screwdriver.java"))
            .matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String p){return root().resolve("legacy-reference/src/main/java/"+p);}
}
