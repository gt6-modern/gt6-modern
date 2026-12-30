// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class B03CatalogSteamEngineSourceParityTest {
    private static final int[] IDS={1300,1301,1302,1312,1313,1309,1303,1310,1304,1311,1305,1306,1307,1308};
    private static final int[] Q={8,10,12,12,14,12,8,8,16,32,48,56,64,64};
    private static final int[] EFF={3000,4000,5000,5000,5000,5000,6400,6450,5000,6200,6300,5800,5800,6000};
    @BeforeAll static void source(){LegacyReferenceAvailability.assumePresent();}

    @Test void exact28LoaderRowsAndSourceCaps()throws Exception {
        var lines=Files.readAllLines(legacy("gregtech/loaders/b/Loader_MultiTileEntities.java"));
        assertTrue(compact(lines.get(582)).contains("aClass=MultiTileEntityEngineSteam.class;"));
        for(int i=0;i<IDS.length;i++)for(int strong=0;strong<=1;strong++){
            int id=IDS[i]+strong*50,q=Q[i]*(strong==0?1:4);
            var row=compact(lines.get((strong==0?584:599)+i-1));
            assertTrue(row.contains(","+id+",1304,aClass,"),row);
            assertTrue(row.contains("NBT_EFFICIENCY,"+EFF[i]+","),row);
            assertTrue(row.contains("NBT_CAPACITY,"+(2000*q)+","),row);
            assertTrue(row.contains("NBT_OUTPUT,"+(2*q)+"/STEAM_PER_EU,NBT_ENERGY_EMITTED,TD.Energy.KU"),row);
        }
    }

    @Test void exactFuelCondensatePhaseStopAndLegacyLoss()throws Exception {
        String s=compact(Files.readString(legacy("gregtech/tileentity/energy/converters/MultiTileEntityEngineSteam.java")));
        assertTrue(s.contains("STEAM_PER_WATER=200;"));
        assertTrue(s.contains("setCapacity(STEAM_PER_WATER*mOutput*2)"));
        assertTrue(s.contains("if(mActive&&aTimer%(32-mState)==0){mPiston+=1;mPiston&=3;"));
        assertTrue(s.contains("longtConversions=mTank.amount()/STEAM_PER_WATER;"));
        assertTrue(s.contains("mEnergy+=UT.Code.units(tConversions*STEAM_PER_WATER/STEAM_PER_EU,10000,mEfficiency,F);"));
        assertTrue(s.contains("mTank.remove(tConversions*STEAM_PER_WATER);"));
        assertTrue(s.contains("for(bytetDir:FACING_SIDES[mFacing])"));
        assertTrue(s.contains("tDistilledWater.amount-=FL.fill(getAdjacentTileEntity(tDir),tDistilledWater.copy(),T);"));
        assertTrue(s.contains("GarbageGT.trash(tDistilledWater);"));
        assertTrue(s.contains("if(SYNC_SECOND)mState=(byte)Math.min(31,UT.Code.scale(mEnergy,mCapacity,32,F));"));
        assertTrue(s.contains("longtOutput=(mOutput*(mState+1))/16;"));
        assertTrue(s.contains("mActive=(!mStopped&&mEnergy>tOutput&&tOutput*2>mOutput);"));
        assertTrue(s.contains("emitEnergyToNetwork(mEnergyTypeEmitted,mPiston>1?-tOutput:tOutput,1,this)"));
        assertTrue(s.contains("mEnergy-=tOutput;"));
        assertTrue(s.contains("mEnergy=mCapacity-1;if(mState>30){mStopped=T;mTank.setEmpty();"));
        assertTrue(s.contains("if(mStopped&&mEnergy>0)mEnergy=Math.max(0,mEnergy-Math.max(1,mCapacity/64));"));
        assertTrue(s.contains("if(aTool.equals(TOOL_softhammer)){mStopped=!mStopped;return10000;}"));
        assertTrue(s.contains("returnaEmitting&&aEnergyType==mEnergyTypeEmitted;"));
        assertTrue(s.contains("returnaSide==mFacing&&super.isEnergyEmittingTo(aEnergyType,aSide,aTheoretical);"));
        assertTrue(s.contains("return!mStopped&&aSide==OPOS[mFacing]&&FL.Steam.is(aFluidToFill)?mTank:null;"));
        assertTrue(s.contains("getFluidTankDrainable2(byteaSide,FluidStackaFluidToDrain){returnnull;}"));
        String cs=compact(Files.readString(legacy("gregapi/data/CS.java")));
        assertTrue(cs.contains("STEAM_PER_EU=2;"));
        assertTrue(cs.contains("FACING_SIDES={{2,3,4,5},{2,3,4,5},{0,1,4,5},{0,1,4,5},{0,1,2,3},{0,1,2,3},{}};"));
        String proxy=compact(Files.readString(legacy("gregapi/GT_API_Proxy.java")));
        assertTrue(proxy.contains("SYNC_SECOND=(SERVER_TIME%20==0);"));
    }
    private static Path legacy(String path){return Path.of(System.getProperty("gt6modern.repoRoot")).resolve("legacy-reference/src/main/java").resolve(path);}
    private static String compact(String s){return s.replaceAll("\\s+","");}
}
