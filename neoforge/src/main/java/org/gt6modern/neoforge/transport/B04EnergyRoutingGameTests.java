// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04EnergyRoutingGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_catalog_energy";

    private static final ResourceLocation CABLE_28077 = ResourceLocation.parse("gt6modern:transport/electric_cable/28077");
    private static final ResourceLocation WIRE_28065 = ResourceLocation.parse("gt6modern:transport/electric_wire/28065");
    private static final ResourceLocation CABLE_28066 = ResourceLocation.parse("gt6modern:transport/electric_cable/28066");
    private static final ResourceLocation SINK_14000 = ResourceLocation.parse("gt6modern:machine/battery_box/14000");

    // ------------------------------------------------------------------
    // 1
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void splitPartialSinksSimulateThenCommit(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 3, 3);
        BlockPos southPos = center.south();
        BlockPos eastPos = center.east();

        helper.setBlock(center, wire(CABLE_28077));
        helper.setBlock(southPos, sinkFacing(Direction.NORTH));
        helper.setBlock(eastPos, sinkFacing(Direction.WEST));

        CatalogTransportBlockEntity wire = requireWire(helper, center);
        PassiveBatteryBlockEntity south = requireSink(helper, southPos);
        PassiveBatteryBlockEntity east = requireSink(helper, eastPos);

        long southCapacity = south.capacity();
        south.applyPlacedCharge(southCapacity - 7);
        east.applyPlacedCharge(0);
        require(south.energyStored() == southCapacity - 7, "south initial wrong: " + south.energyStored());
        require(east.energyStored() == 0, "east initial wrong: " + east.energyStored());

        Gt6EnergyHandler cap = wireCap(helper, center, Direction.WEST);

        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 3);
        long accepted = cap.receive(offer, true).acceptedPackets();
        require(accepted == 3, "simulate accepted " + accepted + " expected 3");
        require(south.energyStored() == southCapacity - 7, "south changed on simulate");
        require(east.energyStored() == 0, "east changed on simulate");

        long real = cap.receive(offer, false).acceptedPackets();
        require(real == 3, "real accepted " + real + " expected 3");
        require(south.energyStored() == southCapacity, "south after commit " + south.energyStored());
        require(east.energyStored() == 14, "east after commit " + east.energyStored());

        var state = wire.energyRuntime().state();
        require(state.packetsThisTick() == 3, "wire packets " + state.packetsThisTick());
        require(state.wattsThisTick() == 21, "wire watts " + state.wattsThisTick());
        require(state.burnCounter() == 0, "wire burn " + state.burnCounter());

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 2
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void sharedSinkVisitedOnceFromTwoFaces(GameTestHelper helper) {
        BlockPos rootPos = new BlockPos(2, 3, 2);
        BlockPos southPos = new BlockPos(2, 3, 3);
        BlockPos eastPos = new BlockPos(3, 3, 2);
        BlockPos sinkPos = new BlockPos(3, 3, 3);

        helper.setBlock(rootPos, wire(WIRE_28065));
        helper.setBlock(southPos, wire(WIRE_28065));
        helper.setBlock(eastPos, wire(WIRE_28065));
        helper.setBlock(sinkPos, sinkFacing(Direction.NORTH));

        CatalogTransportBlockEntity root = requireWire(helper, rootPos);
        CatalogTransportBlockEntity south = requireWire(helper, southPos);
        CatalogTransportBlockEntity east = requireWire(helper, eastPos);
        PassiveBatteryBlockEntity sink = requireSink(helper, sinkPos);
        sink.applyPlacedCharge(0);

        Gt6EnergyHandler cap = wireCap(helper, rootPos, Direction.WEST);

        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 12, 12);
        long accepted = cap.receive(offer, true).acceptedPackets();
        require(accepted == 8, "simulate accepted " + accepted + " expected 8");
        require(sink.energyStored() == 0, "sink changed on simulate");

        long real = cap.receive(offer, false).acceptedPackets();
        require(real == 8, "real accepted " + real + " expected 8");
        require(sink.energyStored() == 64, "sink after commit " + sink.energyStored());

        var rootState = root.energyRuntime().state();
        var southState = south.energyRuntime().state();
        var eastState = east.energyRuntime().state();
        require(rootState.packetsThisTick() == 8, "root packets " + rootState.packetsThisTick());
        require(southState.packetsThisTick() == 8, "south packets " + southState.packetsThisTick());
        require(eastState.packetsThisTick() == 0, "east packets " + eastState.packetsThisTick());
        require(rootState.burnCounter() == 0, "root burn " + rootState.burnCounter());
        require(southState.burnCounter() == 0, "south burn " + southState.burnCounter());
        require(eastState.burnCounter() == 0, "east burn " + eastState.burnCounter());

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 3
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void closedSquareTerminatesAndRejectsWithoutSink(GameTestHelper helper) {
        BlockPos rootPos = new BlockPos(2, 3, 2);
        BlockPos southPos = new BlockPos(2, 3, 3);
        BlockPos southeastPos = new BlockPos(3, 3, 3);
        BlockPos eastPos = new BlockPos(3, 3, 2);
        BlockPos sinkPos = new BlockPos(4, 3, 2);

        helper.setBlock(rootPos, wire(WIRE_28065));
        helper.setBlock(southPos, wire(WIRE_28065));
        helper.setBlock(southeastPos, wire(WIRE_28065));
        helper.setBlock(eastPos, wire(WIRE_28065));
        helper.setBlock(sinkPos, sinkFacing(Direction.WEST));

        CatalogTransportBlockEntity root = requireWire(helper, rootPos);
        CatalogTransportBlockEntity south = requireWire(helper, southPos);
        CatalogTransportBlockEntity southeast = requireWire(helper, southeastPos);
        CatalogTransportBlockEntity east = requireWire(helper, eastPos);
        PassiveBatteryBlockEntity sink = requireSink(helper, sinkPos);
        sink.applyPlacedCharge(0);

        Gt6EnergyHandler cap = wireCap(helper, rootPos, Direction.WEST);

        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 16, 1);
        long accepted = cap.receive(offer, false).acceptedPackets();
        require(accepted == 1, "accepted " + accepted + " expected 1");
        require(sink.energyStored() == 8, "sink after route " + sink.energyStored() + " expected 8");

        require(root.energyRuntime().state().packetsThisTick() == 1, "root packets " + root.energyRuntime().state().packetsThisTick());
        require(south.energyRuntime().state().packetsThisTick() == 1, "south packets " + south.energyRuntime().state().packetsThisTick());
        require(southeast.energyRuntime().state().packetsThisTick() == 1, "southeast packets " + southeast.energyRuntime().state().packetsThisTick());
        require(east.energyRuntime().state().packetsThisTick() == 1, "east packets " + east.energyRuntime().state().packetsThisTick());

        long rootBefore = root.energyRuntime().state().packetsThisTick();
        long southBefore = south.energyRuntime().state().packetsThisTick();
        long southeastBefore = southeast.energyRuntime().state().packetsThisTick();
        long eastBefore = east.energyRuntime().state().packetsThisTick();

        helper.setBlock(sinkPos, Blocks.AIR);

        long sim = cap.receive(offer, true).acceptedPackets();
        require(sim == 0, "simulate without sink accepted " + sim + " expected 0");
        long real = cap.receive(offer, false).acceptedPackets();
        require(real == 0, "real without sink accepted " + real + " expected 0");

        require(root.energyRuntime().state().packetsThisTick() == rootBefore, "root packets changed without sink");
        require(south.energyRuntime().state().packetsThisTick() == southBefore, "south packets changed without sink");
        require(southeast.energyRuntime().state().packetsThisTick() == southeastBefore, "southeast packets changed without sink");
        require(east.energyRuntime().state().packetsThisTick() == eastBefore, "east packets changed without sink");

        require(root.energyRuntime().state().burnCounter() == 0, "root burn " + root.energyRuntime().state().burnCounter());
        require(south.energyRuntime().state().burnCounter() == 0, "south burn " + south.energyRuntime().state().burnCounter());
        require(southeast.energyRuntime().state().burnCounter() == 0, "southeast burn " + southeast.energyRuntime().state().burnCounter());
        require(east.energyRuntime().state().burnCounter() == 0, "east burn " + east.energyRuntime().state().burnCounter());

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 4
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void overloadedPartialAcceptanceBillsWholeOffer(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 3, 3);
        BlockPos sinkPos = center.east();

        helper.setBlock(center, wire(CABLE_28066));
        helper.setBlock(sinkPos, sinkFacing(Direction.EAST));

        CatalogTransportBlockEntity wire = requireWire(helper, center);
        PassiveBatteryBlockEntity sink = requireSink(helper, sinkPos);
        long capacity = sink.capacity();
        sink.applyPlacedCharge(capacity - 14);
        require(sink.energyStored() == capacity - 14, "sink initial " + sink.energyStored());

        Gt6EnergyHandler cap = wireCap(helper, center, Direction.WEST);

        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 8);

        long sim = cap.receive(offer, true).acceptedPackets();
        require(sim == 8, "simulate accepted " + sim + " expected 8");
        require(sink.energyStored() == capacity - 14, "sink changed on simulate");
        require(wire.energyRuntime().state().packetsThisTick() == 0, "wire packets changed on simulate");
        require(wire.energyRuntime().state().burnCounter() == 0, "wire burn changed on simulate");

        long real = cap.receive(offer, false).acceptedPackets();
        require(real == 8, "real accepted " + real + " expected 8");
        require(sink.energyStored() == capacity, "sink after commit " + sink.energyStored() + " expected " + capacity);

        var state = wire.energyRuntime().state();
        require(state.packetsThisTick() == 2, "wire packets " + state.packetsThisTick() + " expected 2");
        require(state.wattsThisTick() == 14, "wire watts " + state.wattsThisTick() + " expected 14");
        require(state.burnCounter() == 1, "wire burn " + state.burnCounter() + " expected 1");

        long packetsBefore = state.packetsThisTick();
        long wattsBefore = state.wattsThisTick();
        int burnBefore = state.burnCounter();

        long whenFull = cap.receive(offer, false).acceptedPackets();
        require(whenFull == 0, "full sink accepted " + whenFull + " expected 0");
        require(state.packetsThisTick() == packetsBefore, "packets changed when full");
        require(state.wattsThisTick() == wattsBefore, "watts changed when full");
        require(state.burnCounter() == burnBefore, "burn changed when full");

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 5
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void cachedWireCapabilityRejectsAfterRemoval(GameTestHelper helper) {
        BlockPos center = new BlockPos(3, 3, 3);
        BlockPos sinkPos = center.east();

        helper.setBlock(center, wire(CABLE_28077));
        helper.setBlock(sinkPos, sinkFacing(Direction.WEST));

        requireWire(helper, center);
        PassiveBatteryBlockEntity sink = requireSink(helper, sinkPos);
        sink.applyPlacedCharge(0);

        Gt6EnergyHandler cap = wireCap(helper, center, Direction.WEST);

        helper.setBlock(center, Blocks.AIR);

        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1);

        long sim = cap.receive(offer, true).acceptedPackets();
        require(sim == 0, "simulate after removal accepted " + sim + " expected 0");
        long real = cap.receive(offer, false).acceptedPackets();
        require(real == 0, "real after removal accepted " + real + " expected 0");
        require(sink.energyStored() == 0, "sink after removal " + sink.energyStored() + " expected 0");

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------
    private static BlockState wire(ResourceLocation id) {
        BlockState state = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
        require(state.getBlock() != Blocks.AIR, "missing wire block " + id);
        return state;
    }

    private static BlockState sinkFacing(Direction facing) {
        BlockState state = BuiltInRegistries.BLOCK.get(SINK_14000).defaultBlockState();
        require(state.getBlock() != Blocks.AIR, "missing sink block " + SINK_14000);
        return state.setValue(BlockStateProperties.FACING, facing);
    }

    private static CatalogTransportBlockEntity requireWire(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getBlockEntity(pos);
        require(be instanceof CatalogTransportBlockEntity,
            "expected CatalogTransportBlockEntity at " + pos + " got " + be);
        return (CatalogTransportBlockEntity) be;
    }

    private static PassiveBatteryBlockEntity requireSink(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getBlockEntity(pos);
        require(be instanceof PassiveBatteryBlockEntity,
            "expected PassiveBatteryBlockEntity at " + pos + " got " + be);
        return (PassiveBatteryBlockEntity) be;
    }

    private static Gt6EnergyHandler wireCap(GameTestHelper helper, BlockPos pos, Direction side) {
        Gt6EnergyHandler handler = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pos), side);
        require(handler != null, "expected nonnull energy capability at " + pos + " " + side);
        return handler;
    }

    private static void require(boolean value, String message) {
        if (!value) throw new GameTestAssertException(message);
    }

@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
public static void sourceCanReceiveOnceThroughAnotherFace(GameTestHelper helper) {
    BlockPos sourcePos = new BlockPos(1, 3, 2);
    BlockPos rootPos = new BlockPos(2, 3, 2);
    BlockPos southPos = new BlockPos(2, 3, 3);
    BlockPos southwestPos = new BlockPos(1, 3, 3);
    helper.setBlock(sourcePos, sinkFacing(Direction.EAST));
    helper.setBlock(rootPos, wire(WIRE_28065));
    helper.setBlock(southPos, wire(WIRE_28065));
    helper.setBlock(southwestPos, wire(WIRE_28065));
    PassiveBatteryBlockEntity source = requireSink(helper, sourcePos);
    source.applyPlacedCharge(100);
    CatalogTransportBlockEntity root = requireWire(helper, rootPos);
    CatalogTransportBlockEntity south = requireWire(helper, southPos);
    CatalogTransportBlockEntity southwest = requireWire(helper, southwestPos);
    EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1);
    require(wireCap(helper, rootPos, Direction.WEST).receive(offer, true).acceptedPackets() == 1, "root west receive accepted");
    require(source.energyStored() == 100, "source unchanged before tick");
    require(root.energyRuntime().state().packetsThisTick() == 0, "root packets zero before tick");
    require(south.energyRuntime().state().packetsThisTick() == 0, "south packets zero before tick");
    require(southwest.energyRuntime().state().packetsThisTick() == 0, "southwest packets zero before tick");
    PassiveBatteryBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(sourcePos), helper.getBlockState(sourcePos), source);
    require(source.energyStored() == 94, "source drained to 94");
    require(root.energyRuntime().state().packetsThisTick() == 1, "root packets one after tick");
    require(south.energyRuntime().state().packetsThisTick() == 1, "south packets one after tick");
    require(southwest.energyRuntime().state().packetsThisTick() == 1, "southwest packets one after tick");
    require(root.energyRuntime().state().wattsThisTick() == 6, "root watts six");
    require(south.energyRuntime().state().wattsThisTick() == 4, "south watts four");
    require(southwest.energyRuntime().state().wattsThisTick() == 2, "southwest watts two");
    helper.succeed();
}
}
