// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.gt6modern.core.fluid.*;
import org.gt6modern.core.fuel.*;
import org.junit.jupiter.api.Test;
class HotFluidGeneratorStateTest {
    private static FluidVolume lava(long amount){return new FluidVolume(FluidId.parse("minecraft:lava"),amount);}
    private static HotFluidGeneratorState state(int id){return new HotFluidGeneratorState(HotFluidGeneratorDefinition.byLegacyId(id).orElseThrow());}
    @Test void allEightByElevenFuelRowsConserveInputOutputAndScaledHeat() {
        assertEquals(11,StarterFuelMaps.HOT.entries().size());
        for(var d:HotFluidGeneratorDefinition.all())for(var fuel:StarterFuelMaps.HOT.entries()) {
            var s=new HotFluidGeneratorState(d);assertEquals(0,s.tick().offeredHeat());assertEquals(0,s.snapshot().energy());
            long amount=Math.min(100,d.inputCapacity());assertEquals(amount,s.fill(fuel.inputFluid().withAmount(amount),true));assertNull(s.snapshot().input());
            assertEquals(amount,s.fill(fuel.inputFluid().withAmount(amount),false));var tick=s.tick();assertEquals(0,tick.offeredHeat());
            var result=s.snapshot();long burned=amount-(result.input()==null?0:result.input().amountMb());
            assertTrue(burned>0);assertEquals(burned,fuel.inputFluid().amountMb()*tick.batches());
            assertEquals(tick.batches()*fuel.fluidOutputs().getFirst().amountMb(),result.output().amountMb());
            assertEquals(tick.batches()*(fuel.absoluteFuelValue()*d.efficiency()/10000),result.energy());
            assertEquals(Math.min(d.rate(),result.energy()),s.tick().offeredHeat());
        }
    }
    @Test void outputGateIsNotCapacityAndEmissionPrecedesBurning() {
        var s=state(9103);s.fill(lava(100),false);s.tick();assertEquals(80,s.snapshot().energy());assertEquals(99,s.snapshot().input().amountMb());
        assertEquals(16,s.tick().offeredHeat());assertEquals(64,s.snapshot().energy());
        var cold=s.snapshot().output();s.restore(new HotFluidGeneratorState.Snapshot(1,9103,lava(20),cold.withAmount(320),8,false,0));
        assertEquals(8,s.tick().offeredHeat());assertEquals(0,s.snapshot().energy());assertEquals(20,s.snapshot().input().amountMb());
        s.restore(new HotFluidGeneratorState.Snapshot(1,9103,lava(20),cold.withAmount(319),0,false,0));s.tick();assertEquals(320,s.snapshot().output().amountMb());
        // One conversion can cross the soft threshold; an int-sized platform view cannot truncate persisted long amounts.
        var custom=new FuelEntry(FuelMapId.HOT,null,null,null,lava(1),-1,1,List.of(cold.withAmount(7)),List.of());
        s=new HotFluidGeneratorState(HotFluidGeneratorDefinition.byLegacyId(9103).orElseThrow(),new FuelMap(FuelMapId.HOT,List.of(custom)));
        s.restore(new HotFluidGeneratorState.Snapshot(1,9103,lava(40),cold.withAmount(319),0,false,0));s.tick();assertEquals(543,s.snapshot().output().amountMb());assertEquals(32,s.snapshot().energy());
        s.restore(new HotFluidGeneratorState.Snapshot(1,9103,null,cold.withAmount((long)Integer.MAX_VALUE+10),0,false,0));assertEquals(Integer.MAX_VALUE,s.drain(1,Integer.MAX_VALUE,true).orElseThrow().amountMb());
    }
    @Test void inputRulesOutputMismatchDrainSnapshotsAndInactiveRemainders() {
        var s=state(9103);assertEquals(0,s.fill(new FluidVolume(FluidId.gt6Modern("blaze"),10),false));
        assertEquals(160,s.fill(lava(1000),false));assertEquals(0,s.fill(new FluidVolume(FluidId.gt6Modern("hothelium"),1),false));
        var saved=s.snapshot();s.drain(0,20,true);assertEquals(saved,s.snapshot());assertEquals(20,s.drain(0,20,false).orElseThrow().amountMb());s.restore(saved);assertEquals(saved,s.snapshot());
        var wrong=new FluidVolume(FluidId.gt6Modern("water"),1);s.restore(new HotFluidGeneratorState.Snapshot(1,9103,lava(10),wrong,0,false,0));s.tick();assertEquals(10,s.snapshot().input().amountMb());
        s.restore(new HotFluidGeneratorState.Snapshot(1,9103,wrong,null,0,false,0));assertEquals(1,s.tick().discardedInput());assertNull(s.snapshot().input());
        var row=new FuelEntry(FuelMapId.HOT,null,null,null,lava(2),-1,80,List.of(wrong),List.of());
        s=new HotFluidGeneratorState(HotFluidGeneratorDefinition.byLegacyId(9103).orElseThrow(),new FuelMap(FuelMapId.HOT,List.of(row)));
        s.restore(new HotFluidGeneratorState.Snapshot(1,9103,lava(1),null,0,false,1));for(int i=0;i<64;i++)s.tick();assertNotNull(s.snapshot().input());s.tick();assertNull(s.snapshot().input());
        var target=s;assertThrows(IllegalArgumentException.class,()->target.restore(new HotFluidGeneratorState.Snapshot(2,9103,null,null,0,false,0)));
        assertThrows(IllegalArgumentException.class,()->target.restore(new HotFluidGeneratorState.Snapshot(1,9159,null,null,0,false,0)));
        assertThrows(IllegalArgumentException.class,()->target.restore(new HotFluidGeneratorState.Snapshot(1,9103,lava(161),null,0,false,0)));
        assertThrows(IllegalArgumentException.class,()->target.drain(2,1,false));
    }
    @Test void activityWindowPartialEmissionAndZeroEfficiencyStillConsumeFiniteFuel() {
        var s=state(9103);
        s.restore(new HotFluidGeneratorState.Snapshot(1,9103,null,null,3,true,-1L));
        assertEquals(1,s.activity());assertEquals(3,s.tick().offeredHeat());assertEquals(2,s.activity());
        for(int i=0;i<63;i++)s.tick();assertEquals(0,s.activity());
        var zero=new HotFluidGeneratorState(new HotFluidGeneratorDefinition(9103,"gt6modern:invar",16,0));
        zero.fill(lava(7),false);assertEquals(7,zero.tick().batches());assertNull(zero.snapshot().input());
        assertEquals(0,zero.snapshot().energy());assertEquals(7,zero.snapshot().output().amountMb());
        assertThrows(IllegalArgumentException.class,()->s.restore(new HotFluidGeneratorState.Snapshot(1,9103,null,null,-1,false,0)));
        assertThrows(IllegalArgumentException.class,()->new HotFluidGeneratorDefinition(0,"gt6modern:invar",16,10000));
        assertThrows(IllegalArgumentException.class,()->new HotFluidGeneratorDefinition(9103,"gt6modern:invar",0,10000));
        assertThrows(IllegalArgumentException.class,()->new HotFluidGeneratorDefinition(9103,"gt6modern:invar",16,10001));
    }

}
