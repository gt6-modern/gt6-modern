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

/** Actual supplied Dynamo and sign-sensitive receiver paid diagnosis, not acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricDynamoPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private record Source(int id,int receiver,long input,long output) {}
    private record Host(Source source,BlockPos pos,EnergyConverterBlockEntity dynamo,MachineBlockEntity front,MachineBlockEntity wrong) {}
    private static final List<Source> SOURCES=List.of(new Source(10111,20351,32,22),new Source(10112,20352,128,88),
        new Source(10113,20353,512,352),new Source(10114,20354,2048,1408),new Source(10115,20355,8192,5632));

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void electricDynamosFiveTiersPaySignedEuAndRearOnly(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);
        verifyFiveDynamosPaySignedEu(helper,player,List.of());
    }

    static void verifyAcquiredDynamosPaySignedEu(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        require(acquired.size()==SOURCES.size(),"five actually earned Dynamo stacks");
        verifyFiveDynamosPaySignedEu(helper,player,acquired);
    }

    private static void verifyFiveDynamosPaySignedEu(GameTestHelper helper,ServerPlayer player,List<ItemStack> acquired) {
        var paid=new ArrayList<Host>();var wrong=new ArrayList<Host>();var controls=new ArrayList<MachineBlockEntity>();
        var issues=new ArrayList<String>();long[] paidAt={0};
        for(int i=0;i<SOURCES.size();i++){
            var source=SOURCES.get(i);int z=2+3*i;
            controls.add(receiver(helper,player,at(helper,2,3,z),source));
            paid.add(host(helper,player,at(helper,6,3,z),source,true,true,acquired.isEmpty()?null:acquired.get(i)));
            wrong.add(host(helper,player,at(helper,12,3,z),source,false,false));
        }
        helper.startSequence().thenIdle(4).thenExecute(()->{
            for(int i=0;i<SOURCES.size();i++){
                var s=SOURCES.get(i);var control=controls.get(i);var port=port(helper,control.getBlockPos(),Direction.DOWN);
                var positive=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.output(),1);
                var negative=new EnergyPacket(StarterEnergyTypes.ELECTRICITY,-s.output(),1);
                var alien=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,s.input(),1);
                require(port!=null&&port.acceptsEnergyType(StarterEnergyTypes.ELECTRICITY)&&units(control)==0&&sign(control)==0,
                    "real EU receiver initial source control "+s.receiver());
                require(port.receive(positive,true).acceptedPackets()==1&&port.receive(negative,true).acceptedPackets()==1
                    &&port.receive(alien,false).acceptedPackets()==0&&units(control)==0&&sign(control)==0,
                    "direct EU simulation or wrong family control "+s.receiver());
                require(port.receive(positive,false).acceptedPackets()==1&&units(control)==s.output()&&sign(control)==1,
                    "actual positive EU control "+s.receiver());
                require(port.receive(negative,false).acceptedPackets()==1&&units(control)==2*s.output()&&sign(control)==-1,
                    "actual negative EU control "+s.receiver());
                System.out.println("B03_DYNAMO_DIRECT_CONTROL id="+s.id()+" receiver="+s.receiver()+" actualPlus="+s.output()
                    +" actualMinus="+(-s.output())+" retained="+units(control)+" lastSign="+sign(control));
                var h=paid.get(i);var w=wrong.get(i);
                observe(issues,cold(h)&&cold(w),"unpaid cold fixture "+s.id());
                var wrongPort=port(helper,h.wrong().getBlockPos(),Direction.WEST);
                require(wrongPort!=null&&wrongPort.receive(positive,true).acceptedPackets()==1
                    &&wrongPort.receive(negative,true).acceptedPackets()==1&&units(h.wrong())==0,
                    "real physically receptive lateral EU control "+s.id());
                long initial=w.dynamo().storageEnergy();
                observe(issues,receive(helper,w,Direction.DOWN,positive,false)==0&&w.dynamo().storageEnergy()==initial,
                    "wrong EU input family "+s.id());
                for(var side:Direction.values()){
                    observe(issues,h.dynamo().emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side)==(side==Direction.UP),
                        "EU emission face "+s.id()+" "+side);
                    if(side==Direction.DOWN)continue;
                    // Four lateral half-rated probes together fit within the independent clean buffer.
                    var wrongPacket=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,s.input()/2,1);
                    long retained=w.dynamo().storageEnergy();long simulated=receive(helper,w,side,wrongPacket,true);
                    long afterSim=w.dynamo().storageEnergy();long actual=receive(helper,w,side,wrongPacket,false);
                    System.out.println("B03_DYNAMO_WRONG_SIDE id="+s.id()+" side="+side+" sim="+simulated+" actual="+actual
                        +" before="+retained+" afterSim="+afterSim+" retained="+w.dynamo().storageEnergy());
                    observe(issues,simulated==0&&actual==0&&afterSim==retained&&w.dynamo().storageEnergy()==retained,
                        "wrong input face "+s.id()+" "+side);
                }
                var rated=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,s.input(),1);
                observe(issues,receive(helper,h,Direction.DOWN,rated,true)==1&&h.dynamo().storageEnergy()==0,"rear simulation "+s.id());
                pay(helper,h,s.input(),issues);
            }
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            for(var h:paid){var s=h.source();
                System.out.println("B03_DYNAMO_RATED id="+s.id()+" elapsed="+elapsed+" paidRU="+s.input()
                    +" frontEU="+units(h.front())+" sign="+sign(h.front())+" wrongEU="+units(h.wrong())
                    +" retainedRU="+h.dynamo().storageEnergy()+" countedEU="+h.dynamo().totalEmittedUnits());
                observe(issues,elapsed==1&&units(h.front())==s.output()&&sign(h.front())==1&&units(h.wrong())==0
                    &&h.dynamo().storageEnergy()==0&&h.dynamo().totalEmittedUnits()==s.output(),"rated positive conversion "+s.id());
                pay(helper,h,-s.input(),issues);
            }
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            for(var h:paid){var s=h.source();
                System.out.println("B03_DYNAMO_RATED id="+s.id()+" elapsed="+elapsed+" paidRU="+(-s.input())
                    +" cumulativeFrontEU="+units(h.front())+" sign="+sign(h.front())+" wrongEU="+units(h.wrong())
                    +" retainedRU="+h.dynamo().storageEnergy()+" countedEU="+h.dynamo().totalEmittedUnits());
                observe(issues,elapsed==1&&units(h.front())==2*s.output()&&sign(h.front())==-1&&units(h.wrong())==0
                    &&h.dynamo().storageEnergy()==0&&h.dynamo().totalEmittedUnits()==2*s.output(),"rated negative conversion "+s.id());
            }
        }).thenIdle(3).thenExecute(()->{
            for(var h:paid)observe(issues,units(h.front())==2*h.source().output()&&units(h.wrong())==0
                &&h.dynamo().storageEnergy()==0&&h.dynamo().totalEmittedUnits()==2*h.source().output(),"unpaid repeat "+h.source().id());
            finish(issues,"B03_DYNAMO_FIVE_TIER_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=120)
    public void lvElectricDynamoModeAndSimulatedSignDoNotChangePaidOutput(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var s=SOURCES.getFirst();
        Host[] paid={host(helper,player,at(helper,3,3,4),s,true,true)};
        Host[] absent={host(helper,player,at(helper,9,3,4),s,false,false)};
        var issues=new ArrayList<String>();long[] paidAt={0};
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(cold(paid[0])&&cold(absent[0]),"cold source mode fixture");
            paid[0]=mode8(helper,paid[0]);absent[0]=mode8(helper,absent[0]);
            pay(helper,paid[0],-64,issues);pay(helper,absent[0],-64,issues);
            paidAt[0]=helper.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            sample(issues,paid[0],absent[0],helper.getLevel().getGameTime()-paidAt[0],1);
            var sim=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,32,1);
            long previous=paid[0].dynamo().storageEnergy();long accepted=receive(helper,paid[0],Direction.DOWN,sim,true);
            observe(issues,accepted==1&&previous==32&&paid[0].dynamo().storageEnergy()==32
                &&units(paid[0].front())==22,"positive simulation mutated paid buffer");
            System.out.println("B03_DYNAMO_MODE8_SIM accepted="+accepted+" retained="+paid[0].dynamo().storageEnergy()
                +" frontEU="+units(paid[0].front())+" currentSign="+sign(paid[0].front()));
        }).thenIdle(1).thenExecute(()->{
            sample(issues,paid[0],absent[0],helper.getLevel().getGameTime()-paidAt[0],2);
            pay(helper,paid[0],32,issues);
        }).thenIdle(1).thenExecute(()->{
            var h=paid[0];long elapsed=helper.getLevel().getGameTime()-paidAt[0];
            System.out.println("B03_DYNAMO_MODE8_RESET elapsed="+elapsed+" actualPaidRU=32 frontEU="+units(h.front())
                +" sign="+sign(h.front())+" countedEU="+h.dynamo().totalEmittedUnits()+" retainedRU="+h.dynamo().storageEnergy());
            observe(issues,elapsed==3&&units(h.front())==66&&sign(h.front())==1&&h.dynamo().totalEmittedUnits()==66
                &&h.dynamo().storageEnergy()==0&&units(h.wrong())==0,"real positive sign reset");
        }).thenIdle(3).thenExecute(()->{
            var h=paid[0];observe(issues,units(h.front())==66&&h.dynamo().totalEmittedUnits()==66
                &&h.dynamo().storageEnergy()==0&&units(h.wrong())==0&&absent[0].dynamo().storageEnergy()==0
                &&absent[0].dynamo().totalEmittedUnits()==0,"no unpaid repeat or absent phantom");
            finish(issues,"B03_DYNAMO_LV_MODE_SUMMARY");
        }).thenSucceed();
    }

    @GameTest(template=TEMPLATE,timeoutTicks=160)
    public void lvElectricDynamoRearCoverStopAndTransientPaidSignReload(GameTestHelper helper) {
        var player=B03SolidMetalBurningBoxAcquisitionGameTests.player(helper);var s=SOURCES.getFirst();
        Host[] h={host(helper,player,at(helper,3,3,4),s,true,true)};
        var issues=new ArrayList<String>();long[] paidAt={0};var level=helper.getLevel();
        var positive=new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,32,1);
        var shutter=Gt6Attachments.SHUTTER.interact(AttachmentSide.DOWN,Gt6Attachments.SHUTTER.defaultAttachment(),
            AttachmentInteraction.use(0,0,false)).attachment();
        helper.startSequence().thenIdle(4).thenExecute(()->{
            require(cold(h[0]),"fresh paid sign fixture");
            h[0]=mode8(helper,h[0]);
            pay(helper,h[0],-64,issues);
            // Deliberate modern boundary: a real full-buffer rejection is not a source sign payment.
            require(receive(helper,h[0],Direction.DOWN,positive,false)==0&&h[0].dynamo().storageEnergy()==64,
                "full buffer accepted new positive RU");
            paidAt[0]=level.getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var dyn=h[0].dynamo();
            require(level.getGameTime()-paidAt[0]==1&&units(h[0].front())==22&&sign(h[0].front())==-1
                &&dyn.storageEnergy()==32&&dyn.totalEmittedUnits()==22,"rejected positive changed actual negative output");
            require(receive(helper,h[0],Direction.DOWN,positive,true)==1&&dyn.storageEnergy()==32,"positive simulation mutated storage");
        }).thenIdle(1).thenExecute(()->{
            var dyn=h[0].dynamo();
            require(level.getGameTime()-paidAt[0]==2&&units(h[0].front())==44&&sign(h[0].front())==-1
                &&dyn.storageEnergy()==0&&dyn.totalEmittedUnits()==44,"simulated positive changed stored negative sign");
            var held=port(helper,h[0].pos(),Direction.DOWN);
            require(held!=null&&held.receive(positive,true).acceptedPackets()==1,"real rear handle");
            var old=dyn.getBlockState();
            level.setBlockAndUpdate(h[0].pos(),old.setValue(BlockStateProperties.FACING,Direction.NORTH));
            require(level.getBlockEntity(h[0].pos())==dyn&&port(helper,h[0].pos(),Direction.DOWN)==null
                &&held.receive(positive,true).acceptedPackets()==0&&held.receive(positive,false).acceptedPackets()==0
                &&dyn.storageEnergy()==0,"stale held rear admitted after actual rotation");
            level.setBlockAndUpdate(h[0].pos(),old);
            dyn.attachments().install(dyn.attachmentSide(Direction.DOWN),shutter);
            require(port(helper,h[0].pos(),Direction.DOWN)==null&&held.receive(positive,true).acceptedPackets()==0
                &&held.receive(positive,false).acceptedPackets()==0&&dyn.storageEnergy()==0,"closed real rear shutter admitted old handle");
            dyn.attachments().remove(dyn.attachmentSide(Direction.DOWN));
            pay(helper,h[0],-32,issues);dyn.setMachineOn(false);
            require(receive(helper,h[0],Direction.DOWN,positive,true)==0&&receive(helper,h[0],Direction.DOWN,positive,false)==0
                &&dyn.storageEnergy()==32,"stopped source accepted new input");
            dyn.attachments().install(dyn.attachmentSide(Direction.DOWN),shutter);
            var saved=dyn.saveWithoutMetadata(level.registryAccess());var raw=saved.getCompound("gt6modern_energy_converter");
            require(raw.getLong("storage")==32&&raw.getLong("total_emitted")==44&&raw.getBoolean("stopped")&&raw.getInt("mode")==8
                &&!raw.contains("dynamo_negative_input"),"paid source persisted unexpectedly changed state");
            var state=dyn.getBlockState();level.removeBlockEntity(h[0].pos());
            var restored=new EnergyConverterBlockEntity(h[0].pos(),state);
            restored.loadAdditional(saved,level.registryAccess());level.setBlockEntity(restored);
            require(level.getBlockEntity(h[0].pos())==restored&&restored.saveWithoutMetadata(level.registryAccess()).equals(saved)
                &&restored.attachments().attachment(restored.attachmentSide(Direction.DOWN)).orElseThrow().equals(shutter),
                "same-id paid source/cover state did not restore");
            h[0]=new Host(s,h[0].pos(),restored,h[0].front(),h[0].wrong());
            require(receive(helper,h[0],Direction.DOWN,positive,true)==0&&receive(helper,h[0],Direction.DOWN,positive,false)==0
                &&restored.storageEnergy()==32,"restored stopped rear cover admitted new energy");
            System.out.println("B03_DYNAMO_REJECTED_SIGN actualPaidRU=-64 fullPositiveRejected0=true simPositiveNoMutation=true"
                +" cumulativeEU=44 sign=-1 realHeldRotationAndRearCoverRejected=true");
            paidAt[0]=level.getGameTime();
        }).thenIdle(1).thenExecute(()->{
            var dyn=h[0].dynamo();
            require(level.getGameTime()-paidAt[0]==1&&units(h[0].front())==66&&sign(h[0].front())==1
                &&dyn.storageEnergy()==0&&dyn.totalEmittedUnits()==66,"source transient sign did not reset on paid reconstruction");
            System.out.println("B03_DYNAMO_TRANSIENT_RELOAD actualStoredNegativeRU=32 stopped=true restoredOutputEU=22"
                +" restoredSign=1 cumulativeEU=66 retained=0");
            dyn.attachments().remove(dyn.attachmentSide(Direction.DOWN));dyn.setMachineOn(true);
            pay(helper,h[0],-32,issues);
        }).thenIdle(1).thenExecute(()->{
            var dyn=h[0].dynamo();
            require(units(h[0].front())==88&&sign(h[0].front())==-1&&dyn.storageEnergy()==0
                &&dyn.totalEmittedUnits()==88,"actual resumed negative paid sign");
            pay(helper,h[0],32,issues);
        }).thenIdle(1).thenExecute(()->{
            var dyn=h[0].dynamo();
            require(units(h[0].front())==110&&sign(h[0].front())==1&&dyn.storageEnergy()==0
                &&dyn.totalEmittedUnits()==110&&units(h[0].wrong())==0,"positive actual sign did not replace negative");
            System.out.println("B03_DYNAMO_TRANSIENT_RESUME realNegativeThenPositive=true cumulativeEU=110 retained=0");
        }).thenIdle(3).thenExecute(()->{
            require(units(h[0].front())==110&&units(h[0].wrong())==0&&h[0].dynamo().totalEmittedUnits()==110,
                "no duplicate paid sign output");
            finish(issues,"B03_DYNAMO_REJECTED_COVER_RELOAD_SUMMARY");
        }).thenSucceed();
    }

    private static void sample(List<String> issues,Host h,Host absent,long elapsed,int tick){
        long expected=22L*tick,retained=64-32L*tick;
        System.out.println("B03_DYNAMO_MODE8 elapsed="+elapsed+" paidRU=-64 frontEU="+units(h.front())+" sign="+sign(h.front())
            +" retainedRU="+h.dynamo().storageEnergy()+" countedEU="+h.dynamo().totalEmittedUnits()
            +" absentRetained="+absent.dynamo().storageEnergy()+" absentCounted="+absent.dynamo().totalEmittedUnits());
        observe(issues,elapsed==tick&&units(h.front())==expected&&sign(h.front())==-1&&units(h.wrong())==0
            &&h.dynamo().totalEmittedUnits()==expected&&h.dynamo().storageEnergy()==retained,"signed natural mode tick "+tick);
        observe(issues,absent.dynamo().storageEnergy()==retained&&absent.dynamo().totalEmittedUnits()==0,"no receiver single waste "+tick);
    }
    private static Host mode8(GameTestHelper helper,Host h){
        var level=helper.getLevel();var saved=h.dynamo().saveWithoutMetadata(level.registryAccess());
        var raw=saved.getCompound("gt6modern_energy_converter");
        require(raw.getLong("storage")==0&&raw.getLong("total_emitted")==0,"cold mode-only fixture");
        raw.putInt("mode",8);
        var state=h.dynamo().getBlockState();level.removeBlockEntity(h.pos());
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
        require(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual registered Dynamo "+s.id());
        var dyn=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        require(dyn.getBlockState().getValue(BlockStateProperties.FACING)==Direction.UP&&dyn.inputRecommended()==s.input()
            &&((EnergyConverterBlock)dyn.getBlockState().getBlock()).entry().legacyId()==s.id(),
            "actual Dynamo placement/rate "+s.id());
        return new Host(s,pos,dyn,sink,other);
    }
    private static MachineBlockEntity receiver(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s){
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,p,pos,"basic_processing/"+s.receiver(),pos.below(),Direction.UP);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual Mixer receiver "+s.receiver());
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        require(host.entry().legacyId()==s.receiver()&&host.basicProcessing()!=null,"actual Mixer identity "+s.receiver());
        var config=host.basicProcessing().config();var buffer=host.basicProcessing().energyBuffer();
        require(config.acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)&&config.recommendedInputUnits()==s.input()
            &&buffer.minimumPacketSize()==s.input()/2&&buffer.maximumPacketSize()==2*s.input()
            &&s.output()>=buffer.minimumPacketSize()&&s.output()<=buffer.maximumPacketSize()
            &&port(h,pos,Direction.DOWN)!=null,"real Mixer signed EU port/rate "+s.receiver());
        return host;
    }
    private static MachineBlockEntity lateralReceiver(GameTestHelper h,ServerPlayer p,BlockPos pos,Source s){
        // A rear-input source Canner at the matching tier is a real receptive
        // lateral negative-output witness; the primary sign receiver is a Mixer.
        int id=20161+s.id()-10111;
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,p,pos,"basic_processing/"+id,pos.below(),Direction.UP,90);
        require(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual lateral Canner "+id);
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        var buffer=host.basicProcessing().energyBuffer();
        require(host.entry().legacyId()==id&&host.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.EAST
            &&host.basicProcessing().config().acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            &&s.output()>=buffer.minimumPacketSize()&&s.output()<=buffer.maximumPacketSize()
            &&port(h,pos,Direction.WEST)!=null,"actual lateral EU recipient "+id);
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
        require(stack.is(item)&&stack.getCount()==1,"actual earned/supplied stack identity "+key);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        p.setPos(pos.getCenter().add(0,0,2));p.setYRot(yaw);p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var point=Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5);
        var hit=new BlockHitResult(point,clicked,support,false);
        require(block.place(new BlockPlaceContext(p,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            &&p.getMainHandItem().isEmpty()&&h.getLevel().getBlockState(pos).is(block.getBlock()),"actual supplied survival placement "+key);
        if(acquired!=null)require(acquired.isEmpty(),"actual earned item not spent "+key);
        System.out.println("B03_DYNAMO_PLACEMENT path="+path+" earned="+(acquired!=null)+" before=1 remaining="+p.getMainHandItem().getCount());
    }
    private static void pay(GameTestHelper h,Host host,long signed,List<String> issues){
        long before=host.dynamo().storageEnergy();long actual=receive(h,host,Direction.DOWN,new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,signed,1),false);
        observe(issues,actual==1&&host.dynamo().storageEnergy()==before+Math.abs(signed),"actual rear RU payment "+host.source().id()+" size="+signed);
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos p,Direction d){return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,p,d);}
    private static long receive(GameTestHelper h,Host host,Direction side,EnergyPacket packet,boolean simulate){
        var p=port(h,host.pos(),side);return p==null?0:p.receive(packet,simulate).acceptedPackets();
    }
    private static long units(MachineBlockEntity m){return m==null?0:m.basicProcessing().energyBuffer().storedUnits();}
    private static int sign(MachineBlockEntity m){return m==null?0:m.basicProcessing().energyBuffer().lastSign();}
    private static boolean cold(Host h){return h.dynamo().storageEnergy()==0&&h.dynamo().totalEmittedUnits()==0&&units(h.front())==0&&units(h.wrong())==0;}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void observe(List<String> issues,boolean value,String issue){if(!value)issues.add(issue);}
    private static void finish(List<String> issues,String marker){
        System.out.println(marker+" issues="+issues+" result="+(issues.isEmpty()?"PASS":"RED"));require(issues.isEmpty(),marker+" "+issues);
    }
    private static void require(boolean value,String reason){if(!value)throw new GameTestAssertException(reason);}
}
