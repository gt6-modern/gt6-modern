// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class LiquidBurningBoxTest {
    private static final FluidId DIESEL=FluidId.parse("gt6modern:diesel");
    private static FluidVolume diesel(long mb){return new FluidVolume(DIESEL,mb);}

    @Test void exactlyTwentyTwoSourceRatesCapacitiesAndEfficiencies(){
        int[] ids={1402,1411,1412,1403,1404,1405,1406,1410,1407,1408,1409};
        int[] rates={24,24,28,16,32,112,96,96,128,128,256};
        int[] efficiencies={7500,8000,9000,10000,7000,8500,8500,9000,10000,9000,10000};
        for(int i=0;i<ids.length;i++)for(int dense=0;dense<2;dense++){
            int id=ids[i]+50*dense,rate=rates[i]*(dense==0?1:4);
            var d=LiquidBurningBox.definition(id).orElseThrow();
            assertEquals(rate,d.rate());assertEquals(rate*10,d.capacity());assertEquals(efficiencies[i],d.efficiency());
        }
        for(int id:new int[]{1102,1400,1401,1450,1451,1502,1199,1202})assertFalse(LiquidBurningBox.supports(id));
    }

    @Test void emptyOrUnignitedLiquidNeverCreatesHeatAndSimulationIsPure(){
        var b=new LiquidBurningBox(1402);var before=b.snapshot();
        for(int i=0;i<10;i++)assertEquals(0,b.tick(true).offeredHeat());
        assertEquals(before,b.snapshot());
        assertEquals(240,b.fill(diesel(500),true));assertEquals(before,b.snapshot());
        assertEquals(0,b.fill(new FluidVolume(FluidId.parse("gt6modern:hydrogen"),1),false));
        assertEquals(0,b.fill(new FluidVolume(FluidId.parse("minecraft:water"),1),false));
        assertEquals(240,b.fill(diesel(500),false));assertEquals(240,b.snapshot().fuel().amountMb());
        assertEquals(0,b.fill(diesel(1),false));
        for(int i=0;i<20;i++)assertEquals(0,b.tick(true).offeredHeat());
        assertEquals(240,b.snapshot().fuel().amountMb());
        assertEquals(0,b.snapshot().energy());
    }

    @Test void paidFuelConservesExactHeatAtSourceRateIncludingDenseRefill(){
        for(int id:new int[]{1402,1404,1452,1459}){
            var b=new LiquidBurningBox(id);b.fill(diesel(b.definition().capacity()),false);
            b.ignite();
            long paid=0,offered=0;
            for(int i=0;i<35;i++){
                var t=b.tick(true);paid+=t.paidFuelMb();offered+=t.offeredHeat();
                assertTrue(t.offeredHeat()==0||t.offeredHeat()==b.definition().rate());
            }
            assertTrue(paid>0&&offered>0);
            assertEquals(paid*320*b.definition().efficiency()/10000,offered+b.snapshot().energy());
            assertEquals(b.definition().capacity()-paid,b.snapshot().fuel().amountMb());
            assertTrue(b.snapshot().cooldown()>0&&b.snapshot().cooldown()<=99,b.snapshot().toString());
        }
    }

    @Test void coldDrainBurningLockTapExtinguishAndRestorePreservePaidEnergy(){
        var b=new LiquidBurningBox(1402);
        b.fill(diesel(10),false);
        assertEquals(3,b.drain(3,false,true).orElseThrow().amountMb());
        assertEquals(10,b.snapshot().fuel().amountMb());
        b.ignite();b.tick(true);
        assertTrue(b.snapshot().burning());assertEquals(99,b.snapshot().cooldown());
        assertTrue(b.drain(1,false,false).isEmpty());
        var paid=b.snapshot().energy();
        var original=b.snapshot();
        assertEquals(1,b.drain(1,true,true).orElseThrow().amountMb());
        assertEquals(original,b.snapshot());
        b.drain(1,true,false);assertEquals(paid,b.snapshot().energy());
        b.extinguish();assertEquals(0,b.tick(true).offeredHeat());assertEquals(paid,b.snapshot().energy());
        var saved=b.snapshot();var copy=new LiquidBurningBox(1402);copy.restore(saved);assertEquals(saved,copy.snapshot());
        assertTrue(copy.drain(1,false,false).isPresent());assertEquals(paid,copy.snapshot().energy());
        assertThrows(IllegalArgumentException.class,()->copy.restore(new LiquidBurningBox.Snapshot(1,1452,null,0,false,0)));
        assertThrows(IllegalArgumentException.class,()->copy.restore(new LiquidBurningBox.Snapshot(1,1402,diesel(241),0,false,0)));
    }

    @Test void blockedMouthCannotPayFreshFuelAndEndsCooldown(){
        var b=new LiquidBurningBox(1402);b.fill(diesel(5),false);b.ignite();
        var blocked=b.tick(false);assertEquals(0,blocked.paidFuelMb());assertEquals(0,blocked.offeredHeat());
        assertEquals(0,b.snapshot().cooldown());assertFalse(b.snapshot().burning());
        assertEquals(5,b.snapshot().fuel().amountMb());
        for(int i=0;i<10;i++)assertEquals(0,b.tick(true).offeredHeat());
        b.ignite();assertEquals(1,b.tick(true).paidFuelMb());
    }

    @Test void gasDefinitionsAndPaidHeatUseBurnMapAndOffDoesNotRestart(){
        var methane=FluidId.parse("gt6modern:methane");
        for(int i=1602;i<=1612;i++)for(int dense=0;dense<2;dense++){
            int id=i+50*dense;
            var b=new LiquidBurningBox(id);
            var liquid=LiquidBurningBox.definition(id-200).orElseThrow();
            assertEquals(liquid.rate(),b.definition().rate());
            assertEquals(liquid.efficiency(),b.definition().efficiency());
            assertTrue(b.gas());
            assertEquals(0,b.fill(diesel(10),false));
            assertEquals(0,b.fill(new FluidVolume(FluidId.parse("minecraft:water"),10),false));
            assertEquals(b.definition().capacity(),b.fill(new FluidVolume(methane,b.definition().capacity()),false));
            b.setGasOn(true);assertFalse(b.snapshot().burning());
            assertEquals(0,b.tick(true).offeredHeat());
            b.ignite();long paid=0,emitted=0;
            for(int tick=0;tick<20;tick++){var t=b.tick(true);paid+=t.paidFuelMb();emitted+=t.offeredHeat();}
            assertTrue(paid>0&&emitted>0&&b.snapshot().burning());
            assertEquals(paid/5*(1536L*b.definition().efficiency()/10000),emitted+b.snapshot().energy());
            b.setGasOn(false);var stopped=b.snapshot();
            assertFalse(stopped.burning());assertEquals(0,stopped.cooldown());
            var restored=new LiquidBurningBox(id);restored.restore(stopped);
            restored.setGasOn(true);assertEquals(0,restored.tick(true).offeredHeat());assertEquals(stopped,restored.snapshot());
        }
        for(int id:new int[]{1600,1601,1650,1651})assertFalse(LiquidBurningBox.supports(id));
    }
}
