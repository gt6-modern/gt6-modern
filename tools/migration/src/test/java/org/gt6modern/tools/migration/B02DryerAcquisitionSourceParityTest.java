// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

class B02DryerAcquisitionSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fourExactDryerRowsRetainSourceTierShapePortsAndPayment() throws Exception {
        var source=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        var tiers=List.of("steel","invar","titanium","tungsten_carbide");
        int[] packet={32,128,512,2048},parallel={8,16,32,64},pipes={26142,26402,26182,26242};
        int[] pipeLines={1857,1856,1865,1872};
        var pipeMaterial=List.of("Steel","Invar","Ti","TungstenCarbide");
        for(int i=0;i<4;i++){
            int id=20311+i,line=1477+i;
            var row=source.get(line-1);
            assertTrue(row.contains("aMat = MT.DATA.Heat_T["+(i+1)+"]"));
            assertTrue(row.matches(".*,[ ]*"+id+",[ ]*20001,.*"));
            for(String token:List.of("\"wPh\", \"BMB\", \"BCB\"","'M', OP.casingMachine.dat(aMat)",
                "'C', OP.plateDouble.dat(ANY.Cu)","'B', Blocks.brick_block","'P', OP.pipeMedium.dat(aMat)",
                "NBT_ENERGY_ACCEPTED, TD.Energy.HU","NBT_ENERGY_ACCEPTED_SIDES, SBIT_D",
                "NBT_TANK_SIDE_IN, SBIT_B|SBIT_L","NBT_TANK_SIDE_OUT, SBIT_U","NBT_TANK_SIDE_AUTO_IN, SIDE_BACK",
                "NBT_TANK_SIDE_AUTO_OUT, SIDE_TOP","NBT_CHEAP_OVERCLOCKING, T"))
                assertTrue(row.contains(token),token);
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+packet[i]+",.*NBT_PARALLEL,\\s*"+parallel[i]+", NBT_PARALLEL_DURATION, T.*"));
            assertTrue(source.get(pipeLines[i]-1).contains("addFluidPipes("+(pipes[i]-2)+","));
            assertTrue(source.get(pipeLines[i]-1).contains("MT."+pipeMaterial.get(i)+");"));
            var json=JsonParser.parseString(Files.readString(root().resolve(
                "neoforge/src/generated/resources/data/gt6modern/recipe/b02/"+tiers.get(i)+"_dryer_"+id+".json"))).getAsJsonObject();
            assertEquals(Integer.toString(line),json.getAsJsonObject("source").get("legacyLines").getAsString());
            assertEquals("gt6modern:machine/basic_processing/"+id,json.getAsJsonObject("result").get("id").getAsString());
            assertEquals("gt6modern:transport/fluid_pipe/"+pipes[i],json.getAsJsonObject("key").getAsJsonObject("P")
                .getAsJsonObject("ingredient").get("item").getAsString());
            assertFalse(json.get("mirrored").getAsBoolean());
        }
        assertTrue(Files.readString(legacy("gregapi/data/MT.java")).matches(
            "(?s).*Heat_T\\s*=\\s*\\{ANY.Stone,\\s*ANY.Steel\\s*,\\s*Invar\\s*,\\s*Ti\\s*,\\s*TungstenCarbide\\s*,.*"));
        var any=Files.readString(legacy("gregapi/data/ANY.java"));
        assertTrue(any.contains("addReRegistrationToThis(MT.Steel, MT.Knightmetal, MT.MeteoricSteel)"));
        assertTrue(any.contains("addReRegistrationToThis(MT.Cu, MT.AnnealedCopper)"));
        var pipe=Files.readAllLines(legacy("gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java"));
        assertTrue(pipe.get(93).contains("OP.pipeMedium")&&pipe.get(93).contains("aID+ 2"));
        assertTrue(pipe.get(92).contains("OP.pipeSmall")&&pipe.get(94).contains("OP.pipeLarge"));
        var cr=Files.readString(legacy("gregapi/util/CR.java"));
        assertTrue(cr.contains("case 'h': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.hammer"));
        assertTrue(cr.contains("case 'w': tRecipeList.add(c); tRecipeList.add(OreDictToolNames.wrench"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/early/GT_Tool_HardHammer.java")).contains("400"));
        assertTrue(Files.readString(legacy("gregtech/items/tools/machine/GT_Tool_Wrench.java")).contains("800"));
        assertTrue(Files.readAllLines(legacy("gregtech/loaders/c/Loader_Recipes_OreDict.java")).get(189)
            .matches(".*RM.Drying\\s*\\.addRecipe1\\(T, 16,\\s*128,.*FL.DistW.make\\(64\\).*BlocksGT.Log1.*"));
    }

    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
