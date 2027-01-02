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

/** Supplied native QU source and ZPM storage observations; exact legacy Loader L962–966 and L1103. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03QuantumEnergizerZpmRuntimeDiagnosticGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String MARKER = "B03_QUANTUM_ZPM_RUNTIME";
    // Probe the source-named QU identity; it is not evidence of current catalog publication.
    private static final EnergyTypeId QU = EnergyTypeId.gt6Modern("quantum");
    private static final long[] INPUT = {32, 128, 512, 2048, 8192};
    private static final Direction FRONT = Direction.UP;
    private static final Direction REAR = Direction.DOWN;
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
        var source = at(h, 3, 3, 1);
        var receiver = source.above();
        var calibration = at(h, 1, 4, 1);
        var control = at(h, 5, 3, 1);
        var sourceIssues = new ArrayList<String>();
        var receiverIssues = new ArrayList<String>();
        var conversionIssues = new ArrayList<String>();
        long[] tick = {0};
        try {
            fixture(!actor.isCreative() && !actor.isSpectator() && actor.connection != null, "real survival actor");
            for (var pos : List.of(receiver, calibration)) {
                h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                place(h, actor, pos, "battery_box/" + ZPM_ID, pos.below(), FRONT);
            }
            h.getLevel().setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
            place(h, actor, source, "laser_chain/" + id, receiver, REAR);
            h.getLevel().setBlockAndUpdate(control.above(), Blocks.STONE.defaultBlockState());
            place(h, actor, control, "laser_chain/10151", control.above(), REAR);
            var sourceBe = h.getLevel().getBlockEntity(source);
            var receiverBe = h.getLevel().getBlockEntity(receiver);
            var calibrationBe = h.getLevel().getBlockEntity(calibration);
            fixture(sourceBe != null && receiverBe != null && calibrationBe != null, "physical placed BEs exist");
            if (sourceBe instanceof EnergyConverterBlockEntity) {
                fixture(h.getLevel().getBlockState(source).hasProperty(BlockStateProperties.FACING)
                    && h.getLevel().getBlockState(source).getValue(BlockStateProperties.FACING) == FRONT,
                    "real dedicated source front UP");
            }
            var ctrl = h.getLevel().getBlockEntity(control);
            fixture(ctrl instanceof EnergyConverterBlockEntity, "existing LU absorber positive instrument");
            var known = (EnergyConverterBlockEntity) ctrl;
            h.startSequence().thenIdle(3).thenExecute(() -> {
                try {
                    var ctrlPort = port(h, control, REAR);
                    var ctrlPacket = new EnergyPacket(StarterEnergyTypes.LIGHT, 32, 1);
                    fixture(ctrlPort != null && ctrlPort.receive(ctrlPacket, true).acceptedPackets() == 1
                        && known.storageEnergy() == 0, "known physical LU simulation no debit");
                    fixture(ctrlPort.receive(ctrlPacket, false).acceptedPackets() == 1 && known.storageEnergy() == 32,
                        "known actual control LU credit");
                    var zpmPort = port(h, calibration, REAR);
                    var directPort = port(h, receiver, REAR);
                    var quPacket = new EnergyPacket(QU, output, 1);
                    var zpmReady = calibrationBe instanceof PassiveBatteryBlockEntity
                        && receiverBe instanceof PassiveBatteryBlockEntity && zpmPort != null && directPort != null
                        && zpmPort.acceptsEnergyType(QU) && directPort.acceptsEnergyType(QU);
                    if (!zpmReady) {
                        receiverIssues.add("QU ZPM runtime/port absent");
                    } else {
                        var zpm = (PassiveBatteryBlockEntity) calibrationBe;
                        var paired = (PassiveBatteryBlockEntity) receiverBe;
                        if (zpm.energyStored() != 0 || paired.energyStored() != 0) {
                            receiverIssues.add("initial ZPM charge differs from registered empty placement");
                        } else {
                            var probe = zpmPort.receive(quPacket, true);
                            var pairProbe = directPort.receive(quPacket, true);
                            if (probe.acceptedPackets() != 1 || pairProbe.acceptedPackets() != 1
                                || zpm.energyStored() != 0 || paired.energyStored() != 0) {
                                receiverIssues.add("actual QU simulation rejection or debit");
                            } else if (zpmPort.receive(quPacket, false).acceptedPackets() != 1
                                || zpm.energyStored() != output) {
                                receiverIssues.add("actual QU calibration credit differs");
                            }
                        }
                    }
                    System.out.println(MARKER + "_RECEIVER id=" + id + " actualBE=" + receiverBe.getClass().getSimpleName()
                        + " portPresent=" + (directPort != null) + " acceptsQU=" + (directPort != null && directPort.acceptsEnergyType(QU))
                        + " issues=" + receiverIssues);
                    if (!(sourceBe instanceof EnergyConverterBlockEntity converter)) {
                        sourceIssues.add("native converter host route absent");
                        for (var side : Direction.values()) {
                            var candidate = port(h, source, side);
                            System.out.println(MARKER + "_SOURCE_SIDE id=" + id + " side=" + side + " present="
                                + (candidate != null) + " acceptsLU=" + (candidate != null && candidate.acceptsEnergyType(StarterEnergyTypes.LIGHT)));
                        }
                    } else {
                        var lu = new EnergyPacket(StarterEnergyTypes.LIGHT, input, 1);
                        for (var side : Direction.values()) {
                            var p = port(h, source, side);
                            boolean accepts = p != null && p.acceptsEnergyType(StarterEnergyTypes.LIGHT);
                            if (accepts != (side == REAR)) sourceIssues.add("LU sided mismatch " + side);
                            if (converter.emitsEnergyTo(QU, side) != (side == FRONT)) sourceIssues.add("QU sided mismatch " + side);
                        }
                        var back = port(h, source, REAR);
                        if (back == null || back.receive(lu, true).acceptedPackets() != 1 || converter.storageEnergy() != 0) {
                            sourceIssues.add("LU simulation or rear port failed");
                        } else if (back.receive(lu, false).acceptedPackets() != 1 || converter.storageEnergy() != input) {
                            sourceIssues.add("actual LU credit failed");
                        }
                    }
                    tick[0] = h.getLevel().getGameTime();
                } catch (RuntimeException failure) { B04FilterTestSupport.closePlayer(actor); throw failure; }
            }).thenIdle(1).thenExecute(() -> {
                if (sourceIssues.isEmpty() && receiverIssues.isEmpty()
                    && sourceBe instanceof EnergyConverterBlockEntity converter
                    && receiverBe instanceof PassiveBatteryBlockEntity zpm) {
                    if (h.getLevel().getGameTime() - tick[0] != 1 || zpm.energyStored() != output
                        || converter.totalEmittedUnits() != output || converter.storageEnergy() != 0) {
                        conversionIssues.add("natural LU to QU storage balance differs");
                    }
                }
            }).thenIdle(1).thenExecute(() -> {
                try {
                    if (sourceIssues.isEmpty() && receiverIssues.isEmpty() && conversionIssues.isEmpty()
                        && sourceBe instanceof EnergyConverterBlockEntity converter
                        && receiverBe instanceof PassiveBatteryBlockEntity zpm
                        && (zpm.energyStored() != output || converter.totalEmittedUnits() != output)) {
                        conversionIssues.add("duplicate output");
                    }
                    var result = sourceIssues.isEmpty() && receiverIssues.isEmpty() && conversionIssues.isEmpty()
                        ? "PASS" : "RUNTIME_BOUNDARY_RED";
                    System.out.println(MARKER + "_SUMMARY id=" + id + " sourceBE=" + sourceBe.getClass().getSimpleName()
                        + " sourceIssues=" + sourceIssues + " receiverIssues=" + receiverIssues + " conversionIssues="
                        + conversionIssues + " conversionTested=" + (sourceIssues.isEmpty() && receiverIssues.isEmpty())
                        + " suppliedHosts=true result=" + result);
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

    private static void place(GameTestHelper h, ServerPlayer actor, BlockPos pos, String path,
            BlockPos support, Direction clicked) {
        var key = ResourceLocation.parse("gt6modern:machine/" + path);
        var item = BuiltInRegistries.ITEM.get(key);
        fixture(item instanceof BlockItem && BuiltInRegistries.ITEM.getKey(item).equals(key), "exact physical item " + path);
        var stack = new ItemStack(item);
        actor.setPos(pos.getCenter().add(0, 0, 2));
        actor.setYRot(0);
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
