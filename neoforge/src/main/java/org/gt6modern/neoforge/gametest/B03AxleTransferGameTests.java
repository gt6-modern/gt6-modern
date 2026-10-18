// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.HandCrankBlock;
import org.gt6modern.neoforge.machine.RotationalPumpBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.gt6modern.neoforge.transport.TransportConnectionGeometry;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Actual host tick and consumer work; direct capability tests are labeled separately. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B03AxleTransferGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static BlockState axle(int id, Direction axis) {
        BlockState state = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(
            "gt6modern:transport/rotational_axle/" + id)).get().defaultBlockState();
        return TransportConnectionGeometry.withConnection(
            TransportConnectionGeometry.withConnection(state, axis, true), axis.getOpposite(), true);
    }
    static BlockState pump(Direction facing) {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_pump/16001"))
            .get().defaultBlockState().setValue(BlockStateProperties.FACING, facing);
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualPlacementCommitsOnlyPermittedConnections(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        BlockPos target = helper.absolutePos(new BlockPos(3, 2, 3)), support = target.west();
        var block = Gt6Blocks.catalogTransportBlocks().get(ResourceLocation.parse(
            "gt6modern:transport/rotational_axle/24810")).get();
        for (int scenario = 0; scenario < 4; scenario++) {
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(support, Blocks.AIR.defaultBlockState());
            if (scenario == 0) level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            if (scenario == 1 || scenario == 2) {
                level.setBlockAndUpdate(support, block.defaultBlockState());
                if (scenario == 1) {
                    var peer = (CatalogTransportBlockEntity) level.getBlockEntity(support);
                    peer.attachments().install(org.gt6modern.core.attachment.AttachmentSide.EAST,
                        org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment().withState(
                            org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted")));
                    if (peer.attachments().accessPolicy(org.gt6modern.core.attachment.AttachmentSide.EAST).allowsConnection())
                        throw new GameTestAssertException("blocked-cover fixture is open");
                }
            }
            player.setPos(target.getCenter().add(3, 1, 3));
            var stack = new net.minecraft.world.item.ItemStack(block.asItem());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            // A replaceable air hit places at target itself; other cases click the actual west support.
            BlockPos clicked = scenario == 3 ? target : support;
            var hit = new net.minecraft.world.phys.BlockHitResult(clicked.getCenter().add(.5, 0, 0),
                Direction.EAST, clicked, false);
            if (!((net.minecraft.world.item.BlockItem) block.asItem()).place(new net.minecraft.world.item.context.BlockPlaceContext(
                    player, net.minecraft.world.InteractionHand.MAIN_HAND, stack, hit)).consumesAction())
                throw new GameTestAssertException("real axle placement failed: " + scenario);
            var owner = (CatalogTransportBlockEntity) level.getBlockEntity(target);
            int expected = scenario < 2 ? 0 : 1 << Direction.WEST.ordinal();
            if (owner == null || owner.axleRuntime().connections() != expected
                    || owner.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_axle").getInt("connections") != expected
                    || owner.getBlockState().getValue(TransportConnectionGeometry.property(Direction.WEST)) != (expected != 0))
                throw new GameTestAssertException("placement persisted unvalidated mask: " + scenario);
            if (scenario == 2 && !((CatalogTransportBlockEntity) level.getBlockEntity(support)).axleRuntime().connected(Direction.EAST))
                throw new GameTestAssertException("permitted placement did not connect reciprocal peer");
            if (!stack.isEmpty()) throw new GameTestAssertException("placement did not pay for actual axle");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 650)
    public void realPlayerPulsesThroughWoodenAxleRemoveOneWaterSource(GameTestHelper helper) {
        BlockPos crank = new BlockPos(2, 2, 3), axle = crank.east(), pump = axle.east(), water = pump.east();
        helper.setBlock(crank, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/placeable/32111"))
            .get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.EAST));
        helper.setBlock(axle, axle(24800, Direction.EAST));
        helper.setBlock(pump, pump(Direction.EAST));
        helper.setBlock(water.below(), Blocks.STONE);
        helper.setBlock(water.east(), Blocks.STONE); helper.setBlock(water.north(), Blocks.STONE);
        helper.setBlock(water.south(), Blocks.STONE); helper.setBlock(water, Blocks.WATER);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(crank).getCenter());
        for (int tick = 3; tick <= 540; tick++) helper.runAtTickTime(tick, () -> helper.useBlock(crank, player));
        helper.runAtTickTime(100, () -> {
            var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(axle);
            var reading = owner.axleRotationReading().orElseThrow();
            if (reading.value() != 16 || reading.max() != 16)
                throw new GameTestAssertException("real crank transfer did not publish exact16/16RU");
        });
        helper.runAtTickTime(560, () -> {
            var consumer = (RotationalPumpBlockEntity) helper.getBlockEntity(pump);
            int amount = consumer.fluidHandler(Direction.UP).getFluidInTank(0).getAmount();
            if (!helper.getLevel().getFluidState(helper.absolutePos(water)).isEmpty() || amount != 1000)
                throw new GameTestAssertException("natural RU chain did not remove the water source into1000mB output");
            if (consumer.state().storedRu() >= 8192)
                throw new GameTestAssertException("real world drain did not debit pump work");
            var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(axle);
            if (owner.axleRotationReading().orElseThrow().value() != 0)
                throw new GameTestAssertException("stopped real source left fabricated axle telemetry");
            helper.succeed();
        });
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public void finiteChargedCellPowersMotorAxleAndRealWaterRemoval(GameTestHelper helper) {
        BlockPos battery = new BlockPos(1, 2, 3), motor = battery.east(), axle = motor.east();
        BlockPos pump = axle.east(), water = pump.east();
        helper.setBlock(battery, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/battery_box/14001"))
            .get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(motor, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/energy_converter/10021"))
            .get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(axle, axle(24810, Direction.EAST)); helper.setBlock(pump, pump(Direction.EAST));
        helper.setBlock(water.below(), Blocks.STONE); helper.setBlock(water.east(), Blocks.STONE);
        helper.setBlock(water.north(), Blocks.STONE); helper.setBlock(water.south(), Blocks.STONE);
        helper.setBlock(water, Blocks.WATER);
        var source = (org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity) helper.getBlockEntity(battery);
        // Initialize the empty physical chain before charging; no first-tick motor backlog.
        helper.runAtTickTime(3, () -> {
            // Exactly576 finite32EU packets enter through the real cell's own admission gate, once.
            for (int i = 0; i < 18; i++) if (source.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 32), false).acceptedPackets() != 32)
                throw new GameTestAssertException("finite source charge rejected");
            if (source.energyStored() != 18432) throw new GameTestAssertException("finite setup charge differs");
        });
        helper.runAtTickTime(620, () -> {
            var converter = (org.gt6modern.neoforge.machine.EnergyConverterBlockEntity) helper.getBlockEntity(motor);
            var consumer = (RotationalPumpBlockEntity) helper.getBlockEntity(pump);
            if (source.energyStored() != 0 || converter.storageEnergy() != 0)
                throw new GameTestAssertException("finite cell/motor did not debit all input");
            if (!helper.getLevel().getFluidState(helper.absolutePos(water)).isEmpty()
                    || consumer.fluidHandler(Direction.UP).getFluidInTank(0).getAmount() != 1000)
                throw new GameTestAssertException("finite cell/motor chain did not perform real world work");
            long emitted = converter.totalEmittedUnits();
            if (emitted <= 8192 || emitted > 9216 || consumer.state().storedRu() + 2048 + 16 != emitted)
                throw new GameTestAssertException("conversion, spin-up and pump work accounting disagree: " + emitted);
            if (((CatalogTransportBlockEntity) helper.getBlockEntity(axle)).axleRotationReading().orElseThrow().value() != 0)
                throw new GameTestAssertException("empty source produced continued axle transfer");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void directCapabilityPreservesSpinUpSimulationAndSixPhysicalDirections(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            for (Direction face : Direction.values()) {
                helper.setBlock(pos, Blocks.AIR);
                helper.setBlock(pos, axle(24810, face));
                var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
                var handler = owner.nativeEnergyHandler(face);
                if (handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1), true).acceptedPackets() != 1)
                    throw new GameTestAssertException("source-compatible probe refused " + face);
                if (owner.axleRotationReading().orElseThrow().value() != 0 || owner.axleRuntime().rotation() != 0)
                    throw new GameTestAssertException("simulation mutated axle");
                for (Direction wrong : Direction.values()) if (wrong.getAxis() != face.getAxis()
                        && owner.nativeEnergyHandler(wrong).receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 16, 1), false).acceptedPackets() != 0)
                    throw new GameTestAssertException("perpendicular RU injection accepted");
            }
        }).thenIdle(2).thenExecute(() -> {
            var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
            var handler = owner.nativeEnergyHandler(Direction.EAST);
            if (handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1), false).acceptedPackets() != 1)
                throw new GameTestAssertException("first rotation did not consume source spin-up");
            if (owner.axleRotationReading().orElseThrow().value() != 0)
                throw new GameTestAssertException("transfer observation advanced publication");
        }).thenIdle(1).thenExecute(() -> {
            var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
            if (owner.axleRotationReading().orElseThrow().value() != 16)
                throw new GameTestAssertException("host ticker did not publish actual spin-up");
            if (owner.nativeEnergyHandler(Direction.EAST).receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 16, 1), false).acceptedPackets() != 0)
                throw new GameTestAssertException("idle open axle fabricated downstream delivery");
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualOverspeedPopsOnlyOnceAndCachedHandleCannotTransfer(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, axle(24800, Direction.EAST));
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            var owner = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
            var handle = owner.nativeEnergyHandler(Direction.WEST);
            var packet = new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 17, 1);
            if (handle.receive(packet, false).acceptedPackets() != 1 || !helper.getBlockState(pos).isAir())
                throw new GameTestAssertException("actual overspeed did not consume and pop axle");
            if (handle.receive(packet, false).acceptedPackets() != 0)
                throw new GameTestAssertException("removed axle cached handle remained live");
            var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(1));
            long count = drops.stream().filter(drop -> drop.getItem().is(owner.getBlockState().getBlock().asItem()))
                .mapToLong(drop -> drop.getItem().getCount()).sum();
            if (count != 1) throw new GameTestAssertException("axle pop must drop exactly one paid axle, got " + count);
        }).thenSucceed();
    }
}
