// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02MechanicalMixerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fourExactMechanicalMixerRowsRetainSourceTierShapePortsAndPayment() throws Exception {
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tiers=List.of("bronze","steel","titanium","tungstensteel");
        var plates=List.of("plate","plateDouble","plateTriple","plateQuadruple");
        int[] packet={32,128,512,2048},parallel={4,8,16,32};
        for(int i=0;i<4;i++){
            int id=20181+i,line=1392+i;
            var row=source.get(line-1);
            assertTrue(row.contains("aMat = MT.DATA.Kinetic_T["+(i+1)+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*20001,.*"));
            for(String token:List.of("\"PMP\", \"PRP\", \"hSw\"","'M', OP.casingMachine.dat(aMat)",
                "'S', OP.stick.dat(aMat)","'R', OP.rotor.dat(MT.StainlessSteel)",
                "'P', OP."+plates.get(i)+".dat(MT.StainlessSteel)",
                "NBT_ENERGY_ACCEPTED, TD.Energy.RU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_D"))
                assertTrue(row.contains(token),token);
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+packet[i]+",.*NBT_PARALLEL,\\s*"+parallel[i]+", NBT_PARALLEL_DURATION, T.*"));
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+tiers.get(i)+"_mixer_"+id+".json"))).getAsJsonObject();
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
        }
        assertTrue(Files.readString(legacy("gregapi/data/MT.java")).matches(
            "(?s).*Kinetic_T\\s*=\\s*\\{ANY.Wood\\s*,\\s*Bronze\\s*,\\s*ANY.Steel\\s*,\\s*Ti\\s*,\\s*TungstenSteel\\s*,.*"));
        assertTrue(Files.readString(legacy("gregapi/data/ANY.java"))
            .contains("addReRegistrationToThis(MT.Steel, MT.Knightmetal, MT.MeteoricSteel)"));
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'h': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.hammer"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java")).contains("400"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
        assertTrue(Files.readAllLines(legacy("gregtech/loaders/c/Loader_Recipes_Vanilla.java")).get(888)
            .matches(".*RM.Mixer\\s*\\.addRecipe2\\(T, 16,\\s*16, OM.dust\\(MT.EnderPearl\\s*\\), OM.dust\\(MT.Blaze, U9\\), OM.dust\\(MT.EnderEye\\s*\\)\\);"));
    }

    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
