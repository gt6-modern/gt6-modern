// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeManager;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** B04 one-hop Progressmeter routing: synchronous provider matrices and natural Post consumers. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04ForwardedProgressSensorGameTests {

    public static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    public static final String BATCH = "b04_forwarded_progress";
    public static final SensorMeasurementKind KIND = SensorMeasurementKind.PROGRESSMETER;

    public static final BlockPos RELAY = new BlockPos(3, 3, 3);
    public static final BlockPos SOURCE = RELAY.north();
    public static final BlockPos SENSOR = RELAY.south();

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void brassProgressRealTransferAndWindowExpiry(GameTestHelper helper) {
        BlockPos chestPos = SOURCE.north();
        helper.setBlock(SOURCE,
            org.gt6modern.neoforge.registration.Gt6Blocks.BRASS_ITEM_PIPE.get().defaultBlockState());
        helper.setBlock(chestPos, Blocks.CHEST.defaultBlockState());
        placeRelay(helper, 30255, Direction.NORTH, Direction.EAST);
        var brass = (org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity)
            helper.getBlockEntity(SOURCE);
        var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity)
            helper.getBlockEntity(chestPos);
        long[] transferWindow = {Long.MIN_VALUE};

        // Poll only this test's real world. Never register a global Post probe or change time/counters.
        helper.startSequence()
            .thenWaitUntil(() -> require(Math.floorMod(helper.getLevel().getGameTime(), 20) == 1,
                "waiting for the start of a natural transfer window"))
            .thenExecute(() -> {
                require(chest.isEmpty(), "destination must start empty");
                require(brass.itemHandler(Direction.UP).insertItem(0,
                    new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 32), false).isEmpty(),
                    "Brass must accept the real source stack");
            })
            .thenWaitUntil(() -> require(chest.getItem(0).getCount() == 32,
                "waiting for the production Brass ticker to transfer the stack"))
            .thenExecute(() -> {
                require(chest.getItem(0).is(net.minecraft.world.item.Items.COPPER_INGOT),
                    "transport changed item identity");
                require(brass.itemHandler(null).getStackInSlot(0).isEmpty(),
                    "successful transfer must empty the source");
                transferWindow[0] = Math.floorDiv(helper.getLevel().getGameTime(), 20);
                var registries = helper.getLevel().registryAccess();
                CompoundTag pipeBefore = brass.saveWithFullMetadata(registries);
                CompoundTag chestBefore = chest.saveWithFullMetadata(registries);
                for (int repeat = 0; repeat < 3; repeat++) {
                    require(measure(helper, SOURCE.east(), Direction.WEST).equals(new SensorReading(64, 64)),
                        "direct real-server reading must count one transfer, not 32 items");
                    require(measure(helper, SENSOR, Direction.NORTH).equals(new SensorReading(64, 64)),
                        "Universal relay must expose the same real transfer window");
                }
                require(pipeBefore.equals(brass.saveWithFullMetadata(registries)), "reads changed pipe NBT");
                require(chestBefore.equals(chest.saveWithFullMetadata(registries)), "reads changed chest NBT");
            })
            .thenWaitUntil(() -> require(Math.floorDiv(helper.getLevel().getGameTime(), 20) > transferWindow[0],
                "waiting for natural window expiry"))
            .thenExecute(() -> {
                require(measure(helper, SOURCE.east(), Direction.WEST).equals(new SensorReading(0, 64)),
                    "direct reading must expire in the next natural window");
                require(measure(helper, SENSOR, Direction.NORTH).equals(new SensorReading(0, 64)),
                    "Universal reading must expire in the next natural window");
                require(brass.itemHandler(null).getStackInSlot(0).isEmpty(), "source refilled unexpectedly");
                int total = 0;
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    ItemStack stack = chest.getItem(slot);
                    require(stack.isEmpty() || stack.is(net.minecraft.world.item.Items.COPPER_INGOT),
                        "unexpected destination item");
                    total += stack.getCount();
                }
                require(total == 32, "natural window expiry must preserve all 32 items exactly once");
            })
            .thenSucceed();
    }

    private B04ForwardedProgressSensorGameTests() {
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Block block(String fullId) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(fullId));
        require(block != Blocks.AIR, "unregistered block: " + fullId);
        return block;
    }

    private static Block relayBlock(int id) {
        Optional<MachineCatalogEntry> entry = MachineCatalog.loadDefault()
                .getByLegacyId(id).stream().findFirst();
        require(entry.isPresent(), "no catalog entry for legacy id " + id);
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(
                entry.get().id().namespace(), entry.get().id().path());
        Block block = BuiltInRegistries.BLOCK.get(rl);
        require(block != Blocks.AIR, "unregistered relay block: " + rl);
        return block;
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos localPos) {
        var be = helper.getBlockEntity(localPos);
        require(be instanceof CatalogTransportBlockEntity,
                "not a CatalogTransportBlockEntity at " + localPos);
        return (CatalogTransportBlockEntity) be;
    }

    private static SensorReading measure(GameTestHelper helper, BlockPos sensor, Direction input) {
        return presentProgressReading(SensorProgressMeasurements.measure(
                KIND, helper.getLevel(), helper.absolutePos(sensor), input));
    }

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getBlockEntity(pos) instanceof MachineBlockEntity be)) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos);
        }
        return be;
    }

    private static MachineBlockEntity placeRelay(GameTestHelper helper, int id, Direction front, Direction second) {
        helper.setBlock(RELAY, Blocks.AIR.defaultBlockState());
        helper.setBlock(RELAY, relayBlock(id).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        MachineBlockEntity be = machine(helper, RELAY);
        be.extender().setFront(front);
        be.extender().setSecond(second);
        return be;
    }

    private static MachineBlockEntity placeSensor(GameTestHelper helper, BlockPos pos, Direction input) {
        helper.setBlock(pos, Blocks.AIR.defaultBlockState());
        helper.setBlock(pos, block("gt6modern:machine/sensor/31018").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        MachineBlockEntity be = machine(helper, pos);
        be.setSensorFacings(input == Direction.SOUTH ? Direction.NORTH : Direction.SOUTH, input);
        return be;
    }

    private static MachineBlockEntity placeMass(GameTestHelper helper, BlockPos pos, int count) {
        helper.setBlock(pos, Blocks.AIR.defaultBlockState());
        helper.setBlock(pos, block("gt6modern:machine/storage_item/6996").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        MachineBlockEntity be = machine(helper, pos);
        require(be.massStorage() != null, "massStorage");
        require(be.itemHandler(Direction.UP) != null, "itemHandler");
        ItemStack stack = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", count);
        ItemStack remain = be.itemHandler(Direction.UP).insertItem(0, stack, false);
        require(remain.isEmpty(), "insert");
        require(be.massStorage().wholeCount() == count, "whole");
        return be;
    }

    private enum Provider {
        MASS,
        REDSTONE,
        ELECTRIC_WIRE,
        ELECTRIC_CABLE,
        ITEM,
        FLUID,
        CATALOG_BARREL,
        BRONZE_BARREL,
        SPAWNER
    }

    private record Prepared(
            Provider kind,
            net.minecraft.world.level.block.entity.BlockEntity source,
            net.minecraft.world.level.block.entity.BlockEntity auxiliary,
            SensorReading expected) {
    }

    /** Synchronous real-operation fixtures; explicit transport ticks are not elapsed-time evidence. */
    private static Prepared prepareProvider(GameTestHelper helper, Provider kind) {
        helper.setBlock(SOURCE, Blocks.AIR);
        helper.setBlock(SOURCE.east(), Blocks.AIR);
        helper.setBlock(SOURCE.west(), Blocks.AIR);

        return switch (kind) {
            case MASS -> {
                MachineBlockEntity mass = placeMass(helper, SOURCE, 7);
                yield new Prepared(kind, mass, null,
                        new SensorReading(7, mass.massStorage().capacity()));
            }
            case REDSTONE -> {
                helper.setBlock(SOURCE, Blocks.AIR);
                helper.setBlock(SOURCE.east(), Blocks.AIR);
                helper.setBlock(SOURCE.west(), Blocks.REDSTONE_BLOCK);
                var state = block("gt6modern:transport/redstone_wire/27000").defaultBlockState();
                var absSource = helper.absolutePos(SOURCE);
                helper.setBlock(SOURCE, state);
                CatalogTransportBlockEntity node = node(helper, SOURCE);
                CatalogTransportBlockEntity.serverTick(helper.getLevel(), absSource, state, node);
                require(node.redstoneRuntime().progressValue() > 0,
                        "redstone wire sync fixture produced no progress");
                long progress = node.redstoneRuntime().progressValue();
                yield new Prepared(kind, node, null, new SensorReading(progress, 16000));
            }
            case ELECTRIC_WIRE -> {
                helper.setBlock(SOURCE, block("gt6modern:transport/electric_wire/28057").defaultBlockState());
                helper.setBlock(SOURCE.east(), block("gt6modern:machine/battery_box/14000")
                        .defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,
                                net.minecraft.core.Direction.EAST));
                CatalogTransportBlockEntity wire = node(helper, SOURCE);
                var battery = (org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity)
                        helper.getBlockEntity(SOURCE.east());
                battery.applyPlacedCharge(0);
                var absWire = helper.absolutePos(SOURCE);
                var handler = helper.getLevel().getCapability(
                        org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                        absWire,
                        net.minecraft.core.Direction.WEST);
                require(handler != null, "no native packet energy handler");
                var result = handler.receive(
                        new org.gt6modern.core.energy.EnergyPacket(
                                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                                8L,
                                4L),
                        false);
                require(result.acceptedPackets() == 4,
                        "expected 4 accepted energy packets, got " + result.acceptedPackets());
                yield new Prepared(kind, wire, battery, new SensorReading(4, 8));
            }
            case ELECTRIC_CABLE -> {
                helper.setBlock(SOURCE, block("gt6modern:transport/electric_cable/28073").defaultBlockState());
                helper.setBlock(SOURCE.east(), block("gt6modern:machine/battery_box/14000")
                        .defaultBlockState()
                        .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,
                                net.minecraft.core.Direction.EAST));
                CatalogTransportBlockEntity cable = node(helper, SOURCE);
                var battery = (org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity)
                        helper.getBlockEntity(SOURCE.east());
                battery.applyPlacedCharge(0);
                var absCable = helper.absolutePos(SOURCE);
                var handler = helper.getLevel().getCapability(
                        org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                        absCable,
                        net.minecraft.core.Direction.WEST);
                require(handler != null, "no native packet energy handler");
                var result = handler.receive(
                        new org.gt6modern.core.energy.EnergyPacket(
                                org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY,
                                8L,
                                4L),
                        false);
                require(result.acceptedPackets() == 4,
                        "expected 4 accepted energy packets, got " + result.acceptedPackets());
                yield new Prepared(kind, cable, battery, new SensorReading(4, 8));
            }
            case ITEM -> {
                helper.setBlock(SOURCE, block("gt6modern:transport/item_pipe/25003").defaultBlockState());
                helper.setBlock(SOURCE.east(), Blocks.CHEST.defaultBlockState());
                CatalogTransportBlockEntity pipe = node(helper, SOURCE);
                var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity)
                        helper.getBlockEntity(SOURCE.east());
                var side = pipe.itemHandler(net.minecraft.core.Direction.UP);
                var inserted = side.insertItem(
                        0,
                        new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 1),
                        false);
                require(inserted.getCount() == 0,
                        "pipe fixture must accept iron ingot");
                // These two synchronous real ticks only settle and do the transfer
                // within the same gameTime epoch for this fixture; they are NOT
                // evidence of natural traffic.
                var absPipe = helper.absolutePos(SOURCE);
                CatalogTransportBlockEntity.serverTick(
                        helper.getLevel(),
                        absPipe,
                        pipe.getBlockState(),
                        pipe);
                CatalogTransportBlockEntity.serverTick(
                        helper.getLevel(),
                        absPipe,
                        pipe.getBlockState(),
                        pipe);
                for (int i = 0; i < side.getSlots(); i++) {
                    require(side.getStackInSlot(i).isEmpty(),
                            "item pipe slot " + i + " not empty after sync tick");
                }
                int iron = 0;
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    var stack = chest.getItem(i);
                    if (stack.is(net.minecraft.world.item.Items.IRON_INGOT)) {
                        iron += stack.getCount();
                    }
                }
                require(iron == 1, "expected exactly 1 iron ingot in chest, got " + iron);
                var definition = pipe.definition();
                yield new Prepared(kind, pipe, chest, new SensorReading(64, definition.capacity() * 64L));
            }
            case FLUID -> {
                helper.setBlock(SOURCE, block("gt6modern:transport/fluid_pipe/26123").defaultBlockState());
                helper.setBlock(SOURCE.east(), block("gt6modern:transport/fluid_pipe/26120").defaultBlockState());
                CatalogTransportBlockEntity sourcePipe = node(helper, SOURCE);
                CatalogTransportBlockEntity targetPipe = node(helper, SOURCE.east());
                var sourceSide = sourcePipe.fluidHandler(net.minecraft.core.Direction.UP);
                var targetSide = targetPipe.fluidHandler(net.minecraft.core.Direction.UP);
                require(sourceSide != null && targetSide != null,
                        "fluid handlers must be present");
                long filled = sourceSide.fill(
                        new net.neoforged.neoforge.fluids.FluidStack(
                                net.minecraft.world.level.material.Fluids.WATER,
                                1800),
                        net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                require(filled == 1800, "expected source pipe to accept 1800 water, got " + filled);
                CatalogTransportBlockEntity.serverTick(
                        helper.getLevel(),
                        helper.absolutePos(SOURCE),
                        sourcePipe.getBlockState(),
                        sourcePipe);
                long sourceStored = sourceSide.getFluidInTank(0).getAmount();
                long targetStored = targetSide.getFluidInTank(0).getAmount();
                require(sourceStored == 1650,
                        "expected source pipe stored 1650, got " + sourceStored);
                require(targetStored == 150,
                        "expected target pipe stored 150, got " + targetStored);
                yield new Prepared(kind, sourcePipe, targetPipe, new SensorReading(150, 1800));
            }
            case CATALOG_BARREL -> {
                helper.setBlock(SOURCE, block("gt6modern:machine/fluid_tank/32070").defaultBlockState());
                var barrel = helper.getBlockEntity(SOURCE);
                require(barrel instanceof org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity,
                        "source must be CatalogFluidStorageBlockEntity");
                var absBarrel = helper.absolutePos(SOURCE);
                var fluidHandler = helper.getLevel().getCapability(
                        net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                        absBarrel,
                        net.minecraft.core.Direction.UP);
                require(fluidHandler != null, "no fluid handler on barrel");
                int filled = fluidHandler.fill(
                        new net.neoforged.neoforge.fluids.FluidStack(
                                net.minecraft.world.level.material.Fluids.WATER,
                                1000),
                        net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                require(filled == 1000, "expected barrel to accept 1000 water, got " + filled);
                var saved = barrel.saveWithFullMetadata(helper.getLevel().registryAccess());
                var barrelTag = saved.getCompound("gt6modern_barrel");
                barrelTag.putInt("mode", 0);
                barrelTag.putLong("sealed_ticks", 7L);
                saved.put("gt6modern_barrel", barrelTag);
                barrel.loadWithComponents(saved, helper.getLevel().registryAccess());
                yield new Prepared(kind, barrel, null, new SensorReading(7, 0));
            }
            case BRONZE_BARREL -> {
                helper.setBlock(SOURCE, block("gt6modern:machine/fluid_tank/32102").defaultBlockState());
                var barrel = helper.getBlockEntity(SOURCE);
                require(barrel instanceof org.gt6modern.neoforge.machine.BronzeDrumBlockEntity,
                        "source must be BronzeDrumBlockEntity");
                var absBarrel = helper.absolutePos(SOURCE);
                var fluidHandler = helper.getLevel().getCapability(
                        net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                        absBarrel,
                        net.minecraft.core.Direction.UP);
                require(fluidHandler != null, "no fluid handler on bronze barrel");
                int filled = fluidHandler.fill(
                        new net.neoforged.neoforge.fluids.FluidStack(
                                net.minecraft.world.level.material.Fluids.WATER,
                                1000),
                        net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                require(filled == 1000, "expected bronze barrel to accept 1000 water, got " + filled);
                var saved = barrel.saveWithFullMetadata(helper.getLevel().registryAccess());
                var barrelTag = saved.getCompound("gt6modern_barrel");
                barrelTag.putInt("mode", 0);
                barrelTag.putLong("sealed_ticks", 7L);
                saved.put("gt6modern_barrel", barrelTag);
                barrel.loadWithComponents(saved, helper.getLevel().registryAccess());
                yield new Prepared(kind, barrel, null, new SensorReading(7, 0));
            }
            case SPAWNER -> {
                helper.setBlock(SOURCE, Blocks.SPAWNER.defaultBlockState());
                var spawner = helper.getBlockEntity(SOURCE);
                require(spawner instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity,
                        "source must be SpawnerBlockEntity");
                var spawnerEntity = (net.minecraft.world.level.block.entity.SpawnerBlockEntity) spawner;
                spawnerEntity.getSpawner().spawnDelay = 23;
                yield new Prepared(kind, spawnerEntity, null, new SensorReading(23, Long.MAX_VALUE));
            }
        };
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedUniversalProviderMatrix(GameTestHelper helper) {
        helper.startSequence()
                .thenWaitUntil(() -> require(
                        Math.floorMod(helper.getLevel().getGameTime(), 20L) == 10L,
                        "waiting for item attempt boundary"))
                .thenExecute(() -> {
                    for (Provider kind : Provider.values()) {
                        Prepared p = prepareProvider(helper, kind);
                        for (int id : new int[]{30255, 30755}) {
                            placeRelay(helper, id, Direction.NORTH, Direction.EAST);
                            placeSensor(helper, SENSOR, Direction.NORTH);
                            assertPreparedReads(helper, p, true, id);
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedRestrictedProfileMatrix(GameTestHelper helper) {
        helper.startSequence()
                .thenWaitUntil(() -> require(
                        Math.floorMod(helper.getLevel().getGameTime(), 20L) == 10L,
                        "waiting for item attempt boundary"))
                .thenExecute(() -> {
                    for (Provider kind : Provider.values()) {
                        Prepared p = prepareProvider(helper, kind);
                        for (int id : new int[]{30000, 30002, 30500, 30502, 30001, 30501}) {
                            boolean allow = kind == Provider.ITEM && id != 30001 && id != 30501;
                            placeRelay(helper, id, Direction.NORTH, Direction.EAST);
                            placeSensor(helper, SENSOR, Direction.NORTH);
                            assertPreparedReads(helper, p, allow, id);
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedSixInputsAndLiveRotation(GameTestHelper helper) {
        for (Direction input : Direction.values()) {
            Direction access = input.getOpposite();
            BlockPos sensorPos = RELAY.relative(access);

            helper.setBlock(RELAY, Blocks.AIR.defaultBlockState());
            for (Direction face : Direction.values()) {
                helper.setBlock(RELAY.relative(face), Blocks.AIR.defaultBlockState());
            }

            MachineBlockEntity relay = placeSensor(helper, sensorPos, input);

            java.util.ArrayList<Direction> available = new java.util.ArrayList<>();
            java.util.EnumMap<Direction, MachineBlockEntity> masses = new java.util.EnumMap<>(Direction.class);
            for (Direction face : Direction.values()) {
                if (face != access) {
                    masses.put(face, placeMass(helper, RELAY.relative(face), 11 + face.ordinal() * 3));
                    available.add(face);
                }
            }

            Direction a = available.get(0);
            Direction b = available.get(1);

            relay = placeRelay(helper, 30255, access, a);
            assertSelected(helper, sensorPos, input, relay, a, masses.get(a));

            relay.extender().setSecond(b);
            assertSelected(helper, sensorPos, input, relay, b, masses.get(b));

            relay.extender().setFront(a);
            assertSelected(helper, sensorPos, input, relay, a, masses.get(a));

            relay.extender().setFront(b);
            relay.extender().setSecond(b);
            assertSelected(helper, sensorPos, input, relay, b, masses.get(b));

            relay = placeRelay(helper, 30755, a, b);
            assertSelected(helper, sensorPos, input, relay, input, masses.get(input));

            relay.extender().setFront(b);
            relay.extender().setSecond(b);
            assertSelected(helper, sensorPos, input, relay, input, masses.get(input));
        }

        helper.succeed();
    }

    private static void assertSelected(GameTestHelper helper, BlockPos sensorPos, Direction input,
                                       MachineBlockEntity relay, Direction selected, MachineBlockEntity mass) {
        ExtenderTargetResolver.Target target =
                ExtenderTargetResolver.progressTarget(relay, input.getOpposite());
        require(target != null, "progress target must be non-null");

        BlockPos expectedPos = helper.absolutePos(RELAY.relative(selected));
        require(target.pos().equals(expectedPos), "target pos mismatch");

        require(target.face() == selected.getOpposite(), "target face mismatch");

        require(target.blockEntity() == mass, "target identity");

        SensorReading reading = measure(helper, sensorPos, input);
        SensorReading expected = new SensorReading(
                11 + selected.ordinal() * 3,
                mass.massStorage().capacity()
        );

        require(reading.equals(expected), "sensor reading mismatch");
    }

    private static void assertPreparedReads(GameTestHelper helper, Prepared p, boolean allow, int id) {
        require(p.expected().value() > 0, "id=" + id + " kind=" + p.kind() + " expected value must be > 0 but was " + p.expected().value());
        require(presentProgressReading(SensorProgressMeasurements.measureSource(KIND, p.source())).equals(p.expected()),
                "provider calibration id=" + id + " kind=" + p.kind());
        var registries = helper.getLevel().registryAccess();
        BlockEntity src = p.source();
        BlockEntity aux = p.auxiliary();
        CompoundTag srcBefore = src.saveWithFullMetadata(registries);
        CompoundTag auxBefore = aux == null ? null : aux.saveWithFullMetadata(registries);
        BlockEntity sensorBe = helper.getLevel().getBlockEntity(helper.absolutePos(SENSOR));
        CompoundTag sensorBefore = sensorBe == null ? null : sensorBe.saveWithFullMetadata(registries);
        long[] energyBefore = energySnapshot(p.source());
        int delayBefore = p.source() instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity s
                ? s.getSpawner().spawnDelay
                : 0;
        for (int i = 0; i < 5; i++) {
            ExtenderTargetResolver.Target target = ExtenderTargetResolver.progressTarget(machine(helper, RELAY), Direction.SOUTH);
            if (allow) {
                require(target != null, "id=" + id + " kind=" + p.kind() + " target must be non-null when allow=true");
                require(target.pos().equals(helper.absolutePos(SOURCE)), "id=" + id + " kind=" + p.kind() + " target pos mismatch: " + target.pos());
                require(target.face() == Direction.SOUTH, "id=" + id + " kind=" + p.kind() + " target face mismatch: " + target.face());
                require(target.blockEntity() == p.source(), "id=" + id + " kind=" + p.kind() + " target BE mismatch");
                require(measure(helper, SENSOR, Direction.NORTH).equals(p.expected()), "id=" + id + " kind=" + p.kind() + " sensor reading mismatch");
            } else {
                require(target == null, "id=" + id + " kind=" + p.kind() + " target must be null when allow=false");
                require(measure(helper, SENSOR, Direction.NORTH).equals(SensorReading.ZERO), "id=" + id + " kind=" + p.kind() + " sensor reading must be ZERO");
            }
        }
        // full metadata includes item-pipe inventory and persisted budget window/counters
        require(srcBefore.equals(src.saveWithFullMetadata(registries)), "id=" + id + " kind=" + p.kind() + " source NBT changed");
        if (aux != null) {
            require(auxBefore.equals(aux.saveWithFullMetadata(registries)), "id=" + id + " kind=" + p.kind() + " auxiliary NBT changed");
        }
        if (sensorBe != null) {
            require(sensorBefore.equals(sensorBe.saveWithFullMetadata(registries)), "id=" + id + " kind=" + p.kind() + " sensor NBT changed");
        }
        require(java.util.Arrays.equals(energyBefore, energySnapshot(p.source())), "id=" + id + " kind=" + p.kind() + " energy snapshot changed");
        int delayAfter = p.source() instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity s2
                ? s2.getSpawner().spawnDelay
                : 0;
        require(delayBefore == delayAfter, "id=" + id + " kind=" + p.kind() + " spawn delay changed: " + delayBefore + " -> " + delayAfter);
    }

    private static long[] energySnapshot(BlockEntity be) {
        if (be instanceof CatalogTransportBlockEntity t && t.energyRuntime() != null) {
            var s = t.energyRuntime().state();
            return new long[]{s.packetsThisTick(), s.wattsThisTick(), s.burnCounter()};
        }
        return new long[0];
    }

    private static final List<Probe> PROBES = new ArrayList<>();
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void forwardedCatalogBarrelNaturalPost(GameTestHelper helper) {
        FluidId in = FluidId.gt6Modern("potion_thick");
        FluidId out = FluidId.gt6Modern("potion_weakness");
        requireRecipe("gt6modern:fermenter/potion_thick_to_potion_weakness", in, out, 50, 25);
        FermentationProbe probe = setupForwardedFermentation(helper, 30255, 32070, in, out, 2, 1);
        startNaturalProbe(helper, probe);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void forwardedBronzeBarrelNaturalPost(GameTestHelper helper) {
        FluidId in = FluidId.gt6Modern("milk");
        FluidId out = FluidId.gt6Modern("spoiledmilk");
        requireRecipe("gt6modern:fermenter/f05_food_l605", in, out, 50, 50);
        FermentationProbe probe = setupForwardedFermentation(helper, 30755, 32102, in, out, 2, 2);
        startNaturalProbe(helper, probe);
    }

    private static FermentationProbe setupForwardedFermentation(GameTestHelper helper, int relayId, int barrelId, FluidId input, FluidId output, int inputAmount, int outputAmount) {
        BlockPos absSOURCE = helper.absolutePos(SOURCE);
        helper.setBlock(SOURCE, Blocks.AIR);
        helper.setBlock(SOURCE, block("gt6modern:machine/fluid_tank/" + barrelId).defaultBlockState());

        BlockEntity be = helper.getBlockEntity(SOURCE);
        switch (barrelId) {
            case 32070 -> require(be instanceof CatalogFluidStorageBlockEntity, "expected CatalogFluidStorageBlockEntity at barrel 32070");
            case 32102 -> require(be instanceof BronzeDrumBlockEntity, "expected BronzeDrumBlockEntity at barrel 32102");
            default -> require(false, "unexpected barrel id " + barrelId);
        }

        placeRelay(helper, relayId, Direction.NORTH, Direction.EAST);
        placeSensor(helper, SENSOR, Direction.NORTH);

        BlockPos absSensor = helper.absolutePos(SENSOR);
        helper.setBlock(SENSOR.south(), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false));
        require(!helper.getBlockState(SENSOR.south()).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "redstone lamp must default to unlit");

        IFluidHandler source = sourceAt(helper.getLevel(), absSOURCE);
        require(source != null, "fluid capability");
        FluidStack stack = new FluidStack(Gt6Fluids.source(input).get(), inputAmount);
        int filled = source.fill(stack, IFluidHandler.FluidAction.EXECUTE);
        require(filled == inputAmount, "source fill");

        FermentationProbe probe = new FermentationProbe(KIND, helper.getLevel(), absSOURCE, absSensor, input, output, inputAmount, outputAmount);
        registerCleanup(helper, probe);
        PROBES.add(probe);
        return probe;
    }

    private static void startNaturalProbe(GameTestHelper helper, FermentationProbe probe) {
        helper.startSequence()
            .thenWaitUntil(() -> {
                if (!probe.done) {
                    throw new GameTestAssertException("waiting for natural fermentation post");
                }
            })
            .thenExecute(() -> {
                if (probe.failure != null) {
                    throw new GameTestAssertException(probe.failure.getMessage());
                }
            })
            .thenSucceed();
    }

    // ==================================================================
    // shared cleanup registration (per-probe)
    // ==================================================================
    private static void registerCleanup(GameTestHelper helper, Probe probe) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { probe.finish(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { probe.finish(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                probe.finish();
            }
        });
    }

    // ==================================================================
    // small shared event probe base
    // ==================================================================
    abstract static class Probe {
        final SensorMeasurementKind measurement;
        final ServerLevel level;
        final BlockPos sourcePos;
        final BlockPos sensorPos;

        int step;
        boolean started;
        boolean pending;
        volatile boolean done;
        RuntimeException failure;
        SensorReading expected;
        int expectedDisplay;
        int expectedSignal;
        java.util.Optional<SensorReading> beforeReading;
        int beforeCurrentValue;

        Probe(SensorMeasurementKind measurement, ServerLevel level, BlockPos sourcePos, BlockPos sensorPos) {
            this.measurement = measurement;
            this.level = level;
            this.sourcePos = sourcePos;
            this.sensorPos = sensorPos;
        }

        abstract void initialize();
        abstract void prepareStep();
        abstract void observeSource();
        abstract int lastStep();

        void cleanupResources() { }

        final void finish() {
            done = true;
            PROBES.remove(this);
            try {
                cleanupResources();
            } catch (RuntimeException cleanupFailure) {
                if (failure != null) {
                    failure.addSuppressed(cleanupFailure);
                } else {
                    failure = cleanupFailure;
                }
            }
        }

        final void fail(RuntimeException cause) {
            if (failure == null) {
                failure = cause;
            } else {
                failure.addSuppressed(cause);
            }
            finish();
        }

        final void fail(String message) {
            fail(new GameTestAssertException(message));
        }

        final MachineBlockEntity sensor() {
            BlockEntity be = level.getBlockEntity(sensorPos);
            if (!(be instanceof MachineBlockEntity machine)) {
                throw new GameTestAssertException("sensor missing at " + sensorPos);
            }
            return machine;
        }

        final BlockEntity sourceEntity() {
            BlockEntity be = level.getBlockEntity(sourcePos);
            if (be == null || be.isRemoved()) {
                throw new GameTestAssertException("source missing at " + sourcePos);
            }
            return be;
        }

        final void verifyPanel() {
            MachineBlockEntity sensorBe = sensor();
            SensorReading raw = sensorBe.sensorReading()
                .orElseThrow(() -> new GameTestAssertException("sensor reading missing"));
            require(raw.value() == expected.value() && raw.max() == expected.max(),
                "panel raw mismatch expected " + expected + " got " + raw);
            long clampedMax = Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, expected.max()));
            require(sensorBe.sensorState().currentValue() == expectedCurrentValue(),
                "currentValue mismatch expected " + expectedCurrentValue() + " got " + sensorBe.sensorState().currentValue());
            require(sensorBe.sensorState().currentMax() == (int) clampedMax,
                "currentMax mismatch expected " + clampedMax + " got " + sensorBe.sensorState().currentMax());

            var visual = sensorBe.sensorPanelVisual();
            require(visual != null, "sensor panel visual missing");
            require(visual.mode() == (sensorBe.sensorState().mode().legacyByte() & 0xff),
                "visual mode drift");
            require(visual.displayed() == expectedDisplay, "visual display expected " + expectedDisplay
                + " got " + visual.displayed());
            require(visual.redstone() == expectedSignal, "visual redstone expected " + expectedSignal
                + " got " + visual.redstone());
            require(visual.front() == Direction.SOUTH, "visual front expected SOUTH got " + visual.front());
            require(visual.input() == Direction.NORTH, "visual input expected NORTH got " + visual.input());

            for (Direction side : Direction.values()) {
                int expectedPower = side == Direction.NORTH ? 0 : expectedSignal;
                require(sensorBe.sensorRedstoneOn(side) == expectedPower,
                    "sensorRedstoneOn " + side + " expected " + expectedPower
                        + " got " + sensorBe.sensorRedstoneOn(side));
                BlockState state = level.getBlockState(sensorPos);
                require(state.getSignal(level, sensorPos, side.getOpposite()) == expectedPower,
                    "getSignal " + side + " expected " + expectedPower
                        + " got " + state.getSignal(level, sensorPos, side.getOpposite()));
                require(state.getDirectSignal(level, sensorPos, side.getOpposite()) == 0,
                    "getDirectSignal " + side + " expected 0"
                        + " got " + state.getDirectSignal(level, sensorPos, side.getOpposite()));
            }

            int expectedLamp = expectedLamp();
            if (expectedLamp >= 0) {
                BlockState lampState = level.getBlockState(sensorPos.south());
                require(lampState.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)
                        == (expectedLamp == 1),
                    "lamp LIT expected " + (expectedLamp == 1));
            }
        }
        int expectedCurrentValue() {
            return (int) expected.value();
        }
        int expectedLamp() {
            return switch (step) {
                case 1, 20, 41, 42 -> 1;
                case 10, 30 -> 0;
                default -> -1;
            };
        }
    }

    // ==================================================================
    // fermentation natural post probe
    // ==================================================================
    static final class FermentationProbe extends Probe {
        private static final int LAST_STEP = 43;
        private static final int FULL_TICKS = 41;

        final FluidId input;
        final FluidId output;
        final int inputAmount;
        final int outputAmount;

        FermentationProbe(SensorMeasurementKind measurement, ServerLevel level, BlockPos sourcePos,
                BlockPos sensorPos, FluidId input, FluidId output, int inputAmount, int outputAmount) {
            super(measurement, level, sourcePos, sensorPos);
            this.input = input;
            this.output = output;
            this.inputAmount = inputAmount;
            this.outputAmount = outputAmount;
        }

        @Override
        int lastStep() {
            return LAST_STEP;
        }

        @Override
        void initialize() {
            BlockEntity be = sourceEntity();
            var registries = level.registryAccess();
            CompoundTag saved = be.saveWithFullMetadata(registries);
            CompoundTag barrel = saved.contains("gt6modern_barrel", CompoundTag.TAG_COMPOUND)
                ? saved.getCompound("gt6modern_barrel") : new CompoundTag();
            barrel.putInt("mode", 2);
            barrel.putLong("sealed_ticks", 0L);
            saved.put("gt6modern_barrel", barrel);
            be.loadWithComponents(saved, registries);

            SensorReading raw = progress(be);
            require(raw.value() == 0L && raw.max() == 0L, "immediate raw expected0/0 got " + raw);
        }

        @Override
        void prepareStep() {
            expected = new SensorReading(step <= FULL_TICKS ? step : 0L, step <= FULL_TICKS ? FULL_TICKS : 0L);

            MachineBlockEntity sensorBe = sensor();
            var state = sensorBe.sensorState();
            state.setSetPoint(0);
            if (step == 1) {
                mode(sensorBe, SensorMode.GREATER);
                expectedDisplay = 0;
                expectedSignal = 15;
            } else if (step == 20) {
                mode(sensorBe, SensorMode.PERCENT);
                expectedDisplay = 48;
                expectedSignal = 7;
            } else if (step == FULL_TICKS || step == 42) {
                mode(sensorBe, SensorMode.FULL);
                expectedDisplay = 0;
                expectedSignal = 15;
            } else {
                mode(sensorBe, SensorMode.DISPLAY);
                expectedDisplay = (int) expected.value() & 0xFFFF;
                expectedSignal = 0;
            }
        }

        boolean observedNonTwenty;

        @Override
        void observeSource() {
            if (level.getServer().getTickCount() % 20 != 0) {
                observedNonTwenty = true;
            }
            if (step == LAST_STEP) {
                require(observedNonTwenty, "no non20 sample");
            }

            BlockEntity sourceBe = sourceEntity();
            SensorReading direct = progress(sourceBe);
            SensorReading adapted = presentProgressReading(SensorProgressMeasurements.measure(measurement, level, sensorPos, Direction.NORTH));
            require(direct.equals(expected), "source raw expected " + expected + " got " + direct);
            require(adapted.equals(expected), "source adapter expected " + expected + " got " + adapted);

            var registries = level.registryAccess();
            CompoundTag snapshot = sourceBe.saveWithFullMetadata(registries);
            IFluidHandler handler = sourceAt(level, sourcePos);
            require(handler != null, "source adapter missing");
            SensorReading firstRepeat = presentProgressReading(SensorProgressMeasurements.measure(measurement, level, sensorPos, Direction.NORTH));
            FluidStack fluidFirst = handler.getFluidInTank(0).copy();
            SensorReading secondRepeat = presentProgressReading(SensorProgressMeasurements.measure(measurement, level, sensorPos, Direction.NORTH));
            FluidStack fluidSecond = handler.getFluidInTank(0).copy();
            require(firstRepeat.equals(secondRepeat), "repeat read drift");
            require(FluidStack.isSameFluidSameComponents(fluidFirst, fluidSecond)
                && fluidFirst.getAmount() == fluidSecond.getAmount(), "repeat read fluid drift");
            require(sourceBe.saveWithFullMetadata(registries).equals(snapshot),
                "repeat reads mutated NBT in observeSource");

            FluidStack actual = fluidFirst;
            if (step <= FULL_TICKS) {
                require(actual.is(Gt6Fluids.source(input).get()), "expected input fluid at step " + step);
                require(actual.getAmount() == inputAmount, "expected input amount " + inputAmount + " got " + actual);
            } else {
                require(actual.is(Gt6Fluids.source(output).get()), "expected output fluid at step " + step);
                require(actual.getAmount() == outputAmount, "expected output amount " + outputAmount + " got " + actual);
                require(direct.value() == 0L && direct.max() == 0L,
                    "completion evidence must be raw0/0, got " + direct);
            }
        }

    }

    // ==================================================================
    // server tick listeners
    // ==================================================================
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickPre(ServerTickEvent.Pre event) {
        for (Probe probe : snapshot(event.getServer())) {
            try {
                if (!probe.started) {
                    probe.initialize();
                    probe.started = true;
                } else if (probe.pending) {
                    probe.verifyPanel();
                    probe.pending = false;
                    if (probe.step == probe.lastStep()) {
                        probe.finish();
                        continue;
                    }
                    probe.step++;
                }
                probe.prepareStep();
                MachineBlockEntity sensorBe = probe.sensor();
                probe.beforeReading = sensorBe.sensorReading();
                probe.beforeCurrentValue = sensorBe.sensorState().currentValue();
            } catch (RuntimeException failure) {
                probe.fail(failure);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickPost(ServerTickEvent.Post event) {
        for (Probe probe : snapshot(event.getServer())) {
            if (!probe.started) {
                continue;
            }
            try {
                probe.observeSource();
                MachineBlockEntity sensorBe = probe.sensor();
                require(sensorBe.sensorReading().equals(probe.beforeReading),
                    "sensor reading changed during normal phase");
                require(sensorBe.sensorState().currentValue() == probe.beforeCurrentValue,
                    "currentValue changed during normal phase");
                probe.pending = true;
            } catch (RuntimeException failure) {
                probe.fail(failure);
            }
        }
    }

    private static List<Probe> snapshot(net.minecraft.server.MinecraftServer server) {
        List<Probe> result = new ArrayList<>();
        for (Probe probe : PROBES) {
            if (probe.done) {
                continue;
            }
            if (probe.level.getServer() != server) {
                continue;
            }
            result.add(probe);
        }
        return result;
    }

    private static IFluidHandler sourceAt(ServerLevel level, BlockPos absolutePos) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, absolutePos, Direction.UP);
    }
    private static SensorReading progress(BlockEntity be) {
        if (be instanceof BronzeDrumBlockEntity bronze) {
            SensorReading reading = bronze.progressSensorReading();
            return requireNonNull(reading, "bronze progressSensorReading");
        }
        if (be instanceof CatalogFluidStorageBlockEntity catalog) {
            SensorReading reading = catalog.progressSensorReading();
            return requireNonNull(reading, "catalog progressSensorReading");
        }
        return requireNonNull(presentProgressReading(SensorProgressMeasurements.measureSource(KIND, be)), "measureSource");
    }
    private static SensorReading requireNonNull(SensorReading reading, String what) {
        if (reading == null) {
            throw new GameTestAssertException(what + " returned null");
        }
        return reading;
    }
    private static void mode(MachineBlockEntity sensor, SensorMode target) {
        for (int i = 0; i < SensorMode.values().length; i++) {
            if (sensor.sensorState().mode() == target) {
                return;
            }
            sensor.cycleSensorModeByPlayer();
        }
        if (sensor.sensorState().mode() != target) {
            throw new GameTestAssertException("sensor mode not reached: " + target);
        }
    }

    private static void requireRecipe(String expectedId, FluidId input, FluidId output, int inAmount, int outAmount) {
        FluidProcessingRecipe recipe = FluidProcessingRecipeManager.instance().index().findIgnoringAmounts(
                org.gt6modern.core.recipe.RecipeMapId.gt6Modern("fermenter"), 0, List.of(input),
                org.gt6modern.core.energy.EnergyTypeId.gt6Modern("heat"), Long.MAX_VALUE)
            .orElseThrow(() -> new GameTestAssertException("no fermenter recipe for " + input));
        require(recipe.id().toString().equals(expectedId),
            "recipe id expected " + expectedId + " got " + recipe.id());
        require(recipe.fluidInputs().size() == 1 && recipe.fluidOutputs().size() == 1,
            "recipe fluid arity for " + expectedId);
        require(recipe.fluidInputs().getFirst().fluidId().equals(input)
                && recipe.fluidInputs().getFirst().amountMb() == inAmount,
            "recipe input mismatch for " + expectedId);
        require(recipe.fluidOutputs().getFirst().fluidId().equals(output)
                && recipe.fluidOutputs().getFirst().amountMb() == outAmount,
            "recipe output mismatch for " + expectedId);
        require(recipe.durationTicks() == 64, "recipe duration expected64 got " + recipe.durationTicks());
        require(recipe.requiredEnergy().unitsPerTick() == 16,
            "recipe rate expected16 got " + recipe.requiredEnergy().unitsPerTick());
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
        public static void forwardedNaturalAverageLatestMaximum(GameTestHelper helper) {
        MachineBlockEntity mass6 = placeMass(helper, SOURCE, 6);
        MachineBlockEntity mass14 = placeMass(helper, RELAY.east(), 14);
        helper.setBlock(RELAY.west(), Blocks.SPAWNER);
        SpawnerBlockEntity spawner = (SpawnerBlockEntity) helper.getLevel()
            .getBlockEntity(helper.absolutePos(RELAY.west()));
        spawner.getSpawner().spawnDelay = 18;
        placeRelay(helper, 30255, Direction.NORTH, Direction.EAST);
        placeSensor(helper, SENSOR, Direction.NORTH);
        helper.setBlock(SENSOR.south(), Blocks.REDSTONE_LAMP.defaultBlockState()
            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false));

        AverageProbe probe = new AverageProbe(
            helper.getLevel(),
            helper.absolutePos(SOURCE),
            helper.absolutePos(SENSOR),
            helper.absolutePos(RELAY),
            mass6,
            mass14,
            spawner);
        registerCleanup(helper, probe);
        PROBES.add(probe);

        helper.startSequence()
            .thenWaitUntil(() -> {
                if (!probe.done) {
                    throw new GameTestAssertException("probe not done");
                }
            })
            .thenExecute(() -> {
                if (probe.failure != null) {
                    throw new GameTestAssertException(probe.failure.getMessage());
                }
            })
            .thenSucceed();
    }

    static final class AverageProbe extends Probe {
        final BlockPos relayPos;
        final MachineBlockEntity firstMass;
        final MachineBlockEntity secondMass;
        final SpawnerBlockEntity spawner;
        boolean observedNonTwenty;

        AverageProbe(ServerLevel level, BlockPos sourcePos, BlockPos sensorPos, BlockPos relayPos,
                     MachineBlockEntity firstMass, MachineBlockEntity secondMass, SpawnerBlockEntity spawner) {
            super(KIND, level, sourcePos, sensorPos);
            this.relayPos = relayPos;
            this.firstMass = firstMass;
            this.secondMass = secondMass;
            this.spawner = spawner;
        }

        @Override
        void initialize() {
            sensor().sensorState().setAveragingLength(2);
            mode(sensor(), SensorMode.GREATER);
            sensor().sensorState().setSetPoint(0);
        }

        @Override
        void prepareStep() {
            MachineBlockEntity relay = (MachineBlockEntity) level.getBlockEntity(relayPos);
            switch (step) {
                case 0 -> {
                    relay.extender().setFront(Direction.NORTH);
                    expected = new SensorReading(6, firstMass.massStorage().capacity());
                }
                case 1 -> {
                    relay.extender().setFront(Direction.WEST);
                    expected = new SensorReading(18, Long.MAX_VALUE);
                }
                case 2 -> {
                    relay.extender().setFront(Direction.EAST);
                    expected = new SensorReading(14, secondMass.massStorage().capacity());
                }
                default -> throw new GameTestAssertException("unexpected step " + step);
            }
            expectedSignal = 15;
            expectedDisplay = 0;
        }

        @Override
        int expectedCurrentValue() {
            return switch (step) {
                case 0 -> 3;
                case 1 -> 12;
                case 2 -> 16;
                default -> throw new GameTestAssertException("unexpected step " + step);
            };
        }

        @Override
        int expectedLamp() {
            return 1;
        }

        @Override
        void observeSource() {
            CompoundTag firstBefore = firstMass.saveWithFullMetadata(level.registryAccess());
            CompoundTag secondBefore = secondMass.saveWithFullMetadata(level.registryAccess());
            CompoundTag spawnerBefore = spawner.saveWithFullMetadata(level.registryAccess());

            for (int i = 0; i < 3; i++) {
                SensorReading reading = presentProgressReading(SensorProgressMeasurements.measure(KIND, level, sensorPos, Direction.NORTH));
                require(reading.equals(expected), "reading mismatch expected " + expected + " got " + reading);
            }

            require(firstMass.saveWithFullMetadata(level.registryAccess()).equals(firstBefore), "first mass NBT changed");
            require(secondMass.saveWithFullMetadata(level.registryAccess()).equals(secondBefore), "second mass NBT changed");
            require(spawner.saveWithFullMetadata(level.registryAccess()).equals(spawnerBefore), "spawner NBT changed");
            require(firstMass.massStorage().wholeCount() == 6, "first mass whole changed");
            require(secondMass.massStorage().wholeCount() == 14, "second mass whole changed");
            require(spawner.getSpawner().spawnDelay == 18, "spawnDelay changed");

            if (level.getServer().getTickCount() % 20 != 0) {
                observedNonTwenty = true;
            }
            if (step == 2) {
                require(observedNonTwenty, "no non-twenty tick observed");
            }
        }

        @Override
        int lastStep() {
            return 2;
        }
    }


    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        if (reading.isEmpty()) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(
                "existing progress source must remain representable");
        }
        return reading.orElseThrow();
    }
}
