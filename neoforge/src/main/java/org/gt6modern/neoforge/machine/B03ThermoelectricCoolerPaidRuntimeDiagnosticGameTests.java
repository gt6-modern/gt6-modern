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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.attachment.AttachmentInteraction;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Actual supplied Cooler placement and paid thermal runtime, not recipes/acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ThermoelectricCoolerPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,int freezer,long input,long output) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity cooler,MachineBlockEntity front,MachineBlockEntity back) {}
    private static final List<Source> SOURCES=List.of(new Source(10161,20561,32,8),new Source(10162,20562,128,32),
        new Source(10163,20563,512,128),new Source(10164,20564,2048,512),new Source(10165,20565,8192,2048));
    private static final List<Direction> LATERAL=List.of(Direction.UP,Direction.DOWN,Direction.NORTH,Direction.SOUTH);

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void thermoelectricCoolersFiveTiersPayTwinThermalPacketCountsAndSides(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        verifyFiveCoolersPayTwinThermalOutputs(helper,player,List.of());
    }

    static void verifyAcquiredCoolersPayTwinThermalOutputs(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        require(acquired.size()==SOURCES.size(),"five actually earned Cooler stacks");
        verifyFiveCoolersPayTwinThermalOutputs(helper,player,acquired);
    }

    private static void verifyFiveCoolersPayTwinThermalOutputs(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        var paid=new ArrayList<Host>();var wrong=new ArrayList<Host>();
        var coldControls=new ArrayList<MachineBlockEntity>();var heatControls=new ArrayList<MachineBlockEntity>();
        var issues=new ArrayList<String>();
        for(int i=0;i<SOURCES.size();i++) {
            var source=SOURCES.get(i);int z=2+i*3;
            coldControls.add(freezer(helper,player,at(helper,1,3,z),source));
            heatControls.add(boiler(helper,player,at(helper,3,3,z)));
            paid.add(horizontal(helper,player,at(helper,7,3,z),source,true,true,acquired.isEmpty()?null:acquired.get(i)));
            wrong.add(horizontal(helper,player,at(helper,12,3,z),source,false,false));
        }
        helper.startSequence().thenIdle(4).thenExecute(()->{
            for(int i=0;i<SOURCES.size();i++){
                var s=SOURCES.get(i);var freezer=coldControls.get(i);var boiler=heatControls.get(i);
                var cu=port(helper,freezer.getBlockPos(),Direction.WEST);
                var hu=port(helper,boiler.getBlockPos(),Direction.EAST);
                require(cu!=null&&hu!=null&&units(freezer)==0&&heat(boiler)==0,"cold direct receiver controls "+s.id());
                var countedCold=new EnergyPacket(StarterEnergyTypes.CRYO,1,s.output());
                var scalarCold=new EnergyPacket(StarterEnergyTypes.CRYO,s.output(),1);
                var countedHeat=new EnergyPacket(StarterEnergyTypes.HEAT,1,s.output());
                require(cu.receive(countedCold,true).acceptedPackets()==s.output()&&units(freezer)==0
                    &&cu.receive(countedHeat,false).acceptedPackets()==0,"real CU simulation/family control "+s.id());
                require(cu.receive(countedCold,false).acceptedPackets()==s.output()&&units(freezer)==s.output(),
                    "real CU counted packet control "+s.id());
                require(cu.receive(scalarCold,false).acceptedPackets()==1&&units(freezer)==s.output()+1,
                    "real CU scalar discriminator "+s.id());
                require(hu.receive(countedHeat,true).acceptedPackets()==s.output()&&heat(boiler)==0
                    &&hu.receive(countedCold,false).acceptedPackets()==0,"real HU simulation/family control "+s.id());
                require(hu.receive(countedHeat,false).acceptedPackets()==s.output()&&heat(boiler)==s.output(),
                    "real boiler counted HU control "+s.id());
                System.out.println("B03_COOLER_RECEIVER_CONTROL id="+s.id()+" countedCU="+s.output()
                    +" scalarCU=1 actualHeat="+heat(boiler)+" simulationAndWrongFamilyZero=true");
                var h=paid.get(i);var w=wrong.get(i);
                observe(issues,empty(h)&&empty(w),"cold unpaid fixture "+s.id());
                var rated=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input(),1);
                for(var side:LATERAL){
                    long retained=h.cooler().storageEnergy();long sim=receive(helper,h,side,rated,true);
                    observe(issues,sim==1&&retained==h.cooler().storageEnergy(),"lateral EU simulation "+s.id()+" "+side);
                    observe(issues,receive(helper,h,side,countedCold,false)==0&&h.cooler().storageEnergy()==retained,
                        "lateral alien input "+s.id()+" "+side);
                }
                for(var side:List.of(Direction.EAST,Direction.WEST)){
                    long before=w.cooler().storageEnergy();long sim=receive(helper,w,side,rated,true);
                    long afterSim=w.cooler().storageEnergy();long actual=receive(helper,w,side,rated,false);
                    System.out.println("B03_COOLER_AXIS id="+s.id()+" side="+side+" simulation="+sim+" actual="+actual
                        +" before="+before+" afterSim="+afterSim+" retained="+w.cooler().storageEnergy());
                    observe(issues,sim==0&&actual==0&&afterSim==before&&w.cooler().storageEnergy()==before,"axial EU "+s.id()+" "+side);
                }
                for(var side:Direction.values()){
                    observe(issues,h.cooler().emitsEnergyTo(StarterEnergyTypes.CRYO,side)==(side==Direction.EAST),
                        "CU output face "+s.id()+" "+side);
                    observe(issues,h.cooler().emitsEnergyTo(StarterEnergyTypes.HEAT,side)==(side==Direction.WEST),
                        "HU output face "+s.id()+" "+side);
                }
                pay(helper,h,s.input(),Direction.NORTH,issues);
            }
        }).thenIdle(2).thenExecute(()->{
            for(var h:paid){var s=h.source();
                System.out.println("B03_COOLER_RATED id="+s.id()+" paidEU="+s.input()+" frontStoredCU="+units(h.front())
                    +" backStoredHU="+heat(h.back())+" retainedEU="+h.cooler().storageEnergy()+" countedOutput="+h.cooler().totalEmittedUnits());
                observe(issues,units(h.front())==s.output()&&heat(h.back())==s.output()&&h.cooler().storageEnergy()==0
                    &&h.cooler().totalEmittedUnits()==2*s.output(),"rated twin thermal result "+s.id());
            }
        }).thenIdle(3).thenExecute(()->{
            for(var h:paid){var s=h.source();observe(issues,units(h.front())==s.output()&&heat(h.back())==s.output()
                &&h.cooler().storageEnergy()==0&&h.cooler().totalEmittedUnits()==2*s.output(),"unpaid repeat "+s.id());}
            finish(issues,"B03_COOLER_FIVE_TIER_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void lvCoolerTwinOutputsAndBlockedOrAbsentReceiverWasteOnce(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var source=SOURCES.getFirst();
        var twin=horizontal(helper,player,at(helper,3,3,3),source,true,true);
        var blocked=horizontal(helper,player,at(helper,8,3,3),source,true,true);
        var absent=horizontal(helper,player,at(helper,12,3,3),source,false,false);
        var verticalPos=at(helper,5,3,9);
        var dryer=processing(helper,player,verticalPos.above(),20311);
        helper.getLevel().setBlockAndUpdate(verticalPos.below(),Blocks.STONE.defaultBlockState());
        place(helper,player,verticalPos,"energy_converter/"+source.id(),verticalPos.below(),Direction.UP,0);
        var vertical=converter(helper,verticalPos,source,Direction.DOWN,null,dryer);
        var dryerControl=processing(helper,player,at(helper,10,3,9),20311);
        var issues=new ArrayList<String>();long[] paidAt={0};Host[] cases={twin,blocked,absent,vertical};
        helper.startSequence().thenIdle(4).thenExecute(()->{
            for(int i=0;i<cases.length;i++)cases[i]=mode8(helper,cases[i]);
            var control=port(helper,dryerControl.getBlockPos(),Direction.DOWN);
            var counted=new EnergyPacket(StarterEnergyTypes.HEAT,1,8);
            var scalar=new EnergyPacket(StarterEnergyTypes.HEAT,8,1);
            require(control!=null&&units(dryerControl)==0&&control.receive(counted,true).acceptedPackets()==8
                &&units(dryerControl)==0&&control.receive(counted,false).acceptedPackets()==8&&units(dryerControl)==8
                &&control.receive(scalar,false).acceptedPackets()==1&&units(dryerControl)==9,"real Dryer HU count discriminator");
            System.out.println("B03_COOLER_DRYER_CONTROL countedHU=8 scalarHU=1 retained=9 simulationNoMutation=true");
            blocked.front().setMachineOn(false);
            var blockedPort=port(helper,blocked.front().getBlockPos(),Direction.WEST);
            require(blockedPort==null||blockedPort.receive(new EnergyPacket(StarterEnergyTypes.CRYO,1,8),false).acceptedPackets()==0,
                "real stopped Freezer accepted CU");
            require(units(blocked.front())==0,"stopped receiver changed energy");
            for(var h:cases){observe(issues,h.cooler().storageEnergy()==0&&h.cooler().totalEmittedUnits()==0,"mode8 cold");
                pay(helper,h,64,Direction.NORTH,issues);}
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->sample(issues,cases,helper.getLevel().getGameTime()-paidAt[0],1))
          .thenIdle(1).thenExecute(()->sample(issues,cases,helper.getLevel().getGameTime()-paidAt[0],2))
          .thenIdle(3).thenExecute(()->{
            observe(issues,units(cases[0].front())==16&&heat(cases[0].back())==16
                &&units(cases[1].front())==0&&heat(cases[1].back())==16&&units(cases[3].back())==16,
                "unpaid repeat / missing twin heat");
            finish(issues,"B03_COOLER_LV_WASTE_SUMMARY");
        }).thenSucceed();
    }
    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void lvCoolerIndependentOutputCoversAndSameIdentityPaidReload(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var source=SOURCES.getFirst();
        Host[] h={horizontal(helper,player,at(helper,3,3,3),source,true,true)};
        var maximum=horizontal(helper,player,at(helper,8,3,3),source,true,true);
        var low=horizontal(helper,player,at(helper,12,3,3),source,true,true);
        var level=helper.getLevel();var issues=new ArrayList<String>();long[] paidAt={0};
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.NORTH,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        var rated=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1);
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(empty(h[0])&&empty(maximum)&&empty(low),"cover and rate fixtures not cold");
            // The real held handler must revalidate after physical facing changes and cover installation.
            var held=port(helper,h[0].pos(),Direction.NORTH);
            require(held!=null&&held.receive(rated,true).acceptedPackets()==1,"real valid lateral held handler");
            var oldState=h[0].cooler().getBlockState();
            level.setBlockAndUpdate(h[0].pos(),oldState.setValue(BlockStateProperties.FACING,Direction.NORTH));
            require(level.getBlockEntity(h[0].pos())==h[0].cooler()
                &&held.receive(rated,true).acceptedPackets()==0&&held.receive(rated,false).acceptedPackets()==0
                &&port(helper,h[0].pos(),Direction.NORTH)==null&&h[0].cooler().storageEnergy()==0,
                "stale held handler admitted newly axial input");
            level.setBlockAndUpdate(h[0].pos(),oldState);
            var host=h[0].cooler();
            host.attachments().install(host.attachmentSide(Direction.NORTH),shutter);
            require(held.receive(rated,true).acceptedPackets()==0&&held.receive(rated,false).acceptedPackets()==0
                &&host.storageEnergy()==0,"stale held handler ignored actual lateral cover");
            host.attachments().remove(host.attachmentSide(Direction.NORTH));
            host.attachments().install(host.attachmentSide(Direction.EAST),shutter);
            require(!host.emitsEnergyTo(StarterEnergyTypes.CRYO,Direction.EAST)
                &&host.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.WEST),"independent front shutter projection");
            pay(helper,h[0],32,Direction.NORTH,issues);
            pay(helper,maximum,64,Direction.NORTH,issues);
            // Observe the existing modern admission/waste path for a below-output-threshold offer;
            // no claim that the legacy subminimum packet first enters storage.
            long admitted=receive(helper,low,Direction.NORTH,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,8,1),false);
            require(admitted==1&&low.cooler().storageEnergy()==8,"modern below-threshold offer not admitted");
        }).thenIdle(2).thenExecute(()->{
            var host=h[0].cooler();
            require(units(h[0].front())==0&&heat(h[0].back())==8&&host.totalEmittedUnits()==8&&host.storageEnergy()==0,
                "front shutter actual independent paid HU output");
            require(units(maximum.front())==16&&heat(maximum.back())==16&&maximum.cooler().totalEmittedUnits()==32
                &&maximum.cooler().storageEnergy()==0,"default maximum actual double64 twin output");
            require(empty(low),"below-threshold actual paid EU should dissipate without output");
            System.out.println("B03_COOLER_COVER_FRONT actualPaidEU=32 actualCU=0 actualHU=8 counted=8 retained=0"
                +" maximumPaidEU=64 maximumCU=16 maximumHU=16 maximumCount=32 lowPaidEU=8 noOutput=true");
            host.attachments().remove(host.attachmentSide(Direction.EAST));
            host.attachments().install(host.attachmentSide(Direction.WEST),shutter);
            require(host.emitsEnergyTo(StarterEnergyTypes.CRYO,Direction.EAST)
                &&!host.emitsEnergyTo(StarterEnergyTypes.HEAT,Direction.WEST),"independent rear shutter projection");
            pay(helper,h[0],32,Direction.NORTH,issues);host.setMachineOn(false);
            require(receive(helper,h[0],Direction.NORTH,rated,true)==0&&receive(helper,h[0],Direction.NORTH,rated,false)==0
                &&host.storageEnergy()==32,"stopped actual/sim intake admitted energy");
            var saved=host.saveWithoutMetadata(level.registryAccess());var raw=saved.getCompound("gt6modern_energy_converter");
            require(raw.getLong("storage")==32&&raw.getLong("total_emitted")==8&&raw.getBoolean("stopped"),
                "actual paid pre-reconstruction storage/count/stop");
            var state=host.getBlockState();level.removeBlockEntity(h[0].pos());
            var restored=new EnergyConverterBlockEntity(h[0].pos(),state);
            restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
            var after=restored.saveWithoutMetadata(level.registryAccess());
            require(level.getBlockEntity(h[0].pos())==restored&&after.equals(saved)
                &&restored.attachments().attachment(restored.attachmentSide(Direction.WEST)).orElseThrow().equals(shutter),
                "same-identity paid snapshot and rear shutter changed");
            h[0]=new Host(source,h[0].pos(),restored,h[0].front(),h[0].back());paidAt[0]=level.getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var host=h[0].cooler();
            require(level.getGameTime()-paidAt[0]==1&&units(h[0].front())==8&&heat(h[0].back())==8
                &&host.totalEmittedUnits()==16&&host.storageEnergy()==0,"stopped paid restored natural CU with HU cover");
            System.out.println("B03_COOLER_COVER_RELOAD actualPaidEU=32 restoredStopped=true rearCover=true"
                +" cumulativeCU=8 HU=8 count=16 retained=0");
        }).thenIdle(2).thenExecute(()->{
            var host=h[0].cooler();
            require(units(h[0].front())==8&&heat(h[0].back())==8&&host.totalEmittedUnits()==16,
                "restored unpaid duplicate");
            host.attachments().remove(host.attachmentSide(Direction.WEST));host.setMachineOn(true);
            pay(helper,h[0],32,Direction.NORTH,issues);
        }).thenIdle(2).thenExecute(()->{
            var host=h[0].cooler();
            require(units(h[0].front())==16&&heat(h[0].back())==16&&host.totalEmittedUnits()==32&&host.storageEnergy()==0,
                "reopened paid twin output incorrect");
            System.out.println("B03_COOLER_COVER_REOPEN actualPaidEU=32 cumulativeCU=16 HU=16 count=32 retained=0");
        }).thenIdle(3).thenExecute(()->{
            require(units(h[0].front())==16&&heat(h[0].back())==16&&h[0].cooler().totalEmittedUnits()==32,
                "reopened unpaid repeat");
            finish(issues,"B03_COOLER_COVER_RELOAD_SUMMARY");
        }).thenSucceed();
    }

    private static void sample(List<String> issues,Host[] a,long elapsed,int tick){
        long expected=8L*tick,remaining=64-32L*tick;
        long twinCold=units(a[0].front()),twinHeat=heat(a[0].back()),blockedCold=units(a[1].front()),
            blockedHeat=heat(a[1].back()),verticalHeat=units(a[3].back());
        System.out.println("B03_COOLER_WASTE_SAMPLE elapsed="+elapsed+" twinCU="+twinCold+" twinHU="+twinHeat
            +" twinRetained="+a[0].cooler().storageEnergy()+" twinCounted="+a[0].cooler().totalEmittedUnits()
            +" blockedCU="+blockedCold+" blockedHU="+blockedHeat+" blockedRetained="+a[1].cooler().storageEnergy()
            +" blockedCounted="+a[1].cooler().totalEmittedUnits()+" absentRetained="+a[2].cooler().storageEnergy()
            +" absentCounted="+a[2].cooler().totalEmittedUnits()+" verticalDryerHU="+verticalHeat
            +" verticalRetained="+a[3].cooler().storageEnergy()+" verticalCounted="+a[3].cooler().totalEmittedUnits());
        observe(issues,elapsed==tick,"expected consecutive actual tick "+tick);
        for(int i=0;i<a.length;i++)observe(issues,a[i].cooler().storageEnergy()==remaining,"single debit "+i+" tick "+tick);
        observe(issues,twinCold==expected&&twinHeat==expected&&a[0].cooler().totalEmittedUnits()==2*expected,"twin "+tick);
        observe(issues,blockedCold==0&&blockedHeat==expected&&a[1].cooler().totalEmittedUnits()==expected,"blocked "+tick);
        observe(issues,a[2].cooler().totalEmittedUnits()==0,"absent "+tick);
        observe(issues,verticalHeat==expected&&a[3].cooler().totalEmittedUnits()==expected,"rotated HU count "+tick);
    }
    private static Host mode8(GameTestHelper helper,Host h){
        var level=helper.getLevel();var saved=h.cooler().saveWithoutMetadata(level.registryAccess());
        var raw=saved.getCompound("gt6modern_energy_converter");
        require(raw.getLong("storage")==0&&raw.getLong("total_emitted")==0,"mode fixture must be cold");
        raw.putInt("mode",8);
        var state=h.cooler().getBlockState();level.removeBlockEntity(h.pos());
        var placed=new EnergyConverterBlockEntity(h.pos(),state);placed.loadAdditional(saved,level.registryAccess());level.setBlockEntity(placed);
        require(level.getBlockEntity(h.pos())==placed&&placed.saveWithoutMetadata(level.registryAccess())
            .getCompound("gt6modern_energy_converter").getInt("mode")==8,"real same identity mode restore");
        return new Host(h.source(),h.pos(),placed,h.front(),h.back());
    }
    private static Host horizontal(GameTestHelper helper,ServerPlayer player,BlockPos p,Source s,boolean front,boolean back){
        return horizontal(helper,player,p,s,front,back,null);
    }
    private static Host horizontal(GameTestHelper helper,ServerPlayer player,BlockPos p,Source s,boolean front,boolean back,ItemStack acquired){
        MachineBlockEntity freezer=front?freezer(helper,player,p.east(),s):null;
        if(!front)helper.getLevel().setBlockAndUpdate(p.east(),Blocks.STONE.defaultBlockState());
        MachineBlockEntity boiler=back?boiler(helper,player,p.west()):null;
        place(helper,player,p,"energy_converter/"+s.id(),p.east(),Direction.WEST,90,acquired);
        return converter(helper,p,s,Direction.EAST,freezer,boiler);
    }
    private static Host converter(GameTestHelper helper,BlockPos p,Source s,Direction facing,MachineBlockEntity front,MachineBlockEntity back){
        require(helper.getLevel().getBlockEntity(p) instanceof EnergyConverterBlockEntity,"actual registered cooler "+s.id());
        var cooler=(EnergyConverterBlockEntity)helper.getLevel().getBlockEntity(p);
        require(cooler.getBlockState().getValue(BlockStateProperties.FACING)==facing&&cooler.inputRecommended()==s.input()
            &&((EnergyConverterBlock)cooler.getBlockState().getBlock()).entry().legacyId()==s.id(),
            "actual cooler direction/rate/identity "+s.id());
        return new Host(s,p,cooler,front,back);
    }
    private static MachineBlockEntity freezer(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s){
        var host=processing(h,p,pos,s.freezer());
        var r=host.basicProcessing();var buffer=r.energyBuffer();
        require(host.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.EAST
            &&r.config().acceptedEnergyType().equals(StarterEnergyTypes.CRYO)&&r.config().recommendedInputUnits()==s.input()
            &&buffer.minimumPacketSize()==1&&buffer.maximumPacketSize()==1&&buffer.capacity()==r.config().maximumInputUnits()*600
            &&port(h,pos,Direction.WEST)!=null,"actual freezer CU receiver source range/orientation "+s.freezer());
        return host;
    }
    private static MachineBlockEntity processing(GameTestHelper h,ServerPlayer p,BlockPos pos,int id){
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,p,pos,"basic_processing/"+id,pos.below(),Direction.UP,90);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual processing receiver "+id);
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        require(host.entry().legacyId()==id&&host.basicProcessing()!=null,"actual processing identity "+id);return host;
    }
    private static MachineBlockEntity boiler(GameTestHelper h,ServerPlayer p,BlockPos pos){
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,p,pos,"boiler_tank/1202",pos.below(),Direction.UP,90);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual boiler entity");
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        require(host.entry().legacyId()==1202&&host.survivalSteam()!=null&&host.survivalSteam().boiler!=null,"actual boiler identity");return host;
    }
    private static void place(GameTestHelper h,ServerPlayer p,BlockPos pos,String path,BlockPos support,Direction clicked,float yaw){
        place(h,p,pos,path,support,clicked,yaw,null);
    }
    private static void place(GameTestHelper h,ServerPlayer p,BlockPos pos,String path,BlockPos support,Direction clicked,float yaw,ItemStack acquired){
        var key=ResourceLocation.parse("gt6modern:machine/"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item instanceof BlockItem&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual supplied registered item "+key);
        var block=(BlockItem)item;var stack=acquired==null?new ItemStack(item):acquired;
        require(stack.is(item)&&stack.getCount()==1,"actual earned/supplied stack identity "+key);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        p.setPos(pos.getCenter().add(0,0,2));p.setYRot(yaw);p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var point=Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5);
        var hit=new BlockHitResult(point,clicked,support,false);
        require(block.place(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&p.getMainHandItem().isEmpty()&&h.getLevel().getBlockState(pos).is(block.getBlock()),"actual supplied item place/spend "+key);
        if(acquired!=null)require(acquired.isEmpty(),"actual earned item not spent "+key);
        System.out.println("B03_COOLER_PLACEMENT "+path+" earned="+(acquired!=null)+" before=1 remaining="+p.getMainHandItem().getCount());
    }
    private static void pay(GameTestHelper h,Host host,long size,Direction side,List<String> issues){
        long before=host.cooler().storageEnergy();long actual=receive(h,host,side,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,size,1),false);
        observe(issues,actual==1&&host.cooler().storageEnergy()==before+size,"actual EU payment "+host.source().id()+" size="+size);
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos p,Direction d){return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,d);}
    private static long receive(GameTestHelper h,Host host,Direction side,EnergyPacket packet,boolean simulate){
        var port=port(h,host.pos(),side);return port==null?0:port.receive(packet,simulate).acceptedPackets();
    }
    private static long units(MachineBlockEntity m){return m==null?0:m.basicProcessing().energyBuffer().storedUnits();}
    private static long heat(MachineBlockEntity m){return m==null?0:m.survivalSteam().boiler.snapshot().heat();}
    private static boolean empty(Host h){return h.cooler().storageEnergy()==0&&h.cooler().totalEmittedUnits()==0
        &&units(h.front())==0&&heat(h.back())==0;}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void observe(List<String> issues,boolean value,String issue){if(!value)issues.add(issue);}
    private static void finish(List<String> issues,String marker){
        System.out.println(marker+" issues="+issues+" result="+(issues.isEmpty()?"PASS":"RED"));require(issues.isEmpty(),marker+" "+issues);
    }
    private static void require(boolean value,String reason){if(!value)throw new GameTestAssertException(reason);}
}
