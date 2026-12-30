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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.transport.CatalogEnergyWireRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Calibration of ordinary source-correct Transformer receivers only, not a LongDistance runtime test. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricTransformerHighReceiverCalibrationGameTests {
    private static final String TEMPLATE="transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final long[] H={8192,32768,131072,524288};
    private static final int[] CABLES={29267,29516,29966,29966};
    private static final Direction INPUT=Direction.WEST;
    private static final Direction[] BRANCHES={Direction.EAST,Direction.NORTH,Direction.SOUTH,Direction.UP};
    private record Receiver(BlockPos pos,Direction front,EnergyConverterBlockEntity host) {}

    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void calibrateSourceTransformer8192FourRealReceivers(GameTestHelper h){calibrate(h,0);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void calibrateSourceTransformer32768FourRealReceivers(GameTestHelper h){calibrate(h,1);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void calibrateSourceTransformer131072FourRealReceivers(GameTestHelper h){calibrate(h,2);}
    @GameTest(template=TEMPLATE,timeoutTicks=200)
    public void calibrateSourceTransformer524288FourRealReceivers(GameTestHelper h){calibrate(h,3);}

    private static void calibrate(GameTestHelper h,int index) {
        long voltage=H[index],baseline=voltage+1,weak=voltage-1;
        int receiverId=10044+index;
        var root=at(h,8,4,8);
        var direct=new ArrayList<Receiver>();
        var branches=new ArrayList<Receiver>();

        // Four separate direct controls and four different branch receivers. Clearing only
        // these fixture cells and nearby air avoids accidental output neighbors; no seeded charge.
        for(int i=0;i<4;i++) {
            var pos=at(h,2+i*4,9,3);
            clearNonfront(h,pos,Direction.UP);
            empty(h,pos.relative(Direction.UP));
            direct.add(receiver(h,pos,Direction.UP,receiverId,voltage));
        }
        for(Direction branch:BRANCHES) {
            var pos=root.relative(branch);
            clearNonfront(h,pos,branch.getOpposite());
            branches.add(receiver(h,pos,branch.getOpposite(),receiverId,voltage));
        }
        empty(h,root.relative(INPUT));empty(h,root.below());
        var key=ResourceLocation.parse("gt6modern:transport/electric_cable/"+CABLES[index]);
        var block=BuiltInRegistries.BLOCK.get(key);
        fixture(BuiltInRegistries.BLOCK.getKey(block).equals(key),"actual registered high cable "+key);
        fixture(h.getLevel().hasChunkAt(root),"loaded actual cable fixture");
        h.getLevel().setBlockAndUpdate(root,block.defaultBlockState());
        fixture(h.getLevel().getBlockEntity(root) instanceof CatalogTransportBlockEntity,"actual cable block entity");
        var cable=(CatalogTransportBlockEntity)h.getLevel().getBlockEntity(root);
        fixture(cable.energyRuntime()!=null,"actual cable electrical runtime");
        var state=cable.energyRuntime().state();
        fixture(state.maximumPacketSize()>=voltage&&state.packetBandwidth()>=4&&state.perSegmentLoss()==1,
            "actual cable rating voltage="+voltage);

        h.startSequence().thenIdle(25).thenExecute(()->{
            for(var r:direct) prepay(h,r,voltage,baseline,"direct");
            for(var r:branches) prepay(h,r,voltage,baseline,"branch");
        }).thenIdle(2).thenExecute(()->{
            verifyRetention(direct,baseline,"direct-prepaid");
            verifyRetention(branches,baseline,"branch-prepaid");
            // Independent real positive controls prove the candidate can retain a legitimate
            // H+1 baseline followed by one H-1 packet without output or duplicate payment.
            for(var r:direct) {
                var cap=receiverPort(h,r);
                fixture(cap.receive(eu(weak,1),true).acceptedPackets()==1&&r.host().storageEnergy()==baseline,
                    "direct H-1 simulation no debit "+r.pos());
                long accepted=cap.receive(eu(weak,1),false).acceptedPackets();
                System.out.println("B03_HIGH_RECEIVER_DIRECT_ACTUAL voltage="+voltage+" pos="+r.pos()
                    +" accepted="+accepted+" delta="+(r.host().storageEnergy()-baseline)+" retained="+r.host().storageEnergy());
                fixture(accepted==1&&r.host().storageEnergy()==2*voltage&&r.host().totalEmittedUnits()==0,
                    "independent actual H-1 reaches2H "+r.pos());
            }
        }).thenIdle(2).thenExecute(()->{
            verifyRetention(direct,2*voltage,"direct-final");
            verifyRetention(branches,baseline,"branch-before-route");
            fixture(state.packetsThisTick()==0&&state.wattsThisTick()==0,"untouched physical branch cable before transfer");
            for(Direction branch:BRANCHES)fixture(CatalogEnergyWireRuntime.connectsTo(h.getLevel(),root,branch),
                "actual cable projects normal FRONT receiver "+branch);
            var cap=port(h,root,INPUT);
            fixture(cap!=null,"actual cable input port");
            long simulated=cap.receive(eu(voltage,4),true).acceptedPackets();
            verifyRetention(branches,baseline,"branch-simulation");
            fixture(simulated==4&&state.packetsThisTick()==0&&state.wattsThisTick()==0,
                "actual cable simulation Hx4 with no debit");
            long accepted=cap.receive(eu(voltage,4),false).acceptedPackets();
            long packets=state.packetsThisTick(),watts=state.wattsThisTick();
            long delta=branches.stream().mapToLong(r->r.host().storageEnergy()-baseline).sum();
            System.out.println("B03_HIGH_RECEIVER_BRANCH_ACTUAL voltage="+voltage+" accepted="+accepted
                +" observedPackets="+packets+" observedWatts="+watts+" retainedDelta="+delta
                +" burnCounter="+state.burnCounter());
            for(var r:branches)System.out.println("B03_HIGH_RECEIVER_BRANCH_ENDPOINT voltage="+voltage+" pos="+r.pos()
                +" baseline="+baseline+" retained="+r.host().storageEnergy()+" delta="+(r.host().storageEnergy()-baseline)
                +" emitted="+r.host().totalEmittedUnits());
            fixture(accepted==4&&packets==4&&watts==4*weak&&delta==4*weak&&state.burnCounter()==0,
                "actual root Hx4 after cable loss reaches four independently prepaid receivers");
            verifyRetention(branches,2*voltage,"branch-final-actual");
        }).thenIdle(2).thenExecute(()->{
            verifyRetention(direct,2*voltage,"direct-later");
            verifyRetention(branches,2*voltage,"branch-later");
            fixture(state.packetsThisTick()==0&&state.wattsThisTick()==0&&state.burnCounter()==0,
                "no repeated unpaid cable transfer or burn");
            System.out.println("B03_HIGH_RECEIVER_CALIBRATION_SUMMARY receiver="+receiverId+" voltage="+voltage
                +" directControls=4 branchReceivers=4 baselineEach="+baseline+" finalEach="+2*voltage
                +" branchDelta="+4*weak+" actualPackets=4 loss=1 emitted=0 noRepeat=true result=PASS");
        }).thenSucceed();
    }

    private static void prepay(GameTestHelper h,Receiver r,long voltage,long baseline,String label) {
        fixture(r.host().storageEnergy()==0&&r.host().totalEmittedUnits()==0,"empty actual "+label+" receiver");
        fixture(r.host().storageCapacity()==2*voltage,"actual receiver capacity2H");
        var cap=receiverPort(h,r);
        long sim=cap.receive(eu(baseline,1),true).acceptedPackets();
        fixture(sim==1&&r.host().storageEnergy()==0,"actual H+1 simulation no debit "+label);
        long accepted=cap.receive(eu(baseline,1),false).acceptedPackets();
        System.out.println("B03_HIGH_RECEIVER_PREPAY label="+label+" voltage="+voltage+" pos="+r.pos()
            +" simulated="+sim+" accepted="+accepted+" retained="+r.host().storageEnergy());
        fixture(accepted==1&&r.host().storageEnergy()==baseline&&r.host().totalEmittedUnits()==0,
            "actual legitimate H+1 baseline stored "+label+" "+r.pos());
    }
    private static void verifyRetention(List<Receiver> receivers,long expected,String stage) {
        for(var r:receivers) {
            System.out.println("B03_HIGH_RECEIVER_RETENTION stage="+stage+" pos="+r.pos()
                +" expected="+expected+" actual="+r.host().storageEnergy()+" emitted="+r.host().totalEmittedUnits());
            fixture(r.host().storageEnergy()==expected&&r.host().totalEmittedUnits()==0,
                "real natural retention "+stage+" "+r.pos());
        }
    }
    private static Receiver receiver(GameTestHelper h,BlockPos pos,Direction front,int id,long voltage) {
        var key=ResourceLocation.parse("gt6modern:machine/energy_converter/"+id);
        var block=BuiltInRegistries.BLOCK.get(key);
        fixture(BuiltInRegistries.BLOCK.getKey(block).equals(key)&&block instanceof EnergyConverterBlock,
            "actual registered ordinary Transformer "+key);
        fixture(h.getLevel().hasChunkAt(pos),"loaded actual receiver fixture");
        h.getLevel().setBlockAndUpdate(pos,block.defaultBlockState().setValue(BlockStateProperties.FACING,front));
        fixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,"actual Transformer block entity");
        var host=(EnergyConverterBlockEntity)h.getLevel().getBlockEntity(pos);
        fixture(host.isElectricTransformer()&&host.inputRecommended()==voltage&&host.storageCapacity()==2*voltage
            &&host.transformerAcceptsFrom(front)&&!host.emitsEnergyTo(StarterEnergyTypes.ELECTRICITY,front),
            "actual ordinary source FRONT rated matching receiver "+id);
        return new Receiver(pos,front,host);
    }
    private static void clearNonfront(GameTestHelper h,BlockPos pos,Direction front) {
        for(Direction side:Direction.values())if(side!=front)empty(h,pos.relative(side));
    }
    private static void empty(GameTestHelper h,BlockPos pos) {
        fixture(h.getLevel().hasChunkAt(pos),"loaded fixture isolation "+pos);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
    }
    private static Gt6EnergyHandler receiverPort(GameTestHelper h,Receiver receiver) {
        var cap=port(h,receiver.pos(),receiver.front());
        fixture(cap!=null,"actual receiver FRONT capability "+receiver.pos());
        return cap;
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side) {
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static EnergyPacket eu(long size,long count){return new EnergyPacket(StarterEnergyTypes.ELECTRICITY,size,count);}
    private static BlockPos at(GameTestHelper h,int x,int y,int z){return h.absolutePos(new BlockPos(x,y,z));}
    private static void fixture(boolean truth,String message) {
        if(!truth){
            System.out.println("B03_HIGH_RECEIVER_CALIBRATION_BLOCKED "+message);
            throw new GameTestAssertException("CALIBRATION_BLOCKED: "+message);
        }
    }
}
