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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Actual registered placement and source-paid bipolar MU runtime. Supplied items, not acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectromagnetRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final EnergyTypeId MU=EnergyTypeId.gt6Modern("mu");
    private static final List<Direction> SIDES=List.of(Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST);
    private record Source(int id,int receiver,long input,long output) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity magnet,
                        MachineBlockEntity positive,MachineBlockEntity negative,MachineBlockEntity wrong) {}
    private static final List<Source> SOURCES=List.of(new Source(10031,20221,32,16),new Source(10032,20222,128,64),
        new Source(10033,20223,512,256),new Source(10034,20224,2048,1024),new Source(10035,20225,8192,4096));

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void electricMagnetsPlaceAndPayBipolarMuWithActualControls(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        var supplied=new ArrayList<ItemStack>();
        for(var s:SOURCES) {
            var key=ResourceLocation.parse("gt6modern:machine/energy_converter/"+s.id());
            var item=BuiltInRegistries.ITEM.get(key);
            require(BuiltInRegistries.ITEM.getKey(item).equals(key)&&item instanceof BlockItem,"actual registered magnet item missing "+s.id());
            supplied.add(new ItemStack(item));
        }
        verifyPaidBipolarMuWithActualControls(helper,player,supplied);
    }

    static void verifyPaidBipolarMuWithActualControls(GameTestHelper helper,ServerPlayer player,List<ItemStack> stacks) {
        require(stacks.size()==SOURCES.size(),"exact five magnet input stacks required");
        var level=helper.getLevel();
        var heaterPos=helper.absolutePos(new BlockPos(2,1,3));
        level.setBlockAndUpdate(heaterPos,block("energy_converter",10001).setValue(BlockStateProperties.FACING,Direction.NORTH));
        require(level.getBlockEntity(heaterPos) instanceof EnergyConverterBlockEntity,"registered heater control absent");
        var heater=(EnergyConverterBlockEntity)level.getBlockEntity(heaterPos);
        var heat=boiler(helper,heaterPos.north());
        var wrongHeat=boiler(helper,heaterPos.east());
        var controls=new ArrayList<MachineBlockEntity>();
        for(int i=0;i<SOURCES.size();i++)controls.add(polarizer(helper,
            helper.absolutePos(new BlockPos(1+2*i,1,10)),SOURCES.get(i).receiver()));
        var issues=new ArrayList<String>();
        var placed=new ArrayList<Host>();
        helper.startSequence().thenIdle(5).thenExecute(()->{
            require(heat(heat)==0&&heat(wrongHeat)==0&&heater.storageEnergy()==0,"unpaid heater control emitted or stored energy");
            var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1);
            var rear=port(helper,heaterPos,Direction.SOUTH);
            var front=port(helper,heaterPos,Direction.NORTH);
            require(rear!=null&&front!=null&&front.receive(packet,false).acceptedPackets()==0
                &&rear.receive(new EnergyPacket(MU,32,1),false).acceptedPackets()==0,"heater wrong direction/family admitted");
            require(rear.receive(packet,true).acceptedPackets()==1&&heater.storageEnergy()==0,"heater simulation changed source");
            require(rear.receive(packet,false).acceptedPackets()==1&&heater.storageEnergy()==32,"actual paid heater input failed");
            for(int i=0;i<SOURCES.size();i++) {
                var s=SOURCES.get(i);var receiver=controls.get(i);var p=receiver.getBlockPos();
                var buffer=receiver.basicProcessing().energyBuffer();
                var up=port(helper,p,Direction.UP);var down=port(helper,p,Direction.DOWN);
                require(up!=null&&down!=null&&up.acceptsEnergyType(MU)&&down.acceptsEnergyType(MU)
                    &&buffer.storedUnits()==0&&buffer.lastSign()==0,"MU receiver/control absent "+s.receiver());
                for(var side:SIDES)require(port(helper,p,side)==null,"polarizer horizontal port present "+s.receiver()+" "+side);
                var plus=new EnergyPacket(MU,s.output(),1);var minus=new EnergyPacket(MU,-s.output(),1);
                require(up.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.output(),1),false).acceptedPackets()==0
                    &&up.receive(plus,true).acceptedPackets()==1&&down.receive(minus,true).acceptedPackets()==1
                    &&buffer.storedUnits()==0&&buffer.lastSign()==0,"MU simulated/wrong-family control changed buffer "+s.receiver());
                require(up.receive(plus,false).acceptedPackets()==1&&buffer.storedUnits()==s.output()&&buffer.lastSign()==1,
                    "actual positive MU control not retained "+s.receiver());
                require(down.receive(minus,false).acceptedPackets()==1&&buffer.storedUnits()==2*s.output()&&buffer.lastSign()==-1,
                    "actual negative MU control not retained "+s.receiver());
                System.out.println("B03_ELECTROMAGNET_MU_RECEIVER_CONTROL id="+s.receiver()+" actualPlus="+s.output()
                    +" actualMinus="+(-s.output())+" retained="+buffer.storedUnits()+" lastSign="+buffer.lastSign()+" result=PASS");
            }
        }).thenIdle(5).thenExecute(()->{
            require(heat(heat)==16&&heat(wrongHeat)==0&&heater.storageEnergy()==0&&heater.totalEmittedUnits()==16,
                "paid EU32 heater control did not reach real HU16 receiver");
            System.out.println("B03_ELECTROMAGNET_HEATER_CONTROL paidEU=32 actualFrontHU=16 wrongHU=0 retainedEU=0 result=PASS");
            for(int i=0;i<SOURCES.size();i++) {
                var s=SOURCES.get(i);var buffer=controls.get(i).basicProcessing().energyBuffer();
                require(buffer.storedUnits()==2*s.output()&&buffer.lastSign()==-1,"receiver control consumed without actual input "+s.receiver());
                var pos=helper.absolutePos(new BlockPos(1+3*i,4,6));
                level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                var positive=polarizer(helper,pos.below(),s.receiver());
                var negative=polarizer(helper,pos.above(),s.receiver());
                var wrong=polarizer(helper,pos.east(),s.receiver());
                var key=ResourceLocation.parse("gt6modern:machine/energy_converter/"+s.id());
                var item=BuiltInRegistries.ITEM.get(key);
                require(BuiltInRegistries.ITEM.getKey(item).equals(key)&&item instanceof BlockItem,"actual registered magnet item missing "+s.id());
                var stack=stacks.get(i);
                require(stack.is(item)&&stack.getCount()==1,"incorrect actual magnet input stack "+s.id());
                player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);
                player.setItemInHand(InteractionHand.MAIN_HAND,stack);
                var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
                var context=new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit);
                boolean consumes;
                try {
                    consumes=((BlockItem)item).place(context).consumesAction();
                } catch(IllegalArgumentException failed) {
                    if(!"Unknown energy family: gt6modern:mu".equals(failed.getMessage())
                        || java.util.Arrays.stream(failed.getStackTrace()).noneMatch(f->f.getClassName().equals(
                            MachineBlockEntity.class.getName())&&f.getMethodName().equals("<init>"))) throw failed;
                    int remaining=player.getMainHandItem().getCount();
                    var state=level.getBlockState(pos);
                    // Inspect already-created storage without triggering a second constructor.
                    var entity=level.getChunkAt(pos).getBlockEntity(pos,LevelChunk.EntityCreationType.CHECK);
                    System.out.println("B03_ELECTROMAGNET_PLACEMENT id="+s.id()+" result=EXACT_CONSTRUCTOR_EXCEPTION"
                        +" message="+failed.getMessage()+" beforeCount=1 remaining="+remaining
                        +" state="+state+" entity="+(entity==null?"NONE":entity.getClass().getSimpleName())+" output=NOT_RUN");
                    issues.add(s.id()+" actual placement: "+failed.getMessage());
                    level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                    require(level.getBlockState(pos).isAir()&&level.getBlockEntity(pos)==null,"failed placement was not cleaned "+s.id());
                    player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    continue;
                }
                var state=level.getBlockState(pos);var entity=level.getBlockEntity(pos);
                var facing=state.hasProperty(BlockStateProperties.FACING)?state.getValue(BlockStateProperties.FACING)
                    :state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)?state.getValue(BlockStateProperties.HORIZONTAL_FACING):null;
                int remaining=player.getMainHandItem().getCount();
                System.out.println("B03_ELECTROMAGNET_PLACEMENT id="+s.id()+" consumesAction="+consumes
                    +" beforeCount=1 remaining="+remaining+" actualState="+state+" entity="
                    +(entity==null?"NONE":entity.getClass().getSimpleName())+" actualFacing="+facing);
                if(!consumes||remaining!=0||state.getBlock()!=((BlockItem)item).getBlock()
                        ||!(entity instanceof EnergyConverterBlockEntity)||facing!=Direction.DOWN) {
                    issues.add(s.id()+" actual placement/identity/orientation incomplete; output NOT_RUN");
                    System.out.println("B03_ELECTROMAGNET_PAID id="+s.id()+" result=NOT_RUN");
                    level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
                    require(level.getBlockState(pos).isAir()&&level.getBlockEntity(pos)==null,"incomplete placement cleanup "+s.id());
                } else placed.add(new Host(s,pos,(EnergyConverterBlockEntity)entity,positive,negative,wrong));
                player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:placed) {
                var s=h.source();var packet=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input(),1);
                require(h.magnet().storageEnergy()==0&&h.magnet().totalEmittedUnits()==0
                    &&mu(h.positive())==0&&mu(h.negative())==0&&mu(h.wrong())==0,
                    "unpaid magnet produced energy "+s.id());
                for(var side:SIDES) {
                    var input=port(helper,h.pos(),side);
                    require(input!=null&&input.receive(packet,true).acceptedPackets()==1&&h.magnet().storageEnergy()==0,
                        "non-axis EU simulation failed "+s.id()+" "+side);
                    require(input.receive(new EnergyPacket(MU,s.output(),1),false).acceptedPackets()==0
                        &&!h.magnet().emitsEnergyTo(MU,side),"wrong MU input or non-axis output "+s.id()+" "+side);
                }
                for(var side:List.of(Direction.UP,Direction.DOWN)) {
                    var input=port(helper,h.pos(),side);
                    require((input==null||input.receive(packet,false).acceptedPackets()==0)
                        &&h.magnet().emitsEnergyTo(MU,side)&&!h.magnet().emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side),
                        "axis EU input or wrong output family "+s.id()+" "+side);
                }
                require(port(helper,h.pos(),Direction.NORTH).receive(packet,false).acceptedPackets()==1
                    &&h.magnet().storageEnergy()==s.input(),"real paid EU not retained "+s.id());
            }
        }).thenIdle(5).thenExecute(()->{
            for(var h:placed) {
                var s=h.source();
                long pos=mu(h.positive()),neg=mu(h.negative()),wrong=mu(h.wrong());
                int ps=sign(h.positive()),ns=sign(h.negative());
                boolean paid=pos==s.output()&&neg==s.output()&&ps==1&&ns==-1&&wrong==0&&h.magnet().storageEnergy()==0
                    &&h.magnet().totalEmittedUnits()==2*s.output();
                if(!paid)issues.add(s.id()+" paid bipolar output differs");
                System.out.println("B03_ELECTROMAGNET_PAID id="+s.id()+" actualPaidEU="+s.input()+" frontMU="+pos
                    +" frontSign="+ps+" oppositeMU="+neg+" oppositeSign="+ns+" wrongMU="+wrong
                    +" retainedEU="+h.magnet().storageEnergy()+" absoluteCountedMU="+h.magnet().totalEmittedUnits()
                    +" result="+(paid?"PASS":"DIFFERENT"));
            }
            System.out.println("B03_ELECTROMAGNET_RUNTIME_SUMMARY actualPlacementAndPaymentCases="+placed.size()+" issues="+issues);
            require(placed.size()==SOURCES.size()&&issues.isEmpty(),"actual electromagnet runtime discrepancies: "+issues);
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void lvElectromagnetWasteOnceStopRotationAndRestoredMode(GameTestHelper helper) {
        var level=helper.getLevel();
        var pos=helper.absolutePos(new BlockPos(4,4,4));
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:machine/energy_converter/10031"));
        var stack=new ItemStack(item);var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        player.setPos(pos.getCenter().add(0,0,2));player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var hit=new BlockHitResult(pos.below().getCenter().add(0,.5,0),Direction.UP,pos.below(),false);
        require(item instanceof BlockItem placing
            &&placing.place(new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&player.getMainHandItem().isEmpty(),"actual LV representative placement failed");
        var paidAt=new long[1];
        helper.startSequence().thenIdle(5).thenExecute(()->{
            var h=magnet(helper,pos);
            require(h.getBlockState().getValue(BlockStateProperties.FACING)==Direction.DOWN
                &&h.storageEnergy()==0&&h.totalEmittedUnits()==0,"fresh LV representative incorrect");
            pay(helper,pos,1,1);
            require(h.storageEnergy()==1,"source below-threshold payment not admitted");
        }).thenIdle(3).thenExecute(()->{
            var h=magnet(helper,pos);
            require(h.storageEnergy()==0&&h.totalEmittedUnits()==0,"below-threshold EU emitted MU or retained waste");
            pay(helper,pos,32,1);
        }).thenIdle(3).thenExecute(()->{
            var h=magnet(helper,pos);
            require(h.storageEnergy()==0&&h.totalEmittedUnits()==0,"no receiver waste differs");
            System.out.println("B03_ELECTROMAGNET_WASTE lowPaidEU=1 noReceiverPaidEU=32 absoluteMU=0 retainedEU=0");
            polarizer(helper,pos.below(),20221);
            pay(helper,pos,32,1);
        }).thenIdle(3).thenExecute(()->{
            var h=magnet(helper,pos);var lower=polarizerAt(helper,pos.below());
            require(mu(lower)==16&&sign(lower)==1&&h.storageEnergy()==0&&h.totalEmittedUnits()==16,"one receiver waste differs");
            h.setMachineOn(false);
            require(port(helper,pos,Direction.NORTH).receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1),false)
                .acceptedPackets()==0&&h.storageEnergy()==0,"stopped magnet accepted EU");
        }).thenIdle(3).thenExecute(()->{
            var h=magnet(helper,pos);
            require(mu(polarizerAt(helper,pos.below()))==16&&h.totalEmittedUnits()==16,"stopped magnet offered free MU");
            h.setMachineOn(true);
            polarizer(helper,pos.above(),20221);
            level.setBlockAndUpdate(pos,h.getBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
            require(magnet(helper,pos).getBlockState().getValue(BlockStateProperties.FACING)==Direction.UP,"actual vertical rotation failed");
            pay(helper,pos,32,1);
        }).thenIdle(3).thenExecute(()->{
            var h=magnet(helper,pos);
            var lower=polarizerAt(helper,pos.below());var upper=polarizerAt(helper,pos.above());
            require(mu(lower)==32&&sign(lower)==-1&&mu(upper)==16&&sign(upper)==1
                &&h.totalEmittedUnits()==48&&h.storageEnergy()==0,"rotated signed outputs or paid accounting incorrect");
            System.out.println("B03_ELECTROMAGNET_ROTATED singleReceiverMU=16 lowerMU=32 lowerSign=-1 upperMU=16 upperSign=1 countedMU=48");
            var saved=h.saveWithoutMetadata(level.registryAccess());
            require(saved.getCompound("gt6modern_energy_converter").getLong("storage")==0,"mode fixture not cold");
            // Only persisted mode changes; no energy or output is injected by the test.
            saved.getCompound("gt6modern_energy_converter").putInt("mode",8);
            level.removeBlockEntity(pos);
            var restored=new EnergyConverterBlockEntity(pos,h.getBlockState());
            restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
            require(restored.storageEnergy()==0&&restored.totalEmittedUnits()==48
                &&restored.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_energy_converter").getInt("mode")==8,
                "identity-bound current mode restore failed");
            pay(helper,pos,32,2);
            require(restored.storageEnergy()==64,"real mode8 payment was not stored");
            paidAt[0]=level.getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var h=magnet(helper,pos);
            require(level.getGameTime()-paidAt[0]==1&&h.storageEnergy()==32
                    &&mu(polarizerAt(helper,pos.below()))==48&&mu(polarizerAt(helper,pos.above()))==32&&h.totalEmittedUnits()==80,
                "mode8 first natural pass did not cap each face to16 and waste32 once");
            System.out.println("B03_ELECTROMAGNET_MODE8 firstNaturalTickPaidEU=64 retainedEU=32 countedMU=80 lowerMU=48 upperMU=32");
        }).thenIdle(3).thenExecute(()->{
            var h=magnet(helper,pos);
            var lower=polarizerAt(helper,pos.below());var upper=polarizerAt(helper,pos.above());
            require(h.storageEnergy()==0&&h.totalEmittedUnits()==112&&mu(lower)==64&&sign(lower)==-1&&mu(upper)==48&&sign(upper)==1,
                "mode8 second natural pass or no-free-repeat failed");
            System.out.println("B03_ELECTROMAGNET_MODE8 finalRetainedEU=0 countedMU=112 lowerMU=64 upperMU=48 result=PASS");
        }).thenSucceed();
    }

    private static void pay(GameTestHelper helper,BlockPos pos,long size,long count) {
        var input=port(helper,pos,Direction.NORTH);
        require(input!=null&&input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY,size,count),false).acceptedPackets()==count,
            "real source EU payment failed");
    }
    private static EnergyConverterBlockEntity magnet(GameTestHelper helper,BlockPos pos) {
        require(helper.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual LV representative absent");
        return (EnergyConverterBlockEntity)helper.getLevel().getBlockEntity(pos);
    }
    private static MachineBlockEntity polarizerAt(GameTestHelper helper,BlockPos pos) {
        require(helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual receiver absent");
        var result=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
        require(result.basicProcessing()!=null,"actual receiver runtime absent");
        return result;
    }

    private static BlockState block(String family,int id) {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/"+family+"/"+id)).get().defaultBlockState();
    }
    private static MachineBlockEntity boiler(GameTestHelper helper,BlockPos pos) {
        helper.getLevel().setBlockAndUpdate(pos,block("boiler_tank",1202));
        require(helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"boiler fixture absent");
        var host=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
        require(host.survivalSteam()!=null&&host.survivalSteam().boiler!=null,"boiler runtime absent");
        return host;
    }
    private static MachineBlockEntity polarizer(GameTestHelper helper,BlockPos pos,int id) {
        helper.getLevel().setBlockAndUpdate(pos,block("basic_processing",id));
        require(helper.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"polarizer fixture absent "+id);
        var host=(MachineBlockEntity)helper.getLevel().getBlockEntity(pos);
        require(host.basicProcessing()!=null,"polarizer runtime absent "+id);
        return host;
    }
    private static Gt6EnergyHandler port(GameTestHelper helper,BlockPos pos,Direction side) {
        return helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static long heat(MachineBlockEntity host) {return host.survivalSteam().boiler.snapshot().heat();}
    private static long mu(MachineBlockEntity host) {return host.basicProcessing().energyBuffer().storedUnits();}
    private static int sign(MachineBlockEntity host) {return host.basicProcessing().energyBuffer().lastSign();}
    private static void require(boolean condition,String message) {if(!condition)throw new GameTestAssertException(message);}
}
