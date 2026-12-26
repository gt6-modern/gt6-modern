// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02PolarizerMagneticSeparatorAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void tenSourceRowsKeepExactFixedElectricTShapesToolsAndMuContracts() throws Exception {
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tiers=List.of("steel_galvanized","aluminium","stainless_steel","chromium","titanium");
        long[] rates={32,128,512,2048,8192};
        for(int i=0;i<tiers.size();i++){
            String polarizer=check(rows,1418+i,20221+i,tiers.get(i)+"_polarizer",i+1,
                List.of("\"TwT\", \"PMP\", \"TdT\"","NBT_RECIPEMAP, RM.Polarizer","NBT_ENERGY_ACCEPTED_SIDES, SBIT_U|SBIT_D"));
            assertTrue(polarizer.matches(".*NBT_INPUT,\\s*"+rates[i]+",.*"));
            String separator=check(rows,1470+i,20301+i,tiers.get(i)+"_magnetic_separator",i+1,
                List.of("\"TwT\", \"TdT\", \"PMP\"","NBT_RECIPEMAP, RM.MagneticSeparator","NBT_ENERGY_ACCEPTED_SIDES, SBIT_U"));
            assertTrue(separator.matches(".*NBT_INPUT,\\s*"+rates[i]+",.*"));
        }
        var mt=Files.readString(legacy("gregapi/data/MT.java")).replaceAll("\\s+","");
        assertTrue(mt.contains("Electric_T={TinAlloy,SteelGalvanized,Al,StainlessSteel,Cr,Ti,"));
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(cr.contains("case 'd': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.screwdriver"));
        var screwdriver=Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Screwdriver.java"));
        assertTrue(screwdriver.matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return 400;.*"));
        var wrench=Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java"));
        assertTrue(wrench.matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{return 800;.*"));
    }

    private static String check(List<String> rows,int line,int id,String name,int tier,List<String> tokens) throws Exception {
        String row=rows.get(line-1);
        assertTrue(row.matches(".*,[ ]*"+id+",[ ]*20001,.*"));
        assertTrue(row.contains("MT.DATA.Electric_T["+tier+"]"));
        for(String token:tokens)assertTrue(row.contains(token),token);
        assertTrue(row.contains("'T', OP.screw.dat(aMat)")&&row.contains("'P', OP.plate.dat(aMat)")&&row.contains("'M', OP.casingMachine.dat(aMat)")
            &&row.contains("NBT_ENERGY_ACCEPTED, TD.Energy.MU"));
        var j=JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+name+"_"+id+".json"))).getAsJsonObject();
        assertEquals(Integer.toString(line),j.getAsJsonObject("source").get("legacyLines").getAsString());
        assertEquals("gt6modern:machine/basic_processing/"+id,j.getAsJsonObject("result").get("id").getAsString());
        assertFalse(j.get("mirrored").getAsBoolean());
        return row;
    }

    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
