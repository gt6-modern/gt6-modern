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
import net.minecraft.world.level.block.Block;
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

/** Disconnected endpoint, independent downstream, and physical metadata coverage are separate observations. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LongDistanceTransformerLinkedRuntimeDiagnosticGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final long[] H={2048,8192,32768,131072,524288};
    private static final Direction FRONT=Direction.UP;
    private static final ResourceLocation WIRE=ResourceLocation.parse("gt6modern:longdistwire_01");
    private record Probe(EnergyConverterBlockEntity host,Direction side,EnergyPacket packet) {}
    private record Downstream(BlockPos pos,EnergyConverterBlockEntity host,Direction front) {}
    private record SignedReceiver(BlockPos pos,MachineBlockEntity host,int sign) {}

    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10064ActualDisconnectedEndpointDiagnostic(GameTestHelper h){disconnected(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10065ActualDisconnectedEndpointDiagnostic(GameTestHelper h){disconnected(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10066ActualDisconnectedEndpointDiagnostic(GameTestHelper h){disconnected(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10067ActualDisconnectedEndpointDiagnostic(GameTestHelper h){disconnected(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10068ActualDisconnectedEndpointDiagnostic(GameTestHelper h){disconnected(h,4);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void longDistance2048ActualIndependentDownstreamControl(GameTestHelper h){downstream(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void longDistance8192ActualIndependentDownstreamControl(GameTestHelper h){downstream(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void longDistance32768ActualIndependentDownstreamControl(GameTestHelper h){downstream(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void longDistance131072ActualIndependentDownstreamControl(GameTestHelper h){downstream(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void longDistance524288ActualIndependentDownstreamControl(GameTestHelper h){downstream(h,4);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistanceActualPaidWireMetadataTopologyDiagnostic(GameTestHelper h){metadata(h);}

    private static void disconnected(GameTestHelper h,int tier) {
        int id=10064+tier;
        long voltage=H[tier];
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        var probes=new ArrayList<Probe>();
        try {
            verifyActor(actor);
            // Every actual offered side/sign has a different paid physical host;
            // an erroneous stored balance must not contaminate the next probe.
            for(Direction side:Direction.values()) for(int sign:new int[]{1,-1}) {
                var host=isolatedEndpoint(h,actor,gridPos(h,probes.size()),id,FRONT,voltage);
                probes.add(new Probe(host,side,eu(sign*voltage)));
            }
            for(var side:List.of(FRONT,FRONT.getOpposite())) {
                var wrong=isolatedEndpoint(h,actor,gridPos(h,probes.size()),id,FRONT,voltage);
                probes.add(new Probe(wrong,side,new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION,voltage,1)));
            }
            var unsided=isolatedEndpoint(h,actor,gridPos(h,probes.size()),id,FRONT,voltage);
            probes.add(new Probe(unsided,null,eu(voltage)));
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
        List<String> issues=new ArrayList<>();
        int[] wrongActual={0},wrongSimulated={0};
        h.startSequence().thenIdle(25).thenExecute(()->{
            var first=probes.getFirst().host();
            // Actual native sided advertisement is an independent observation; no
            // imaginary connected target, no reliance on generic storage as a fixture.
            for(Direction side:Direction.values()) {
                boolean emits=first.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side);
                boolean expected=side==FRONT.getOpposite();
                System.out.println("B03_LONG_DISTANCE_DISCONNECTED_FACE id="+id+" side="+side
                    +" actualOutputAdvertised="+emits+" sourceBackOutput="+expected);
                if(emits!=expected)issues.add("output advertisement "+side);
            }
            for(var p:probes) {
                var host=p.host();
                var pos=host.getBlockPos();
                assertIsolation(h,pos);
                fixture(host.storageEnergy()==0&&host.totalEmittedUnits()==0,"empty independent disconnected host "+pos);
                var cap=port(h,pos,p.side());
                long sim=cap==null?0:cap.receive(p.packet(),true).acceptedPackets();
                long afterSim=host.storageEnergy();
                long actual=cap==null?0:cap.receive(p.packet(),false).acceptedPackets();
                long retained=host.storageEnergy();
                System.out.println("B03_LONG_DISTANCE_DISCONNECTED_PROBE id="+id+" pos="+pos+" side="+p.side()
                    +" offeredType="+p.packet().energyType()+" signedSize="+p.packet().signedSize()
                    +" capability="+(cap!=null)+" simulated="+sim+" afterSimulation="+afterSim
                    +" actual="+actual+" retained="+retained+" emitted="+host.totalEmittedUnits());
                if(sim!=0)wrongSimulated[0]++;
                if(actual!=0)wrongActual[0]++;
                if(sim!=0||afterSim!=0||actual!=0||retained!=0||host.totalEmittedUnits()!=0)
                    issues.add("disconnected offer "+p.side()+" "+p.packet().signedSize()+" "+p.packet().energyType());
            }
        }).thenIdle(3).thenExecute(()->{
            long stored=0,emitted=0;
            for(var p:probes) {
                var host=p.host();
                assertIsolation(h,host.getBlockPos());
                stored+=host.storageEnergy();emitted+=host.totalEmittedUnits();
                if(host.storageEnergy()!=0||host.totalEmittedUnits()!=0)issues.add("natural disconnected state "+p.side());
                System.out.println("B03_LONG_DISTANCE_DISCONNECTED_NATURAL id="+id+" pos="+host.getBlockPos()
                    +" side="+p.side()+" retained="+host.storageEnergy()+" emitted="+host.totalEmittedUnits());
            }
            String result=issues.isEmpty()?"PASS":"SOURCE_RED";
            System.out.println("B03_LONG_DISTANCE_DISCONNECTED_SUMMARY id="+id+" legalSize="+voltage
                +" actualPaidPlacements="+probes.size()+" independentSignedSideOffers=12 wrongType=2 unsided=1"
                +" nonzeroSimulated="+wrongSimulated[0]+" nonzeroActual="+wrongActual[0]
                +" retainedTotal="+stored+" emittedTotal="+emitted+" result="+result+" issues="+issues);
            if(!issues.isEmpty())throw new GameTestAssertException("SOURCE_RED disconnected endpoint "+id+": "+issues);
        }).thenSucceed();
    }

    private static void downstream(GameTestHelper h,int tier) {
        long voltage=H[tier],baseline=voltage+64,delivered=voltage-64;
        var ordinary=ordinary(h,at(h,7,4,4),Direction.UP,10043+tier,voltage);
        var signed=new ArrayList<SignedReceiver>();
        if(tier<=1) {
            signed.add(mixer(h,at(h,2,4,10),20354+tier,voltage,1));
            signed.add(mixer(h,at(h,8,4,10),20354+tier,voltage,-1));
        }
        h.startSequence().thenIdle(25).thenExecute(()->{
            prepay(h,ordinary,voltage,baseline);
            for(var receiver:signed) {
                var runtime=receiver.host().basicProcessing();
                var cap=port(h,receiver.pos(),Direction.DOWN);
                fixture(cap!=null&&runtime.energyBuffer().storedUnits()==0&&runtime.energyBuffer().lastSign()==0,
                    "empty independently registered signed receiver");
                var packet=eu(receiver.sign()*delivered);
                var sim=cap.receive(packet,true);
                fixture(sim.acceptedPackets()==1&&!sim.overcharged()&&runtime.energyBuffer().storedUnits()==0
                    &&runtime.energyBuffer().lastSign()==0,"actual signed simulation no debit");
                var actual=cap.receive(packet,false);
                System.out.println("B03_LONG_DISTANCE_SIGN_DIRECT voltage="+voltage+" pos="+receiver.pos()
                    +" actualSignedSize="+packet.signedSize()+" actual="+actual.acceptedPackets()
                    +" retained="+runtime.energyBuffer().storedUnits()+" lastSign="+runtime.energyBuffer().lastSign());
                fixture(actual.acceptedPackets()==1&&!actual.overcharged()
                    &&runtime.energyBuffer().storedUnits()==delivered&&runtime.energyBuffer().lastSign()==receiver.sign(),
                    "actual independent rated signed receiver");
            }
        }).thenIdle(3).thenExecute(()->{
            retain(ordinary,baseline,"natural baseline");
            var cap=port(h,ordinary.pos(),ordinary.front());
            fixture(cap!=null&&cap.receive(eu(delivered),true).acceptedPackets()==1
                &&ordinary.host().storageEnergy()==baseline,"actual H-64 simulation no debit");
            long count=cap.receive(eu(delivered),false).acceptedPackets();
            System.out.println("B03_LONG_DISTANCE_DIRECT_ACTUAL voltage="+voltage+" baseline="+baseline
                +" actual="+count+" retained="+ordinary.host().storageEnergy()
                +" delta="+(ordinary.host().storageEnergy()-baseline)+" emitted="+ordinary.host().totalEmittedUnits());
            fixture(count==1,"actual direct H-64 count");
            retain(ordinary,2*voltage,"actual direct payment");
        }).thenIdle(3).thenExecute(()->{
            retain(ordinary,2*voltage,"natural final");
            for(var receiver:signed) {
                var energy=receiver.host().basicProcessing().energyBuffer();
                fixture(energy.storedUnits()==delivered&&energy.lastSign()==receiver.sign(),
                    "actual signed receiver natural idle retention");
                System.out.println("B03_LONG_DISTANCE_SIGN_NATURAL voltage="+voltage+" pos="+receiver.pos()
                    +" retained="+energy.storedUnits()+" lastSign="+energy.lastSign());
            }
            String signCoverage=signed.isEmpty()?"SIGN_COVERAGE_BLOCKED":"DIRECT_POSITIVE_NEGATIVE_PASS";
            System.out.println("B03_LONG_DISTANCE_DOWNSTREAM_SUMMARY voltage="+voltage+" baseline="+baseline
                +" directActual=1 retained="+ordinary.host().storageEnergy()+" retainedDelta="+delivered
                +" noRepeat=true emitted=0 signCoverage="+signCoverage+" result=PASS");
        }).thenSucceed();
    }

    private static void metadata(GameTestHelper h) {
        long voltage=H[0];
        var sourcePos=at(h,4,4,7);
        var targetPos=sourcePos.east(4);
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        var wire=registered(WIRE);
        var segments=new ArrayList<BlockPos>();
        EnergyConverterBlockEntity source,target;
        try {
            verifyActor(actor);
            source=isolatedEndpoint(h,actor,sourcePos,10064,Direction.WEST,voltage);
            target=isolatedEndpoint(h,actor,targetPos,10064,Direction.WEST,voltage);
            for(int i=1;i<=3;i++) {
                var pos=sourcePos.east(i);
                empty(h,pos);
                var stack=new ItemStack(wire.asItem());
                fixture(!stack.isEmpty()&&stack.getCount()==1&&BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(WIRE),
                    "exact actual long-distance wire block item");
                System.out.println("B03_LONG_DISTANCE_METADATA_STACK pos="+pos+" key="+WIRE
                    +" components="+stack.getComponents()+" patch="+stack.getComponentsPatch());
                placePaid(h,actor,pos,Direction.DOWN,wire,stack,false);
                segments.add(pos);
            }
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
        // Adjacent target BACK ordinary receiver and an independent direct control
        // have actual source-correct payment; they do not substitute for the missing wire metadata.
        var recipient=ordinary(h,targetPos.east(),Direction.WEST,10043,voltage);
        var independent=ordinary(h,at(h,3,4,12),Direction.UP,10043,voltage);
        h.startSequence().thenIdle(25).thenExecute(()->{
            prepay(h,recipient,voltage,voltage+64);
            prepay(h,independent,voltage,voltage+64);
        }).thenIdle(3).thenExecute(()->{
            retain(recipient,voltage+64,"actual target neighbor baseline");
            retain(independent,voltage+64,"independent natural baseline");
            var cap=port(h,independent.pos(),independent.front());
            fixture(cap!=null&&cap.receive(eu(voltage-64),true).acceptedPackets()==1
                &&independent.host().storageEnergy()==voltage+64,"independent linked-size simulation");
            fixture(cap.receive(eu(voltage-64),false).acceptedPackets()==1,"independent linked-size actual control");
            retain(independent,2*voltage,"independently paid linked-size control");
        }).thenIdle(3).thenExecute(()->{
            retain(independent,2*voltage,"independent control natural retention");
            retain(recipient,voltage+64,"untouched target neighbor natural retention");
            fixture(source.getBlockState().getValue(BlockStateProperties.FACING)==Direction.WEST
                &&target.getBlockState().getValue(BlockStateProperties.FACING)==Direction.WEST
                &&source.getBlockPos().east().equals(segments.getFirst())
                &&target.getBlockPos().west().equals(segments.getLast()),"physical source BACK / target FRONT geometry");
            var blockKeys=BuiltInRegistries.BLOCK.keySet().stream()
                .filter(k->k.getNamespace().equals("gt6modern")&&k.getPath().contains("longdistwire")).sorted().toList();
            var itemKeys=BuiltInRegistries.ITEM.keySet().stream()
                .filter(k->k.getNamespace().equals("gt6modern")&&k.getPath().contains("longdistwire")).sorted().toList();
            int states=wire.getStateDefinition().getPossibleStates().size();
            boolean singleCarrier=blockKeys.equals(List.of(WIRE))&&itemKeys.equals(List.of(WIRE))&&states==1;
            for(var pos:segments) {
                fixture(h.getLevel().hasChunkAt(pos),"actual loaded physical wire");
                var state=h.getLevel().getBlockState(pos);
                fixture(state.getBlock()==wire,"actual paid wire persisted "+pos);
                boolean noEntity=h.getLevel().getBlockEntity(pos)==null;
                var directions=java.util.Arrays.stream(Direction.values())
                    .filter(side->port(h,pos,side)!=null).toList();
                singleCarrier&=state.getProperties().isEmpty()&&noEntity&&directions.isEmpty();
                System.out.println("B03_LONG_DISTANCE_METADATA_SEGMENT pos="+pos+" registry="+BuiltInRegistries.BLOCK.getKey(wire)
                    +" class="+wire.getClass().getName()+" actualState="+state+" properties="+state.getProperties()
                    +" blockEntityPresent="+!noEntity+" nativePorts="+directions);
            }
            // Any unexpected registered representation requires source mapping
            // confirmation before it can be called a valid graph.
            fixture(singleCarrier,"unexpected wire state/variant/entity or native ports; source metadata mapping not yet verified");
            System.out.println("B03_LONG_DISTANCE_METADATA_SUMMARY physicalPaidSegments="+segments.size()
                +" physicalPaidEndpoints=2 source="+sourcePos+" target="+targetPos+" nominal="+voltage
                +" blockVariants="+blockKeys+" itemVariants="+itemKeys+" possibleStates="+states
                +" observedSingleCarrier="+singleCarrier+" independentControlRetained="+independent.host().storageEnergy()
                +" targetNeighborRetained="+recipient.host().storageEnergy()
                +" sourceStored="+source.storageEnergy()+" targetStored="+target.storageEnergy()
                +" connectedOfferPerformed=false result=METADATA_LINK_COVERAGE_BLOCKED");
            // Actual observation: one registered carrier with one possible state,
            // no block entity and no sided native capability. A default state
            // alone cannot represent and distinguish the sixteen legacy identities.
            throw new GameTestAssertException("METADATA_LINK_COVERAGE_BLOCKED: actual one-state carrier with no proven source metadata mapping; "
                +"linked transfer, sign, loss, same-rating mismatch and distance not asserted");
        }).thenSucceed();
    }

    private static Block registered(ResourceLocation key) {
        var block=BuiltInRegistries.BLOCK.get(key);
        fixture(BuiltInRegistries.BLOCK.getKey(block).equals(key),"actual registered block "+key);
        return block;
    }
    private static Block machine(String family,int id) {
        return registered(ResourceLocation.parse("gt6modern:machine/"+family+"/"+id));
    }
    private static EnergyConverterBlockEntity isolatedEndpoint(GameTestHelper h,ServerPlayer actor,BlockPos pos,
                                                                 int id,Direction front,long voltage) {
        for(var side:Direction.values())empty(h,pos.relative(side));
        empty(h,pos);
        var block=machine("energy_converter",id);
        placePaid(h,actor,pos,front,block,new ItemStack(block.asItem()),true);
        assertIsolation(h,pos);
        fixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual endpoint block entity");
        var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(block instanceof EnergyConverterBlock converter&&converter.entry().legacyId()==id
            &&host.inputRecommended()==voltage,"exact supplied endpoint identity/rating "+id);
        return host;
    }
    private static void placePaid(GameTestHelper h,ServerPlayer actor,BlockPos pos,Direction supportSide,
                                  Block block,ItemStack stack,boolean oriented) {
        var support=pos.relative(supportSide);
        fixture(h.getLevel().hasChunkAt(pos)&&h.getLevel().getBlockState(pos).isAir()
            &&stack.is(block.asItem())&&stack.getCount()==1,"actual supplied placement cell/one physical item "+pos);
        h.getLevel().setBlockAndUpdate(support,Blocks.STONE.defaultBlockState());
        actor.setPos(pos.getCenter().add(0,0,2));actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var clicked=supportSide.getOpposite();
        var hit=new BlockHitResult(Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5),
            clicked,support,false);
        fixture(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).place(new BlockPlaceContext(
            actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()&&stack.isEmpty()&&actor.getMainHandItem().isEmpty(),
            "actual noncreative supplied paid BlockItem placement1→0 "+pos);
        if(oriented)empty(h,support);
        var actual=h.getLevel().getBlockState(pos);
        fixture(actual.getBlock()==block&&(!oriented||actual.getValue(BlockStateProperties.FACING)==supportSide),
            "actual physical identity/orientation "+pos);
        System.out.println("B03_LONG_DISTANCE_PHY_PLACEMENT pos="+pos+" registry="+BuiltInRegistries.BLOCK.getKey(block)
            +" supplied=true actualConsumed=1 state="+actual);
    }
    private static Downstream ordinary(GameTestHelper h,BlockPos pos,Direction front,int id,long voltage) {
        for(var side:Direction.values())if(side!=front)empty(h,pos.relative(side));
        empty(h,pos);
        var block=machine("energy_converter",id);
        h.getLevel().setBlockAndUpdate(pos,block.defaultBlockState().setValue(BlockStateProperties.FACING,front));
        fixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual ordinary Transformer receiver");
        var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(host.isElectricTransformer()&&host.transformerAcceptsFrom(front)&&host.inputRecommended()==voltage
            &&host.storageCapacity()==2*voltage,"source-correct ordinary downstream rated FRONT");
        for(var side:Direction.values())if(side!=front)fixture(port(h,pos.relative(side),side.getOpposite())==null,
            "isolated ordinary nonfront output");
        return new Downstream(pos,host,front);
    }
    private static SignedReceiver mixer(GameTestHelper h,BlockPos pos,int id,long voltage,int sign) {
        empty(h,pos);
        for(var side:Direction.values())empty(h,pos.relative(side));
        var block=machine("basic_processing",id);
        h.getLevel().setBlockAndUpdate(pos,block.defaultBlockState());
        fixture(h.getLevel().getBlockEntity(pos) instanceof MachineBlockEntity,"actual Mixer registered physical fixture");
        var host=(MachineBlockEntity)h.getLevel().getBlockEntity(pos);
        var runtime=host.basicProcessing();
        fixture(runtime!=null&&runtime.config().acceptedEnergyType().equals(StarterEnergyTypes.ELECTRICITY)
            &&runtime.config().recommendedInputUnits()==voltage&&runtime.config().minimumInputUnits()<=voltage-64
            &&port(h,pos,Direction.DOWN)!=null,"actual rated signed receiver bottom port");
        return new SignedReceiver(pos,host,sign);
    }
    private static void prepay(GameTestHelper h,Downstream r,long voltage,long baseline) {
        var cap=port(h,r.pos(),r.front());
        fixture(r.host().storageEnergy()==0&&r.host().totalEmittedUnits()==0&&r.host().storageCapacity()==2*voltage
            &&cap!=null&&cap.receive(eu(baseline),true).acceptedPackets()==1&&r.host().storageEnergy()==0,
            "actual downstream H+64 simulation no debit");
        long count=cap.receive(eu(baseline),false).acceptedPackets();
        System.out.println("B03_LONG_DISTANCE_DOWNSTREAM_PREPAY pos="+r.pos()+" voltage="+voltage
            +" simulated=1 actual="+count+" retained="+r.host().storageEnergy());
        fixture(count==1,"actual downstream H+64 paid");
        retain(r,baseline,"actual baseline");
    }
    private static void retain(Downstream r,long expected,String stage) {
        System.out.println("B03_LONG_DISTANCE_DOWNSTREAM_RETENTION stage="+stage+" pos="+r.pos()
            +" expected="+expected+" retained="+r.host().storageEnergy()+" emitted="+r.host().totalEmittedUnits());
        fixture(r.host().storageEnergy()==expected&&r.host().totalEmittedUnits()==0,"actual downstream retention "+stage);
    }
    private static void verifyActor(ServerPlayer actor) {
        fixture(actor.getClass()==ServerPlayer.class&&!actor.isCreative()&&!actor.isSpectator()
            &&actor.mayBuild()&&actor.connection!=null,"ordinary connected survival actor");
    }
    private static void assertIsolation(GameTestHelper h,BlockPos pos) {
        for(var side:Direction.values())fixture(h.getLevel().hasChunkAt(pos.relative(side))
            &&h.getLevel().getBlockState(pos.relative(side)).isAir(),"actual no-target isolated six-neighbor endpoint "+pos+" "+side);
    }
    private static void empty(GameTestHelper h,BlockPos pos) {
        fixture(h.getLevel().hasChunkAt(pos),"actual loaded fixture cell "+pos);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side) {
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static EnergyPacket eu(long signedSize){return new EnergyPacket(StarterEnergyTypes.ELECTRICITY,signedSize,1);}
    private static BlockPos gridPos(GameTestHelper h,int index){return at(h,2+4*(index%4),4,2+4*(index/4));}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void fixture(boolean truth,String reason) {
        if(!truth) {
            System.out.println("B03_LONG_DISTANCE_LINK_FIXTURE_BLOCKED "+reason);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+reason);
        }
    }
}
