// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.stream.Stream;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fuel.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LiquidMotorStateTest {
    private static final FluidId FUEL=FluidId.parse("gt6modern:diesel"), GAS=FluidId.parse("gt6modern:carbon_dioxide");
    private static FluidVolume fluid(FluidId id,long n){return new FluidVolume(id,n);}
    private static FuelEntry fuel(long amount,long yield,long output){return new FuelEntry(FuelMapId.ENGINE,null,null,null,fluid(FUEL,amount),-yield,1,output==0?List.of():List.of(fluid(GAS,output)),List.of());}
    private static LiquidMotorState state(FuelEntry entry){return new LiquidMotorState(LiquidMotorDefinition.byLegacyId(9147).orElseThrow(),new FuelMap(FuelMapId.ENGINE,List.of(entry)));}
    private static LiquidMotorState.Snapshot saved(LiquidMotorState s,FluidVolume in,FluidVolume out,long energy,boolean stopped,boolean active,long history){return new LiquidMotorState.Snapshot(1,s.definition().legacyId(),in,out,energy,stopped,active,history);}
    static Stream<Arguments> fuelsAndTiers(){return LiquidMotorDefinition.all().stream().flatMap(d->StarterFuelMaps.ENGINE.entries().stream().map(f->Arguments.of(d,f)));}

    @ParameterizedTest @MethodSource("fuelsAndTiers")
    void everyReviewedFuelActuallyBurnsInEveryTier(LiquidMotorDefinition d,FuelEntry f){
        var s=new LiquidMotorState(d);long batches=3,amount=f.inputFluid().amountMb()*batches;
        assertEquals(amount,s.fill(f.inputFluid().withAmount(amount),false));
        long emitted=0,consumed=0,exhaust=0;boolean first=true;
        long yield=f.absoluteFuelValue()*d.efficiency()/10000;
        for(long tick=0;tick<yield*batches/d.rate()+10;tick++){
            var result=s.tick();
            if(first){assertTrue(result.emission().isEmpty());first=false;}
            if(result.emission().isPresent()){
                var packet=result.emission().orElseThrow();assertEquals(StarterEnergyTypes.KINETIC_ROTATION,packet.energyType());
                assertEquals(d.rate(),packet.signedSize());assertEquals(1,packet.packetCount());emitted+=d.rate();
            }
            consumed+=result.consumedFuel();exhaust+=result.producedExhaust();
        }
        assertNull(s.snapshot().input());assertEquals(amount,consumed);
        assertEquals(yield*batches,emitted+s.snapshot().energy());
        assertEquals(f.fluidOutputs().getFirst().amountMb()*batches,exhaust);
        assertEquals(exhaust,s.snapshot().output().amountMb());
        assertTrue(s.snapshot().energy()<d.rate());
    }
    @Test void emitsBeforeRefillingAndDebitsEvenWithoutReceiver(){
        var s=state(fuel(1,10,1));s.fill(fluid(FUEL,10),false);
        var first=s.tick();assertTrue(first.emission().isEmpty());assertEquals(4,first.burnedBatches());assertEquals(40,s.snapshot().energy());
        var second=s.tick();assertEquals(16,second.emission().orElseThrow().signedSize());assertEquals(1,second.burnedBatches());
        assertEquals(34,s.snapshot().energy());assertEquals(5,s.snapshot().input().amountMb());
        // No receiver acknowledgement exists: the source wastes the offered packet even if ignored.
        s.setStopped(true);assertEquals(16,s.tick().emission().orElseThrow().signedSize());assertEquals(18,s.snapshot().energy());
        assertEquals(16,s.tick().emission().orElseThrow().signedSize());assertEquals(2,s.snapshot().energy());assertTrue(s.tick().emission().isEmpty());
    }
    @Test void stoppedMotorStillAcceptsFuelButDoesNotBurnIt(){
        var s=state(fuel(1,40,1));s.setStopped(true);assertEquals(4,s.fill(fluid(FUEL,4),false));
        assertEquals(0,s.tick().burnedBatches());assertEquals(4,s.snapshot().input().amountMb());
        s.setStopped(false);assertEquals(1,s.tick().burnedBatches());
    }
    @Test void fullOrDifferentExhaustPreventsAnyFuelDebit(){
        var s=state(fuel(1,1,2));
        s.restore(saved(s,fluid(FUEL,8),fluid(GAS,159),0,false,false,0));
        assertEquals(0,s.tick().burnedBatches());assertEquals(8,s.snapshot().input().amountMb());assertEquals(159,s.snapshot().output().amountMb());
        s.restore(saved(s,fluid(FUEL,8),fluid(FluidId.parse("minecraft:water"),1),0,false,false,0));
        assertEquals(0,s.tick().burnedBatches());assertEquals(8,s.snapshot().input().amountMb());
        s.drainOutput(160,false);assertEquals(8,s.tick().burnedBatches());assertEquals(16,s.snapshot().output().amountMb());
    }
    @Test void simulationCapacityAndFluidIdentityAreRespected(){
        var s=state(fuel(1,40,1));var empty=s.snapshot();
        assertEquals(160,s.fill(fluid(FUEL,200),true));assertEquals(empty,s.snapshot());
        assertEquals(0,s.fill(fluid(FluidId.parse("minecraft:water"),20),false));
        assertEquals(160,s.fill(fluid(FUEL,200),false));assertEquals(0,s.fill(fluid(FUEL,1),false));
        assertTrue(s.drainOutput(20,false).isEmpty());assertEquals(160,s.snapshot().input().amountMb());
        assertTrue(s.tapDrain(0,false).isEmpty());assertTrue(s.drainOutput(-1,false).isEmpty());
        assertEquals(2,s.tapDrain(2,true).orElseThrow().amountMb());assertEquals(160,s.snapshot().input().amountMb());
        assertEquals(2,s.tapDrain(2,false).orElseThrow().amountMb());assertEquals(158,s.snapshot().input().amountMb());
    }
    @Test void tapAndPlungerPreferOutputAndVentUsesExplicitPermission(){
        var s=state(fuel(1,1,1));s.restore(saved(s,fluid(FUEL,12),fluid(GAS,7),0,false,false,0));
        var before=s.snapshot();assertEquals(GAS,s.tapDrain(3,true).orElseThrow().fluidId());assertEquals(before,s.snapshot());
        assertEquals(3,s.tapDrain(3,false).orElseThrow().amountMb());assertEquals(12,s.snapshot().input().amountMb());
        assertTrue(s.ventOutput(false).isEmpty());assertEquals(4,s.snapshot().output().amountMb());
        assertEquals(4,s.ventOutput(true).orElseThrow().amountMb());assertNull(s.snapshot().output());
        assertEquals(FUEL,s.tapDrain(2,false).orElseThrow().fluidId());
        s.restore(saved(s,fluid(FUEL,10),fluid(GAS,4),0,false,false,0));
        assertEquals(4,s.plunge(true).orElseThrow().amountMb());assertEquals(4,s.snapshot().output().amountMb());
        assertEquals(GAS,s.plunge(false).orElseThrow().fluidId());assertEquals(10,s.snapshot().input().amountMb());
        assertEquals(10,s.plunge(false).orElseThrow().amountMb());assertTrue(s.plunge(false).isEmpty());
    }
    @Test void unknownFuelClearsButInsufficientKnownFuelWaitsForInactiveHistory(){
        var s=state(fuel(4,20,1));s.restore(saved(s,fluid(FluidId.parse("minecraft:water"),3),null,0,false,false,1));
        assertEquals(3,s.tick().discardedFuel());assertNull(s.snapshot().input());
        s.restore(saved(s,fluid(FUEL,3),null,0,false,false,1));
        for(int i=0;i<64;i++){assertEquals(0,s.tick().discardedFuel());assertNotNull(s.snapshot().input());}
        assertEquals(0,s.snapshot().activityHistory());assertEquals(3,s.tick().discardedFuel());assertNull(s.snapshot().input());
    }
    @Test void activityHistoryMatchesContinuousIntermittentAndStoppedSourceStates(){
        var s=state(fuel(1,16,1));s.fill(fluid(FUEL,160),false);
        assertEquals(0,s.activity());s.tick();assertEquals(2,s.activity());
        for(int i=1;i<64;i++)s.tick();assertEquals(-1L,s.snapshot().activityHistory());assertEquals(1,s.activity());
        s.setStopped(true);assertEquals(0,s.activity());s.tick();assertTrue(s.snapshot().active());
        s.restore(saved(s,null,null,0,false,false,-1L));
        for(int i=0;i<63;i++){s.tick();assertEquals(2,s.activity());}s.tick();assertEquals(0,s.activity());
    }
    @Test void zeroYieldAndNoExhaustRecipesRemainBoundedByPaidFuel(){
        var s=state(fuel(1,0,0));s.fill(fluid(FUEL,160),false);
        assertEquals(160,s.tick().burnedBatches());assertNull(s.snapshot().input());assertNull(s.snapshot().output());assertEquals(0,s.snapshot().energy());
    }
    @Test void snapshotsContinueExactlyLikeUninterruptedExecution(){
        for(var d:LiquidMotorDefinition.all()){
            var s=new LiquidMotorState(d);s.fill(fluid(FUEL,d.tankCapacity()),false);s.tick();s.tick();s.setStopped(true);
            var copy=new LiquidMotorState(d);copy.restore(s.snapshot());assertEquals(s.snapshot(),copy.snapshot());
            for(int i=0;i<120;i++){
                if(i==4){s.setStopped(false);copy.setStopped(false);}
                if(i%3==0){assertEquals(s.drainOutput(2,false),copy.drainOutput(2,false));}
                assertEquals(s.tick(),copy.tick());assertEquals(s.snapshot(),copy.snapshot());
            }
        }
    }
    @Test void invalidSnapshotRestorationIsAtomic(){
        var s=state(fuel(1,20,1));s.fill(fluid(FUEL,3),false);s.tick();var valid=s.snapshot();
        var bad=List.of(new LiquidMotorState.Snapshot(2,9147,null,null,0,false,false,0),new LiquidMotorState.Snapshot(1,9199,null,null,0,false,false,0),saved(s,fluid(FUEL,161),null,0,false,false,0),saved(s,null,fluid(GAS,161),0,false,false,0),saved(s,null,null,-1,false,false,0));
        for(var value:bad){assertThrows(IllegalArgumentException.class,()->s.restore(value));assertEquals(valid,s.snapshot());}
        assertThrows(IllegalArgumentException.class,()->s.restore(null));assertEquals(valid,s.snapshot());
    }
    @Test void efficiencyUsesFloorAndOnlyTheFirstExhaustEntry(){
        var base=LiquidMotorDefinition.all().getFirst();
        var d=new LiquidMotorDefinition(base.legacyId(),base.id(),base.materialId(),base.rate(),3333);
        var f=new FuelEntry(FuelMapId.ENGINE,null,null,null,fluid(FUEL,1),-5,1,List.of(fluid(GAS,1),fluid(FluidId.parse("minecraft:water"),99)),List.of());
        var s=new LiquidMotorState(d,new FuelMap(FuelMapId.ENGINE,List.of(f)));
        s.fill(fluid(FUEL,4),false);var result=s.tick();
        assertEquals(4,result.burnedBatches());assertEquals(4,result.consumedFuel());
        assertEquals(4,s.snapshot().energy());assertEquals(4,s.snapshot().output().amountMb());
        assertEquals(GAS,s.snapshot().output().fluidId());assertEquals(4,result.producedExhaust());
    }
    @Test void twoValidFuelTypesCannotMixAndHighBufferKeepsSourceActiveFlag(){
        var s=new LiquidMotorState(LiquidMotorDefinition.all().getFirst());
        var a=StarterFuelMaps.ENGINE.entries().get(0).inputFluid();var b=StarterFuelMaps.ENGINE.entries().get(1).inputFluid();
        s.fill(a.withAmount(10),false);assertEquals(0,s.fill(b,false));assertEquals(a.withAmount(10),s.snapshot().input());
        s.restore(saved(s,a,null,100,false,true,1));
        var tick=s.tick();assertEquals(16,tick.emission().orElseThrow().signedSize());assertEquals(0,tick.burnedBatches());
        assertTrue(s.snapshot().active());assertEquals(3,s.snapshot().activityHistory());assertEquals(84,s.snapshot().energy());
    }
    @Test void equalFuelMapIdentifiersDoNotRequireSingletonIdentity(){
        var sameId=new FuelMapId(FuelMapId.ENGINE.id());
        assertNotSame(FuelMapId.ENGINE,sameId);
        var s=new LiquidMotorState(LiquidMotorDefinition.all().getFirst(),new FuelMap(sameId,List.of(fuel(1,20,1))));
        s.fill(fluid(FUEL,2),false);assertEquals(2,s.tick().burnedBatches());
    }
    @Test void wrongFuelMapIsNotAccepted(){assertThrows(IllegalArgumentException.class,()->new LiquidMotorState(LiquidMotorDefinition.all().getFirst(),StarterFuelMaps.BURN));}
}
