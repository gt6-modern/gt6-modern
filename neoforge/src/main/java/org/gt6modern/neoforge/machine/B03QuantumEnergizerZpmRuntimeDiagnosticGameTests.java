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
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;

/** Pinned L962–966 and L1103; actual supplied source, inert deposit and separate real QU consumer. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03QuantumEnergizerZpmRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_QUANTUM_ZPM_RUNTIME";
    private static final EnergyTypeId QU = StarterEnergyTypes.QUANTUM;
    private static final long[] INPUT = {32, 128, 512, 2048, 8192};
    private static final Direction FRONT = Direction.EAST;
    private static final Direction REAR = Direction.WEST;
    private static final int ZPM_ID = 14999;

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void quantumEnergizer10121ZpmRuntime(GameTestHelper h) { observe(h, 1); }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void quantumEnergizer10122ZpmRuntime(GameTestHelper h) { observe(h, 2); }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void quantumEnergizer10123ZpmRuntime(GameTestHelper h) { observe(h, 3); }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void quantumEnergizer10124ZpmRuntime(GameTestHelper h) { observe(h, 4); }
    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public void quantumEnergizer10125ZpmRuntime(GameTestHelper h) { observe(h, 5); }

    private static void observe(GameTestHelper h, int tier) {
        int id = 10120 + tier;
        long input = INPUT[tier - 1], output = input / 2;
        var actor = B04FilterTestSupport.player(h, at(h, 1, 1, 1));
        var mainPos = at(h, 3, 3, 1);
        var wastePos = at(h, 3, 3, 4);
        var receiverPos = mainPos.east();
        var depositPos = wastePos.east();
        var calibrationPos = at(h, 1, 4, 1);
        var controlPos = at(h, 5, 3, 1);
        var sourceIssues = new ArrayList<String>();
        var receiverIssues = new ArrayList<String>();
        var conversionIssues = new ArrayList<String>();
        long[] tick = {0};
        boolean[] receiverReady = {false};
        try {
            fixture(!actor.isCreative() && !actor.isSpectator() && actor.connection != null, "real survival actor");
            int receiverId = 20410 + tier;
            for (var pos : List.of(receiverPos, calibrationPos)) {
                h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                place(h, actor, pos, "basic_processing/" + receiverId, pos.below(), Direction.UP, 90);
            }
            h.getLevel().setBlockAndUpdate(depositPos.below(), Blocks.STONE.defaultBlockState());
            place(h, actor, depositPos, "battery_box/" + ZPM_ID, depositPos.below(), Direction.UP, 90);
            place(h, actor, mainPos, "laser_chain/" + id, receiverPos, REAR, 90);
            place(h, actor, wastePos, "laser_chain/" + id, depositPos, REAR, 90);
            h.getLevel().setBlockAndUpdate(controlPos.above(), Blocks.STONE.defaultBlockState());
            place(h, actor, controlPos, "laser_chain/10151", controlPos.above(), Direction.DOWN, 0);
            var mainBe = h.getLevel().getBlockEntity(mainPos);
            var wasteBe = h.getLevel().getBlockEntity(wastePos);
            var depositBe = h.getLevel().getBlockEntity(depositPos);
            var receiverBe = h.getLevel().getBlockEntity(receiverPos);
            var calibrationBe = h.getLevel().getBlockEntity(calibrationPos);
            var controlBe = h.getLevel().getBlockEntity(controlPos);
            fixture(mainBe instanceof EnergyConverterBlockEntity && wasteBe instanceof EnergyConverterBlockEntity,
                "actual dedicated source routes");
            var main = (EnergyConverterBlockEntity) mainBe;
            var waste = (EnergyConverterBlockEntity) wasteBe;
            fixture(depositBe instanceof PassiveBatteryBlockEntity, "source ZPM deposit host");
            var deposit = (PassiveBatteryBlockEntity) depositBe;
            fixture(controlBe instanceof EnergyConverterBlockEntity, "existing real LU absorber positive");
            var control = (EnergyConverterBlockEntity) controlBe;
            fixture(main.getBlockState().getValue(BlockStateProperties.FACING) == FRONT
                && waste.getBlockState().getValue(BlockStateProperties.FACING) == FRONT,
                "physical source fronts toward actual consumer/deposit");
            h.startSequence().thenIdle(3).thenExecute(() -> {
                try {
                    var ctrl = port(h, controlPos, Direction.DOWN);
                    var controlPacket = new EnergyPacket(StarterEnergyTypes.LIGHT, 32, 1);
                    fixture(ctrl != null && ctrl.receive(controlPacket, true).acceptedPackets() == 1
                        && control.storageEnergy() == 0, "existing actual LU simulation");
                    fixture(ctrl.receive(controlPacket, false).acceptedPackets() == 1
                        && control.storageEnergy() == 32, "existing positive LU payment");
                    for (var side : Direction.values()) {
                        var p = port(h, depositPos, side);
                        if (p != null) sourceIssues.add("ZPM invented world port " + side);
                    }
                    if (deposit.energyStored() != 0 || deposit.capacity() != 2_000_000_000_000L
                        || !deposit.batteryType().equals(QU)) sourceIssues.add("ZPM retained deposit identity");
                    if (main.inputRecommended() != input || waste.inputRecommended() != input
                        || main.storageCapacity() != input * 2) sourceIssues.add("source rated input mismatch");
                    for (var side : Direction.values()) {
                        var p = port(h, wastePos, side);
                        boolean accepts = p != null && p.acceptsEnergyType(StarterEnergyTypes.LIGHT);
                        if (accepts != (side == REAR)) sourceIssues.add("LU sided mismatch " + side);
                        if (waste.emitsEnergyTo(QU, side) != (side == FRONT)) sourceIssues.add("QU sided mismatch " + side);
                    }
                    var back = port(h, wastePos, REAR);
                    if (back == null) {
                        sourceIssues.add("rear LU port absent");
                    } else {
                        var wrong = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, input, 1);
                        if (back.receive(wrong, true).acceptedPackets() != 0 || back.receive(wrong, false).acceptedPackets() != 0
                            || waste.storageEnergy() != 0) sourceIssues.add("wrong family debit");
                        var under = new EnergyPacket(StarterEnergyTypes.LIGHT, output - 1, 1);
                        if (back.receive(under, true).acceptedPackets() != 1 || back.receive(under, false).acceptedPackets() != 1
                            || waste.storageEnergy() != 0) sourceIssues.add("subminimum paid capacitor changed");
                        pay(back, waste, input, sourceIssues);
                    }
                    var calibration = processing(calibrationBe);
                    var direct = processing(receiverBe);
                    var cp = port(h, calibrationPos, REAR);
                    var dp = port(h, receiverPos, REAR);
                    if (calibration == null || direct == null || cp == null || dp == null
                        || !cp.acceptsEnergyType(QU) || !dp.acceptsEnergyType(QU)) {
                        receiverIssues.add("physical existing Matter Fabricator QU interface absent");
                    } else {
                        var q = new EnergyPacket(QU, 1, output);
                        var sim = cp.receive(q, true);
                        var simPair = dp.receive(q, true);
                        long before = calibration.energyBuffer().storedUnits();
                        long initialPair = direct.energyBuffer().storedUnits();
                        var received = cp.receive(q, false);
                        long credited = calibration.energyBuffer().storedUnits() - before;
                        receiverReady[0] = before == 0 && initialPair == 0 && sim.acceptedPackets() == output
                            && simPair.acceptedPackets() == output && received.acceptedPackets() == output && credited == output
                            && direct.energyBuffer().storedUnits() == 0;
                        if (!receiverReady[0]) receiverIssues.add("actual calibrated QU credit" + credited + " expected" + output);
                        System.out.println(MARKER + "_CALIBRATION id=" + id + " receiver=" + receiverId
                            + " paidSize=1 offeredCount=" + output + " actualAccepted=" + received.acceptedPackets()
                            + " credited=" + credited + " expected=" + output + " pairStored=" + direct.energyBuffer().storedUnits());
                        if (receiverReady[0]) pay(port(h, mainPos, REAR), main, input, conversionIssues);
                    }
                    tick[0] = h.getLevel().getGameTime();
                } catch (RuntimeException failure) {
                    B04FilterTestSupport.closePlayer(actor);
                    throw failure;
                }
            }).thenIdle(1).thenExecute(() -> {
                if (h.getLevel().getGameTime() - tick[0] != 1 || waste.storageEnergy() != 0
                    || waste.totalEmittedUnits() != 0 || deposit.energyStored() != 0) {
                    sourceIssues.add("inert ZPM/no-sink natural waste mismatch");
                }
                if (receiverReady[0] && (processing(receiverBe).energyBuffer().storedUnits() != output
                    || main.totalEmittedUnits() != output || main.storageEnergy() != 0)) {
                    conversionIssues.add("actual paid converter to independently calibrated QU consumer mismatch");
                }
            }).thenIdle(1).thenExecute(() -> {
                try {
                    if (waste.storageEnergy() != 0 || waste.totalEmittedUnits() != 0 || deposit.energyStored() != 0) {
                        sourceIssues.add("duplicate waste or invented ZPM energy");
                    }
                    if (receiverReady[0] && (processing(receiverBe).energyBuffer().storedUnits() != output
                        || main.totalEmittedUnits() != output)) conversionIssues.add("duplicate converter output");
                    String result = sourceIssues.isEmpty() && receiverIssues.isEmpty() && conversionIssues.isEmpty()
                        ? "PASS" : "RUNTIME_BOUNDARY_RED";
                    System.out.println(MARKER + "_SUMMARY id=" + id + " sourceIssues=" + sourceIssues
                        + " receiverIssues=" + receiverIssues + " conversionIssues=" + conversionIssues
                        + " conversionTested=" + receiverReady[0] + " zpmInert=true suppliedHosts=true result=" + result);
                    if (!result.equals("PASS")) throw new GameTestAssertException(result);
                } finally {
                    B04FilterTestSupport.closePlayer(actor);
                }
            }).thenSucceed();
        } catch (RuntimeException failure) {
            B04FilterTestSupport.closePlayer(actor);
            throw failure;
        }
    }

    private static BasicProcessingMachineRuntime processing(Object be) {
        return be instanceof MachineBlockEntity host ? host.basicProcessing() : null;
    }

    private static void pay(Gt6EnergyHandler port, EnergyConverterBlockEntity host, long input, List<String> issues) {
        var packet = new EnergyPacket(StarterEnergyTypes.LIGHT, input, 1);
        if (port == null || port.receive(packet, true).acceptedPackets() != 1 || host.storageEnergy() != 0) {
            issues.add("rear simulation or port failed");
        } else if (port.receive(packet, false).acceptedPackets() != 1 || host.storageEnergy() != input) {
            issues.add("actual LU credit failed");
        }
    }

    private static void place(GameTestHelper h, ServerPlayer actor, BlockPos pos, String path,
            BlockPos support, Direction clicked, float yaw) {
        var key = ResourceLocation.parse("gt6modern:machine/" + path);
        var item = BuiltInRegistries.ITEM.get(key);
        fixture(item instanceof BlockItem && BuiltInRegistries.ITEM.getKey(item).equals(key), "exact item " + path);
        var stack = new ItemStack(item);
        actor.setPos(pos.getCenter().add(0, 0, 2));
        actor.setYRot(yaw);
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var point = Vec3.atCenterOf(support).add(clicked.getStepX() * .5, clicked.getStepY() * .5, clicked.getStepZ() * .5);
        fixture(((BlockItem) item).place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack,
            new BlockHitResult(point, clicked, support, false))).consumesAction()
            && actor.getMainHandItem().isEmpty() && h.getLevel().getBlockState(pos).is(((BlockItem) item).getBlock()),
            "actual survival placement " + path);
    }

    private static BlockPos at(GameTestHelper h, int x, int y, int z) { return h.absolutePos(new BlockPos(x,y,z)); }
    private static Gt6EnergyHandler port(GameTestHelper h, BlockPos pos, Direction side) {
        return h.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
    }
    private static void fixture(boolean condition, String detail) {
        if (!condition) throw new GameTestAssertException("FIXTURE_BLOCKED " + detail);
    }
}
