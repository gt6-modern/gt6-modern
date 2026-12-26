// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02MagneticSeparatorSourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void exactTinySourcePreservesIndependentPerUnitChancesAndMachineAlias() throws Exception {
        String source=line("gregtech/loaders/c/Loader_Recipes_Ores.java",51).replaceAll("\\s+","");
        assertTrue(source.contains("RM.MagneticSeparator.addRecipe1(T,16,16,newlong[]{9640,72,72,72,72,72},"
            +"dustTiny.mat(MT.SluiceSand,1),dustTiny.mat(MT.Stone,1),dustTiny.mat(MT.Fe,2),"
            +"dustTiny.mat(MT.Nd,1),dustTiny.mat(MT.Ni,1),dustTiny.mat(MT.Co,1),dustTiny.mat(MT.Mn,1))"));
        String constructor=line("gregapi/recipes/Recipe.java",179).replaceAll("\\s+","");
        assertTrue(constructor.contains("addRecipe1(booleanaOptimize,longaEUt,longaDuration,long[]aChances,ItemStackaInput,ItemStack...aOutputs)"));
        assertTrue(constructor.contains("aOutputs,NI,aChances,ZL_FS,ZL_FS,aDuration,aEUt,0"));
        String recipe=Files.readString(legacy("gregapi/recipes/Recipe.java"));
        assertTrue(recipe.contains("int l = UT.Code.bindInt(aDuration / 16)"));
        assertTrue(recipe.contains("for (; l > 1; l--)"));
        assertTrue(recipe.contains("for (int j = 0, k = tOutput.stackSize * aProcessCount; j < k; j++) if (aRandom.nextInt(tMax) < tChance)"));
        assertTrue(recipe.contains("if (aIndex < 0 || aIndex >= mMaxChances.length) return 10000"));
        assertTrue(recipe.contains("if (rArray[i] == null) rArray[i] = ST.amount(1, tOutput); else rArray[i].stackSize++"));
        assertTrue(recipe.contains("mNoNBTChecks = T;"));
        var tiers=List.of("SteelGalvanized","Al","StainlessSteel","Cr","Ti");
        int[] rates={32,128,512,2048,8192};
        for(int i=0;i<rates.length;i++){
            String row=line("gregtech/loaders/b/Loader_MultiTileEntities.java",1470+i);
            assertTrue(row.matches(".*,[ ]*"+(20301+i)+",[ ]*20001,.*"));
            assertTrue(row.contains("MT.DATA.Electric_T["+(i+1)+"]")&&row.contains("NBT_ENERGY_ACCEPTED, TD.Energy.MU")
                &&row.contains("NBT_ENERGY_ACCEPTED_SIDES, SBIT_U")&&row.contains("NBT_RECIPEMAP, RM.MagneticSeparator"));
            assertTrue(row.matches(".*NBT_INPUT,\\s*"+rates[i]+",.*"));
        }
        String mt=Files.readString(legacy("gregapi/data/MT.java")).replaceAll("\\s+","");
        assertTrue(mt.contains("Electric_T={TinAlloy,"+String.join(",",tiers)+","));
        var catalog=Files.readString(root().resolve("migration/generated/machine-catalog.json"));
        assertTrue(catalog.contains("gt6modern:recipe_map/magneticseparator"));
        var config=Files.readString(root().resolve("core/src/main/java/org/gt6modern/core/machine/BasicProcessingConfig.java"));
        assertTrue(config.contains("recipeMapPath.equals(\"magneticseparator\")"));
        assertTrue(config.contains("recipeMapPath = \"magnetic_separator\";"));
    }

    private static String line(String file,int n) throws Exception{return Files.readAllLines(legacy(file)).get(n-1);}
    private static Path root(){return Path.of(System.getProperty("gt6modern.repoRoot"));}
    private static Path legacy(String path){return root().resolve("legacy-reference/src/main/java/"+path);}
}
