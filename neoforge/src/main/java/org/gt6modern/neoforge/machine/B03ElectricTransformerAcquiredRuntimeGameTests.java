// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B03SolidMetalBurningBoxAcquisitionGameTests.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Canonical source workbench output itself pays the placement and runs the calibrated normal Transformer route. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricTransformerAcquiredRuntimeGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final int[] CABLES = {28069,28069,28369,28717,29019,29267,29516,29966,29966};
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

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10040EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10041EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10042EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10043EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10044EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,4);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10045EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,5);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10046EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,6);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10047EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,7);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void transformer10048EarnedSourcePaymentPlacementAndFourPackets(GameTestHelper h){earned(h,8);}
    private static final String[] CASINGS={"tin_alloy","steel_galvanized","aluminium","stainless_steel","chromium",
        "titanium","iridium","osmium_elemental","trinitanium"};

    private static ItemStack wire(int id){
        var key=ResourceLocation.parse("gt6modern:transport/electric_wire/"+id);var item=BuiltInRegistries.ITEM.get(key);
        requireFixture(BuiltInRegistries.ITEM.getKey(item).equals(key),"registered physical bare wire "+key);
        return new ItemStack(item);
    }
    private static List<ItemStack> canonical(ServerPlayer actor,int tier){
        int w=tier<3?28350:28400,x=tier<3?28353:28403;
        return List.of(wire(w),form("iron","plate_double"),wire(w),wire(x),form(CASINGS[tier],"casing_machine"),
            tool(actor,"iron_wirecutter"),wire(w),form("iron","plate_double"),wire(w));
    }
    private static void earned(GameTestHelper h,int tier) {
        int id=10040+tier;
        var target=at(h,7,3,4);
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        EnergyConverterBlockEntity host;
        try {
            requireFixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
                &&actor.mayBuild()&&actor.connection!=null,"ordinary connected noncreative survival actor");
            var menu=bench(h,actor);var grid=canonical(actor,tier);
            requireFixture(grid.stream().allMatch(s->!s.isEmpty()&&s.getCount()==1),"all registered source physical inputs");
            var paid=take(actor,menu,"machine/energy_converter/"+id,grid,Map.of(5,400));
            System.out.println("B03_TRANSFORMER_EARNED_WORKBENCH id="+id+" output=1 components=8 wirecutterWear=400 repeatFreeTake=false");
            actor.closeContainer();
            host=placeTarget(h,actor,target,tier,Direction.UP,paid);
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
        Direction outputFace=new Direction[]{Direction.EAST,Direction.WEST,Direction.NORTH,Direction.SOUTH,Direction.DOWN}[tier%5];
        var route=route(h,target.relative(outputFace),outputFace.getOpposite(),tier,false);
        var control=route(h,at(h,1,3,4),outputFace.getOpposite(),tier,true);
        long expected=4*(V[tier]-1);long[] paymentTick={0};boolean[] observed={false};
        h.startSequence().thenIdle(25).thenExecute(()->calibrateRoute(h,control,4))
            .thenIdle(2).thenExecute(()->{
                boolean independentStable=control.directControls().stream().allMatch(s->
                    s.units()-control.baselinePerSink()==control.voltage()-control.loss());
                requireFixture(control.units()==expected&&independentStable&&control.cable().energyRuntime().state().burnCounter()==0
                    &&control.calibratedReceiversFull()&&control.calibratedDirectReceiversFull(),
                    "independently calibrated actual natural receiver retention");
                verifyEmptyRoute(h,route,4);
                require(org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime.connectsTo(h.getLevel(),route.root(),route.input()),
                    "actual earned source route projection");
                require(host.storageEnergy()==0&&host.totalEmittedUnits()==0,"new earned host initially empty");
                long sim=receive(h,target,Direction.UP,eu(V[tier+1],1),true);
                require(sim==1&&host.storageEnergy()==0,"simulation must not debit earned host");
                long actual=receive(h,target,Direction.UP,eu(V[tier+1],1),false);
                require(actual==1&&host.storageEnergy()==V[tier+1],"earned front actual high packet payment");
                paymentTick[0]=h.getLevel().getGameTime();
                System.out.println("B03_TRANSFORMER_EARNED_PAYMENT id="+id+" high="+V[tier+1]+" actual="+actual+
                    " storage="+host.storageEnergy()+" low="+V[tier]+" face="+outputFace);
            }).thenIdle(1).thenExecute(()->{
                observed[0]=sample(h,route,4,paymentTick[0],"earned-first");
                require(host.totalEmittedUnits()==V[tier+1]&&host.storageEnergy()==0&&route.units()==expected
                    &&route.calibratedReceiversFull(),
                    "earned actual four low packets and exact retained debit");
            }).thenIdle(1).thenExecute(()->{
                observed[0]|=sample(h,route,4,paymentTick[0],"earned-second");
                requireFixture(observed[0],"actual root four packet sizes observed");
                require(host.totalEmittedUnits()==V[tier+1]&&host.storageEnergy()==0&&route.units()==expected
                    &&route.calibratedReceiversFull(),
                    "no repeated unpaid earned emission");
                require(route.cable().energyRuntime().state().burnCounter()==0,"no earned route burn");
                System.out.println("B03_TRANSFORMER_EARNED_SUMMARY id="+id+" paidWorkbench=1 placed=1 high="+V[tier+1]+
                    " emitted="+host.totalEmittedUnits()+" low="+V[tier]+" packets=4 loss=1 retainedDelta="+route.units()+
                    " buffer="+host.storageEnergy()+" noRepeat=true result=PASS");
            }).thenSucceed();
    }
    private static Route route(GameTestHelper h,BlockPos root,Direction input,int voltageTier,boolean calibration) {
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
        boolean calibratedHigh=voltageTier>4;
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

    private static EnergyConverterBlockEntity placeTarget(GameTestHelper h,ServerPlayer player,BlockPos pos,int tier,Direction front,ItemStack stack) {
        var block=(EnergyConverterBlock)machineBlock("energy_converter/"+(10040+tier));
        require(stack.is(block.asItem())&&stack.getCount()==1,"exact paid workbench stack");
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
        require(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).place(new BlockPlaceContext(player,
            InteractionHand.MAIN_HAND,stack,hit)).consumesAction()&&stack.isEmpty()&&player.getMainHandItem().isEmpty(),"physical earned survival placement1→0");
        h.getLevel().setBlockAndUpdate(support,Blocks.AIR.defaultBlockState());
        require(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"registered target host");
        var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        require(((EnergyConverterBlock)host.getBlockState().getBlock()).entry().legacyId()==10040+tier
            &&host.getBlockState().getValue(BlockStateProperties.FACING)==front&&host.inputRecommended()==V[tier+1],
            "actual physical target identity/facing/nominal rate");
        System.out.println("B03_TRANSFORMER_PLACEMENT id="+(10040+tier)+" physicalFront="+front+" earned=true before=1 after=0");
        return host;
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
    private static void requireFixture(boolean truth,String label){
        if(!truth){System.out.println("B03_TRANSFORMER_EARNED_FIXTURE_BLOCKED "+label);throw new GameTestAssertException("FIXTURE_BLOCKED: "+label);}
    }
}
