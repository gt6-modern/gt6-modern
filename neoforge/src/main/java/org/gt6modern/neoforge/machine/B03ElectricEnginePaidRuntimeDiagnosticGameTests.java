// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Actual Electric Engine source runtime diagnosis, not acquired items or recipe processing. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricEnginePaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,int receiver,long input,long output,long receiverRated) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity engine,
                        MachineBlockEntity front,MachineBlockEntity wrong) {}
    private static final List<Source> SOURCES=List.of(
        new Source(10011,20071,32,16,32),new Source(10012,20072,128,64,128),
        new Source(10013,20073,512,256,512),new Source(10014,20074,2048,1024,2048),
        new Source(10015,20074,8192,4096,2048));

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void electricEnginesFiveTiersPayExactKineticOutputAndRearOnly(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        verifyFiveEnginesPayKineticOutput(helper,player,List.of());
    }

    static void verifyAcquiredEnginesPayKineticOutput(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        require(acquired.size()==SOURCES.size(),"five actually earned Engine stacks");
        verifyFiveEnginesPayKineticOutput(helper,player,acquired);
    }

    private static void verifyFiveEnginesPayKineticOutput(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        var controls=new ArrayList<MachineBlockEntity>();
        var paid=new ArrayList<Host>();
        var wrongHosts=new ArrayList<Host>();
        var issues=new ArrayList<String>();
        for(int i=0;i<SOURCES.size();i++) {
            var source=SOURCES.get(i);
            controls.add(receiver(helper,player,at(helper,1+3*i,1,2),source));
            paid.add(host(helper,player,at(helper,1+3*i,4,6),source,true,true,acquired.isEmpty()?null:acquired.get(i)));
            wrongHosts.add(host(helper,player,at(helper,1+3*i,4,10),source,false,false));
        }
        helper.startSequence().thenIdle(4).thenExecute(()->{
            for(int i=0;i<SOURCES.size();i++) {
                var source=SOURCES.get(i);var control=controls.get(i);var port=port(helper,control.getBlockPos(),Direction.UP);
                require(units(control)==0&&sign(control)==0,"direct KU control not initially cold "+source.receiver());
                var plus=new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,source.output(),1);
                var minus=new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,-source.output(),1);
                require(port!=null&&port.acceptsEnergyType(StarterEnergyTypes.KINETIC_PUSH)
                    &&port.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,source.output(),1),false).acceptedPackets()==0
                    &&port.receive(plus,true).acceptedPackets()==1&&port.receive(minus,true).acceptedPackets()==1
                    &&units(control)==0&&sign(control)==0,"direct signed KU control wrong family/simulation "+source.receiver());
                require(port.receive(plus,false).acceptedPackets()==1&&units(control)==source.output()&&sign(control)==1,
                    "direct real positive KU control "+source.receiver());
                require(port.receive(minus,false).acceptedPackets()==1&&units(control)==source.output()*2&&sign(control)==-1,
                    "direct real negative KU control "+source.receiver());
                System.out.println("B03_ENGINE_KU_RECEIVER_CONTROL engine="+source.id()+" receiver="+source.receiver()
                    +" actualPlus="+source.output()+" actualMinus="+(-source.output())+" retained="+units(control)+" lastSign="+sign(control));

                var h=paid.get(i);var wrong=wrongHosts.get(i);
                observe(issues,cold(h),"cold paid host "+source.id());
                observe(issues,wrong.engine().storageEnergy()==0&&wrong.engine().totalEmittedUnits()==0,"cold wrong host "+source.id());
                var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,source.input(),1);
                var half=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,source.input()/2,1);
                var alien=new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,source.output(),1);
                long before=wrong.engine().storageEnergy();
                long foreign=receive(helper,wrong,Direction.UP,alien,false);
                observe(issues,foreign==0&&wrong.engine().storageEnergy()==before,"wrong family "+source.id());
                // The independent wrong-side host has room for four half-rated probes, even if every wrong side debits.
                for(var side:Direction.values())if(side!=Direction.UP) {
                    long storage=wrong.engine().storageEnergy();
                    long simulated=receive(helper,wrong,side,half,true);
                    long afterSim=wrong.engine().storageEnergy();
                    long admitted=receive(helper,wrong,side,half,false);
                    long after=wrong.engine().storageEnergy();
                    System.out.println("B03_ENGINE_WRONG_SIDE id="+source.id()+" side="+side+" simulated="+simulated
                        +" actual="+admitted+" storedBefore="+storage+" storedAfterSimulation="+afterSim+" storedAfter="+after);
                    observe(issues,simulated==0&&admitted==0&&afterSim==storage&&after==storage,"wrong side "+source.id()+" "+side);
                }
                long sim=receive(helper,h,Direction.UP,packet,true);
                long afterSim=h.engine().storageEnergy();
                long accepted=receive(helper,h,Direction.UP,packet,false);
                System.out.println("B03_ENGINE_REAR id="+source.id()+" simulated="+sim+" afterSim="+afterSim
                    +" actual="+accepted+" stored="+h.engine().storageEnergy());
                observe(issues,sim==1&&afterSim==0&&accepted==1&&h.engine().storageEnergy()==source.input(),"rated rear intake "+source.id());
                for(var side:Direction.values())
                    observe(issues,h.engine().emitsEnergyTo(StarterEnergyTypes.KINETIC_PUSH,side)==(side==Direction.DOWN),
                        "KU emission face "+source.id()+" "+side);
            }
        }).thenIdle(2).thenExecute(()->{
            for(var h:paid) {
                var s=h.source();
                System.out.println("B03_ENGINE_RATED id="+s.id()+" actualFrontKU="+units(h.front())+" frontSign="+sign(h.front())
                    +" wrongKU="+units(h.wrong())+" retainedEU="+h.engine().storageEnergy()+" countedKU="+h.engine().totalEmittedUnits());
                observe(issues,units(h.front())==s.output()&&sign(h.front())==1&&units(h.wrong())==0
                    &&h.engine().storageEnergy()==0&&h.engine().totalEmittedUnits()==s.output(),"rated conversion "+s.id());
            }
        }).thenIdle(3).thenExecute(()->{
            for(var h:paid)observe(issues,units(h.front())==h.source().output()&&units(h.wrong())==0
                &&h.engine().storageEnergy()==0&&h.engine().totalEmittedUnits()==h.source().output(),"duplicate output "+h.source().id());
            finish(issues,"B03_ENGINE_FIVE_TIER_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void lvElectricEngineRetainsPartialInputAndPaysOnePulsePerNaturalTick(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var source=SOURCES.getFirst();
        var half=host(helper,player,at(helper,2,4,5),source,true,true);
        var doubled=host(helper,player,at(helper,6,4,5),source,true,true);
        var noReceiver=host(helper,player,at(helper,10,4,5),source,false,false);
        var issues=new ArrayList<String>();long[] paidAt={0};
        helper.startSequence().thenIdle(3).thenExecute(()->{
            observe(issues,cold(half)&&cold(doubled)&&cold(noReceiver),"partial/double fixtures not cold");
            pay(helper,half,16,issues);
            observe(issues,half.engine().storageEnergy()==16,"half intake did not retain16 immediately");
        }).thenIdle(2).thenExecute(()->{
            System.out.println("B03_ENGINE_PARTIAL firstPaidEU=16 retainedEU="+half.engine().storageEnergy()
                +" frontKU="+units(half.front())+" countedKU="+half.engine().totalEmittedUnits());
            observe(issues,half.engine().storageEnergy()==16&&units(half.front())==0
                &&half.engine().totalEmittedUnits()==0&&units(half.wrong())==0,"half below threshold did not retain16");
            pay(helper,half,16,issues);
        }).thenIdle(2).thenExecute(()->{
            System.out.println("B03_ENGINE_PARTIAL secondPaidEU=16 retainedEU="+half.engine().storageEnergy()
                +" frontKU="+units(half.front())+" countedKU="+half.engine().totalEmittedUnits());
            observe(issues,half.engine().storageEnergy()==0&&units(half.front())==16
                &&half.engine().totalEmittedUnits()==16&&units(half.wrong())==0,"two half payments did not yield one exact pulse");
            pay(helper,doubled,64,issues);pay(helper,noReceiver,64,issues);
            observe(issues,doubled.engine().storageEnergy()==64&&noReceiver.engine().storageEnergy()==64,"double rated source initial store");
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            System.out.println("B03_ENGINE_DOUBLE_FIRST elapsed="+elapsed+" paidEU=64 frontKU="+units(doubled.front())
                +" retainedEU="+doubled.engine().storageEnergy()+" countedKU="+doubled.engine().totalEmittedUnits()
                +" noReceiverRetainedEU="+noReceiver.engine().storageEnergy()+" noReceiverCountedKU="+noReceiver.engine().totalEmittedUnits());
            observe(issues,elapsed==1&&doubled.engine().storageEnergy()==32&&units(doubled.front())==16
                &&doubled.engine().totalEmittedUnits()==16&&units(doubled.wrong())==0,"double first natural pulse");
            observe(issues,elapsed==1&&noReceiver.engine().storageEnergy()==32&&noReceiver.engine().totalEmittedUnits()==0,
                "no-receiver first natural source waste");
        }).thenIdle(1).thenExecute(()->{
            long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            System.out.println("B03_ENGINE_DOUBLE_SECOND elapsed="+elapsed+" frontKU="+units(doubled.front())
                +" retainedEU="+doubled.engine().storageEnergy()+" countedKU="+doubled.engine().totalEmittedUnits()
                +" noReceiverRetainedEU="+noReceiver.engine().storageEnergy()+" noReceiverCountedKU="+noReceiver.engine().totalEmittedUnits());
            observe(issues,elapsed==2&&doubled.engine().storageEnergy()==0&&units(doubled.front())==32
                &&doubled.engine().totalEmittedUnits()==32&&units(doubled.wrong())==0,"double second natural pulse");
            observe(issues,elapsed==2&&noReceiver.engine().storageEnergy()==0&&noReceiver.engine().totalEmittedUnits()==0,
                "no-receiver second natural source waste");
        }).thenIdle(3).thenExecute(()->{
            observe(issues,units(doubled.front())==32&&doubled.engine().storageEnergy()==0
                &&doubled.engine().totalEmittedUnits()==32&&units(doubled.wrong())==0
                &&noReceiver.engine().storageEnergy()==0&&noReceiver.engine().totalEmittedUnits()==0,"unpaid repeat double/waste");
            finish(issues,"B03_ENGINE_PARTIAL_DOUBLE_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void lvElectricEngineNaturalPistonAlternatesSignedKineticOutput(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        var h=host(helper,player,at(helper,3,4,5),SOURCES.getFirst(),true,true);
        var issues=new ArrayList<String>();var signs=new ArrayList<Integer>();
        long[] previous={0,0};int[] attempts={0};long[] paid={0};
        helper.startSequence().thenIdle(4).thenExecute(()->observe(issues,cold(h),"signed fixture not cold"))
            .thenWaitUntil(()->{
                long now=helper.getLevel().getGameTime();
                if(attempts[0]>0) {
                    require(now>previous[0],"waiting for next actual server tick");
                    observe(issues,now-previous[0]==1,"nonconsecutive natural payment tick "+attempts[0]);
                    long delta=units(h.front())-previous[1];
                    int actualSign=sign(h.front());signs.add(delta==16?actualSign:0);
                    observe(issues,delta==16&&Math.abs(actualSign)==1&&h.engine().storageEnergy()==0,
                        "real pulse "+attempts[0]+" delta="+delta+" sign="+actualSign+" retainedEU="+h.engine().storageEnergy());
                }
                if(attempts[0]==80)return;
                previous[0]=now;previous[1]=units(h.front());
                long accepted=receive(helper,h,Direction.UP,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false);
                paid[0]+=accepted*32;
                attempts[0]++;
                observe(issues,accepted==1&&h.engine().storageEnergy()==32,"rated actual payment "+attempts[0]+" admitted="+accepted);
                require(false,"waiting for all eighty natural paid pulses");
            }).thenIdle(2).thenExecute(()->{
                long positive=signs.stream().filter(v->v==1).count(),negative=signs.stream().filter(v->v==-1).count();
                System.out.println("B03_ENGINE_SIGNED actualPayments="+attempts[0]+" paidEU="+paid[0]+" samples="+signs
                    +" positivePulses="+positive+" negativePulses="+negative+" frontKU="+units(h.front())
                    +" wrongKU="+units(h.wrong())+" retainedEU="+h.engine().storageEnergy()+" countedKU="+h.engine().totalEmittedUnits());
                observe(issues,attempts[0]==80&&paid[0]==2560&&signs.size()==80&&positive>0&&negative>0
                    &&positive+negative==80&&units(h.front())==1280&&units(h.wrong())==0
                    &&h.engine().storageEnergy()==0&&h.engine().totalEmittedUnits()==1280,"natural signed piston cycle/accounting");
                finish(issues,"B03_ENGINE_SIGNED_SUMMARY");
            }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=220)
    public void lvElectricEngineStopReloadAndSourceState(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        var h=new Host[]{host(helper,player,at(helper,3,4,5),SOURCES.getFirst(),true,true)};
        var fast=new Host[]{host(helper,player,at(helper,7,4,5),SOURCES.getFirst(),true,true)};
        var rounded=host(helper,player,at(helper,11,4,5),SOURCES.getFirst(),false,false);
        var issues=new ArrayList<String>();long[] lastTick={-1},lastKU={0},negativeKU={0};
        int[] attempts={0};
        helper.startSequence().thenIdle(3).thenExecute(()->{
            require(cold(h[0])&&cold(fast[0])&&cold(rounded),"source reload fixtures not cold");
            // Legacy doInject rounds partial free space up to one whole admitted packet.
            pay(helper,rounded,48,issues);pay(helper,rounded,32,issues);
            require(rounded.engine().storageCapacity()==64&&rounded.engine().storageEnergy()==80,
                "source nominal capacity must admit the indivisible final packet");
            long accepted=receive(helper,h[0],Direction.UP,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,8,1),false);
            require(accepted==1&&h[0].engine().storageEnergy()==0,"source rear subminimum8 must be accepted but dissipated");
        }).thenIdle(2).thenExecute(()->{
            require(cold(h[0]),"source rear subminimum8 produced stored or delivered energy");
            require(rounded.engine().storageEnergy()==16&&rounded.engine().totalEmittedUnits()==0,
                "two natural no-receiver pulses must debit32 each from80, then retain16");
            System.out.println("B03_ENGINE_WHOLE_PACKET nominalCapacity=64 actualPaid=48+32 initialStored=80 afterTwoTicks=16 noReceiverKU=0");
            pay(helper,h[0],16,issues);
        }).thenIdle(2).thenExecute(()->{
            require(h[0].engine().storageEnergy()==16&&units(h[0].front())==0,"actual half16 did not persist before reload");
            var snapshot=h[0].engine().saveWithoutMetadata(helper.getLevel().registryAccess());
            h[0]=reload(helper,h[0],snapshot);
            require(h[0].engine().storageEnergy()==16&&units(h[0].front())==0,"actual paid half16 not restored");
            pay(helper,h[0],16,issues);
        }).thenIdle(2).thenExecute(()->{
            require(h[0].engine().storageEnergy()==0&&units(h[0].front())==16
                &&h[0].engine().totalEmittedUnits()==16,"restored half+actual half produced wrong KU");
            System.out.println("B03_ENGINE_RELOAD_HALF subminimum8ConsumedNoOutput=true actualHalf16Restored=true secondPaid16=true frontKU=16");
        }).thenWaitUntil(()->{
            long now=helper.getLevel().getGameTime();
            if(attempts[0]>0) {
                require(now>lastTick[0],"waiting for next natural paid tick");
                require(now-lastTick[0]==1&&units(h[0].front())==lastKU[0]+16
                    &&h[0].engine().storageEnergy()==0,"actual repeated source pulse differed");
                if(sign(h[0].front())==-1) {negativeKU[0]=units(h[0].front());return;}
            }
            require(attempts[0]<80,"negative pulse did not arrive from natural source cycle");
            lastTick[0]=now;lastKU[0]=units(h[0].front());attempts[0]++;
            pay(helper,h[0],32,issues);
            require(false,"waiting for actual negative pulse");
        }).thenExecute(()->{
            var saved=h[0].engine().saveWithoutMetadata(helper.getLevel().registryAccess());
            var raw=saved.getCompound("gt6modern_energy_converter");
            int piston=raw.getInt("engine_piston");
            require(piston>=2&&raw.getBoolean("engine_active")&&raw.getBoolean("engine_emitting")
                &&raw.getLong("storage")==0,"actual negative source flags/piston missing");
            h[0]=reload(helper,h[0],saved);
            var restored=h[0].engine().saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_energy_converter");
            require(restored.equals(raw),"validated identity-bound real source state did not restore");
            System.out.println("B03_ENGINE_RELOAD_NEGATIVE actualPulses="+attempts[0]+" savedPiston="+piston
                +" active="+restored.getBoolean("engine_active")+" emitting="+restored.getBoolean("engine_emitting")+" frontKU="+negativeKU[0]);
            pay(helper,h[0],32,issues);
        }).thenIdle(1).thenExecute(()->{
            require(units(h[0].front())==negativeKU[0]+16&&sign(h[0].front())==-1
                &&h[0].engine().storageEnergy()==0,"restored real piston did not preserve negative sign");
            pay(helper,h[0],32,issues);
            h[0].engine().setMachineOn(false);
            var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1);
            require(receive(helper,h[0],Direction.UP,packet,true)==0&&receive(helper,h[0],Direction.UP,packet,false)==0
                &&h[0].engine().storageEnergy()==32,"stopped input probe paid extra charge");
        }).thenIdle(1).thenExecute(()->{
            require(units(h[0].front())==negativeKU[0]+32&&h[0].engine().storageEnergy()==0
                &&h[0].engine().totalEmittedUnits()==units(h[0].front()),"stopped source failed to drain one already paid pulse");
            var saved=h[0].engine().saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_energy_converter");
            require(saved.getBoolean("stopped")&&saved.getBoolean("engine_active")&&saved.getBoolean("engine_emitting"),
                "actual stopped paid source flags missing");
            System.out.println("B03_ENGINE_STOP realPaidRetainedPulseDrained=true stoppedRearSimulationAndActualRejected=true frontKU="+units(h[0].front()));
            var state=fast[0].engine().saveWithoutMetadata(helper.getLevel().registryAccess());
            var raw=state.getCompound("gt6modern_energy_converter");
            require(raw.getLong("storage")==0&&raw.getLong("total_emitted")==0,"mode fixture must be cold");
            // Change only source mode in valid identity-bound NBT, no energy or result injected.
            raw.putInt("engine_source_state",31);
            fast[0]=reload(helper,fast[0],state);
            pay(helper,fast[0],32,issues);
        }).thenIdle(2).thenExecute(()->{
            require(fast[0].engine().storageEnergy()==32&&units(fast[0].front())==0,"source state31 threshold must retain first32");
            pay(helper,fast[0],32,issues);
        }).thenIdle(1).thenExecute(()->{
            require(fast[0].engine().storageEnergy()==0&&units(fast[0].front())==32
                &&fast[0].engine().totalEmittedUnits()==32,"source state31 two actual32 payments did not yield one32 pulse");
            System.out.println("B03_ENGINE_STATE31 actualPaidEU=64 frontKU=32 retainedEU=0");
        }).thenIdle(3).thenExecute(()->{
            require(units(h[0].front())==negativeKU[0]+32&&units(h[0].wrong())==0&&h[0].engine().storageEnergy()==0
                &&units(fast[0].front())==32&&units(fast[0].wrong())==0&&fast[0].engine().storageEnergy()==0
                &&rounded.engine().storageEnergy()==16&&rounded.engine().totalEmittedUnits()==0,
                "unpaid duplicates or wrong outputs after stored source passes");
            finish(issues,"B03_ENGINE_STOP_RELOAD_SOURCE_STATE_SUMMARY");
        }).thenSucceed();
    }

    private static Host reload(GameTestHelper helper,Host original,net.minecraft.nbt.CompoundTag saved) {
        var level=helper.getLevel();var state=original.engine().getBlockState();
        level.removeBlockEntity(original.pos());
        var restored=new EnergyConverterBlockEntity(original.pos(),state);
        restored.loadAdditional(saved,level.registryAccess());
        level.setBlockEntity(restored);
        require(level.getBlockEntity(original.pos())==restored,"actual engine reconstruction not installed");
        return new Host(original.source(),original.pos(),restored,original.front(),original.wrong());
    }

    private static Host host(GameTestHelper helper,ServerPlayer player,BlockPos pos,Source s,boolean front,boolean wrong) {
        return host(helper,player,pos,s,front,wrong,null);
    }

    private static Host host(GameTestHelper helper,ServerPlayer player,BlockPos pos,Source s,boolean front,boolean wrong,ItemStack acquired) {
        MachineBlockEntity sink=front?receiver(helper,player,pos.below(),s):null;
        if(!front)helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        MachineBlockEntity other=wrong?receiver(helper,player,pos.east(),s):null;
        place(helper,player,pos,"energy_converter/"+s.id(),acquired);
        require(helper.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"registered actual engine missing "+s.id());
        var engine=(EnergyConverterBlockEntity)helper.getLevel().getBlockEntity(pos);
        require(engine.getBlockState().getValue(BlockStateProperties.FACING)==Direction.DOWN
            &&engine.inputRecommended()==s.input()
            &&((EnergyConverterBlock)engine.getBlockState().getBlock()).entry().legacyId()==s.id(),
            "actual engine orientation/rate/identity incorrect "+s.id());
        return new Host(s,pos,engine,sink,other);
    }

    private static MachineBlockEntity receiver(GameTestHelper helper,ServerPlayer player,BlockPos pos,Source s) {
        helper.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(helper,player,pos,"basic_processing/"+s.receiver());
        require(helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual Squeezer missing "+s.receiver());
        var host=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
        require(host.entry().legacyId()==s.receiver()&&host.basicProcessing()!=null,"actual Squeezer identity/runtime "+s.receiver());
        var runtime=host.basicProcessing();var cfg=runtime.config();var energy=runtime.energyBuffer();
        require(cfg.acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_PUSH)
            &&cfg.minimumInputUnits()==s.receiverRated()/2&&cfg.recommendedInputUnits()==s.receiverRated()
            &&cfg.maximumInputUnits()==s.receiverRated()*2&&energy.capacity()==cfg.maximumInputUnits()*600
            &&s.output()>=energy.minimumPacketSize()&&s.output()<=energy.maximumPacketSize(),
            "actual Squeezer KU range incompatible "+s.receiver()+" output "+s.output());
        require(port(helper,pos,Direction.UP)!=null,"actual Squeezer TOP KU port missing "+s.receiver());
        return host;
    }

    private static void place(GameTestHelper helper,ServerPlayer player,BlockPos pos,String path) {
        place(helper,player,pos,path,null);
    }

    private static void place(GameTestHelper helper,ServerPlayer player,BlockPos pos,String path,ItemStack acquired) {
        var key=ResourceLocation.parse("gt6modern:machine/"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item instanceof BlockItem&&BuiltInRegistries.ITEM.getKey(item).equals(key),"registered supplied item missing "+key);
        var block=(BlockItem)item;var stack=acquired==null?new ItemStack(item):acquired;
        require(stack.is(item)&&stack.getCount()==1,"actual earned/supplied stack identity "+key);
        helper.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        var context=new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit);
        require(block.place(context).consumesAction()&&player.getMainHandItem().isEmpty()
            &&helper.getLevel().getBlockState(pos).is(block.getBlock()),"actual supplied survival item did not place/spend "+key);
        if(acquired!=null)require(acquired.isEmpty(),"actual earned item not spent "+key);
        System.out.println("B03_ENGINE_PLACEMENT path="+path+" earned="+(acquired!=null)
            +" itemBefore=1 itemAfter="+player.getMainHandItem().getCount());
    }

    private static void pay(GameTestHelper helper,Host h,long size,List<String> issues) {
        long before=h.engine().storageEnergy();long accepted=receive(helper,h,Direction.UP,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,size,1),false);
        observe(issues,accepted==1&&h.engine().storageEnergy()==before+size,"actual rear payment size="+size+" admitted="+accepted);
    }
    private static long receive(GameTestHelper helper,Host h,Direction side,EnergyPacket packet,boolean simulate) {
        var p=port(helper,h.pos(),side);return p==null?0:p.receive(packet,simulate).acceptedPackets();
    }
    private static Gt6EnergyHandler port(GameTestHelper helper,BlockPos pos,Direction side) {
        return helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static long units(MachineBlockEntity host){return host==null?0:host.basicProcessing().energyBuffer().storedUnits();}
    private static int sign(MachineBlockEntity host){return host==null?0:host.basicProcessing().energyBuffer().lastSign();}
    private static boolean cold(Host host){return host.engine().storageEnergy()==0&&host.engine().totalEmittedUnits()==0&&units(host.front())==0&&units(host.wrong())==0;}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void observe(List<String> issues,boolean condition,String issue){if(!condition)issues.add(issue);}
    private static void finish(List<String> issues,String marker){
        System.out.println(marker+" issues="+issues+" result="+(issues.isEmpty()?"PASS":"RED"));
        require(issues.isEmpty(),marker+" "+issues);
    }
    private static void require(boolean condition,String message){if(!condition)throw new GameTestAssertException(message);}
}
