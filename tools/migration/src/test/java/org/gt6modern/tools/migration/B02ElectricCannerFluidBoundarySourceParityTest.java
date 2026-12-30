// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B02ElectricCannerFluidBoundarySourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void fiveCertainSourceRowsHaveExactRelativeFluidRolesAndInputCapacity() throws Exception {
        var lines = Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        long[] caps = {128000, 512000, 2048000, 8192000, 32768000};
        for (int i = 0; i < caps.length; i++) {
            String row = compact(lines.get(1379 + i - 1));
            assertTrue(row.contains("aMat=MT.DATA.Electric_T[" + (i + 1) + "]"));
            assertTrue(row.contains("," + (20161 + i) + ",20001,aClass,"));
            assertTrue(row.contains("NBT_RECIPEMAP,RM.Canner"));
            assertTrue(row.contains("NBT_TANK_SIDE_IN,SBIT_U|SBIT_L"));
            assertTrue(row.contains("NBT_TANK_SIDE_OUT,SBIT_R|SBIT_D"));
            assertTrue(row.contains("NBT_TANK_SIDE_AUTO_IN,SIDE_TOP"));
            assertTrue(row.contains("NBT_TANK_SIDE_AUTO_OUT,SIDE_BOTTOM"));
            assertTrue(row.contains("NBT_USE_OUTPUT_TANK,T,NBT_TANK_CAPACITY," + caps[i] + "L"));
        }
        var rotations = compact(Files.readString(legacy("gregapi/data/CS.java")));
        assertTrue(rotations.contains("FACING_ROTATIONS={{0,1,2,3,4,5,6,6},{0,1,2,3,4,5,6,6},"
            + "{0,1,3,5,4,2,6,6},{0,1,5,3,2,4,6,6},{0,1,2,4,3,5,6,6},{0,1,4,2,5,3,6,6}"));
        var host = compact(Files.readString(legacy("gregapi/tileentity/machines/MultiTileEntityBasicMachine.java")));
        assertTrue(host.contains("newFluidTankGT(tCapacity).setCapacity(mRecipes,mParallel*2L)"));
        assertTrue(host.contains("mTanksOutput[i]=newFluidTankGT()"));
        assertTrue(host.contains("FACE_CONNECTED[FACING_ROTATIONS[mFacing][aSide]][mFluidInputs]"));
        assertTrue(host.contains("FACE_CONNECTED[FACING_ROTATIONS[mFacing][aSide]][mFluidOutputs]"));
    }

    @Test void sourceAdjustableInputUsesFluidSpecificMaximumAndCurrentAmountOutputUnbounded() throws Exception {
        var tank = compact(Files.readString(legacy("gregapi/fluid/FluidTankGT.java")));
        assertTrue(tank.contains("publicFluidTankGT(){mCapacity=Long.MAX_VALUE;}"));
        assertTrue(tank.contains("mAdjustableCapacity=aMap.mMinInputTankSizes;mAdjustableMultiplier=aCapacityMultiplier"));
        assertTrue(tank.contains("if(aFluid==null)returnmCapacity;"));
        assertTrue(tank.contains("LongtSize=mAdjustableCapacity.get(aFluid);"));
        assertTrue(tank.contains("returntSize==null?Math.max(mAmount,mCapacity):Math.max(tSize*mAdjustableMultiplier,Math.max(mAmount,mCapacity));"));
        assertTrue(tank.contains("getCapacity(){returnUT.Code.bindInt(capacity());}"));
        var recipes = compact(Files.readString(legacy("gregapi/recipes/Recipe.java")));
        assertTrue(recipes.contains("LongtSize=mMinInputTankSizes.get(aFluidName);"));
        assertTrue(recipes.contains("if(tSize==null||tSize<aFluid.amount)mMinInputTankSizes.put(aFluidName,(long)aFluid.amount);"));
    }

    private static Path legacy(String path) {
        return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java").resolve(path);
    }
    private static String compact(String text) { return text.replaceAll("\\s+", ""); }
}
