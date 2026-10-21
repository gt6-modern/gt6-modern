// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.placeMachine;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.gt6modern.neoforge.transport.TransportConnectionGeometry;

/** Real RU sources and consumers; no source-state injection or manual Post dispatcher. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04TachometerGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final SensorMeasurementKind KIND = SensorMeasurementKind.TACHOMETER;

    static BlockState axleState(int id, Direction axis) {
        var state = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(
            "gt6modern:transport/rotational_axle/" + id)).get().defaultBlockState();
        return TransportConnectionGeometry.withConnection(
            TransportConnectionGeometry.withConnection(state, axis, true), axis.getOpposite(), true);
    }

    static BlockState machineState(String path, Direction front) {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/" + path))
            .get().defaultBlockState().setValue(BlockStateProperties.FACING, front);
    }

    static MachineBlockEntity sensor(ServerLevel level, BlockPos pos, Direction input, int averaging) {
        var sensor = placeMachine(level, pos, 31019);
        sensor.setSensorFacings(input == Direction.SOUTH ? Direction.NORTH : Direction.SOUTH, input);
        while (sensor.sensorState().mode() != SensorMode.GREATER) sensor.sensorState().cycleMode();
        sensor.sensorState().setSetPoint(0);
        sensor.sensorState().setAveragingLength(averaging);
        sensor.sensorPanelChanged(false);
        return sensor;
    }

    static SensorReading reading(CatalogTransportBlockEntity axle) {
        return SensorTransportMeasurements.measureSource(KIND, axle);
    }

    static void expect(MachineBlockEntity sensor, long value, long max) {
        require(sensor.sensorReading().equals(Optional.of(new SensorReading(value, max))),
            "waiting for Tachometer " + value + "/" + max + ", got " + sensor.sensorReading());
    }

    static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    /** Observe precisely when the real Post commits, before later host ticks can publish another epoch. */
    static final class Probe {
        int commits;
        int positiveCommits;
        boolean failed;
        Probe(GameTestHelper helper, MachineBlockEntity sensor, CatalogTransportBlockEntity axle) {
            sensor.observeChangedForTest(() -> {
                if (failed || sensor.sensorReading().isEmpty()) return;
                commits++;
                SensorReading actual = sensor.sensorReading().orElseThrow();
                if (!actual.equals(reading(axle)) || !axle.axleRotationReading().equals(Optional.of(actual))) {
                    failed = true;
                    // Report through the GameTest scheduler, never throw out of the server Post event.
                    helper.runAfterDelay(1, () -> helper.fail("natural Tachometer Post differs from current authoritative axle publication"));
                }
                if (actual.value() > 0) positiveCommits++;
            });
            registerCleanup(helper, () -> sensor.observeChangedForTest(null));
        }
    }

    private static void water(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE); helper.setBlock(pos.east(), Blocks.STONE);
        helper.setBlock(pos.north(), Blocks.STONE); helper.setBlock(pos.south(), Blocks.STONE);
        helper.setBlock(pos, Blocks.WATER);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650)
    public static void realCrankAxlePumpPublishesRuAndDrivesLamp(GameTestHelper helper) {
        BlockPos crank = new BlockPos(2, 2, 3), axlePos = crank.east(), pumpPos = axlePos.east(), waterPos = pumpPos.east();
        helper.setBlock(crank, machineState("placeable/32111", Direction.EAST));
        helper.setBlock(axlePos, axleState(24800, Direction.EAST));
        helper.setBlock(pumpPos, machineState("fluid_pump/16001", Direction.EAST));
        water(helper, waterPos);
        var axle = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
        var sensor = sensor(helper.getLevel(), helper.absolutePos(axlePos.south()), Direction.NORTH, 1);
        BlockPos lamp = axlePos.south(2);
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        var probe = new Probe(helper, sensor, axle);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(crank).getCenter());
        for (int tick = 3; tick <= 540; tick++) helper.runAtTickTime(tick, () -> helper.useBlock(crank, player));
        helper.runAtTickTime(100, () -> {
            expect(sensor, 16, 16);
            require(probe.positiveCommits > 0, "no actual Post observed transferred RU");
            require(helper.getBlockState(lamp).getValue(BlockStateProperties.LIT), "real sensor did not light actual lamp");
            require(sensor.sensorRedstoneOn(Direction.NORTH) == 0, "sensor emitted toward axle input");
        });
        helper.runAtTickTime(560, () -> {
            var pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            require(helper.getLevel().getFluidState(helper.absolutePos(waterPos)).isEmpty()
                && pump.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() == 1000,
                "real crank/axle/pump chain must remove one water source into1000mB");
            require(pump.state().storedRu() < 8192, "pump work was not debited");
            expect(sensor, 0, 16);
            require(!helper.getBlockState(lamp).getValue(BlockStateProperties.LIT), "stopped source left lamp on");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void finiteCellMotorAxlePumpDebitsSourceAndPublishesSameRu(GameTestHelper helper) {
        BlockPos cell = new BlockPos(1, 2, 3), motor = cell.east(), axlePos = motor.east();
        BlockPos pumpPos = axlePos.east(), waterPos = pumpPos.east();
        helper.setBlock(cell, machineState("battery_box/14001", Direction.EAST));
        helper.setBlock(motor, machineState("energy_converter/10021", Direction.EAST));
        helper.setBlock(axlePos, axleState(24810, Direction.EAST));
        helper.setBlock(pumpPos, machineState("fluid_pump/16001", Direction.EAST));
        water(helper, waterPos);
        var source = (PassiveBatteryBlockEntity) helper.getBlockEntity(cell);
        var axle = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
        var sensor = sensor(helper.getLevel(), helper.absolutePos(axlePos.south()), Direction.NORTH, 1);
        var probe = new Probe(helper, sensor, axle);
        helper.runAtTickTime(3, () -> {
            for (int i = 0; i < 18; i++) require(source.receive(
                new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 32), false).acceptedPackets() == 32,
                "finite physical cell rejected charge");
            require(source.energyStored() == 18432, "wrong initial finite charge");
        });
        helper.runAtTickTime(100, () -> {
            require(probe.positiveCommits > 0 && sensor.sensorState().redstone() == 15,
                "motor's actual RU did not reach Tachometer control");
            require(source.energyStored() < 18432, "motor did not debit cell");
        });
        helper.runAtTickTime(620, () -> {
            var converter = (EnergyConverterBlockEntity) helper.getBlockEntity(motor);
            var pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            require(source.energyStored() == 0 && converter.storageEnergy() == 0, "finite source was not exhausted");
            require(helper.getLevel().getFluidState(helper.absolutePos(waterPos)).isEmpty()
                && pump.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() == 1000, "motor chain did not perform real work");
            long emitted = converter.totalEmittedUnits();
            require(emitted > 8192 && emitted <= 9216 && pump.state().storedRu() + 2048 + 16 == emitted,
                "cell conversion, axle spin-up and water-work accounting disagree");
            expect(sensor, 0, 128);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void signedShortRefusedAndSimulatedTransfersKeepPublishedEpoch(GameTestHelper helper) {
        BlockPos axlePos = new BlockPos(3, 3, 3), pumpPos = axlePos.east();
        helper.setBlock(axlePos, axleState(24810, Direction.EAST));
        helper.setBlock(pumpPos, machineState("fluid_pump/16001", Direction.EAST));
        var axle = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
        var pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
        var sensor = sensor(helper.getLevel(), helper.absolutePos(axlePos.south()), Direction.NORTH, 1);
        var cap = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(axlePos), Direction.WEST);
        require(cap != null, "real axle capability missing");
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            expect(sensor, 0, 128);
            var before = axle.saveWithoutMetadata(helper.getLevel().registryAccess());
            require(cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 2), true).acceptedPackets() == 2,
                "simulation rejected a theoretical offer");
            for (int repeat = 0; repeat < 5; repeat++) require(reading(axle).equals(new SensorReading(0, 128)), "read advanced epoch");
            require(before.equals(axle.saveWithoutMetadata(helper.getLevel().registryAccess())) && pump.state().storedRu() == 0,
                "simulation or reading mutated provider/consumer");
            require(cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 2), false).acceptedPackets() == 2,
                "negative spin-up not consumed");
            require(pump.state().storedRu() == 0 && reading(axle).value() == 0, "spin-up was sent downstream or prematurely published");
        }).thenWaitUntil(() -> expect(sensor, 32, 128)).thenExecute(() -> {
            // The sensor retains its last Post sample; the axle may already have published the next host tick.
            // Bind purity assertions to this callback's real provider epoch, not that older sensor sample.
            SensorReading publicationBefore = reading(axle);
            require(publicationBefore.max() == 128, "current provider lost its rated maximum");
            // Real consumer admission pre-fills its finite buffer to leave exactly one16RU packet.
            require(!pump.state().stopped() && pump.state().storedRu() == 0, "pump admission prerequisite changed");
            require(pump.nativeEnergyHandler(Direction.WEST).receive(new EnergyPacket(
                StarterEnergyTypes.KINETIC_ROTATION, 16, 511), false).acceptedPackets() == 511, "pump prefill failed");
            require(pump.state().storedRu() == 8176, "prefill did not leave exactly one16RU packet");
            require(cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 16, 2), false).acceptedPackets() == 1,
                "short downstream acceptance must be one whole packet");
            require(pump.state().storedRu() == 8192, "short transfer did not debit accepted units into pump");
            require(reading(axle).equals(publicationBefore), "current transfer overwrote previous publication");
            // Check full-buffer refusal before a natural pump work tick may spend RU on its front probe.
            require(cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 2), false).acceptedPackets() == 0,
                "full consumer must refuse real RU");
            require(pump.state().storedRu() == 8192 && reading(axle).equals(publicationBefore),
                "refusal changed consumer energy or published reading prematurely");
        }).thenWaitUntil(() -> expect(sensor, 16, 128))
            .thenWaitUntil(() -> expect(sensor, 0, 128)).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160)
    public static void allSixInputsKeepOutputFacesAndCompactSavedPanel(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(3, 3, 3);
        var sequence = helper.startSequence();
        for (Direction input : Direction.values()) {
            Direction axis = input.getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
            BlockPos axlePos = sensorPos.relative(input);
            MachineBlockEntity[] sensor = {null};
            CatalogTransportBlockEntity[] axle = {null};
            sequence.thenExecute(() -> {
                helper.setBlock(axlePos, axleState(24810, axis));
                axle[0] = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
                sensor[0] = sensor(helper.getLevel(), helper.absolutePos(sensorPos), input, 1);
            }).thenIdle(3).thenExecute(() -> {
                var cap = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(axlePos), axis);
                require(cap != null && cap.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1), false)
                    .acceptedPackets() == 1, "six-input real spin-up rejected " + input);
            }).thenWaitUntil(() -> expect(sensor[0], 16, 128)).thenExecute(() -> {
                var live = sensor[0];
                for (Direction face : Direction.values()) {
                    int expected = face == input ? 0 : 15;
                    require(live.sensorRedstoneOn(face) == expected
                        && live.getBlockState().getSignal(helper.getLevel(), live.getBlockPos(), face.getOpposite()) == expected,
                        "six-input actual redstone side mismatch " + input + "/" + face);
                }
                live.sensorState().setAveragingLength(3);
                live.sensorState().setSetPoint(7); live.sensorState().toggleHexadecimal();
                live.sensorPanelChanged(false);
                var restored = (MachineBlockEntity) ((EntityBlock) live.getBlockState().getBlock())
                    .newBlockEntity(live.getBlockPos(), live.getBlockState());
                require(restored != null, "fresh sensor construction failed");
                restored.loadWithComponents(live.saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
                require(panel(restored).equals(panel(live)) && restored.sensorReading().isEmpty(), "full panel or transient raw contract changed");
                CompoundTag update = live.getUpdateTag(helper.getLevel().registryAccess());
                require(!update.getCompound("gt6modern_sensor_visual").contains("averaging"), "compact sync leaked history");
                restored.handleUpdateTag(update, helper.getLevel().registryAccess());
                require(restored.sensorPanelVisual().equals(live.sensorPanelVisual()), "numeric compact sync mismatch");
                helper.setBlock(sensorPos, Blocks.AIR); helper.setBlock(axlePos, Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void universalRelaysForwardOneHopButOpaqueRelaysAndChainsDoNot(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(3, 3, 4), relayPos = sensorPos.north(), axlePos = relayPos.north();
        helper.setBlock(axlePos, axleState(24810, Direction.EAST));
        var axle = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
        var sensor = sensor(helper.getLevel(), helper.absolutePos(sensorPos), Direction.NORTH, 1);
        helper.setBlock(axlePos.east(), machineState("fluid_pump/16001", Direction.EAST));
        var sequence = helper.startSequence();
        for (int id : new int[]{30255, 30755, 30000, 30001, 30002, 30500, 30501, 30502}) {
            sequence.thenExecute(() -> {
                helper.setBlock(relayPos, Blocks.AIR);
                var relay = placeMachine(helper.getLevel(), helper.absolutePos(relayPos), id);
                relay.extender().setFront(Direction.NORTH); relay.extender().setSecond(Direction.DOWN);
            }).thenIdle(3).thenExecute(() -> expect(sensor, 0, id == 30255 || id == 30755 ? 128 : 0));
            if (id == 30255 || id == 30755) {
                sequence.thenExecute(() -> require(axle.nativeEnergyHandler(Direction.WEST).receive(
                    new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1), false).acceptedPackets() == 1,
                    "actual axle offer through universal fixture refused"))
                    .thenWaitUntil(() -> expect(sensor, 16, 128));
            }
        }
        sequence.thenExecute(() -> {
            helper.setBlock(relayPos, Blocks.AIR);
            var relay = placeMachine(helper.getLevel(), helper.absolutePos(relayPos), 30255);
            relay.extender().setFront(Direction.NORTH); relay.extender().setSecond(Direction.DOWN);
            helper.setBlock(axlePos, Blocks.AIR);
            var second = placeMachine(helper.getLevel(), helper.absolutePos(axlePos), 30255);
            second.extender().setFront(Direction.SOUTH); second.extender().setSecond(Direction.DOWN);
            require(axle.isRemoved() && reading(axle).equals(SensorReading.ZERO), "old source identity remained readable");
        }).thenIdle(2).thenExecute(() -> {
            expect(sensor, 0, 0);
            while (sensor.sensorState().mode() != SensorMode.FULL) sensor.sensorState().cycleMode();
            sensor.sensorPanelChanged(false);
        }).thenIdle(2).thenExecute(() -> {
            require(sensor.sensorState().redstone() == 15, "absent-source FULL0>=0 contract changed");
            // Pointing a relay back to the sensor must terminate rather than recurse.
            var relay = (MachineBlockEntity) helper.getBlockEntity(relayPos);
            relay.extender().setFront(Direction.SOUTH); relay.extender().setSecond(Direction.SOUTH);
        }).thenIdle(2).thenExecute(() -> expect(sensor, 0, 0)).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void overloadRemovalAndReplacementResolveOnlyCurrentIdentity(GameTestHelper helper) {
        BlockPos axlePos = new BlockPos(3, 3, 3);
        helper.setBlock(axlePos, axleState(24800, Direction.EAST));
        var axle = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
        var sensor = sensor(helper.getLevel(), helper.absolutePos(axlePos.south()), Direction.NORTH, 1);
        var cached = axle.nativeEnergyHandler(Direction.WEST);
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            expect(sensor, 0, 16);
            require(cached.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 17, 1), false).acceptedPackets() == 1,
                "overspeed offer not consumed");
            require(axle.isRemoved() && reading(axle).equals(SensorReading.ZERO), "overloaded old identity readable");
        }).thenWaitUntil(() -> expect(sensor, 0, 0)).thenExecute(() -> {
            helper.setBlock(axlePos, axleState(24810, Direction.EAST));
            require(cached.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 16, 1), false).acceptedPackets() == 0,
                "stale source handle reattached to replacement");
        }).thenWaitUntil(() -> expect(sensor, 0, 128)).thenSucceed();
    }
}
