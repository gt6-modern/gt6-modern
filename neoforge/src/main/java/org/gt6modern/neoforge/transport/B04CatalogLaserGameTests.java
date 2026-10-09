// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04CatalogLaserGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation LASER = ResourceLocation.parse("gt6modern:machine/laser_chain/10101");
    private static final ResourceLocation ABSORBER = ResourceLocation.parse("gt6modern:machine/laser_chain/10151");
    private static final ResourceLocation WIRE_24900 = ResourceLocation.parse("gt6modern:transport/laser_wire/24900");
    private static final ResourceLocation CABLE_28066 = ResourceLocation.parse("gt6modern:transport/electric_cable/28066");
    private static final ResourceLocation SINK_14500 = ResourceLocation.parse("gt6modern:machine/battery_box/14500");
    private static final ResourceLocation SINK_14000 = ResourceLocation.parse("gt6modern:machine/battery_box/14000");

    private static final EnergyTypeId EU = StarterEnergyTypes.ELECTRICITY;
    private static final EnergyTypeId LU = StarterEnergyTypes.LIGHT;

    // (1) Converter 10101: EU32 in -> LIGHT16 x1 out, routed through two LU24900 wires.
    @GameTest(template = TEMPLATE, batch = "b04_catalog_laser", timeoutTicks = 100)
    public static void realLaserFeedsTwoLosslessWires(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(2, 2, 3);
        BlockPos wireA = new BlockPos(3, 2, 3);
        BlockPos wireB = new BlockPos(4, 2, 3);
        BlockPos sinkPos = new BlockPos(5, 2, 3);

        helper.setBlock(sourcePos, state(LASER).setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(wireA, state(WIRE_24900));
        helper.setBlock(wireB, state(WIRE_24900));
        // Sink faces EAST so its passive sink faces away from the wires (wires sit to its WEST).
        helper.setBlock(sinkPos, state(SINK_14500).setValue(BlockStateProperties.FACING, Direction.EAST));

        EnergyConverterBlockEntity source = (EnergyConverterBlockEntity) helper.getBlockEntity(sourcePos);
        PassiveBatteryBlockEntity sink = (PassiveBatteryBlockEntity) helper.getBlockEntity(sinkPos);

        // Input side (WEST, opposite FRONT EAST) receives EU32.
        Gt6EnergyHandler input = sideHandler(helper, sourcePos, Direction.WEST);
        long acceptedIn = input.receive(new EnergyPacket(EU, 32, 1), false).acceptedPackets();
        require(acceptedIn == 1, "converter10101 rejected a legal EU32 input packet, accepted=" + acceptedIn);
        require(source.storageEnergy() == 32, "converter10101 storage holds " + source.storageEnergy() + " not 32 after EU32 input");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            require(source.totalEmittedUnits() == 16,
                "converter10101 emitted " + source.totalEmittedUnits() + " not 16 LIGHT units");
            require(sink.energyStored() == 16,
                "sink14500 stored " + sink.energyStored() + " not 16 through lossless LU wires");
            require(source.storageEnergy() == 0,
                "converter10101 buffer holds " + source.storageEnergy() + " not 0 after emission");
        }).thenSucceed();

        // LU24900 wire A and B each have arms toward source and sink neighbours.
        assertArmToward(helper, wireA, Direction.WEST);
        assertArmToward(helper, wireA, Direction.EAST);
        assertArmToward(helper, wireB, Direction.WEST);
        assertArmToward(helper, wireB, Direction.EAST);
    }

    // (2) Absorber 10151: LIGHT32 in -> EU16 x1 out, routed through two lossy EU cables.
    //     Cable28066 loses 1 unit per segment: sink receives 16 - 2 = 14.
    @GameTest(template = TEMPLATE, batch = "b04_catalog_laser", timeoutTicks = 100)
    public static void absorberFeedsTwoLossyEUCables(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(2, 2, 3);
        BlockPos cableA = new BlockPos(3, 2, 3);
        BlockPos cableB = new BlockPos(4, 2, 3);
        BlockPos sinkPos = new BlockPos(5, 2, 3);

        helper.setBlock(sourcePos, state(ABSORBER).setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(cableA, state(CABLE_28066));
        helper.setBlock(cableB, state(CABLE_28066));
        helper.setBlock(sinkPos, state(SINK_14000).setValue(BlockStateProperties.FACING, Direction.EAST));

        EnergyConverterBlockEntity source = (EnergyConverterBlockEntity) helper.getBlockEntity(sourcePos);
        PassiveBatteryBlockEntity sink = (PassiveBatteryBlockEntity) helper.getBlockEntity(sinkPos);

        // Input side (WEST) receives LIGHT32.
        Gt6EnergyHandler input = sideHandler(helper, sourcePos, Direction.WEST);
        long acceptedIn = input.receive(new EnergyPacket(LU, 32, 1), false).acceptedPackets();
        require(acceptedIn == 1, "absorber10151 rejected a legal LIGHT32 input packet, accepted=" + acceptedIn);
        require(source.storageEnergy() == 32,
            "absorber10151 storage holds " + source.storageEnergy() + " not 32 after LIGHT32 input");

        helper.startSequence().thenIdle(2).thenExecute(() -> {
            require(source.totalEmittedUnits() == 16,
                "absorber10151 emitted " + source.totalEmittedUnits() + " not 16 EU units");
            require(sink.energyStored() == 14,
                "sink14000 stored " + sink.energyStored() + " not 14 after two lossy cable segments");
            require(source.storageEnergy() == 0,
                "absorber10151 buffer holds " + source.storageEnergy() + " not 0 after emission");
        }).thenSucceed();

        assertArmToward(helper, cableA, Direction.WEST);
        assertArmToward(helper, cableA, Direction.EAST);
        assertArmToward(helper, cableB, Direction.WEST);
        assertArmToward(helper, cableB, Direction.EAST);
    }

    // (3) Emitter geometry: typed FRONT arm reflects outType, non-FRONT reflects inType,
    //     and geometry remains defined when the emitter is stopped. Only neighbouring
    //     transport (wire/cable) arms are asserted; never the machine block itself.
    @GameTest(template = TEMPLATE, batch = "b04_catalog_laser", timeoutTicks = 100)
    public static void emitterGeometryTypedArmsAndStopped(GameTestHelper helper) {
        BlockPos laserPos = new BlockPos(2, 2, 3);
        BlockPos laserFront = new BlockPos(3, 2, 3); // EAST FRONT neighbour
        BlockPos laserRear = new BlockPos(1, 2, 3);  // WEST rear neighbour

        // Converter 10101 FRONT EAST emits LU, other faces receive EU.
        helper.setBlock(laserPos, state(LASER).setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(laserFront, state(WIRE_24900));
        helper.setBlock(laserRear, state(CABLE_28066));

        // Wire arm toward the LU-typed front exists; cable arm toward the EU-typed rear exists.
        assertArmToward(helper, laserFront, Direction.WEST);
        assertArmToward(helper, laserRear, Direction.EAST);

        // Swap to mismatched transport types: front becomes CABLE, rear becomes WIRE.
        helper.setBlock(laserFront, state(CABLE_28066));
        helper.setBlock(laserRear, state(WIRE_24900));
        CatalogTransportBlock.refreshConnections(helper.getLevel(), helper.absolutePos(laserFront), helper.getBlockState(laserFront));
        CatalogTransportBlock.refreshConnections(helper.getLevel(), helper.absolutePos(laserRear), helper.getBlockState(laserRear));

        // Mismatched families must not connect: LU front arm gone, EU rear arm gone.
        BlockState frontState = helper.getBlockState(laserFront);
        BlockState rearState = helper.getBlockState(laserRear);
        require(!frontState.getValue(TransportConnectionGeometry.property(Direction.WEST)),
            "mismatched CABLE front still has arm toward WEST");
        require(!rearState.getValue(TransportConnectionGeometry.property(Direction.EAST)),
            "mismatched WIRE rear still has arm toward EAST");

        // Restore proper types; both arms return.
        helper.setBlock(laserFront, state(WIRE_24900));
        helper.setBlock(laserRear, state(CABLE_28066));
        assertArmToward(helper, laserFront, Direction.WEST);
        assertArmToward(helper, laserRear, Direction.EAST);

        EnergyConverterBlockEntity laser = (EnergyConverterBlockEntity) helper.getBlockEntity(laserPos);
        // Stop the emitter; geometry (typed arms) must remain defined while stopped.
        laser.setMachineOn(false);

        assertArmToward(helper, laserFront, Direction.WEST);
        assertArmToward(helper, laserRear, Direction.EAST);

        helper.succeed();
    }

    // (4) Six input sides direct wire; opposite passive sink faces away; simulate accepts 2
    //     without mutation; wrong family rejects; real LIGHT16 x2 stores 32; cached handler
    //     goes stale after the wire is removed and rejects.
    @GameTest(template = TEMPLATE, batch = "b04_catalog_laser", timeoutTicks = 120)
    public static void sixSidesSimulateAndStaleHandlerRejects(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(3, 2, 3);

        // For each direction, run the whole scenario synchronously with a fresh layout.
        for (Direction input : Direction.values()) {
            BlockPos source = sourcePos;
            BlockPos sink = source.relative(input.getOpposite());
            Direction face = input.getOpposite();

            // Clear the 6 neighbours and the center.
            for (Direction d : Direction.values()) {
                helper.setBlock(source.relative(d), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            helper.setBlock(source, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());

            // Center is a WIRE; the sink is a passive battery facing AWAY from center.
            helper.setBlock(source, state(WIRE_24900));
            helper.setBlock(sink, state(SINK_14500).setValue(BlockStateProperties.FACING, face));

            // Obtain the center wire handler on the input face.
            Gt6EnergyHandler cap = sideHandler(helper, source, input);

            // Simulate LIGHT16 x2 => accepts 2, sink untouched, wire telemetry 0.
            CatalogTransportBlockEntity wireEntity = (CatalogTransportBlockEntity) helper.getBlockEntity(source);
            PassiveBatteryBlockEntity sinkEntity = (PassiveBatteryBlockEntity) helper.getBlockEntity(sink);

            long simulated = cap.receive(new EnergyPacket(LU, 16, 2), true).acceptedPackets();
            require(simulated == 2, "simulate accepted " + simulated + " not 2 on input " + input);
            require(sinkEntity.energyStored() == 0,
                "simulate mutated sink to " + sinkEntity.energyStored() + " (expected 0) on input " + input);
            require(wireEntity.laserRuntime().state().transferredThisTick() == 0,
                "simulate mutated wire telemetry on input " + input);

            // Wrong family EU8 x1 real => rejects.
            long wrongFamily = cap.receive(new EnergyPacket(EU, 8, 1), false).acceptedPackets();
            require(wrongFamily == 0, "wrong-family EU accepted=" + wrongFamily + " on input " + input);

            // Real LIGHT16 x2 => accepts 2; sink stores 32; wire telemetry 32.
            long realAccepted = cap.receive(new EnergyPacket(LU, 16, 2), false).acceptedPackets();
            require(realAccepted == 2, "real LIGHT16 x2 accepted=" + realAccepted + " not 2 on input " + input);
            require(sinkEntity.energyStored() == 32,
                "sink stored " + sinkEntity.energyStored() + " not 32 on input " + input);
            require(wireEntity.laserRuntime().state().transferredThisTick() == 32,
                "wire telemetry " + wireEntity.laserRuntime().state().transferredThisTick() + " not 32 on input " + input);

            // Cache the handler, remove center wire; cached handler must go stale and reject.
            helper.setBlock(source, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            long stale = cap.receive(new EnergyPacket(LU, 16, 1), false).acceptedPackets();
            require(stale == 0, "stale handler after center removal accepted=" + stale + " not 0 on input " + input);
            require(sinkEntity.energyStored() == 32, "sink energy changed after stale receive: " + sinkEntity.energyStored() + " != 32");
        }

        helper.succeed();
    }

    // (5) Shared sink two-hop routing. root(2,3,2) SOUTH->(2,3,3) EAST->sink(3,3,3) facing EAST.
    //     Offer LIGHT16 x12; sink cap8 accepts 8 (128 units), south wire records 128,
    //     east wire records 0 (no downstream demand), simulated state unchanged.
    @GameTest(template = TEMPLATE, batch = "b04_catalog_laser", timeoutTicks = 120)
    public static void sharedSinkTwoHopRouting(GameTestHelper helper) {
        BlockPos rootPos = new BlockPos(2, 3, 2);
        BlockPos southPos = new BlockPos(2, 3, 3);
        BlockPos eastPos = new BlockPos(3, 3, 2);
        BlockPos sinkPos = new BlockPos(3, 3, 3);

        // Root is a WIRE (not the laser source) per spec; south/east wires; sink faces EAST.
        helper.setBlock(rootPos, state(WIRE_24900));
        helper.setBlock(southPos, state(WIRE_24900));
        helper.setBlock(eastPos, state(WIRE_24900));
        // Sink faces EAST so its passive sink faces away from the shared wires.
        helper.setBlock(sinkPos, state(SINK_14500).setValue(BlockStateProperties.FACING, Direction.EAST));

        PassiveBatteryBlockEntity sink = (PassiveBatteryBlockEntity) helper.getBlockEntity(sinkPos);
        CatalogTransportBlockEntity rootEntity = (CatalogTransportBlockEntity) helper.getBlockEntity(rootPos);
        CatalogTransportBlockEntity southEntity = (CatalogTransportBlockEntity) helper.getBlockEntity(southPos);
        CatalogTransportBlockEntity eastEntity = (CatalogTransportBlockEntity) helper.getBlockEntity(eastPos);

        // Obtain the ROOT wire handler on its WEST face.
        Gt6EnergyHandler rootHandler = sideHandler(helper, rootPos, Direction.WEST);

        // Simulate LIGHT16 x12 => 8 accepted (sink capacity), sink untouched, telemetry 0.
        long simulated = rootHandler.receive(new EnergyPacket(LU, 16, 12), true).acceptedPackets();
        require(simulated == 8,
            "simulate on shared sink root accepted " + simulated + " not 8");
        require(sink.energyStored() == 0,
            "simulate mutated shared sink to " + sink.energyStored() + " (expected 0)");
        require(rootEntity.laserRuntime().state().transferredThisTick() == 0,
            "simulate mutated root telemetry");
        require(southEntity.laserRuntime().state().transferredThisTick() == 0,
            "simulate mutated south telemetry");
        require(eastEntity.laserRuntime().state().transferredThisTick() == 0,
            "simulate mutated east telemetry");

        // Real offer: sink capacity 8 packets => 128 units max this call.
        long realAccepted = rootHandler.receive(new EnergyPacket(LU, 16, 12), false).acceptedPackets();
        require(realAccepted == 8, "shared sink root accepted " + realAccepted + " not 8");
        require(sink.energyStored() == 128,
            "shared sink stored " + sink.energyStored() + " not 128");

        // Telemetry: root carries 128, south carries 128, east carries nothing this call.
        require(rootEntity.laserRuntime().state().transferredThisTick() == 128,
            "root wire carried " + rootEntity.laserRuntime().state().transferredThisTick() + " not 128");
        require(southEntity.laserRuntime().state().transferredThisTick() == 128,
            "south wire carried " + southEntity.laserRuntime().state().transferredThisTick() + " not 128");
        require(eastEntity.laserRuntime().state().transferredThisTick() == 0,
            "east wire carried " + eastEntity.laserRuntime().state().transferredThisTick() + " not 0");

        helper.succeed();
    }

    private static long southWireCarried(GameTestHelper helper, BlockPos pos) {
        CatalogTransportBlockEntity entity = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
        return entity.laserRuntime().state().transferredThisTick();
    }

    private static long eastWireCarried(GameTestHelper helper, BlockPos pos) {
        CatalogTransportBlockEntity entity = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
        return entity.laserRuntime().state().transferredThisTick();
    }

    private static void assertArmToward(GameTestHelper helper, BlockPos pos, Direction towardNeighbour) {
        BlockPos absolute = helper.absolutePos(pos);
        CatalogTransportBlock.refreshConnections(helper.getLevel(), absolute, helper.getBlockState(pos));
        BlockState state = helper.getBlockState(pos);
        require(state.getValue(TransportConnectionGeometry.property(towardNeighbour)),
            "transport arm missing toward " + towardNeighbour + " at " + pos);
    }

    private static BlockState state(ResourceLocation id) {
        Block block = BuiltInRegistries.BLOCK.get(id);
        require(block != null && !block.defaultBlockState().isAir(), "missing block " + id);
        return block.defaultBlockState();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Gt6EnergyHandler sideHandler(GameTestHelper helper, BlockPos pos, Direction side) {
        Gt6EnergyHandler handler = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pos), side
        );
        if (handler == null) {
            throw new GameTestAssertException("no native packet handler at " + pos + " side " + side);
        }
        return handler;
    }
}
