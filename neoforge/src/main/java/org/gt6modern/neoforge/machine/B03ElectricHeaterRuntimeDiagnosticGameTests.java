// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Source electric heater runtime diagnostic: registered hosts, paid EU ports and real heat receivers. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricHeaterRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,long input,long output) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity heater,MachineBlockEntity front,MachineBlockEntity wrong) {}
    private static final List<Source> SOURCES=List.of(new Source(10001,32,16),new Source(10002,128,64),
        new Source(10003,512,256),new Source(10004,2048,1024),new Source(10005,8192,4096));

    @GameTest(template=TEMPLATE,timeoutTicks=100)
    public void electricHeaterFiveTiersPaySourceHeatToRealFrontReceivers(GameTestHelper helper){
        var level=helper.getLevel();
        List<Host> hosts=hosts(helper);
        var issues=new ArrayList<String>();
        helper.startSequence().thenIdle(7).thenExecute(()->{
            for(var h:hosts){
                var s=h.source();var heater=h.heater();
                long coldFront=heat(h.front()),coldWrong=heat(h.wrong());
                if(coldFront!=0||coldWrong!=0||heater.storageEnergy()!=0||heater.totalEmittedUnits()!=0)
                    issues.add(s.id()+": cold free heat/storage");
                if(heater.inputRecommended()!=s.input()||heater.storageCapacity()!=2*s.input())
                    issues.add(s.id()+": wrong source rate/capacity");
                var rear=port(helper,h.pos(),Direction.SOUTH);
                var front=port(helper,h.pos(),Direction.NORTH);
                var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input(),1);
                if(rear==null||front==null) {
                    issues.add(s.id()+": missing real packet capability");
                    continue;
                }
                var invalid=new EnergyPacket(StarterEnergyTypes.HEAT,s.input(),1);
                if(front.receive(packet,true).acceptedPackets()!=0||front.receive(packet,false).acceptedPackets()!=0
                    ||rear.receive(invalid,true).acceptedPackets()!=0||rear.receive(invalid,false).acceptedPackets()!=0)
                    issues.add(s.id()+": wrong side/family accepted");
                long start=heater.storageEnergy();
                long simulated=rear.receive(packet,true).acceptedPackets();
                if(simulated!=1||heater.storageEnergy()!=start)issues.add(s.id()+": simulation debited or rejected");
                long accepted=rear.receive(packet,false).acceptedPackets();
                if(accepted!=1||heater.storageEnergy()!=s.input())issues.add(s.id()+": real source EU payment wrong");
                System.out.println("B03_ELECTRIC_HEATER_COLD id="+s.id()+" frontHU="+coldFront+" wrongHU="+coldWrong
                    +" sourceIn="+heater.inputRecommended()+" storageCap="+heater.storageCapacity()
                    +" simulatedPackets="+simulated+" acceptedPackets="+accepted+" storedEU="+heater.storageEnergy());
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:hosts){
                var s=h.source();long upper=heat(h.front()),wrong=heat(h.wrong());
                var state=h.heater();
                if(upper!=s.output()||wrong!=0||state.storageEnergy()!=0||state.totalEmittedUnits()!=s.output())
                    issues.add(s.id()+": paid receiver mismatch");
                System.out.println("B03_ELECTRIC_HEATER_PAID id="+s.id()+" expectedEU="+s.input()+" expectedHU="+s.output()
                    +" actualFrontHU="+upper+" wrongHU="+wrong+" retainedEU="+state.storageEnergy()
                    +" countedHU="+state.totalEmittedUnits());
            }
            var high=hosts.getLast();var heater=high.heater();
            // Existing east-side wrong receiver becomes the real front sink on rotation.
            level.setBlockAndUpdate(high.pos(),heater.getBlockState().setValue(BlockStateProperties.FACING,Direction.EAST));
            require(level.getBlockEntity(high.pos()) instanceof EnergyConverterBlockEntity,"rotated registered heater missing");
            var rotated=(EnergyConverterBlockEntity)level.getBlockEntity(high.pos());
            var rotatedRear=port(helper,high.pos(),Direction.WEST);
            var rotatedFront=port(helper,high.pos(),Direction.EAST);
            var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,high.source().input(),2);
            if(rotatedRear==null||rotatedFront==null){
                issues.add("rotated high-tier world capability missing");
            }else{
                if(rotated.getBlockState().getValue(BlockStateProperties.FACING)!=Direction.EAST
                    ||rotatedFront.receive(packet,false).acceptedPackets()!=0
                    ||rotatedRear.receive(packet,true).acceptedPackets()!=2
                    ||rotated.storageEnergy()!=0
                    ||rotatedRear.receive(packet,false).acceptedPackets()!=2
                    ||rotated.storageEnergy()!=2*high.source().input())
                    issues.add("rotated high-tier full capacitor admission failed");
            }
        }).thenIdle(5).thenExecute(()->{
            var high=hosts.getLast();
            var rotated=(EnergyConverterBlockEntity)level.getBlockEntity(high.pos());
            long previousFront=heat(high.front()),currentFront=heat(high.wrong());
            if(previousFront!=high.source().output()||currentFront!=2*high.source().output()
                ||rotated.storageEnergy()!=0||rotated.totalEmittedUnits()!=3*high.source().output())
                issues.add("rotated high-tier paid heat conservation mismatch");
            System.out.println("B03_ELECTRIC_HEATER_ROTATE id="+high.source().id()+" facing="+rotated.getBlockState().getValue(BlockStateProperties.FACING)
                +" newPaidEU="+2*high.source().input()+" oldFrontHU="+previousFront+" newFrontHU="+currentFront
                +" retainedEU="+rotated.storageEnergy()+" totalHU="+rotated.totalEmittedUnits()+" issues="+issues);
            require(issues.isEmpty(),"actual electric heater payment/direction discrepancies: "+issues);
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=130)
    public void electricHeaterActualPaidActiveContactComparedWithHotControl(GameTestHelper helper){
        var level=helper.getLevel();
        var hosts=hosts(helper);
        var hotPos=helper.absolutePos(new BlockPos(9,1,9));
        level.setBlockAndUpdate(hotPos,block("burning_box_generator",9103,Direction.NORTH));
        require(level.getBlockEntity(hotPos) instanceof HotFluidGeneratorBlockEntity,"real HOT control missing");
        var hot=(HotFluidGeneratorBlockEntity)level.getBlockEntity(hotPos);
        var issues=new ArrayList<String>();
        long[] accepted=new long[hosts.size()];
        helper.startSequence().thenIdle(7).thenExecute(()->{
            float hotCold=contact(helper,hotPos);
            require(hotCold==0.0F,"HOT cold positive-control fixture mismatch");
            for(var h:hosts){
                float cold=contact(helper,h.pos());
                if(cold!=0||heat(h.front())!=0||h.heater().storageEnergy()!=0)
                    issues.add(h.source().id()+": cold contact/heat mismatch");
                System.out.println("B03_ELECTRIC_HEATER_CONTACT_COLD id="+h.source().id()+" damage="+cold);
            }
            var tank=level.getCapability(Capabilities.FluidHandler.BLOCK,hotPos,Direction.DOWN);
            require(tank!=null&&tank.fill(new FluidStack(Fluids.LAVA,100),FluidAction.EXECUTE)==100,"actual HOT control fuel rejected");
        }).thenExecuteFor(12,()->{
            // A real payment through each rear world capability on natural server ticks.
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);
                var rear=port(helper,h.pos(),Direction.SOUTH);
                if(rear!=null)accepted[i]+=rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,h.source().input(),1),false).acceptedPackets();
            }
        }).thenIdle(1).thenExecute(()->{
            var hotState=hot.state();
            long consumed=100-(hotState.input()==null?0:hotState.input().amountMb());
            float hotActive=contact(helper,hotPos);
            require(consumed>0&&(hotState.energy()>0||hotState.active())&&Math.abs(hotActive-1.6F)<0.001F,
                "HOT positive control did not burn actual contact: mB="+consumed+" energy="+hotState.energy()+" damage="+hotActive);
            System.out.println("B03_ELECTRIC_HEATER_CONTACT_HOT_CONTROL consumedLavaMb="+consumed
                +" retainedHU="+hotState.energy()+" active="+hotState.active()+" coldDamage=0.0 activeDamage="+hotActive);
            for(int i=0;i<hosts.size();i++){
                var h=hosts.get(i);var s=h.source();
                long received=heat(h.front()),wrong=heat(h.wrong());
                float damage=contact(helper,h.pos()),expected=Math.min(10F,s.output()/10F);
                // Incoming packets and real received heat establish an active source,
                // not a fabricated internal activity flag.
                boolean actualPaid=accepted[i]>=4&&received>0
                    &&received==h.heater().totalEmittedUnits()&&wrong==0;
                if(!actualPaid)issues.add(s.id()+": active contact payment fixture unproven");
                else if(Math.abs(damage-expected)>0.001F)issues.add(s.id()+": expected active contact "+expected+" actual "+damage);
                System.out.println("B03_ELECTRIC_HEATER_CONTACT_ACTIVE id="+s.id()+" acceptedPackets="+accepted[i]
                    +" acceptedEU="+accepted[i]*s.input()+" frontHU="+received+" wrongHU="+wrong
                    +" retainedEU="+h.heater().storageEnergy()+" damage="+damage+" expectedDamage="+expected+" activeProven="+actualPaid);
            }
            require(issues.isEmpty(),"actual electric heater contact differences: "+issues);
        }).thenSucceed();
    }

    private static List<Host> hosts(GameTestHelper helper){
        var level=helper.getLevel();
        List<Host> result=new ArrayList<>();
        for(int i=0;i<SOURCES.size();i++){
            var s=SOURCES.get(i);
            var pos=helper.absolutePos(new BlockPos(1+4*(i%3),1,2+4*(i/3)));
            level.setBlockAndUpdate(pos,block("energy_converter",s.id(),Direction.NORTH));
            require(level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual registered electric heater missing "+s.id());
            var heater=(EnergyConverterBlockEntity)level.getBlockEntity(pos);
            var front=boiler(helper,pos.north());
            var wrong=boiler(helper,pos.east());
            result.add(new Host(s,pos,heater,front,wrong));
        }
        return result;
    }
    private static MachineBlockEntity boiler(GameTestHelper helper,BlockPos pos){
        var level=helper.getLevel();
        level.setBlockAndUpdate(pos,block("boiler_tank",1202,Direction.NORTH));
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity,"real boiler missing");
        var host=(MachineBlockEntity)level.getBlockEntity(pos);
        require(host.survivalSteam()!=null&&host.survivalSteam().boiler!=null,"actual heat receiver missing");
        return host;
    }
    private static net.minecraft.world.level.block.state.BlockState block(String family,int id,Direction facing){
        var state=Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+"/"+id)).get().defaultBlockState();
        return state.hasProperty(BlockStateProperties.FACING)?state.setValue(BlockStateProperties.FACING,facing)
            :state.setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
    }
    private static Gt6EnergyHandler port(GameTestHelper helper,BlockPos pos,Direction side){
        return helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static long heat(MachineBlockEntity host){return host.survivalSteam().boiler.snapshot().heat();}
    private static float contact(GameTestHelper helper,BlockPos pos){
        var level=helper.getLevel();
        // Same real block collision callback as the accepted HOT contact witness.
        // A fresh living entity for each sample avoids damage i-frames.
        var pig=helper.spawn(EntityType.PIG,helper.relativePos(pos).above());
        float start=pig.getHealth();
        level.getBlockState(pos).entityInside(level,pos,pig);
        float damaged=start-pig.getHealth();
        pig.discard();
        return damaged;
    }
    private static void require(boolean value,String message){if(!value)throw new GameTestAssertException(message);}
}
