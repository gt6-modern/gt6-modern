// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import org.junit.jupiter.api.*;

class B03HotFluidGeneratorManufacturingSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}
    @Test void eightPinnedExchangersRetainExactManufacturingContract() throws Exception {
        var source=Files.readAllLines(root().resolve("legacy-reference/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] ids={9103,9107,9108,9109,9153,9157,9158,9159};
        int[] lines={709,710,711,712,714,715,716,717};
        String[] materials={"MT.Invar","ANY.W","MT.TungstenSteel","MT.Ta4HfC5"};
        for(int i=0;i<8;i++) {
            var s=source.get(lines[i]-1);
            for(var token:List.of("aMat = "+materials[i%4],""+ids[i],"\"PCP\", \"OwO\", \"PMP\"",
                "OP."+(i<4?"casingMachine":"casingMachineQuadruple")+".dat(aMat)",
                "OP."+(i<4?"pipeSmall":"pipeLarge")+".dat(ANY.Cu)",
                "OP."+(i<4?"plate":"plateQuadruple")+".dat(MT.Pb)",
                "OP."+(i<4?"plateDouble":"plateDense")+".dat("+(i%4==0?"ANY.Cu":"MT.AnnealedCopper"))) assertTrue(s.contains(token),token);
            var r=JsonParser.parseString(Files.readString(root().resolve("neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_"+ids[i]+".json"))).getAsJsonObject();
            assertFalse(r.get("mirrored").getAsBoolean());
            assertEquals(""+lines[i],r.getAsJsonObject("source").get("legacyLines").getAsString());
            assertTrue(r.getAsJsonObject("source").get("sourceEntryKey").getAsString().endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
        }
        var cr=Files.readString(root().resolve("legacy-reference/src/main/java/gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(root().resolve("legacy-reference/src/main/java/gregapi/data/CS.java")).contains("craftingToolWrench"));
        var wrench=Files.readString(root().resolve("legacy-reference/src/main/java/gregtech/items/tools/machine/GT_Tool_Wrench.java"));
        assertTrue(wrench.contains("800"));
    }
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
}
