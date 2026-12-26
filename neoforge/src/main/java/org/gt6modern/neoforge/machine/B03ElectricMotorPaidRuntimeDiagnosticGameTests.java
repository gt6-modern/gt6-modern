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

/** Actual supplied Motor and sign-sensitive receiver paid diagnosis, not acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricMotorPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,int receiver,int lateral,long receiverRated,long input,long output) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity motor,MachineBlockEntity front,MachineBlockEntity wrong) {}
    private static final List<Source> SOURCES=List.of(new Source(10021,20181,20211,32,32,16),new Source(10022,20182,20212,128,128,64),
        new Source(10023,20183,20213,512,512,256),new Source(10024,20184,20214,2048,2048,1024),
        new Source(10025,20184,20214,2048,8192,4096));

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void electricMotorsFiveTiersPaySignedRuFromNonfront(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        verifyFiveMotorsPaySignedRotation(helper,player,List.of());
    }

    static void verifyAcquiredMotorsPaySignedRotation(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        require(acquired.size()==SOURCES.size(),"five actually earned Motor stacks");
        verifyFiveMotorsPaySignedRotation(helper,player,acquired);
    }

    private static void verifyFiveMotorsPaySignedRotation(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        var paid=new ArrayList<Host>();var lateralControls=new ArrayList<MachineBlockEntity>();var controls=new ArrayList<MachineBlockEntity>();
        var issues=new ArrayList<String>();long[] paidAt={0};
        for(int i=0;i<SOURCES.size();i++){
            var source=SOURCES.get(i);int z=2+3*i;
            controls.add(receiver(helper,player,at(helper,2,3,z),source));
            paid.add(host(helper,player,at(helper,6,3,z),source,true,true,acquired.isEmpty()?null:acquired.get(i)));
            lateralControls.add(lateralReceiver(helper,player,at(helper,12,3,z),source));
        }
        helper.startSequence().thenIdle(4).thenExecute(()->{
            for(int i=0;i<SOURCES.size();i++){
                var s=SOURCES.get(i);var control=controls.get(i);var port=port(helper,control.getBlockPos(),Direction.DOWN);
                var positive=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,s.output(),1);
                var negative=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,-s.output(),1);
                var alien=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input(),1);
                require(port!=null&&port.acceptsEnergyType(StarterEnergyTypes.KINETIC_ROTATION)&&units(control)==0&&sign(control)==0,
                    "real RU receiver initial source control "+s.receiver());
                require(port.receive(positive,true).acceptedPackets()==1&&port.receive(negative,true).acceptedPackets()==1
                    &&port.receive(alien,false).acceptedPackets()==0&&units(control)==0&&sign(control)==0,
                    "direct RU simulation or wrong family control "+s.receiver());
                require(port.receive(positive,false).acceptedPackets()==1&&units(control)==s.output()&&sign(control)==1,
                    "actual positive RU control "+s.receiver());
                require(port.receive(negative,false).acceptedPackets()==1&&units(control)==2*s.output()&&sign(control)==-1,
                    "actual negative RU control "+s.receiver());
                System.out.println("B03_MOTOR_DIRECT_CONTROL id="+s.id()+" receiver="+s.receiver()+" actualPlus="+s.output()
                    +" actualMinus="+(-s.output())+" retained="+units(control)+" lastSign="+sign(control));
                var sideControl=lateralControls.get(i);
                var sidePort=port(helper,sideControl.getBlockPos(),Direction.WEST);
                require(sidePort.receive(positive,true).acceptedPackets()==1&&sidePort.receive(negative,true).acceptedPackets()==1
                    &&units(sideControl)==0&&sign(sideControl)==0,"lateral simulation mutated buffer "+s.id());
                require(sidePort.receive(positive,false).acceptedPackets()==1&&units(sideControl)==s.output()&&sign(sideControl)==1,
                    "actual lateral positive RU control "+s.id());
                require(sidePort.receive(negative,false).acceptedPackets()==1&&units(sideControl)==2*s.output()&&sign(sideControl)==-1,
                    "actual lateral negative RU control "+s.id());
                System.out.println("B03_MOTOR_LATERAL_CONTROL id="+s.id()+" receiver="+s.lateral()+" retained="+units(sideControl)+" sign="+sign(sideControl));
                var h=paid.get(i);
                observe(issues,cold(h),"unpaid cold fixture "+s.id());
                var wrongPort=port(helper,h.wrong().getBlockPos(),Direction.WEST);
                require(wrongPort!=null&&wrongPort.receive(positive,true).acceptedPackets()==1
                    &&wrongPort.receive(negative,true).acceptedPackets()==1&&units(h.wrong())==0,
                    "real physically receptive lateral RU control "+s.id());
                var rated=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input(),1);
                long initial=h.motor().storageEnergy();
                observe(issues,receive(helper,h,Direction.DOWN,positive,true)==0&&receive(helper,h,Direction.DOWN,positive,false)==0&&h.motor().storageEnergy()==initial,
                    "wrong RU input family "+s.id());
                for(var side:Direction.values()){
                    observe(issues,h.motor().emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION,side)==(side==Direction.UP),
                        "RU emission face "+s.id()+" "+side);
                    long retained=h.motor().storageEnergy();
                    long simulated=receive(helper,h,side,rated,true);
                    long afterSim=h.motor().storageEnergy();
                    System.out.println("B03_MOTOR_INPUT_FACE id="+s.id()+" side="+side+" sim="+simulated
                        +" before="+retained+" afterSim="+afterSim);
                    observe(issues,simulated==(side==Direction.UP?0:1)&&afterSim==retained,
                        "nonfront EU simulation face "+s.id()+" "+side);
                }
                observe(issues,receive(helper,h,Direction.UP,rated,false)==0&&h.motor().storageEnergy()==0,
                    "front actual EU rejection "+s.id());
                pay(helper,h,Direction.DOWN,s.input(),1,issues);
            }
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            for(var h:paid){var s=h.source();
                System.out.println("B03_MOTOR_RATED id="+s.id()+" elapsed="+elapsed+" paidEU="+s.input()
                    +" frontRU="+units(h.front())+" sign="+sign(h.front())+" wrongRU="+units(h.wrong())
                    +" retainedEU="+h.motor().storageEnergy()+" countedRU="+h.motor().totalEmittedUnits());
                observe(issues,elapsed==1&&units(h.front())==s.output()&&sign(h.front())==1&&units(h.wrong())==0
                    &&h.motor().storageEnergy()==0&&h.motor().totalEmittedUnits()==s.output(),"rated positive conversion "+s.id());
                pay(helper,h,Direction.WEST,-s.input(),1,issues);
            }
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            for(var h:paid){var s=h.source();
                System.out.println("B03_MOTOR_RATED id="+s.id()+" elapsed="+elapsed+" paidEU="+(-s.input())
                    +" cumulativeFrontRU="+units(h.front())+" sign="+sign(h.front())+" wrongRU="+units(h.wrong())
                    +" retainedEU="+h.motor().storageEnergy()+" countedRU="+h.motor().totalEmittedUnits());
                observe(issues,elapsed==1&&units(h.front())==2*s.output()&&sign(h.front())==-1&&units(h.wrong())==0
                    &&h.motor().storageEnergy()==0&&h.motor().totalEmittedUnits()==2*s.output(),"rated negative conversion "+s.id());
            }
        }).thenIdle(3).thenExecute(()->{
            for(var h:paid)observe(issues,units(h.front())==2*h.source().output()&&units(h.wrong())==0
                &&h.motor().storageEnergy()==0&&h.motor().totalEmittedUnits()==2*h.source().output(),"unpaid repeat "+h.source().id());
            finish(issues,"B03_MOTOR_FIVE_TIER_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void lvElectricMotorModeAndSimulatedSignDoNotChangePaidOutput(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var s=SOURCES.getFirst();
        Host[] paid={host(helper,player,at(helper,3,3,4),s,true,true)};
        Host[] absent={host(helper,player,at(helper,9,3,4),s,false,false)};
        var issues=new ArrayList<String>();long[] paidAt={0};
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(cold(paid[0])&&cold(absent[0]),"cold source mode fixture");
            paid[0]=mode8(helper,paid[0]);absent[0]=mode8(helper,absent[0]);
            pay(helper,paid[0],Direction.WEST,-32,2,issues);pay(helper,absent[0],Direction.WEST,-32,2,issues);
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            sample(issues,paid[0],absent[0],helper.getLevel().getGameTime()-paidAt[0],1);
            var sim=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1);
            long previous=paid[0].motor().storageEnergy();long accepted=receive(helper,paid[0],Direction.DOWN,sim,true);
            observe(issues,accepted==1&&previous==32&&paid[0].motor().storageEnergy()==32
                &&units(paid[0].front())==16,"positive simulation mutated paid buffer");
            System.out.println("B03_MOTOR_MODE8_SIM accepted="+accepted+" retained="+paid[0].motor().storageEnergy()
                +" frontRU="+units(paid[0].front())+" currentSign="+sign(paid[0].front()));
        }).thenIdle(1).thenExecute(()->{
            sample(issues,paid[0],absent[0],helper.getLevel().getGameTime()-paidAt[0],2);
            pay(helper,paid[0],Direction.WEST,32,1,issues);
        }).thenIdle(1).thenExecute(()->{
            var h=paid[0];long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            System.out.println("B03_MOTOR_MODE8_RESET elapsed="+elapsed+" actualPaidEU=32 frontRU="+units(h.front())
                +" sign="+sign(h.front())+" countedRU="+h.motor().totalEmittedUnits()+" retainedEU="+h.motor().storageEnergy());
            observe(issues,elapsed==3&&units(h.front())==48&&sign(h.front())==1&&h.motor().totalEmittedUnits()==48
                &&h.motor().storageEnergy()==0&&units(h.wrong())==0,"real positive sign reset");
        }).thenIdle(3).thenExecute(()->{
            var h=paid[0];observe(issues,units(h.front())==48&&h.motor().totalEmittedUnits()==48
                &&h.motor().storageEnergy()==0&&units(h.wrong())==0&&absent[0].motor().storageEnergy()==0
                &&absent[0].motor().totalEmittedUnits()==0,"no unpaid repeat or absent phantom");
            finish(issues,"B03_MOTOR_LV_MODE_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void lvElectricMotorNonfrontCoverStopAndTransientPaidSignReload(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var s=SOURCES.getFirst();
        Host[] h={host(helper,player,at(helper,3,3,4),s,true,true)};
        var issues=new ArrayList<String>();long[] paidAt={0};var level=helper.getLevel();
        var positive=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,32,1);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.WEST,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(cold(h[0]),"fresh Motor paid sign fixture");
            h[0]=mode8(helper,h[0]);
            pay(helper,h[0],Direction.WEST,-32,2,issues);
            // Intentional accepted-only modern boundary: rejected actual EU does not change the paid sign.
            require(receive(helper,h[0],Direction.WEST,positive,false)==0&&h[0].motor().storageEnergy()==64,
                "full buffer accepted new positive EU");
            paidAt[0]=level.getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var motor=h[0].motor();
            require(level.getGameTime()-paidAt[0]==1&&units(h[0].front())==16&&sign(h[0].front())==-1
                &&motor.storageEnergy()==32&&motor.totalEmittedUnits()==16,"rejected positive changed actual negative RU");
            require(receive(helper,h[0],Direction.NORTH,positive,true)==1&&motor.storageEnergy()==32,
                "positive nonfront simulation mutated storage");
        }).thenIdle(1).thenExecute(()->{
            var motor=h[0].motor();
            require(level.getGameTime()-paidAt[0]==2&&units(h[0].front())==32&&sign(h[0].front())==-1
                &&motor.storageEnergy()==0&&motor.totalEmittedUnits()==32,"simulated positive changed paid negative sign");
            var held=port(helper,h[0].pos(),Direction.WEST);
            require(held!=null&&held.receive(positive,true).acceptedPackets()==1,"real lateral handle");
            var old=motor.getBlockState();
            level.setBlockAndUpdate(h[0].pos(),old.setValue(BlockStateProperties.FACING,Direction.WEST));
            require(level.getBlockEntity(h[0].pos())==motor
                &&receive(helper,h[0],Direction.WEST,positive,true)==0&&receive(helper,h[0],Direction.WEST,positive,false)==0
                &&held.receive(positive,true).acceptedPackets()==0&&held.receive(positive,false).acceptedPackets()==0
                &&motor.storageEnergy()==0,"stale held lateral admitted after it became actual front");
            level.setBlockAndUpdate(h[0].pos(),old);
            motor.attachments().install(motor.attachmentSide(Direction.WEST),shutter);
            require(port(helper,h[0].pos(),Direction.WEST)==null&&held.receive(positive,true).acceptedPackets()==0
                &&held.receive(positive,false).acceptedPackets()==0&&motor.storageEnergy()==0,"closed actual lateral shutter admitted old handle");
            motor.attachments().remove(motor.attachmentSide(Direction.WEST));
            pay(helper,h[0],Direction.WEST,-32,1,issues);motor.setMachineOn(false);
            require(receive(helper,h[0],Direction.WEST,positive,true)==0&&receive(helper,h[0],Direction.WEST,positive,false)==0
                &&motor.storageEnergy()==32,"stopped Motor admitted input");
            motor.attachments().install(motor.attachmentSide(Direction.WEST),shutter);
            var saved=motor.saveWithoutMetadata(level.registryAccess());var raw=saved.getCompound("gt6modern_energy_converter");
            require(raw.getLong("storage")==32&&raw.getLong("total_emitted")==32&&raw.getBoolean("stopped")
                &&raw.getInt("mode")==8&&raw.getAllKeys().size()==8
                &&raw.contains("motor_reversed",net.minecraft.nbt.Tag.TAG_BYTE)&&!raw.getBoolean("motor_reversed"),"paid Motor persisted unexpected state");
            var state=motor.getBlockState();level.removeBlockEntity(h[0].pos());
            var restored=new EnergyConverterBlockEntity(h[0].pos(),state);
            restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
            require(level.getBlockEntity(h[0].pos())==restored&&restored.saveWithoutMetadata(level.registryAccess()).equals(saved)
                &&restored.attachments().attachment(restored.attachmentSide(Direction.WEST)).orElseThrow().equals(shutter),
                "same-id paid Motor/cover state did not restore");
            h[0]=new Host(s,h[0].pos(),restored,h[0].front(),h[0].wrong());
            require(receive(helper,h[0],Direction.WEST,positive,true)==0&&receive(helper,h[0],Direction.WEST,positive,false)==0
                &&restored.storageEnergy()==32,"restored stopped lateral cover admitted new energy");
            System.out.println("B03_MOTOR_REJECTED_SIGN actualPaidEU=-64 fullPositiveRejected0=true simPositiveNoMutation=true"
                +" cumulativeRU=32 sign=-1 realHeldFrontRotationAndLateralCoverRejected=true");
            paidAt[0]=level.getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var motor=h[0].motor();
            require(level.getGameTime()-paidAt[0]==1&&units(h[0].front())==48&&sign(h[0].front())==1
                &&motor.storageEnergy()==0&&motor.totalEmittedUnits()==48,"source transient Motor sign did not reset on paid reconstruction");
            System.out.println("B03_MOTOR_TRANSIENT_RELOAD actualStoredNegativeEU=32 stopped=true restoredOutputRU=16"
                +" restoredSign=1 cumulativeRU=48 retained=0");
            motor.attachments().remove(motor.attachmentSide(Direction.WEST));motor.setMachineOn(true);
            pay(helper,h[0],Direction.WEST,-32,1,issues);
        }).thenIdle(1).thenExecute(()->{
            var motor=h[0].motor();
            require(units(h[0].front())==64&&sign(h[0].front())==-1&&motor.storageEnergy()==0
                &&motor.totalEmittedUnits()==64,"actual resumed negative Motor output");
            pay(helper,h[0],Direction.DOWN,32,1,issues);
        }).thenIdle(1).thenExecute(()->{
            var motor=h[0].motor();
            require(units(h[0].front())==80&&sign(h[0].front())==1&&motor.storageEnergy()==0
                &&motor.totalEmittedUnits()==80&&units(h[0].wrong())==0,"actual positive Motor output did not replace negative");
            System.out.println("B03_MOTOR_TRANSIENT_RESUME realNegativeThenPositive=true cumulativeRU=80 retained=0");
        }).thenIdle(3).thenExecute(()->{
            require(units(h[0].front())==80&&units(h[0].wrong())==0&&h[0].motor().totalEmittedUnits()==80,
                "no duplicate paid Motor sign output");
            finish(issues,"B03_MOTOR_REJECTED_COVER_RELOAD_SUMMARY");
        }).thenSucceed();
    }

    private static void sample(List<String> issues,Host h,Host absent,long elapsed,int tick){
        long expected=16L*tick,retained=64-32L*tick;
        System.out.println("B03_MOTOR_MODE8 elapsed="+elapsed+" paidEU=-64 frontRU="+units(h.front())+" sign="+sign(h.front())
            +" retainedEU="+h.motor().storageEnergy()+" countedRU="+h.motor().totalEmittedUnits()
            +" absentRetained="+absent.motor().storageEnergy()+" absentCounted="+absent.motor().totalEmittedUnits());
        observe(issues,elapsed==tick&&units(h.front())==expected&&sign(h.front())==-1&&units(h.wrong())==0
            &&h.motor().totalEmittedUnits()==expected&&h.motor().storageEnergy()==retained,"signed natural mode tick "+tick);
        observe(issues,absent.motor().storageEnergy()==retained&&absent.motor().totalEmittedUnits()==0,"no receiver single waste "+tick);
    }
    private static Host mode8(GameTestHelper helper,Host h){
        var level=helper.getLevel();var saved=h.motor().saveWithoutMetadata(level.registryAccess());
        var raw=saved.getCompound("gt6modern_energy_converter");
        require(raw.getLong("storage")==0&&raw.getLong("total_emitted")==0,"cold mode-only fixture");
        raw.putInt("mode",8);
        var state=h.motor().getBlockState();level.removeBlockEntity(h.pos());
        var restored=new EnergyConverterBlockEntity(h.pos(),state);restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
        require(level.getBlockEntity(h.pos())==restored&&restored.saveWithoutMetadata(level.registryAccess())
            .getCompound("gt6modern_energy_converter").getInt("mode")==8,"actual mode restore");
        return new Host(h.source(),h.pos(),restored,h.front(),h.wrong());
    }
    private static Host host(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s,boolean front,boolean wrong){
        return host(h,p,pos,s,front,wrong,null);
    }
    private static Host host(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s,boolean front,boolean wrong,ItemStack acquired){
        MachineBlockEntity sink=front?receiver(h,p,pos.above(),s):null;
        if(!front)h.getLevel().setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        MachineBlockEntity other=wrong?lateralReceiver(h,p,pos.east(),s):null;
        place(h,p,pos,"energy_converter/"+s.id(),pos.above(),Direction.DOWN,0,acquired);
        require(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual registered Motor "+s.id());
        var motor=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        require(motor.getBlockState().getValue(BlockStateProperties.FACING)==Direction.UP&&motor.inputRecommended()==s.input(),
            "actual Motor placement/rate "+s.id());
        return new Host(s,pos,motor,sink,other);
    }
    private static MachineBlockEntity receiver(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s){
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,p,pos,"basic_processing/"+s.receiver(),pos.below(),Direction.UP);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual Mixer receiver "+s.receiver());
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        require(host.entry().legacyId()==s.receiver()&&host.basicProcessing()!=null,"actual Mixer identity "+s.receiver());
        var config=host.basicProcessing().config();var buffer=host.basicProcessing().energyBuffer();
        require(config.acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_ROTATION)&&config.recommendedInputUnits()==s.receiverRated()
            &&buffer.minimumPacketSize()==s.receiverRated()/2&&buffer.maximumPacketSize()==2*s.receiverRated()
            &&s.output()>=buffer.minimumPacketSize()&&s.output()<=buffer.maximumPacketSize()
            &&port(h,pos,Direction.DOWN)!=null,"real Mixer signed RU port/rate "+s.receiver());
        return host;
    }
    private static MachineBlockEntity lateralReceiver(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s){
        // A source Loom accepts RU on its two horizontal sides.
        int id=s.lateral();
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,p,pos,"basic_processing/"+id,pos.below(),Direction.UP,0);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual lateral Loom "+id);
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        var buffer=host.basicProcessing().energyBuffer();
        require(host.entry().legacyId()==id&&host.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.NORTH
            &&host.basicProcessing().config().acceptedEnergyType().equals(StarterEnergyTypes.KINETIC_ROTATION)
            &&host.basicProcessing().config().recommendedInputUnits()==s.receiverRated()
            &&buffer.minimumPacketSize()==s.receiverRated()/2&&buffer.maximumPacketSize()==2*s.receiverRated()
            &&s.output()>=buffer.minimumPacketSize()&&s.output()<=buffer.maximumPacketSize()
            &&port(h,pos,Direction.WEST)!=null,"actual lateral RU recipient "+id);
        return host;
    }
    private static void place(GameTestHelper h,ServerPlayer p,BlockPos pos,String path,BlockPos support,Direction clicked){
        place(h,p,pos,path,support,clicked,0);
    }
    private static void place(GameTestHelper h,ServerPlayer p,BlockPos pos,String path,BlockPos support,Direction clicked,float yaw){
        place(h,p,pos,path,support,clicked,yaw,null);
    }
    private static void place(GameTestHelper h,ServerPlayer p,BlockPos pos,String path,BlockPos support,Direction clicked,float yaw,ItemStack acquired){
        var key=ResourceLocation.parse("gt6modern:machine/"+path);var item=BuiltInRegistries.ITEM.get(key);
        require(item instanceof BlockItem&&BuiltInRegistries.ITEM.getKey(item).equals(key),"actual supplied registered item "+key);
        var block=(BlockItem)item;var stack=acquired==null?new ItemStack(item):acquired;
        require(stack.is(item)&&stack.getCount()==1,"exact supplied/acquired registered stack "+key);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        p.setPos(pos.getCenter().add(0,0,2));p.setYRot(yaw);p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var point=Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5);
        var hit=new BlockHitResult(point,clicked,support,false);
        require(block.place(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&p.getMainHandItem().isEmpty()&&stack.isEmpty()&&h.getLevel().getBlockState(pos).is(block.getBlock()),"actual supplied/acquired survival placement "+key);
        System.out.println("B03_MOTOR_PLACEMENT path="+path+" source="+(acquired==null?"SUPPLIED":"ACQUIRED")+" before=1 remaining="+p.getMainHandItem().getCount());
    }
    private static void pay(GameTestHelper h,Host host,Direction side,long signed,long count,List<String> issues){
        long before=host.motor().storageEnergy();
        long actual=receive(h,host,side,new EnergyPacket(StarterEnergyTypes.ELECTRICITY,signed,count),false);
        System.out.println("B03_MOTOR_PAYMENT id="+host.source().id()+" side="+side+" size="+signed
            +" count="+count+" accepted="+actual+" before="+before+" retained="+host.motor().storageEnergy());
        observe(issues,actual==count&&host.motor().storageEnergy()==before+Math.abs(signed)*count,
            "actual nonfront EU payment "+host.source().id()+" size="+signed);
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos p,Direction d){return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,d);}
    private static long receive(GameTestHelper h,Host host,Direction side,EnergyPacket packet,boolean simulate){
        var p=port(h,host.pos(),side);return p==null?0:p.receive(packet,simulate).acceptedPackets();
    }
    private static long units(MachineBlockEntity m){return m==null?0:m.basicProcessing().energyBuffer().storedUnits();}
    private static int sign(MachineBlockEntity m){return m==null?0:m.basicProcessing().energyBuffer().lastSign();}
    private static boolean cold(Host h){return h.motor().storageEnergy()==0&&h.motor().totalEmittedUnits()==0&&units(h.front())==0&&units(h.wrong())==0;}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void observe(List<String> issues,boolean value,String issue){if(!value)issues.add(issue);}
    private static void finish(List<String> issues,String marker){
        System.out.println(marker+" issues="+issues+" result="+(issues.isEmpty()?"PASS":"RED"));require(issues.isEmpty(),marker+" "+issues);
    }
    private static void require(boolean value,String reason){if(!value)throw new GameTestAssertException(reason);}
}
