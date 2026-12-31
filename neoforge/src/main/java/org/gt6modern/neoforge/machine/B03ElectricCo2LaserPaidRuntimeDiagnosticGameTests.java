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
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Direct supplied CO2 source and physical LU cell diagnostic; no workbench, cable or upstream claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03ElectricCo2LaserPaidRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_ELECTRIC_CO2_LASER_RUNTIME";
    private static final Direction FRONT = Direction.UP;
    // Four minimum payments reach exactly 2V. The fifth uses a separate clean capacitor.
    private static final List<Direction> LEGAL = List.of(Direction.DOWN, Direction.NORTH,
        Direction.SOUTH, Direction.WEST, Direction.EAST);

    private record Source(int id, int receiver, long input) {
        long output() { return input / 2; }
    }
    private record Host(BlockPos pos, EnergyConverterBlockEntity laser) {}
    private static final List<Source> SOURCES = List.of(new Source(10101,14501,32),
        new Source(10102,14502,128), new Source(10103,14503,512),
        new Source(10104,14504,2048), new Source(10105,14505,8192));

    @GameTest(template=TEMPLATE, timeoutTicks=240)
    public void electricCo2Laser10101DirectPaidRuntimeDiagnostic(GameTestHelper h) { verify(h,SOURCES.get(0)); }
    @GameTest(template=TEMPLATE, timeoutTicks=240)
    public void electricCo2Laser10102DirectPaidRuntimeDiagnostic(GameTestHelper h) { verify(h,SOURCES.get(1)); }
    @GameTest(template=TEMPLATE, timeoutTicks=240)
    public void electricCo2Laser10103DirectPaidRuntimeDiagnostic(GameTestHelper h) { verify(h,SOURCES.get(2)); }
    @GameTest(template=TEMPLATE, timeoutTicks=240)
    public void electricCo2Laser10104DirectPaidRuntimeDiagnostic(GameTestHelper h) { verify(h,SOURCES.get(3)); }
    @GameTest(template=TEMPLATE, timeoutTicks=240)
    public void electricCo2Laser10105DirectPaidRuntimeDiagnostic(GameTestHelper h) { verify(h,SOURCES.get(4)); }

    private static void verify(GameTestHelper h, Source s) {
        System.out.println(MARKER+"_BEGIN id="+s.id()+" receiver="+s.receiver()+" suppliedHost=true");
        var actor = B04FilterTestSupport.player(h,at(h,1,1,1));
        try {
            fixture(actor.getClass()==ServerPlayer.class && !actor.isCreative() && !actor.isSpectator()
                && actor.connection!=null && actor.mayBuild(), "ordinary connected survival actor");
            // All positions/supports fit the same previously exercised 7x7x7 template.
            var calibration = cell(h,actor,at(h,1,4,1),s);
            var direct = cell(h,actor,at(h,3,4,1),s);
            var lateral = cell(h,actor,at(h,4,3,1),s);
            var main = laser(h,actor,at(h,3,3,1),s,true);
            var sides = laser(h,actor,at(h,5,3,1),s,false);
            var minimum = laser(h,actor,at(h,1,3,4),s,false);
            var maximum = laser(h,actor,at(h,3,3,4),s,false);
            var waste = laser(h,actor,at(h,5,3,4),s,false);
            var hosts = List.of(main,sides,minimum,maximum,waste);
            var sourceIssues = new ArrayList<String>();
            var conversionIssues = new ArrayList<String>();
            long[] paidTick = {0};
            h.startSequence().thenIdle(3).thenExecute(() -> {
                try {
                    for (var host : hosts) {
                        fixture(host.laser().storageEnergy()==0 && host.laser().totalEmittedUnits()==0,
                            "cold supplied CO2 source " + s.id() + " at " + host.pos());
                    }
                    fixture(calibration.energyStored()==0 && direct.energyStored()==0 && lateral.energyStored()==0,
                        "three genuinely empty matching passive cells");
                    fixture(direct.getBlockPos().equals(main.pos().above())
                        && lateral.getBlockPos().equals(main.pos().east()), "actual FRONT and EAST cell topology");
                    fixture(port(h,calibration.getBlockPos().below(),Direction.UP)==null
                        && port(h,lateral.getBlockPos().below(),Direction.UP)==null,
                        "calibration and lateral cell face nonreceiver stone");
                    // The paired front cell's DOWN output points back to the source's UP face;
                    // this source accepts EU only, so it is not an accepting LU outlet.
                    var backToSource = port(h,main.pos(),FRONT);
                    fixture(backToSource==null || !backToSource.acceptsEnergyType(StarterEnergyTypes.LIGHT),
                        "front passive cell has no accepting LU outlet");
                    var calibrationPort = port(h,calibration.getBlockPos(),Direction.DOWN);
                    var frontPort = port(h,direct.getBlockPos(),Direction.DOWN);
                    var lateralPort = port(h,lateral.getBlockPos(),Direction.WEST);
                    fixture(calibrationPort!=null && frontPort!=null && lateralPort!=null
                        && calibrationPort.acceptsEnergyType(StarterEnergyTypes.LIGHT)
                        && frontPort.acceptsEnergyType(StarterEnergyTypes.LIGHT)
                        && lateralPort.acceptsEnergyType(StarterEnergyTypes.LIGHT), "actual three LU receiver ports");
                    long expected = 0;
                    for (long size : new long[]{s.output(),s.input()}) {
                        var packet = new EnergyPacket(StarterEnergyTypes.LIGHT,size,1);
                        fixture(calibrationPort.receive(packet,true).acceptedPackets()==1
                            && calibration.energyStored()==expected
                            && frontPort.receive(packet,true).acceptedPackets()==1 && direct.energyStored()==0
                            && lateralPort.receive(packet,true).acceptedPackets()==1 && lateral.energyStored()==0,
                            "same-tier LU receiver simulation preserves each real capacitor " + size);
                        var actual = calibrationPort.receive(packet,false);
                        expected += size;
                        fixture(actual.acceptedPackets()==1 && !actual.overcharged()
                            && calibration.energyStored()==expected, "direct independent real LU receiver payment " + size);
                        System.out.println(MARKER+"_DIRECT_CONTROL id="+s.id()+" receiver="+s.receiver()
                            +" paidLU="+size+" actualStored="+calibration.energyStored()
                            +" pairedFrontStored="+direct.energyStored()+" pairedLateralStored="+lateral.energyStored());
                    }
                } catch (RuntimeException failure) { B04FilterTestSupport.closePlayer(actor); throw failure; }
            }).thenIdle(1).thenExecute(() -> {
                try {
                    fixture(calibration.energyStored()==s.input()+s.output()
                        && direct.energyStored()==0 && lateral.energyStored()==0,
                        "naturally stable independent real LU calibration and cold paired cells");
                    fixture(port(h,waste.pos().above(),Direction.DOWN)==null, "physical no-sink front support");
                    System.out.println(MARKER+"_CALIBRATION_PASS id="+s.id()+" receiver="+s.receiver()
                        +" actualPaidLU="+(s.input()+s.output())+" naturalStableLU="+calibration.energyStored());
                    for (var side : Direction.values()) {
                        boolean emits = main.laser().emitsEnergyTo(StarterEnergyTypes.LIGHT,side);
                        observe(sourceIssues,emits==(side==FRONT),"source LU output advertised "+side);
                        System.out.println(MARKER+"_OUTPUT_SIDE id="+s.id()+" side="+side+" emitsLU="+emits);
                    }
                    // Wrong input offers occur on a genuinely empty host before its legal payments.
                    offer(h,sides,s,FRONT,StarterEnergyTypes.ELECTRICITY,s.output(),"wrong-front",0,0,sourceIssues);
                    offer(h,sides,s,null,StarterEnergyTypes.ELECTRICITY,s.output(),"wrong-unsided",0,0,sourceIssues);
                    offer(h,sides,s,Direction.DOWN,StarterEnergyTypes.LIGHT,s.output(),"wrong-family-LU",0,0,sourceIssues);
                    for (int i=0; i<4; i++) {
                        var side = LEGAL.get(i);
                        offer(h,sides,s,side,StarterEnergyTypes.ELECTRICITY,s.output(),
                            "legal-min-"+side,1,s.output(),sourceIssues);
                    }
                    // The fifth physical input is on an independent host, not a full one.
                    // A defect on the cold subminimum offer is still recorded before any payment.
                    var fifth = LEGAL.get(4);
                    offer(h,minimum,s,fifth,StarterEnergyTypes.ELECTRICITY,s.output()-1,
                        "subminimum-cold",1,0,sourceIssues);
                    offer(h,minimum,s,fifth,StarterEnergyTypes.ELECTRICITY,s.output(),
                        "legal-min-"+fifth,1,s.output(),sourceIssues);
                    offer(h,minimum,s,fifth,StarterEnergyTypes.ELECTRICITY,s.output()-1,
                        "subminimum-with-paid-buffer",1,0,sourceIssues);
                    // Above-max only simulates source overload, never destroys or changes state.
                    var high = new EnergyPacket(StarterEnergyTypes.ELECTRICITY,s.input()*2+1,1);
                    long before = maximum.laser().storageEnergy();
                    var simulated = receive(h,maximum,Direction.DOWN,high,true);
                    long after = maximum.laser().storageEnergy();
                    observe(sourceIssues,simulated.acceptedPackets()==1 && simulated.overcharged()
                        && before==after,"above-max simulation");
                    System.out.println(MARKER+"_ABOVE_MAX_SIM id="+s.id()+" size="+high.signedSize()
                        +" accepted="+simulated.acceptedPackets()+" overloaded="+simulated.overcharged()
                        +" before="+before+" after="+after);
                    offer(h,maximum,s,Direction.DOWN,StarterEnergyTypes.ELECTRICITY,s.input()*2,
                        "maximum",1,s.input()*2,sourceIssues);
                    // The separate paired source/receiver and waste source establish real operation.
                    offer(h,main,s,Direction.DOWN,StarterEnergyTypes.ELECTRICITY,s.input(),
                        "nominal-paid",1,s.input(),conversionIssues);
                    offer(h,waste,s,Direction.DOWN,StarterEnergyTypes.ELECTRICITY,s.input(),
                        "no-sink-paid",1,s.input(),conversionIssues);
                    paidTick[0] = h.getLevel().getGameTime();
                } catch (RuntimeException failure) { B04FilterTestSupport.closePlayer(actor); throw failure; }
            }).thenIdle(1).thenExecute(() -> {
                try {
                    long elapsed = h.getLevel().getGameTime()-paidTick[0];
                    var m = main.laser();
                    var w = waste.laser();
                    observe(conversionIssues,elapsed==1 && direct.energyStored()==s.output()
                        && lateral.energyStored()==0 && m.totalEmittedUnits()==s.output() && m.storageEnergy()==0,
                        "nominal paid EU to physical FRONT LU receiver once");
                    observe(conversionIssues,elapsed==1 && w.storageEnergy()==0 && w.totalEmittedUnits()==0,
                        "nominal no-sink waste");
                    System.out.println(MARKER+"_NATURAL id="+s.id()+" elapsed="+elapsed
                        +" expectedLU="+s.output()+" actualFrontLU="+direct.energyStored()
                        +" actualLateralLU="+lateral.energyStored()+" countedLU="+m.totalEmittedUnits()
                        +" retainedEU="+m.storageEnergy()+" noSinkRetainedEU="+w.storageEnergy()
                        +" noSinkCountedLU="+w.totalEmittedUnits());
                } catch (RuntimeException failure) { B04FilterTestSupport.closePlayer(actor); throw failure; }
            }).thenIdle(1).thenExecute(() -> {
                try {
                    observe(conversionIssues,direct.energyStored()==s.output() && lateral.energyStored()==0
                        && main.laser().totalEmittedUnits()==s.output() && main.laser().storageEnergy()==0
                        && waste.laser().storageEnergy()==0 && waste.laser().totalEmittedUnits()==0,
                        "no duplicate paid output or waste");
                    String verdict = !conversionIssues.isEmpty() ? "PAYMENT_OR_CONVERSION_RED"
                        : sourceIssues.isEmpty() ? "PASS" : "SOURCE_BOUNDARY_RED";
                    System.out.println(MARKER+"_SUMMARY id="+s.id()+" suppliedHost=true directReceiver="+s.receiver()
                        +" sourceIssues="+sourceIssues+" conversionIssues="+conversionIssues+" result="+verdict);
                    if (!sourceIssues.isEmpty() || !conversionIssues.isEmpty()) {
                        throw new GameTestAssertException(MARKER+" "+verdict+" "+sourceIssues+" "+conversionIssues);
                    }
                } finally { B04FilterTestSupport.closePlayer(actor); }
            }).thenSucceed();
        } catch (RuntimeException failure) { B04FilterTestSupport.closePlayer(actor); throw failure; }
    }

    private static void offer(GameTestHelper h, Host host, Source s, Direction side, EnergyTypeId type,
                              long size, String label, long expectedAccepted, long expectedDelta, List<String> issues) {
        var packet = new EnergyPacket(type,size,1);
        long before = host.laser().storageEnergy();
        var cap = port(h,host.pos(),side);
        var sim = receive(h,host,side,packet,true);
        long afterSim = host.laser().storageEnergy();
        var actual = receive(h,host,side,packet,false);
        long after = host.laser().storageEnergy();
        System.out.println(MARKER+"_OFFER id="+s.id()+" label="+label+" side="+side+" type="+type+" size="+size
            +" portPresent="+(cap!=null)+" sim="+sim.acceptedPackets()+" actual="+actual.acceptedPackets()
            +" simOverload="+sim.overcharged()+" actualOverload="+actual.overcharged()+" before="+before
            +" afterSim="+afterSim+" after="+after+" delta="+(after-before));
        observe(issues,afterSim==before && sim.acceptedPackets()==expectedAccepted
            && actual.acceptedPackets()==expectedAccepted && !sim.overcharged() && !actual.overcharged()
            && after-before==expectedDelta,label);
    }

    private static Host laser(GameTestHelper h, ServerPlayer actor, BlockPos pos, Source s, boolean receiverAbove) {
        if (receiverAbove) {
            fixture(h.getLevel().getBlockState(pos).is(Blocks.STONE),"remove only actual front cell placement support");
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        } else {
            fixture(h.getLevel().getBlockState(pos.above()).isAir(),"clear physical source placement support");
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        }
        place(h,actor,pos,"laser_chain/"+s.id(),pos.above(),Direction.DOWN);
        fixture(h.getLevel().getBlockEntity(pos) instanceof EnergyConverterBlockEntity,
            "actual physical CO2 converter block entity "+s.id());
        var entity = (EnergyConverterBlockEntity) h.getLevel().getBlockEntity(pos);
        fixture(entity.getBlockState().getValue(BlockStateProperties.FACING)==FRONT
            && ((EnergyConverterBlock) entity.getBlockState().getBlock()).entry().legacyId()==s.id()
            && entity.inputRecommended()==s.input() && entity.storageCapacity()==s.input()*2,
            "actual exact CO2 identity/front/rec/cap "+s.id());
        return new Host(pos,entity);
    }

    private static PassiveBatteryBlockEntity cell(GameTestHelper h, ServerPlayer actor, BlockPos pos, Source s) {
        fixture(h.getLevel().getBlockState(pos.below()).isAir(),"clear actual passive cell support");
        h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
        place(h,actor,pos,"battery_box/"+s.receiver(),pos.below(),Direction.UP);
        fixture(h.getLevel().getBlockEntity(pos) instanceof PassiveBatteryBlockEntity,"registered physical LU cell "+s.receiver());
        var cell = (PassiveBatteryBlockEntity) h.getLevel().getBlockEntity(pos);
        var block = (PassiveBatteryBlock) cell.getBlockState().getBlock();
        var params = PassiveBatteryBlockEntity.paramsFor(block.entry());
        fixture(block.entry().legacyId()==s.receiver()
            && cell.getBlockState().getValue(BlockStateProperties.FACING)==Direction.DOWN
            && cell.batteryType().equals(StarterEnergyTypes.LIGHT) && params.acceptsInjection()
            && params.sizeRec()==s.input() && params.sizeMin()==s.output() && params.sizeMax()==s.input()*2
            && cell.capacity()==params.capacity() && cell.energyStored()==0,
            "actual same-tier empty LU cell identity/window/facing "+s.receiver());
        return cell;
    }

    private static void place(GameTestHelper h, ServerPlayer actor, BlockPos pos, String path,
                              BlockPos support, Direction clicked) {
        var key = ResourceLocation.parse("gt6modern:machine/"+path);
        var item = BuiltInRegistries.ITEM.get(key);
        fixture(item instanceof BlockItem && BuiltInRegistries.ITEM.getKey(item).equals(key),
            "registered supplied physical item "+path);
        fixture(h.getLevel().getBlockState(pos).isAir(),"actual unobstructed placement "+path);
        var stack = new ItemStack(item);
        var block = (BlockItem) item;
        actor.setPos(pos.getCenter().add(0,0,2));
        actor.setYRot(0);
        actor.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var point = Vec3.atCenterOf(support).add(clicked.getStepX()*.5,clicked.getStepY()*.5,clicked.getStepZ()*.5);
        var hit = new BlockHitResult(point,clicked,support,false);
        fixture(block.place(new BlockPlaceContext(actor,InteractionHand.MAIN_HAND,stack,hit)).consumesAction()
            && actor.getMainHandItem().isEmpty() && h.getLevel().getBlockState(pos).is(block.getBlock()),
            "actual survival block placed and source item paid "+path);
    }

    private static BlockPos at(GameTestHelper h,int x,int y,int z) {
        return h.absolutePos(new BlockPos(x,y,z));
    }
    private static Gt6EnergyHandler port(GameTestHelper h,BlockPos pos,Direction side) {
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,pos,side);
    }
    private static EnergyReception receive(GameTestHelper h,Host host,Direction side,EnergyPacket packet,boolean simulate) {
        var cap = port(h,host.pos(),side);
        return cap==null ? new EnergyReception(0,host.laser().storageEnergy(),false) : cap.receive(packet,simulate);
    }
    private static void observe(List<String> issues,boolean value,String issue) {
        if (!value) issues.add(issue);
    }
    private static void fixture(boolean value,String reason) {
        if (!value) {
            System.out.println(MARKER+"_FIXTURE_BLOCKED "+reason);
            throw new GameTestAssertException("FIXTURE_OR_COVERAGE_BLOCKED: "+reason);
        }
    }
}
