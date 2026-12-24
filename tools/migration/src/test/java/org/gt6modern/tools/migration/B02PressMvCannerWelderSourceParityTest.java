// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02PressMvCannerWelderSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void threeTierTwoAssembliesMatchSourceRowsAndTierDefinitions() throws Exception {
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        check(source,1426,20232,"steel_press_20232",List.of("MT.DATA.Kinetic_T[2]",
            "\"RS\", \"PM\", \"Pw\"","OP.casingMachine.dat(aMat)","OP.plateDouble.dat(aMat)",
            "OP.spring.dat(aMat)","OP.stick.dat(aMat)"));
        check(source,1380,20162,"mv_canner_20162",List.of("MT.DATA.Electric_T[2]",
            "\"wPh\", \"XMX\", \"CPW\"","IL.PUMPS[2]","OD_CIRCUITS[2]","MT.DATA.CABLES_01[2]",
            "OP.pipeSmall .dat(MT.StainlessSteel)","OP.casingMachine.dat(aMat)"));
        check(source,1491,20332,"mv_laser_welder_20332",List.of("MT.DATA.Electric_T[2]",
            "\"TLT\", \"GPG\", \"CMC\"","OD.craftingHardenedClay","OD_CIRCUITS[2]",
            "DYE_OREDICTS_LENS[DYE_INDEX_Yellow]","OP.screw.dat(aMat)","OP.gearGtSmall.dat(aMat)","OP.casingMachine.dat(aMat)"));
        var mt=Files.readString(legacy("gregapi/data/MT.java"));
        assertTrue(mt.matches("(?s).*CABLES_01\\s*=\\s*\\{\\s*OP.cableGt01.dat\\(Pb\\),\\s*OP.cableGt01.dat\\(Sn\\),\\s*OP.cableGt01.dat\\(ANY.Cu\\).*"));
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        assertTrue(any.lines().filter(l->l.stripLeading().startsWith("Cu ")&&l.contains(".addReRegistrationToThis("))
            .findFirst().orElseThrow().contains("MT.Cu, MT.AnnealedCopper"));
    }
    private static void check(List<String> source,int line,int id,String name,List<String> tokens) throws Exception {
        var row=source.get(line-1);
        assertTrue(row.matches(".*,[ ]*"+id+",[ ]*20001,.*"));
        for(var token:tokens) assertTrue(row.contains(token),token);
        var recipe=JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+name+".json"))).getAsJsonObject();
        assertEquals(Integer.toString(line),recipe.getAsJsonObject("source").get("legacyLines").getAsString());
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals("gt6modern:machine/basic_processing/"+id,recipe.getAsJsonObject("result").get("id").getAsString());
    }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static Path legacy(String path) { return root().resolve("legacy-reference/src/main/java/"+path); }
}
