// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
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

/** Disconnected endpoint and inert old paid world-save retention; not a linked-transfer test. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03LongDistanceTransformerDisconnectedEndpointGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final long[] H={2048,8192,32768,131072,524288};
    private static final Direction FRONT=Direction.UP;
    private static final String CONVERTER_DATA="gt6modern_energy_converter";
    // Captured from actual #1101 paid physical DOWN hosts in their saved raw regions.
    // Empty NBT root name is normalized; the compound payload bytes are not edited.
    private static final String[] ACTUAL_V1_ROOT={
        "CgAAAwAOc2NoZW1hX3ZlcnNpb24AAAABAwAEbW9kZQAAAAADABBvdmVybG9hZF9zdHJpa2VzAAAAAAEAB3N0b3BwZWQABAANdG90YWxfZW1pdHRlZAAAAAAAAAAACAAKbWFjaGluZV9pZAAoZ3Q2bW9kZXJuOm1hY2hpbmUvZW5lcmd5X2NvbnZlcnRlci8xMDA2NAQAB3N0b3JhZ2UAAAAAAAAIAAA=",
        "CgAAAwAOc2NoZW1hX3ZlcnNpb24AAAABAwAEbW9kZQAAAAADABBvdmVybG9hZF9zdHJpa2VzAAAAAAEAB3N0b3BwZWQABAANdG90YWxfZW1pdHRlZAAAAAAAAAAACAAKbWFjaGluZV9pZAAoZ3Q2bW9kZXJuOm1hY2hpbmUvZW5lcmd5X2NvbnZlcnRlci8xMDA2NQQAB3N0b3JhZ2UAAAAAAAAgAAA=",
        "CgAAAwAOc2NoZW1hX3ZlcnNpb24AAAABAwAEbW9kZQAAAAADABBvdmVybG9hZF9zdHJpa2VzAAAAAAEAB3N0b3BwZWQABAANdG90YWxfZW1pdHRlZAAAAAAAAAAACAAKbWFjaGluZV9pZAAoZ3Q2bW9kZXJuOm1hY2hpbmUvZW5lcmd5X2NvbnZlcnRlci8xMDA2NgQAB3N0b3JhZ2UAAAAAAACAAAA=",
        "CgAAAwAOc2NoZW1hX3ZlcnNpb24AAAABAwAEbW9kZQAAAAADABBvdmVybG9hZF9zdHJpa2VzAAAAAAEAB3N0b3BwZWQABAANdG90YWxfZW1pdHRlZAAAAAAAAAAACAAKbWFjaGluZV9pZAAoZ3Q2bW9kZXJuOm1hY2hpbmUvZW5lcmd5X2NvbnZlcnRlci8xMDA2NwQAB3N0b3JhZ2UAAAAAAAIAAAA=",
        "CgAAAwAOc2NoZW1hX3ZlcnNpb24AAAABAwAEbW9kZQAAAAADABBvdmVybG9hZF9zdHJpa2VzAAAAAAEAB3N0b3BwZWQABAANdG90YWxfZW1pdHRlZAAAAAAAAAAACAAKbWFjaGluZV9pZAAoZ3Q2bW9kZXJuOm1hY2hpbmUvZW5lcmd5X2NvbnZlcnRlci8xMDA2OAQAB3N0b3JhZ2UAAAAAAAgAAAA="
    };
    private static final String[] ACTUAL_V1_ROOT_SHA={
        "09228f821cb834918ed95de1d3b9b87fc24756d14016999e62444457384883d9",
        "4144fedbaf8c6ae24409aea8ddedcc67590fc0c2656931de74632494825ae47c",
        "8326c12dbd09bd3306f1f2d34324bd2339b704e87d4918561791df6a3d2ac202",
        "d977f6975d290e9fa14fcb03c2d80dfdc7930b000da9837ac9908c671fb0924c",
        "f9b40a797dd70d63475ab72dbc205a4cbbf82926b9cade9d3757301547738740"
    };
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
    public void longDistance10064ActualPaidV1EscrowMigration(GameTestHelper h){migrated(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10065ActualPaidV1EscrowMigration(GameTestHelper h){migrated(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10066ActualPaidV1EscrowMigration(GameTestHelper h){migrated(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10067ActualPaidV1EscrowMigration(GameTestHelper h){migrated(h,3);}
    @GameTest(template=TEMPLATE,timeoutTicks=300)
    public void longDistance10068ActualPaidV1EscrowMigration(GameTestHelper h){migrated(h,4);}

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
                if(host.storageCapacity()!=0)issues.add("active source capacity "+p.side());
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
            // The real native handler must remain safe even if retained while the
            // unchanged physical host faces a different side. No source tool is claimed.
            var cachedHost=probes.getFirst().host();
            var cached=port(h,cachedHost.getBlockPos(),FRONT);
            h.getLevel().setBlockAndUpdate(cachedHost.getBlockPos(),cachedHost.getBlockState()
                .setValue(BlockStateProperties.FACING,Direction.NORTH));
            fixture(h.getLevel().getBlockEntity(cachedHost.getBlockPos())==cachedHost,"same cached handler physical host");
            if(cached!=null&&(cached.receive(eu(voltage),true).acceptedPackets()!=0
                ||cached.receive(eu(voltage),false).acceptedPackets()!=0))issues.add("cached now-wrong input admitted");
            for(var side:Direction.values())if(cachedHost.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,side)
                !=(side==Direction.SOUTH))issues.add("changed-facing source output advertisement "+side);
            if(cachedHost.storageEnergy()!=0||cachedHost.totalEmittedUnits()!=0)issues.add("cached host debit");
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

    private static void migrated(GameTestHelper h,int tier) {
        int id=10064+tier;
        long voltage=H[tier];
        var sourcePos=at(h,7,4,7);
        var actor=B04FilterTestSupport.player(h,at(h,1,1,1));
        final EnergyConverterBlockEntity[] source={null};
        try {
            verifyActor(actor);
            source[0]=isolatedEndpoint(h,actor,sourcePos,id,FRONT,voltage);
        } finally {
            B04FilterTestSupport.closePlayer(actor);
        }
        // Neither adjacent native receiver is a legacy wire/linked target.
        // Each is actually charged first and remains able to take one more H.
        var front=ordinary(h,sourcePos.above(),Direction.DOWN,10043+tier,voltage);
        var back=ordinary(h,sourcePos.below(),Direction.UP,10043+tier,voltage);
        var independent=ordinary(h,at(h,2,4,12),Direction.UP,10043+tier,voltage);
        var old=capturedV1(tier);
        h.startSequence().thenIdle(25).thenExecute(()->{
            prepay(h,front,voltage,voltage);
            prepay(h,back,voltage,voltage);
            prepay(h,independent,voltage,voltage);
        }).thenIdle(3).thenExecute(()->{
            for(var r:List.of(front,back,independent)) {
                retain(r,voltage,"actual ordinary migration control baseline");
                var cap=port(h,r.pos(),r.front());
                fixture(cap!=null&&cap.receive(eu(voltage),true).acceptedPackets()==1
                    &&r.host().storageEnergy()==voltage,"actual room for a local nominal packet");
            }
            fixture(port(h,independent.pos(),independent.front()).receive(eu(voltage),false).acceptedPackets()==1,
                "independent actual nominal payment control");
            retain(independent,2*voltage,"actual independent positive");
            var host=source[0];
            assertActiveEmpty(host,"fresh source before captured v1 load");
            var input=new CompoundTag();
            input.put(CONVERTER_DATA,old.copy());
            host.loadAdditional(input,h.getLevel().registryAccess());
            assertEscrow(h,host,id,voltage,"actual old v1 migration");
            offerNoTarget(h,host,voltage);
            assertEscrow(h,host,id,voltage,"after new rejected offers");
        }).thenIdle(3).thenExecute(()->{
            var current=source[0];
            retain(front,voltage,"natural old front receiver not paid");
            retain(back,voltage,"natural source back receiver not paid");
            retain(independent,2*voltage,"independent receiver natural retention");
            assertEscrow(h,current,id,voltage,"natural retained inert escrow");
            var snapshot=current.saveWithoutMetadata(h.getLevel().registryAccess());
            var state=current.getBlockState();
            h.getLevel().removeBlockEntity(sourcePos);
            var restored=new EnergyConverterBlockEntity(sourcePos,state);
            restored.loadAdditional(snapshot,h.getLevel().registryAccess());
            h.getLevel().setBlockEntity(restored);
            fixture(h.getLevel().getBlockEntity(sourcePos)==restored,"actual installed same-identity reconstruction");
            source[0]=restored;
            assertEscrow(h,restored,id,voltage,"actual reconstructed escrow");
            var once=restored.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound(CONVERTER_DATA);
            product(once.equals(snapshot.getCompound(CONVERTER_DATA)),"same observed converter snapshot after reconstruction");
            // Re-loading the exact new save may not migrate or add the old magnitude twice.
            restored.loadAdditional(snapshot,h.getLevel().registryAccess());
            var twice=restored.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound(CONVERTER_DATA);
            product(twice.equals(once),"identity-bound escrow re-read idempotent");
            assertEscrow(h,restored,id,voltage,"repeated new payload load");
            offerNoTarget(h,restored,voltage);
        }).thenIdle(3).thenExecute(()->{
            retain(front,voltage,"post-reconstruction no emission front");
            retain(back,voltage,"post-reconstruction no emission back");
            retain(independent,2*voltage,"actual positive unaffected");
            assertEscrow(h,source[0],id,voltage,"natural post-reconstruction escrow");
            product(capturedV1(tier).equals(old),"captured old payload immutable");
            System.out.println("B03_LONG_DISTANCE_ESCROW_SUMMARY id="+id+" actualOldRootSHA="+ACTUAL_V1_ROOT_SHA[tier]
                +" actualPaidOldMagnitude="+voltage+" inertMagnitude="+voltage+" activeStored=0 activeCapacity=0"
                +" actualEmission=0 noRepeat=true sameObservedSnapshot=true newLoadIdempotent=true result=PASS");
        }).thenSucceed();
    }

    private static CompoundTag capturedV1(int tier) {
        try {
            byte[] exact=Base64.getDecoder().decode(ACTUAL_V1_ROOT[tier]);
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(exact));
            fixture(hash.equals(ACTUAL_V1_ROOT_SHA[tier]),"exact captured original typed NBT root SHA");
            var result=NbtIo.read(new DataInputStream(new ByteArrayInputStream(exact)));
            fixture(result.contains("schema_version",Tag.TAG_INT)&&result.getInt("schema_version")==1
                &&result.contains("machine_id",Tag.TAG_STRING)
                &&result.getString("machine_id").equals("gt6modern:machine/energy_converter/"+(10064+tier))
                &&result.contains("storage",Tag.TAG_LONG)&&result.getLong("storage")==H[tier]
                &&result.contains("total_emitted",Tag.TAG_LONG)&&result.getLong("total_emitted")==0,
                "actual captured old physical paid state identity and exact magnitudes");
            return result;
        } catch(IOException|NoSuchAlgorithmException e) {
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: captured real NBT decode "+e);
        }
    }

    private static void assertActiveEmpty(EnergyConverterBlockEntity host,String stage) {
        product(host.storageEnergy()==0&&host.storageCapacity()==0&&host.totalEmittedUnits()==0,
            "source active zero storage/capacity/emission "+stage);
    }
    private static void assertEscrow(GameTestHelper h,EnergyConverterBlockEntity host,int id,long expected,String stage) {
        assertActiveEmpty(host,stage);
        var data=host.saveWithoutMetadata(h.getLevel().registryAccess()).getCompound(CONVERTER_DATA);
        product(data.contains("storage",Tag.TAG_LONG)&&data.getLong("storage")==0
            &&data.contains("long_distance_legacy_escrow",Tag.TAG_COMPOUND),"typed inert legacy payload "+stage);
        var escrow=data.getCompound("long_distance_legacy_escrow");
        product(escrow.contains("schema_version",Tag.TAG_INT)&&escrow.getInt("schema_version")==1
            &&escrow.contains("machine_id",Tag.TAG_STRING)
            &&escrow.getString("machine_id").equals("gt6modern:machine/energy_converter/"+id)
            &&escrow.contains("magnitude",Tag.TAG_LONG)&&escrow.getLong("magnitude")==expected
            &&escrow.contains("origin",Tag.TAG_STRING)&&escrow.getString("origin").equals("converter_v1"),
            "actual immutable captured magnitude/identity/provenance "+stage);
        System.out.println("B03_LONG_DISTANCE_ESCROW_STATE id="+id+" stage="+stage+" inert="+escrow.getLong("magnitude")
            +" active="+host.storageEnergy()+" capacity="+host.storageCapacity()+" emitted="+host.totalEmittedUnits());
    }
    private static void offerNoTarget(GameTestHelper h,EnergyConverterBlockEntity host,long voltage) {
        for(var side:Direction.values())for(int sign:new int[]{1,-1}) {
            var cap=port(h,host.getBlockPos(),side);
            if(cap!=null)product(cap.receive(eu(sign*voltage),true).acceptedPackets()==0
                &&cap.receive(eu(sign*voltage),false).acceptedPackets()==0,"no-target actual or simulated side/sign offer");
        }
        var unsided=port(h,host.getBlockPos(),null);
        product(unsided==null||unsided.receive(eu(voltage),false).acceptedPackets()==0,"unsided no target");
        assertActiveEmpty(host,"offers");
    }
    private static void product(boolean condition,String message) {
        if(!condition)throw new GameTestAssertException("PRODUCT_RED: "+message);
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
