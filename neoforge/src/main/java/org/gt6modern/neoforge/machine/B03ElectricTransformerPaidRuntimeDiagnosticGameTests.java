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
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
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
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Pinned source Transformer bidirectional runtime, supplied physical hosts only, not acquisition. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricTransformerPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] CABLES = {28069,28069,28369,28717,29019,29267,29516,29966,29966,29966};
    private static final long[] V = {8,32,128,512,2048,8192,32768,131072,524288,2097152};

    private record Sink(BlockPos pos, Direction input, BatteryBoxBlockEntity box, EnergyConverterBlockEntity converter) {
        long units() {
            if (converter != null) return converter.storageEnergy();
            long total = box.energyStored();
            var inventory = box.itemHandler(null);
            for (int i=0;i<inventory.getSlots();i++) {
                var stack = inventory.getStackInSlot(i);
                var cell = PortableBatteryItem.of(stack);
                if (cell != null) total += cell.storedFor(stack);
            }
            return total;
        }
    }
    private record Route(BlockPos root, Direction input, CatalogTransportBlockEntity cable,
                         List<Sink> sinks, List<Sink> directControls, long voltage, long baselinePerSink) {
        long units() { return sinks.stream().mapToLong(Sink::units).sum() - baselinePerSink() * sinks.size(); }
        long loss() { return cable.energyRuntime().state().perSegmentLoss(); }
        long packets() { return cable.energyRuntime().state().packetsThisTick(); }
        long watts() { return cable.energyRuntime().state().wattsThisTick(); }
        long previousWatts() { return cable.energyRuntime().state().lastWattage(); }
        boolean calibratedReceiversFull() {
            return baselinePerSink()==0 || (sinks.stream().allMatch(s->calibratedFull(s,voltage))
                && cable.energyRuntime().state().burnCounter()==0);
        }
        boolean calibratedDirectReceiversFull() {
            return baselinePerSink()==0 || directControls.stream().allMatch(s->calibratedFull(s,voltage));
        }
    }

    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10040NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10041NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10042NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10043NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10044NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,4);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10045NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,5);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10046NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,6);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10047NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,7);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformer10048NormalSourceFacesAndFourPackets(GameTestHelper h){normal(h,8);}
    @GameTest(template=TEMPLATE,timeoutTicks=150)
    public void transformerNormalGlobalPacketBudgetAndSignedReceiver(GameTestHelper h){global(h);}
    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void transformer10040ActualReversalToolPaidStoreAndReload(GameTestHelper h){reverse(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void transformer10048ActualReversalToolPaidStoreAndReload(GameTestHelper h){reverse(h,8);}

    @GameTest(template=TEMPLATE,timeoutTicks=180)
    public void transformerActualPartialGlobalBudgetNoReceiverAndCachedPort(GameTestHelper h) {
        int tier=5;
        long low=V[tier],high=V[tier+1];
        var player=actor(h,at(h,8,4,7));
        var split=placeTarget(h,player,at(h,8,4,7),tier,Direction.UP);
        var idle=placeTarget(h,player,at(h,8,4,13),tier,Direction.UP);
        var east=finiteHighRoute(h,split.getBlockPos().east(),Direction.WEST,tier);
        var west=finiteHighRoute(h,split.getBlockPos().west(),Direction.EAST,tier);
        var control=finiteHighRoute(h,at(h,2,4,3),Direction.WEST,tier);
        var issues=new ArrayList<String>();var blocked=new ArrayList<String>();
        long[] seen={0};long[] time={0};
        h.startSequence().thenIdle(25).thenExecute(()->{
            verifyEmptyRoute(h,control,2);
            var p=port(h,control.root(),control.input());
            requireFixture(p.receive(eu(low,4),true).acceptedPackets()==2&&control.units()==0,
                "independent two finite receivers must limit four-packet probe to two");
            long direct=p.receive(eu(low,4),false).acceptedPackets();
            requireFixture(direct==2&&control.packets()==2&&control.units()==2*(low-1)&&control.calibratedReceiversFull(),
                "independent finite route actual two-packet payment");
            requireFixture(receive(h,idle.getBlockPos(),Direction.UP,eu(high,1),false)==1,
                "actual isolated source legal payment");
        }).thenIdle(2).thenExecute(()->{
            requireFixture(control.units()==2*(low-1)&&control.calibratedReceiversFull(),
                "independent finite distinct receivers actual natural retention");
            observe(issues,idle.storageEnergy()==high&&idle.totalEmittedUnits()==0,"natural no-receiver retains real payment");
            for(var r:List.of(east,west)){
                verifyEmptyRoute(h,r,2);
                requireFixture(port(h,r.root(),r.input()).receive(eu(low,4),true).acceptedPackets()==2&&r.units()==0,
                    "target-side finite receiver independent simulated capacity");
            }
            var cachedFront=port(h,split.getBlockPos(),Direction.UP);
            var cachedBack=port(h,split.getBlockPos(),Direction.DOWN);
            requireFixture(cachedFront!=null&&cachedBack!=null,"existing cached handler objects");
            observe(issues,cachedFront.receive(eu(high,1),false).acceptedPackets()==1&&split.storageEnergy()==high,
                "actual source front payment for global split");
            time[0]=h.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            boolean first=sample(h,east,2,time[0],"finite-east"),second=sample(h,west,2,time[0],"finite-west");
            if(first&&second)seen[0]=4;
            observe(issues,split.storageEnergy()==0&&split.totalEmittedUnits()==high
                &&east.units()==2*(low-1)&&west.units()==2*(low-1)
                &&east.calibratedReceiversFull()&&west.calibratedReceiversFull(),"two independent faces share four actual packets, exactly two each");
        }).thenIdle(1).thenExecute(()->{
            if(sample(h,east,2,time[0],"finite-east-later")&&sample(h,west,2,time[0],"finite-west-later"))seen[0]=4;
            if(seen[0]!=4)blocked.add("both independent root packet shapes not observed");
            observe(issues,split.storageEnergy()==0&&split.totalEmittedUnits()==high
                &&east.units()==2*(low-1)&&west.units()==2*(low-1)
                &&east.calibratedReceiversFull()&&west.calibratedReceiversFull(),"finite route no repeated output");
            var front=port(h,idle.getBlockPos(),Direction.UP);
            var back=port(h,idle.getBlockPos(),Direction.DOWN);
            long sub=front.receive(eu(high/2-1,1),false).acceptedPackets();
            observe(issues,sub==1&&idle.storageEnergy()==high,"source legal side subminimum is consumed without storage");
            var wrench=tool("monkey_wrench",0);
            if(toggle(h,player,idle,wrench,100,issues,"cached-port")) {
                observe(issues,front.receive(eu(low,1),true).acceptedPackets()==0
                    &&front.receive(eu(low,1),false).acceptedPackets()==0
                    &&back.receive(eu(low,1),true).acceptedPackets()==1
                    &&idle.storageEnergy()==0,"cached current-face simulation and rejection after real switch");
                observe(issues,back.receive(eu(low,1),false).acceptedPackets()==1
                    &&idle.storageEnergy()==low,"cached now-legal source payment");
            }
            finish(10045,"FINITE_GLOBAL",issues,blocked);
        }).thenSucceed();
    }

    private static Route finiteHighRoute(GameTestHelper h,BlockPos root,Direction input,int tier) {
        var cableId=ResourceLocation.parse("gt6modern:transport/electric_cable/"+CABLES[tier]);
        var cableBlock=BuiltInRegistries.BLOCK.get(cableId);
        placeFixture(h,root,cableBlock.defaultBlockState());
        requireFixture(h.getLevel().getBlockEntity(root) instanceof CatalogTransportBlockEntity,"real finite-route cable");
        var cable=(CatalogTransportBlockEntity)h.getLevel().getBlockEntity(root);
        requireFixture(cable.energyRuntime()!=null && cable.energyRuntime().state().maximumPacketSize()>=V[tier]
            &&cable.energyRuntime().state().packetBandwidth()>=4 && cable.energyRuntime().state().perSegmentLoss()==1,
            "real finite route cable rating");
        var edge=input.getOpposite();
        var branch=edge.getAxis()==Direction.Axis.Z?Direction.EAST:Direction.NORTH;
        var first=sink(h,root.relative(edge),input,tier);
        var second=sink(h,root.relative(branch),branch.getOpposite(),tier);
        long baseline=V[tier]+1;
        prepayReceiver(h,first,baseline);
        prepayReceiver(h,second,baseline);
        return new Route(root,input,cable,List.of(first,second),List.of(),V[tier],baseline);
    }

    private static void normal(GameTestHelper h,int tier) {
        var player=actor(h,at(h,7,3,4));
        var host=placeTarget(h,player,at(h,7,3,4),tier,Direction.UP);
        Direction outputFace=new Direction[]{Direction.EAST,Direction.WEST,Direction.NORTH,Direction.SOUTH,Direction.DOWN}[tier%5];
        var route=route(h,host.getBlockPos().relative(outputFace),outputFace.getOpposite(),tier,false);
        var control=route(h,at(h,1,3,4),outputFace.getOpposite(),tier,false,true);
        var wrongHosts=new ArrayList<EnergyConverterBlockEntity>();
        var wrongSides=new ArrayList<Direction>();
        for(var d:Direction.values()) if(d!=Direction.UP) {
            wrongSides.add(d);
            wrongHosts.add(placeTarget(h,player,at(h,1+3*wrongHosts.size(),3,12),tier,Direction.UP));
        }
        var issues=new ArrayList<String>();
        var blocked=new ArrayList<String>();
        long[] start={0}; boolean[] countSeen={false},outputReady={true};
        h.startSequence().thenIdle(25).thenExecute(()->{
            outputReady[0]=calibrateOrBlock(h,control,4,blocked);
        }).thenIdle(2).thenExecute(()->{
            if(outputReady[0])outputReady[0]=retentionControl(control,4,blocked);
            if(outputReady[0]) {
                try { verifyEmptyRoute(h,route,4); }
                catch(GameTestAssertException e) { blocked.add(e.getMessage());outputReady[0]=false; }
            }
            // A failed receiver fixture must not contaminate the independent actual
            // source-facing admission observation or be called a target-output RED.
            if(!outputReady[0])h.getLevel().setBlockAndUpdate(route.root(),Blocks.AIR.defaultBlockState());
            verifyOutputFaces(host,false,issues);
            if(outputReady[0]) observe(issues,org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime.connectsTo(
                h.getLevel(),route.root(),route.input()),"physical normal cable projection");
            for(int i=0;i<wrongSides.size();i++) {
                var wrong=wrongHosts.get(i);var side=wrongSides.get(i);
                var offer=eu(V[tier+1],1);
                long sim=receive(h,wrong.getBlockPos(),side,offer,true);
                boolean noSimDebit=wrong.storageEnergy()==0;
                long actual=receive(h,wrong.getBlockPos(),side,offer,false);
                long retained=wrong.storageEnergy();
                System.out.println("B03_TRANSFORMER_NORMAL_WRONG id="+(10040+tier)+" side="+side
                    +" simulated="+sim+" noSimDebit="+noSimDebit+" actual="+actual+" retained="+retained);
                observe(issues,sim==0&&noSimDebit&&actual==0&&retained==0,"wrong source input "+side);
            }
            var pos=host.getBlockPos();
            long wrongFamily=receive(h,pos,Direction.UP,new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,V[tier+1],1),false);
            long unsided=receive(h,pos,null,eu(V[tier+1],1),false);
            System.out.println("B03_TRANSFORMER_NORMAL_OTHER id="+(10040+tier)+" wrongFamily="+wrongFamily
                +" unsided="+unsided+" retained="+host.storageEnergy());
            observe(issues,wrongFamily==0&&unsided==0&&host.storageEnergy()==0,"wrong family/unsided");
            long sim=receive(h,pos,Direction.UP,eu(V[tier+1],1),true);
            boolean noSimDebit=host.storageEnergy()==0;
            long actual=receive(h,pos,Direction.UP,eu(V[tier+1],1),false);
            System.out.println("B03_TRANSFORMER_NORMAL_PAYMENT id="+(10040+tier)+" front=UP high="+V[tier+1]
                +" simulated="+sim+" noSimDebit="+noSimDebit+" accepted="+actual+" retained="+host.storageEnergy()+" physicalOutput="+outputFace);
            observe(issues,sim==1&&noSimDebit&&actual==1&&host.storageEnergy()==V[tier+1],"source front high payment");
            start[0]=h.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            if(outputReady[0]) {
                countSeen[0]=sample(h,route,4,start[0],"normal-first");
                observe(issues,host.totalEmittedUnits()==V[tier+1]&&host.storageEnergy()==0
                    &&route.units()==4*(V[tier]-route.loss())&&route.calibratedReceiversFull(),"normal source low output/debit");
            }
        }).thenIdle(1).thenExecute(()->{
            if(outputReady[0]) {
                countSeen[0]|=sample(h,route,4,start[0],"normal-second");
                if(host.totalEmittedUnits()==V[tier+1]&&!countSeen[0])blocked.add("actual root packet shape was not observed");
                observe(issues,host.totalEmittedUnits()==V[tier+1]&&route.units()==4*(V[tier]-route.loss())
                    &&host.storageEnergy()==0&&route.calibratedReceiversFull(),"no repeated unpaid emission");
            } else System.out.println("B03_TRANSFORMER_OUTPUT_COVERAGE_BLOCKED id="+(10040+tier)
                +" isolatedAfterPayment="+host.storageEnergy()+" counted="+host.totalEmittedUnits());
            finish(10040+tier,"NORMAL",issues,blocked);
        }).thenSucceed();
    }

    private static void global(GameTestHelper h) {
        int tier=1;
        var player=actor(h,at(h,8,4,7));
        var host=placeTarget(h,player,at(h,8,4,7),tier,Direction.UP);
        var east=route(h,host.getBlockPos().east(),Direction.WEST,tier,false);
        var west=route(h,host.getBlockPos().west(),Direction.EAST,tier,false);
        var eastControl=route(h,at(h,1,4,3),Direction.WEST,tier,false,true);
        var westControl=route(h,at(h,14,4,3),Direction.EAST,tier,false,true);
        var signHost=placeTarget(h,player,at(h,7,3,12),tier,Direction.DOWN);
        var mixer=placeMixer(h,signHost.getBlockPos().above());
        var signControl=placeMixer(h,at(h,1,4,12));
        var issues=new ArrayList<String>();var blocked=new ArrayList<String>();
        long[] start={0}; long[] count={0};
        h.startSequence().thenIdle(25).thenExecute(()->{
            calibrateRoute(h,eastControl,4);calibrateRoute(h,westControl,4);
            var signPort=port(h,signControl.getBlockPos(),Direction.DOWN);
            requireFixture(signPort!=null,"real sign control port");
            var b=signControl.basicProcessing().energyBuffer();
            requireFixture(signPort.receive(eu(32,1),true).acceptedPackets()==1
                &&signPort.receive(eu(-32,1),true).acceptedPackets()==1&&b.storedUnits()==0,"signed receiver simulations");
            requireFixture(signPort.receive(eu(32,1),false).acceptedPackets()==1&&b.storedUnits()==32&&b.lastSign()==1,
                "signed receiver positive");
            requireFixture(signPort.receive(eu(-32,1),false).acceptedPackets()==1&&b.storedUnits()==64&&b.lastSign()==-1,
                "signed receiver negative");
        }).thenIdle(2).thenExecute(()->{
            requireFixture(retentionControl(eastControl,4,blocked)&&retentionControl(westControl,4,blocked),"global direct route natural retention");
            requireFixture(signControl.basicProcessing().energyBuffer().storedUnits()==64
                &&signControl.basicProcessing().energyBuffer().lastSign()==-1,"signed receiver natural retention");
            verifyEmptyRoute(h,east,4);verifyEmptyRoute(h,west,4);
            long paid=receive(h,host.getBlockPos(),Direction.UP,eu(V[tier+1],1),false);
            long signed=receive(h,signHost.getBlockPos(),Direction.DOWN,eu(V[tier+1],1),false);
            observe(issues,paid==1&&host.storageEnergy()==V[tier+1],"global front payment");
            observe(issues,signed==1&&signHost.storageEnergy()==V[tier+1],"positive physical-front payment");
            start[0]=h.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            sample(h,east,4,start[0],"global-east");sample(h,west,4,start[0],"global-west");
            count[0]=east.packets()+west.packets();
            long expected=4*(V[tier]-east.loss());
            observe(issues,host.totalEmittedUnits()==V[tier+1]&&host.storageEnergy()==0
                &&east.loss()==west.loss()&&east.units()+west.units()==expected,"global four-packet energy sum");
            var b=mixer.basicProcessing().energyBuffer();
            System.out.println("B03_TRANSFORMER_SIGNED stage=positive actualReceiver="+b.storedUnits()+" lastSign="+b.lastSign()
                +" actualEmitted="+signHost.totalEmittedUnits()+" retained="+signHost.storageEnergy());
            observe(issues,b.storedUnits()==V[tier+1]&&b.lastSign()==1
                &&signHost.totalEmittedUnits()==V[tier+1]&&signHost.storageEnergy()==0,"positive EU actual receiver");
            if(signHost.storageEnergy()==0) {
                long negative=receive(h,signHost.getBlockPos(),Direction.DOWN,eu(-V[tier+1],1),false);
                observe(issues,negative==1&&signHost.storageEnergy()==V[tier+1],"negative physical-front payment");
            } else blocked.add("positive signed pulse did not clear before independent negative payment");
        }).thenIdle(1).thenExecute(()->{
            var b=mixer.basicProcessing().energyBuffer();
            System.out.println("B03_TRANSFORMER_SIGNED stage=negative cumulativeReceiver="+b.storedUnits()+" lastSign="+b.lastSign()
                +" actualEmitted="+signHost.totalEmittedUnits()+" retained="+signHost.storageEnergy());
            observe(issues,b.storedUnits()==2*V[tier+1]&&b.lastSign()==-1
                &&signHost.totalEmittedUnits()==2*V[tier+1]&&signHost.storageEnergy()==0,"negative EU actual receiver");
            long next=east.packets()+west.packets();
            count[0]=Math.max(count[0],next);
            if(host.totalEmittedUnits()==V[tier+1]&&count[0]!=4)blocked.add("global actual packet count not observed");
            observe(issues,host.totalEmittedUnits()==V[tier+1]&&east.units()+west.units()==4*(V[tier]-east.loss()),
                "global no repeat or duplicate");
            finish(10041,"GLOBAL_SIGN",issues,blocked);
        }).thenSucceed();
    }

    private static void reverse(GameTestHelper h,int tier) {
        var player=actor(h,at(h,7,3,6));
        var pos=at(h,7,3,6);
        var host=new EnergyConverterBlockEntity[]{placeTarget(h,player,pos,tier,Direction.UP)};
        var wrong=placeTarget(h,player,at(h,12,3,6),tier,Direction.UP);
        // Upper-voltage receiving route is calibrated independently before any target output.
        var control=route(h,at(h,1,4,3),Direction.WEST,tier+1,true,true);
        var normalControl=route(h,at(h,1,3,11),Direction.WEST,tier,false,true);
        Route[] target={null},normalAfter={null};
        var issues=new ArrayList<String>();var blocked=new ArrayList<String>();
        var wrench=tool("monkey_wrench",0);var lens=tool("magnifying_glass",0);
        var wrongWrench=tool("monkey_wrench",0);
        long[] start={0};boolean[] proceed={false};boolean[] countSeen={false};long[] beforeSecond={0};
        boolean[] normalRestored={false},normalRouteReady={true},reverseRouteReady={true};long[] priorReverseReceived={0};
        h.startSequence().thenIdle(25).thenExecute(()->{
            reverseRouteReady[0]=calibrateOrBlock(h,control,1,blocked);
            normalRouteReady[0]=calibrateOrBlock(h,normalControl,4,blocked);
        }).thenIdle(2).thenExecute(()->{
            if(reverseRouteReady[0])reverseRouteReady[0]=retentionControl(control,1,blocked);
            if(normalRouteReady[0])normalRouteReady[0]=retentionControl(normalControl,4,blocked);
            verifyOutputFaces(host[0],false,issues);
            // Require an actual paid source-side buffer, never an alternate incorrect-side payment.
            long paid=receive(h,pos,Direction.UP,eu(V[tier+1],1),false);
            observe(issues,paid==1&&host[0].storageEnergy()==V[tier+1],"reverse precondition source front payment");
            long before=host[0].storageEnergy();
            if(before!=V[tier+1])blocked.add("could not establish genuine paid buffer for reversal");
            rejectTool(h,player,host[0],tool("saw",0),issues,"wrong-saw");
            rejectTool(h,player,host[0],tool("monkey_wrench",100000),issues,"broken-monkey");
            inspect(h,player,host[0],lens,issues);
            boolean toggled=toggle(h,player,host[0],wrench,100,issues,"first");
            boolean wrongToggled=toggle(h,player,wrong,wrongWrench,100,issues,"isolated");
            if(wrongToggled) {
                long reject=receive(h,wrong.getBlockPos(),Direction.UP,eu(V[tier],1),false);
                observe(issues,reject==0&&wrong.storageEnergy()==0,"reverse physical front input rejection");
            }
            proceed[0]=before==V[tier+1]&&toggled&&host[0].storageEnergy()==0;
            if(!proceed[0]) {
                System.out.println("B03_TRANSFORMER_REVERSE_PATH_NOT_ESTABLISHED id="+(10040+tier)
                    +" tool="+toggled+" actualStored="+host[0].storageEnergy()+" noSyntheticState=true");
                return;
            }
            verifyOutputFaces(host[0],true,issues);
            inspect(h,player,host[0],lens,issues);
            for(var d:Direction.values()) if(d!=Direction.UP) {
                long accepted=receive(h,pos,d,eu(V[tier],1),true);
                observe(issues,accepted==1&&host[0].storageEnergy()==0,"reversed nonfront eligible "+d);
            }
            if(!reverseRouteReady[0]) {
                blocked.add("reverse output coverage: independent natural receiver retention unavailable");
                proceed[0]=false;return;
            }
            target[0]=route(h,pos.above(),Direction.DOWN,tier+1,true);
        }).thenIdle(25).thenExecute(()->{
            if(!proceed[0])return;
            try { verifyEmptyRoute(h,target[0],1); }
            catch(GameTestAssertException e) { blocked.add(e.getMessage());proceed[0]=false;return; }
            observe(issues,org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime.connectsTo(
                h.getLevel(),target[0].root(),target[0].input()),"physical reversed cable projection");
            payReverse(h,host[0],tier,issues);
            start[0]=h.getLevel().getGameTime();
        }).thenIdle(1).thenExecute(()->{
            if(!proceed[0])return;
            countSeen[0]=sample(h,target[0],1,start[0],"reverse-first");
            observe(issues,host[0].totalEmittedUnits()==V[tier+1]&&host[0].storageEnergy()==0
                &&target[0].units()==V[tier+1]-target[0].loss(),"actual reverse high pulse");
        }).thenIdle(1).thenExecute(()->{
            if(!proceed[0])return;
            countSeen[0]|=sample(h,target[0],1,start[0],"reverse-first-second");
            if(host[0].totalEmittedUnits()==V[tier+1]&&!countSeen[0])blocked.add("first reverse packet count not observed");
            if(host[0].storageEnergy()!=0||host[0].totalEmittedUnits()!=V[tier+1]) {
                proceed[0]=false;return;
            }
            var current=host[0];var state=current.getBlockState();
            var saved=current.saveWithoutMetadata(h.getLevel().registryAccess());
            h.getLevel().removeBlockEntity(pos);
            var restored=new EnergyConverterBlockEntity(pos,state);
            try {
                restored.loadAdditional(saved,h.getLevel().registryAccess());
            } catch(RuntimeException e) {
                issues.add("actual observed source reversal snapshot failed to load: "+e.getClass().getSimpleName());
                System.out.println("B03_TRANSFORMER_REVERSE_RELOAD id="+(10040+tier)+" loadFailed="+e);
                proceed[0]=false;return;
            }
            h.getLevel().setBlockEntity(restored);
            requireFixture(h.getLevel().getBlockEntity(pos)==restored,"actual same-identity installed reconstruction");
            host[0]=restored;
            boolean same=restored.saveWithoutMetadata(h.getLevel().registryAccess()).equals(saved);
            observe(issues,same,"actual observed reversal snapshot mismatch after source reload");
            verifyOutputFaces(restored,true,issues);
            boolean accounting=restored.storageEnergy()==0&&restored.totalEmittedUnits()==V[tier+1];
            observe(issues,accounting,"reload paid accounting");
            System.out.println("B03_TRANSFORMER_REVERSE_RELOAD id="+(10040+tier)+" sameObservedSnapshot="+same
                +" actualStored="+restored.storageEnergy()+" actualCounted="+restored.totalEmittedUnits());
            if(!accounting) {proceed[0]=false;return;} // do not mix a new payment with a failed persisted balance.
            beforeSecond[0]=target[0].units();
            payReverse(h,restored,tier,issues);
            start[0]=h.getLevel().getGameTime();countSeen[0]=false;
        }).thenIdle(1).thenExecute(()->{
            if(!proceed[0])return;
            countSeen[0]=sample(h,target[0],1,start[0],"reverse-after-reload");
            observe(issues,host[0].storageEnergy()==0&&host[0].totalEmittedUnits()==2*V[tier+1]
                &&target[0].units()-beforeSecond[0]==V[tier+1]-target[0].loss(),"actual reverse retained after reload");
        }).thenIdle(1).thenExecute(()->{
            if(proceed[0]) {
                countSeen[0]|=sample(h,target[0],1,start[0],"reverse-after-reload-second");
                if(host[0].totalEmittedUnits()==2*V[tier+1]&&!countSeen[0])blocked.add("reloaded reverse packet count not observed");
                var latter=host[0];long total=latter.totalEmittedUnits(),received=target[0].units();
                boolean restored=toggle(h,player,latter,wrench,200,issues,"restore-normal");
                if(restored)verifyOutputFaces(latter,false,issues);
                long normal=receive(h,pos,Direction.UP,eu(V[tier+1],1),true);
                long wrongNormal=receive(h,pos,Direction.DOWN,eu(V[tier+1],1),true);
                observe(issues,normal==1&&wrongNormal==0&&latter.storageEnergy()==0&&latter.totalEmittedUnits()==total
                    &&target[0].units()==received,"second toggle restores source-facing simulation without debit");
                normalRestored[0]=restored&&normal==1&&wrongNormal==0&&latter.storageEnergy()==0
                    &&total==2*V[tier+1]&&normalRouteReady[0];
                if(normalRestored[0]) {
                    priorReverseReceived[0]=received;
                    normalAfter[0]=route(h,pos.east(),Direction.WEST,tier,false);
                }
            }
        }).thenIdle(25).thenExecute(()->{
            if(!normalRestored[0])return;
            try { verifyEmptyRoute(h,normalAfter[0],4); }
            catch(GameTestAssertException e) { blocked.add(e.getMessage());normalRestored[0]=false;return; }
            long paid=receive(h,pos,Direction.UP,eu(V[tier+1],1),false);
            observe(issues,paid==1&&host[0].storageEnergy()==V[tier+1],"restored normal actual source payment");
            start[0]=h.getLevel().getGameTime();countSeen[0]=false;
        }).thenIdle(1).thenExecute(()->{
            if(!normalRestored[0])return;
            countSeen[0]=sample(h,normalAfter[0],4,start[0],"restored-normal");
            observe(issues,host[0].totalEmittedUnits()==3*V[tier+1]&&host[0].storageEnergy()==0
                &&normalAfter[0].units()==4*(V[tier]-normalAfter[0].loss())
                &&target[0].units()==priorReverseReceived[0]&&normalAfter[0].calibratedReceiversFull(),
                "second toggle restores actual low-output source rate and face");
        }).thenIdle(1).thenExecute(()->{
            if(normalRestored[0]) {
                countSeen[0]|=sample(h,normalAfter[0],4,start[0],"restored-normal-second");
                if(host[0].totalEmittedUnits()==3*V[tier+1]&&!countSeen[0])blocked.add("restored normal packet count not observed");
                observe(issues,host[0].totalEmittedUnits()==3*V[tier+1]&&host[0].storageEnergy()==0
                    &&normalAfter[0].calibratedReceiversFull(),"no unpaid restored-normal repeat");
            }
            finish(10040+tier,"REVERSE",issues,blocked);
        }).thenSucceed();
    }

    private static void verifyOutputFaces(EnergyConverterBlockEntity host,boolean reversed,List<String> issues) {
        var face=host.getBlockState().getValue(BlockStateProperties.FACING);
        for(var side:Direction.values()) {
            boolean expected=reversed?side==face:side!=face;
            boolean observed=host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side);
            System.out.println("B03_TRANSFORMER_OUTPUT_FACE front="+face+" reversedExpected="+reversed
                +" side="+side+" expected="+expected+" actual="+observed);
            observe(issues,observed==expected,"source output advertisement "+side+" reversed="+reversed);
        }
    }

    private static void payReverse(GameTestHelper h,EnergyConverterBlockEntity host,int tier,List<String> issues) {
        long sim=receive(h,host.getBlockPos(),Direction.DOWN,eu(V[tier],4),true);
        boolean noSimDebit=host.storageEnergy()==0;
        long actual=receive(h,host.getBlockPos(),Direction.DOWN,eu(V[tier],4),false);
        System.out.println("B03_TRANSFORMER_REVERSE_PAYMENT id="+(10040+tier)+" low="+V[tier]+" simulated="+sim
            +" noSimDebit="+noSimDebit+" accepted="+actual+" retained="+host.storageEnergy());
        observe(issues,sim==4&&noSimDebit&&actual==4&&host.storageEnergy()==V[tier+1],"reverse nonfront low payment");
    }

    private static Route route(GameTestHelper h,BlockPos root,Direction input,int voltageTier,boolean highReverse) {
        return route(h,root,input,voltageTier,highReverse,false);
    }
    private static Route route(GameTestHelper h,BlockPos root,Direction input,int voltageTier,boolean highReverse,boolean calibration) {
        var edge=input.getOpposite();
        var cableId=ResourceLocation.parse("gt6modern:transport/electric_cable/"+CABLES[voltageTier]);
        var cableBlock=BuiltInRegistries.BLOCK.get(cableId);
        requireFixture(BuiltInRegistries.BLOCK.getKey(cableBlock).equals(cableId),"registered cable "+cableId);
        placeFixture(h,root,cableBlock.defaultBlockState());
        requireFixture(h.getLevel().getBlockEntity(root) instanceof CatalogTransportBlockEntity,"actual cable block entity");
        var cable=(CatalogTransportBlockEntity)h.getLevel().getBlockEntity(root);
        requireFixture(cable.energyRuntime()!=null,"registered EU cable runtime");
        var state=cable.energyRuntime().state();
        requireFixture(state.maximumPacketSize()>=V[voltageTier]&&state.packetBandwidth()>=4&&state.perSegmentLoss()==1,
            "catalog rated measured cable "+cableId);
        var sinks=new ArrayList<Sink>();
        sinks.add(sink(h,root.relative(edge),edge.getOpposite(),voltageTier));
        boolean calibratedHigh=voltageTier>4&&!highReverse;
        if(calibratedHigh) {
            // All scoped high-normal roots are horizontal. Exclude UP as well as
            // the incoming side so the restored route cannot touch the old reverse cable.
            requireFixture(input.getAxis()!=Direction.Axis.Y,"high normal route horizontal input");
            for(var branch:Direction.values()) if(branch!=input&&branch!=edge&&branch!=Direction.UP) {
                sinks.add(sink(h,root.relative(branch),branch.getOpposite(),voltageTier));
            }
            requireFixture(sinks.size()==4,"four distinct calibrated ordinary receivers");
        }
        var directControls=new ArrayList<Sink>();
        if(calibration) for(int i=0;i<sinks.size();i++) {
            var fixture=sinks.get(i);
            // Extra positive controls are physically separate, not charged and reset.
            directControls.add(sink(h,root.above(4).east(i*3),fixture.input(),voltageTier));
        }
        var result = new Route(root,input,cable,List.copyOf(sinks),List.copyOf(directControls),V[voltageTier],
            calibratedHigh?V[voltageTier]+1:0);
        if (result.baselinePerSink() != 0) {
            // A real ordinary Transformer accepts H+1 and has capacity 2H.
            // Each independently paid baseline leaves room for one H-1 cable packet.
            // The real baseline is excluded from target output; no state is seeded.
            for (var sink : sinks) prepayReceiver(h,sink,result.baselinePerSink());
            for (var sink : directControls) prepayReceiver(h,sink,result.baselinePerSink());
        }
        return result;
    }

    private static Sink sink(GameTestHelper h,BlockPos pos,Direction input,int tier) {
        var facing=tier>4?input:input.getOpposite(); // Ordinary Transformer accepts on its actual source FRONT.
        if(tier<=4) {
            var path=tier==0?"battery_box/10080939":"battery_box/"+(10080+tier);
            placeFixture(h,pos,machineBlock(path).defaultBlockState().setValue(BlockStateProperties.FACING,facing));
            requireFixture(h.getLevel().getBlockEntity(pos) instanceof BatteryBoxBlockEntity,"actual BatteryBox "+path);
            var box=(BatteryBoxBlockEntity)h.getLevel().getBlockEntity(pos);
            requireFixture(box.inputPerPacket()==V[tier],"actual matching BatteryBox voltage");
            for(int i=0;i<2;i++) {
                var stack=new ItemStack(machineBlock("battery_box/"+(14040+tier)));
                var cell=PortableBatteryItem.of(stack);
                requireFixture(cell!=null&&cell.canInject(stack,StarterEnergyTypes.ELECTRICITY,V[tier])
                    &&cell.storedFor(stack)==0&&cell.capacity()>=4*V[tier],"actual compatible empty physical cell");
                requireFixture(box.itemHandler(null).insertItem(i,stack,false).isEmpty(),"actual cell insertion");
            }
            return new Sink(pos,input,box,null);
        }
        int id=10039+tier;
        placeFixture(h,pos,machineBlock("energy_converter/"+id).defaultBlockState().setValue(BlockStateProperties.FACING,facing));
        requireFixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual calibrated receiving converter "+id);
        var receiver=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        requireFixture(receiver.isElectricTransformer()&&receiver.inputRecommended()==V[tier]
            &&receiver.storageCapacity()==2*V[tier]&&receiver.transformerAcceptsFrom(input)
            &&receiver.storageEnergy()==0&&receiver.totalEmittedUnits()==0,"matching ordinary source FRONT, input and capacity");
        return new Sink(pos,input,null,receiver);
    }

    private static boolean calibratedFull(Sink sink,long voltage) {
        return sink.converter()!=null&&sink.units()==2*voltage&&sink.converter().totalEmittedUnits()==0;
    }

    private static void prepayReceiver(GameTestHelper h,Sink sink,long baseline) {
        var cap = port(h,sink.pos(),sink.input());
        for(var side:Direction.values()) if(side!=sink.input()) {
            requireFixture(port(h,sink.pos().relative(side),side.getOpposite())==null,
                "calibrated high receiver isolated nonfront "+sink.pos()+" "+side);
        }
        requireFixture(cap!=null&&sink.converter()!=null&&sink.units()==0
            &&sink.converter().totalEmittedUnits()==0&&cap.receive(eu(baseline,1),true).acceptedPackets()==1
            &&sink.units()==0,"high fixture actual H+1 prepayment simulation, no debit");
        long accepted=cap.receive(eu(baseline,1),false).acceptedPackets();
        System.out.println("B03_TRANSFORMER_RECEIVER_BASELINE pos="+sink.pos()+" offer="+baseline
            +" accepted="+accepted+" retained="+sink.units()+" emitted="+sink.converter().totalEmittedUnits());
        requireFixture(accepted==1&&sink.units()==baseline&&sink.converter().totalEmittedUnits()==0,
            "high fixture actual paid H+1 baseline");
    }

    private static void verifyEmptyRoute(GameTestHelper h,Route route,long count) {
        requireFixture(route.units()==0&&route.packets()==0,"physical route initially empty");
        for(var sink:route.sinks()) {
            var cap=port(h,sink.pos(),sink.input());
            requireFixture(sink.units()==route.baselinePerSink() && cap!=null
                &&cap.receive(eu(route.voltage()-route.loss(),1),true).acceptedPackets()==1
                &&sink.units()==route.baselinePerSink()
                &&(route.baselinePerSink()==0||sink.converter().totalEmittedUnits()==0),
                "actual endpoint eligibility and natural baseline "+sink.pos());
        }
        var cap=port(h,route.root(),route.input());
        requireFixture(cap!=null&&cap.receive(eu(route.voltage(),count),true).acceptedPackets()==count
            &&route.units()==0&&route.packets()==0,"actual physical route simulation no debit");
    }
    private static void calibrateRoute(GameTestHelper h,Route control,long count) {
        requireFixture(control.directControls().size()==control.sinks().size(),"independent direct controls exist");
        for(var sink:control.directControls()) {
            var cap=port(h,sink.pos(),sink.input());
            var weak=eu(control.voltage()-control.loss(),1);
            long baseline=control.baselinePerSink();
            requireFixture(cap!=null&&sink.units()==baseline&&cap.receive(weak,true).acceptedPackets()==1&&sink.units()==baseline,
                "independent receiver natural baseline/simulation "+sink.pos());
            long accepted=cap.receive(weak,false).acceptedPackets();
            System.out.println("B03_TRANSFORMER_DIRECT_RECEIVER_CONTROL pos="+sink.pos()+" actual="+accepted+" stored="+sink.units());
            if(baseline!=0) System.out.println("B03_TRANSFORMER_CALIBRATED_DIRECT pos="+sink.pos()
                +" baseline="+baseline+" receivedDelta="+(sink.units()-baseline)
                +" retained="+sink.units()+" emitted="+sink.converter().totalEmittedUnits());
            requireFixture(accepted==1&&sink.units()-baseline==weak.absoluteSize()
                &&(baseline==0||calibratedFull(sink,control.voltage())),"independent receiver actual positive "+sink.pos());
        }
        verifyEmptyRoute(h,control,count);
        var cap=port(h,control.root(),control.input());
        var offer=eu(control.voltage(),count);
        long accepted=cap.receive(offer,false).acceptedPackets();
        System.out.println("B03_TRANSFORMER_ROUTE_CONTROL voltage="+control.voltage()+" loss="+control.loss()
            +" accepted="+accepted+" packets="+control.packets()+" watts="+control.watts()+" stored="+control.units());
        requireFixture(accepted==count&&control.packets()==count&&control.watts()==count*(control.voltage()-control.loss())
            &&control.units()==control.watts()&&control.cable().energyRuntime().state().burnCounter()==0
            &&control.calibratedReceiversFull()&&control.calibratedDirectReceiversFull(),
            "actual registered route direct payment/count/conservation");
    }

    private static boolean calibrateOrBlock(GameTestHelper h,Route control,long count,List<String> blocked) {
        try { calibrateRoute(h,control,count);return true; }
        catch(GameTestAssertException e) { blocked.add(e.getMessage());return false; }
    }

    private static boolean retentionControl(Route control,long count,List<String> blocked) {
        long expected=count*(control.voltage()-control.loss()),actual=control.units();
        boolean independentStable=control.directControls().stream()
            .allMatch(sink->sink.units()-control.baselinePerSink()==control.voltage()-control.loss());
        boolean okay=actual==expected&&independentStable&&control.cable().energyRuntime().state().burnCounter()==0
            &&control.calibratedReceiversFull()&&control.calibratedDirectReceiversFull();
        System.out.println("B03_TRANSFORMER_NATURAL_RECEIVER_CONTROL voltage="+control.voltage()
            +" expected="+expected+" retainedDelta="+actual+" independentStable="+independentStable+" receiverStable="+okay);
        if(!okay)blocked.add("independent physical receiver failed natural retention at "+control.voltage());
        return okay;
    }

    private static boolean sample(GameTestHelper h,Route route,long count,long start,String label) {
        long packets=route.packets(),watts=route.watts();
        System.out.println("B03_TRANSFORMER_ROUTE_SAMPLE stage="+label+" elapsed="+(h.getLevel().getGameTime()-start)
            +" expectedSize="+route.voltage()+" loss="+route.loss()+" actualPackets="+packets+" watts="+watts
            +" priorWatts="+route.previousWatts()+" stored="+route.units()+" receivers="+route.sinks().size());
        if(route.baselinePerSink()!=0) for(var sink:route.sinks()) {
            System.out.println("B03_TRANSFORMER_CALIBRATED_RECEIVER stage="+label+" pos="+sink.pos()
                +" baseline="+route.baselinePerSink()+" actualRetained="+sink.units()
                +" emitted="+sink.converter().totalEmittedUnits());
        }
        return packets==count&&watts==count*(route.voltage()-route.loss());
    }

    private static MachineBlockEntity placeMixer(GameTestHelper h,BlockPos pos) {
        placeFixture(h,pos,machineBlock("basic_processing/20351").defaultBlockState());
        requireFixture(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"real EU Mixer");
        var mixer=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        requireFixture(mixer.basicProcessing()!=null&&mixer.basicProcessing().config().acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            &&port(h,pos,Direction.DOWN)!=null,"Mixer real signed receiver");
        return mixer;
    }

    private static EnergyConverterBlockEntity placeTarget(GameTestHelper h,ServerPlayer player,BlockPos pos,int tier,Direction front) {
        var block=(EnergyConverterBlock)machineBlock("energy_converter/"+(10040+tier));
        var stack=new ItemStack(block);
        var support=pos.relative(front);
        // The vanilla embedded test structure can occupy this chosen fixture cell.
        // Clear only the test space, then require a real paid BlockItem placement below;
        // never substitute a Transformer via setBlock or pre-seed its state.
        var prior=h.getLevel().getBlockState(pos);
        if(!prior.isAir()) {
            System.out.println("B03_TRANSFORMER_CLEAR_TEST_CELL id="+(10040+tier)+" pos="+pos+" prior="+prior);
            placeFixture(h,pos,Blocks.AIR.defaultBlockState());
        }
        placeFixture(h,support,Blocks.STONE.defaultBlockState());
        requireFixture(h.getLevel().getBlockState(pos).isAir(),"cleared target fixture space");
        player.setPos(pos.getCenter().add(0,0,2));player.setYRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        Direction clicked=front.getOpposite();
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5),clicked,support,false);
        requireFixture(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,
            InteractionHand.MAIN_HAND,stack,hit)).consumesAction()&&stack.isEmpty()&&player.getMainHandItem().isEmpty(),"physical supplied survival placement1→0");
        h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
        requireFixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"registered target host");
        var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        requireFixture(((EnergyConverterBlock)host.getBlockState().getBlock()).entry().legacyId()==10040+tier
            &&host.getBlockState().getValue(BlockStateProperties.FACING)==front&&host.inputRecommended()==V[tier+1],
            "actual physical target identity/facing/nominal rate");
        System.out.println("B03_TRANSFORMER_PLACEMENT id="+(10040+tier)+" physicalFront="+front+" supplied=true before=1 after=0");
        return host;
    }

    private static void inspect(GameTestHelper h,ServerPlayer p,EnergyConverterBlockEntity host,ItemStack lens,List<String> issues){
        var before=ToolItemStateAdapter.read(lens).orElseThrow();
        var saved=host.saveWithoutMetadata(h.getLevel().registryAccess());
        var action=use(h,p,host,lens);var after=ToolItemStateAdapter.read(p.getMainHandItem());
        boolean unchanged=saved.equals(host.saveWithoutMetadata(h.getLevel().registryAccess()));
        observe(issues,action.consumesAction()&&after.equals(before.use(1,true))&&unchanged,"actual magnifier source cost1/no mutation");
        System.out.println("B03_TRANSFORMER_MAGNIFIER action="+action+" damage="+after.map(ToolItemState::damage).orElse(-1L)+" unchanged="+unchanged);
    }
    private static void rejectTool(GameTestHelper h,ServerPlayer p,EnergyConverterBlockEntity host,ItemStack stack,List<String> issues,String label) {
        var before=stack.copy();var saved=host.saveWithoutMetadata(h.getLevel().registryAccess());
        var action=use(h,p,host,stack);
        boolean unchanged=ItemStack.matches(before,p.getMainHandItem())&&saved.equals(host.saveWithoutMetadata(h.getLevel().registryAccess()));
        observe(issues,!action.consumesAction()&&unchanged,label+" must not pay or mutate");
        System.out.println("B03_TRANSFORMER_WRONG_TOOL kind="+label+" result="+action+" unchanged="+unchanged);
    }
    private static boolean toggle(GameTestHelper h,ServerPlayer p,EnergyConverterBlockEntity host,ItemStack wrench,long expectedDamage,List<String> issues,String label) {
        var before=ToolItemStateAdapter.read(wrench).orElseThrow();long prior=host.storageEnergy(),emitted=host.totalEmittedUnits();
        var face=host.getBlockState().getValue(BlockStateProperties.FACING);
        var action=use(h,p,host,wrench);var after=ToolItemStateAdapter.read(p.getMainHandItem());
        boolean paid=after.equals(before.use(100,true))&&after.map(ToolItemState::damage).orElse(-1L)==expectedDamage;
        boolean okay=action.consumesAction()&&paid&&host.storageEnergy()==0&&host.totalEmittedUnits()==emitted
            &&host.getBlockState().getValue(BlockStateProperties.FACING)==face;
        observe(issues,okay,"actual monkeywrench source paid toggle "+label);
        System.out.println("B03_TRANSFORMER_MONKEY stage="+label+" result="+action+" beforeDamage="+before.damage()
            +" afterDamage="+after.map(ToolItemState::damage).orElse(-1L)+" beforeStorage="+prior+" afterStorage="+host.storageEnergy()+" paid="+paid);
        return okay;
    }
    private static net.minecraft.world.ItemInteractionResult use(GameTestHelper h,ServerPlayer p,EnergyConverterBlockEntity host,ItemStack stack) {
        var pos=host.getBlockPos();p.setPos(pos.getCenter().add(2,0,0));p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        requireFixture(p.mayBuild()&&!p.isCreative()&&p.getMainHandItem()==stack,"actual held ordinary survival tool");
        return h.getLevel().getBlockState(pos).useItemOn(stack,h.getLevel(),p,InteractionHand.MAIN_HAND,
            new BlockHitResult(pos.getCenter().add(.5,0,0),Direction.EAST,pos,false));
    }
    private static ItemStack tool(String name,long damage) {
        var key=ResourceLocation.parse("gt6modern:standalone_tool_"+name);var item=BuiltInRegistries.ITEM.get(key);
        requireFixture(BuiltInRegistries.ITEM.getKey(item).equals(key),"actual registered tool "+name);
        var stack=new ItemStack(item);
        ToolItemStateAdapter.write(stack,new ToolItemState(1,MaterialId.gt6Modern("steel"),MaterialId.gt6Modern("steel"),100000,damage,0,0,0,"default"));
        return stack;
    }
    private static ServerPlayer actor(GameTestHelper h,BlockPos pos){
        var p=B04FilterTestSupport.player(h,pos);
        requireFixture(p.getClass()==ServerPlayer.class&&!p.isCreative()&&!p.isSpectator()&&p.mayBuild(),"ordinary survival player");
        h.testInfo.addListener(new GameTestListener(){
            private ServerPlayer owned=p;
            private void release(){if(owned!=null){GameTestPlayers.release(owned);owned=null;}}
            @Override public void testStructureLoaded(GameTestInfo info){}
            @Override public void testPassed(GameTestInfo info,GameTestRunner runner){release();}
            @Override public void testFailed(GameTestInfo info,GameTestRunner runner){release();}
            @Override public void testAddedForRerun(GameTestInfo oldInfo,GameTestInfo newInfo,GameTestRunner runner){release();}
        });
        return p;
    }
    private static net.minecraft.world.level.block.Block machineBlock(String path){
        var key=ResourceLocation.parse("gt6modern:machine/"+path);var block=BuiltInRegistries.BLOCK.get(key);
        requireFixture(BuiltInRegistries.BLOCK.getKey(block).equals(key),"actual registered machine "+key);return block;
    }
    private static void placeFixture(GameTestHelper h,BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
        h.getLevel().setBlockAndUpdate(pos,state);
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side){
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static long receive(GameTestHelper h,BlockPos pos,Direction side,EnergyPacket offer,boolean simulate){
        var p=port(h,pos,side);return p==null?0:p.receive(offer,simulate).acceptedPackets();
    }
    private static EnergyPacket eu(long size,long count){return new EnergyPacket(StarterEnergyTypes.ELECTRICITY,size,count);}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void observe(List<String> issues,boolean truth,String label){if(!truth)issues.add(label);}
    private static void requireFixture(boolean truth,String label){
        if(!truth){System.out.println("B03_TRANSFORMER_FIXTURE_BLOCKED "+label);throw new GameTestAssertException("FIXTURE_BLOCKED: "+label);}
    }
    private static void finish(int id,String stage,List<String> issues,List<String> blocked){
        var result=!issues.isEmpty()?"RED":blocked.isEmpty()?"PASS":"COVERAGE_BLOCKED";
        System.out.println("B03_TRANSFORMER_DIAGNOSTIC_SUMMARY id="+id+" stage="+stage+" issues="+issues+" blocked="+blocked+" result="+result);
        if(!issues.isEmpty()||!blocked.isEmpty())throw new GameTestAssertException(result+" "+issues+" "+blocked);
    }
}
