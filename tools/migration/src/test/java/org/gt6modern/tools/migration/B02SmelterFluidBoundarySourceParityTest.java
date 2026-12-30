// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02SmelterFluidBoundarySourceParityTest {
    @BeforeAll static void requireSource(){LegacyReferenceAvailability.assumePresent();}

    @Test void fourPinnedSmelterRowsHaveExactSourceFacesAndQualifyingHeatLimits()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        int[] nominal={32,128,512,2048};
        for(int i=0;i<nominal.length;i++){
            var row=compact(rows.get(1431+i-1));
            assertTrue(row.contains("aMat=MT.DATA.Heat_T["+(i+1)+"]"));
            assertTrue(row.contains(","+(20241+i)+",20001,aClass,"));
            assertTrue(row.contains("NBT_RECIPEMAP,RM.Smelter"));
            assertTrue(row.contains("NBT_INPUT,"+nominal[i]+","));
            assertTrue(row.contains("NBT_ENERGY_ACCEPTED,TD.Energy.HU"));
            assertTrue(row.contains("NBT_ENERGY_ACCEPTED_SIDES,SBIT_D"));
            assertTrue(row.contains("NBT_INV_SIDE_IN,SBIT_U")&&row.contains("NBT_INV_SIDE_OUT,SBIT_L"));
            assertTrue(row.contains("NBT_TANK_SIDE_IN,SBIT_U")&&row.contains("NBT_TANK_SIDE_OUT,SBIT_R"));
            assertTrue(row.contains("NBT_TANK_SIDE_AUTO_IN,SIDE_TOP")&&row.contains("NBT_TANK_SIDE_AUTO_OUT,SIDE_RIGHT"));
            assertTrue(row.contains("NBT_CHEAP_OVERCLOCKING,T")&&row.contains("NBT_PARALLEL,1000,NBT_PARALLEL_DURATION,T"));
            assertFalse(row.contains("NBT_TANK_CAPACITY"),"Smelter uses legacy default input base");
        }
        var rotations=compact(Files.readString(legacy("gregapi/data/CS.java")));
        assertTrue(rotations.contains("FACING_ROTATIONS={{0,1,2,3,4,5,6,6},{0,1,2,3,4,5,6,6},"
            +"{0,1,3,5,4,2,6,6},{0,1,5,3,2,4,6,6},{0,1,2,4,3,5,6,6},{0,1,4,2,5,3,6,6},{0,1,2,3,4,5,6,6},{0,1,2,3,4,5,6,6}}"));
        var rm=Files.readAllLines(legacy("gregapi/data/RM.java")).stream()
            .map(B02SmelterFluidBoundarySourceParityTest::compact).filter(s->s.startsWith(",Smelter=newRecipeMap")).findFirst().orElseThrow();
        assertTrue(rm.contains("/*IN-OUT-MIN-FLUID=*/1,1,0"),"one source fluid input and output shape");
        var host=compact(Files.readString(legacy("gregapi/tileentity/machines/MultiTileEntityBasicMachine.java")));
        assertTrue(host.contains("mInputMin=mInput/2;mInputMax=mInput*2;"));
        assertTrue(host.contains("mEnergy+=tConsumed*aSize;"));
        assertTrue(host.contains("if(mEnergy>=mInputMin&&mEnergy>=mMinEnergy&&checkStructure(F))"));
        assertTrue(host.contains("checkRecipe(!mStopped,T)==FOUND_AND_SUCCESSFULLY_USED_RECIPE"));
        var td=Files.readAllLines(legacy("gregapi/data/TD.java"));
        assertTrue(td.stream().map(B02SmelterFluidBoundarySourceParityTest::compact)
            .anyMatch(s->s.contains("ALL_SIZE_IRRELEVANT=newArrayListNoNulls<>")&&s.contains(",HU,")));
        assertTrue(td.stream().map(B02SmelterFluidBoundarySourceParityTest::compact)
            .anyMatch(s->s.contains("ALL_NEGATIVE_ALLOWED=newArrayListNoNulls<>")&&!s.contains(",HU,")));
        var root=compact(Files.readString(legacy("gregapi/tileentity/base/TileEntityBase01Root.java")));
        assertTrue(root.contains("TD.Energy.ALL_SIZE_IRRELEVANT.contains(aEnergyType)||Math.abs(aSize)>=getEnergySizeInputMin(aEnergyType,aSide)"));
    }

    @Test void sourceFluidAdmissionAndCapacityUseCurrentMapMaximumAndPreserveStoredAmount()throws Exception{
        var host=compact(Files.readString(legacy("gregapi/tileentity/machines/MultiTileEntityBasicMachine.java")));
        assertTrue(host.contains("longtCapacity=1000;"));
        assertTrue(host.contains("newFluidTankGT(tCapacity).setCapacity(mRecipes,mParallel*2L)"));
        assertTrue(host.contains("mTanksOutput[i]=newFluidTankGT()"));
        assertTrue(host.contains("if(!FACE_CONNECTED[FACING_ROTATIONS[mFacing][aSide]][mFluidInputs])returnnull;"));
        assertTrue(host.contains("if(!mRecipes.containsInput(aFluidToFill,this,slot(mRecipes.mInputItemsCount+mRecipes.mOutputItemsCount)))returnnull;"));
        assertTrue(host.contains("if(!FACE_CONNECTED[FACING_ROTATIONS[mFacing][aSide]][mFluidOutputs])returnnull;"));
        var tank=compact(Files.readString(legacy("gregapi/fluid/FluidTankGT.java")));
        assertTrue(tank.contains("publicFluidTankGT(){mCapacity=Long.MAX_VALUE;}"));
        assertTrue(tank.contains("mAdjustableCapacity=aMap.mMinInputTankSizes;mAdjustableMultiplier=aCapacityMultiplier"));
        assertTrue(tank.contains("if(aFluid==null)returnmCapacity;"));
        assertTrue(tank.contains("LongtSize=mAdjustableCapacity.get(aFluid);"));
        assertTrue(tank.contains("returntSize==null?Math.max(mAmount,mCapacity):Math.max(tSize*mAdjustableMultiplier,Math.max(mAmount,mCapacity));"));
        assertTrue(tank.contains("getCapacity(){returnUT.Code.bindInt(capacity());}"));
        var recipes=compact(Files.readString(legacy("gregapi/recipes/Recipe.java")));
        assertTrue(recipes.contains("LongtSize=mMinInputTankSizes.get(aFluidName);"));
        assertTrue(recipes.contains("if(tSize==null||tSize<aFluid.amount)mMinInputTankSizes.put(aFluidName,(long)aFluid.amount);"));
    }

    @Test void twoReviewedAlloySourceConversionsHaveExactInputOutputAmountsAndRateDuration()throws Exception{
        var rows=Files.readAllLines(legacy("gregtech/loaders/c/Loader_Recipes_Alloys.java"));
        assertEquals("RM.Smelter.addRecipe0(T,16,16,FL.make(\"molten.copper\",1),FL.make(\"molten.annealedcopper\",1),ZL_IS);",compact(rows.get(33)));
        assertEquals("RM.Smelter.addRecipe0(T,16,16,FL.make(\"molten.iron\",1),FL.make(\"molten.wroughtiron\",1),ZL_IS);",compact(rows.get(34)));
    }

    private static Path legacy(String path){
        return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java").resolve(path);
    }
    private static String compact(String text){return text.replaceAll("\\s+","");}
}
