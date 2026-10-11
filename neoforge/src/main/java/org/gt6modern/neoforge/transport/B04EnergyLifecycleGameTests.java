// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04EnergyLifecycleGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_energy_lifecycle";
    private static final int TIMEOUT = 600;

    private static final BlockPos EU_CABLE_POS = new BlockPos(36004, 200, 36004);
    private static final BlockPos EU_BATTERY_POS = new BlockPos(36005, 200, 36004);
    private static final BlockPos LU_WIRE_POS = new BlockPos(40004, 200, 40004);
    private static final BlockPos LU_BATTERY_POS = new BlockPos(40005, 200, 40004);

    private static final EnergyTypeId ELECTRICITY = StarterEnergyTypes.ELECTRICITY;
    private static final EnergyTypeId LIGHT = StarterEnergyTypes.LIGHT;

    private B04EnergyLifecycleGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void euCableSurvivesPhysicalChunkUnloadReload(GameTestHelper helper) {
        runLifecycle(helper, ELECTRICITY,
                "gt6modern:transport/electric_cable/28066",
                EU_CABLE_POS,
                "gt6modern:machine/battery_box/14000",
                EU_BATTERY_POS,
                15, 30,
                true);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void luWireSurvivesPhysicalChunkUnloadReload(GameTestHelper helper) {
        runLifecycle(helper, LIGHT,
                "gt6modern:transport/laser_wire/24900",
                LU_WIRE_POS,
                "gt6modern:machine/battery_box/14500",
                LU_BATTERY_POS,
                16, 32,
                false);
    }

    private static void runLifecycle(
            GameTestHelper helper,
            EnergyTypeId type,
            String wireId,
            BlockPos wirePos,
            String batteryId,
            BlockPos batteryPos,
            int expectedFirst,
            int expectedSecond,
            boolean isEu) {

        var level = helper.getLevel();

        int cx = wirePos.getX() >> 4;
        int cz = wirePos.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }

        final BlockState[] originalWire = new BlockState[1];
        final BlockState[] originalBattery = new BlockState[1];
        final boolean[] ownedWire = new boolean[1];
        final boolean[] ownedBattery = new boolean[1];
        final boolean[] cleaned = new boolean[1];

        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            try {
                level.getChunk(cx, cz);
                if (ownedBattery[0]) {
                    var be = level.getBlockEntity(batteryPos);
                    if (be instanceof PassiveBatteryBlockEntity battery) {
                        battery.applyPlacedCharge(0);
                    }
                    if (originalBattery[0] != null) {
                        level.setBlockAndUpdate(batteryPos, originalBattery[0]);
                    } else {
                        level.setBlockAndUpdate(batteryPos, Blocks.AIR.defaultBlockState());
                    }
                }
                if (ownedWire[0]) {
                    if (originalWire[0] != null) {
                        level.setBlockAndUpdate(wirePos, originalWire[0]);
                    } else {
                        level.setBlockAndUpdate(wirePos, Blocks.AIR.defaultBlockState());
                    }
                }
            } finally {
                level.setChunkForced(cx, cz, false);
            }
        };

        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                cleanup.run();
            }
        });

        final CatalogTransportBlockEntity[] oldNode = new CatalogTransportBlockEntity[1];
        final Gt6EnergyHandler[] oldHandler = new Gt6EnergyHandler[1];
        final PassiveBatteryBlockEntity[] oldBattery = new PassiveBatteryBlockEntity[1];
        final LevelChunk[] oldChunk = new LevelChunk[1];

        try {
            level.setChunkForced(cx, cz, true);
            if (!level.getForcedChunks().contains(chunkKey)) {
                throw new GameTestAssertException("force ticket not registered");
            }
            oldChunk[0] = level.getChunk(cx, cz);

            originalWire[0] = level.getBlockState(wirePos);
            if (!originalWire[0].isAir()) {
                throw new GameTestAssertException("wire fixture position not air; refusing to overwrite");
            }
            originalBattery[0] = level.getBlockState(batteryPos);
            if (!originalBattery[0].isAir()) {
                throw new GameTestAssertException("battery fixture position not air; refusing to overwrite");
            }

            Block wireBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(wireId));
            if (wireBlock == Blocks.AIR) {
                throw new GameTestAssertException("wire block not registered: " + wireId);
            }
            Block batteryBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(batteryId));
            if (batteryBlock == Blocks.AIR) {
                throw new GameTestAssertException("battery block not registered: " + batteryId);
            }

            level.setBlock(wirePos, wireBlock.defaultBlockState(), 3);
            ownedWire[0] = true;

            BlockState batteryState = batteryBlock.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST);
            level.setBlock(batteryPos, batteryState, 3);
            ownedBattery[0] = true;

            if (!(level.getBlockEntity(wirePos) instanceof CatalogTransportBlockEntity node)) {
                throw new GameTestAssertException("no catalog BE after wire placement");
            }
            oldNode[0] = node;

            if (!(level.getBlockEntity(batteryPos) instanceof PassiveBatteryBlockEntity bat)) {
                throw new GameTestAssertException("no passive battery BE after placement");
            }
            oldBattery[0] = bat;

            Gt6EnergyHandler handler = level.getCapability(
                    Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                    wirePos,
                    Direction.WEST);
            if (handler == null) {
                throw new GameTestAssertException("no WEST native energy capability on wire");
            }
            oldHandler[0] = handler;

            EnergyPacket packet = new EnergyPacket(type, 16, 1);
            EnergyReception reception = handler.receive(packet, false);
            if (reception.acceptedPackets() != 1) {
                throw new GameTestAssertException("receive not accepted: " + reception.acceptedPackets());
            }
            if (bat.energyStored() != expectedFirst) {
                throw new GameTestAssertException(
                        "sink stored " + bat.energyStored() + " expected " + expectedFirst);
            }
            assertCurrentTelemetry(isEu, node, expectedFirst);
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                .thenExecute(() -> {
                    try {
                        if (oldNode[0] == null || oldHandler[0] == null || oldBattery[0] == null) {
                            throw new GameTestAssertException("old node/handler/battery missing");
                        }
                        if (oldBattery[0].energyStored() != expectedFirst) {
                            throw new GameTestAssertException("sink not preserved pre-unload");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(() -> {
                    try {
                        level.getChunkSource().save(true);
                        level.setChunkForced(cx, cz, false);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk still loaded");
                    }
                    if (!oldNode[0].isRemoved()) {
                        throw new GameTestAssertException("old wire BE not removed after unload");
                    }
                })
                .thenExecute(() -> {
                    try {
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("chunk still loaded at stale check");
                        }
                        EnergyPacket packet = new EnergyPacket(type, 16, 1);
                        EnergyReception sim = oldHandler[0].receive(packet, true);
                        if (sim.acceptedPackets() != 0) {
                            throw new GameTestAssertException("stale handler accepted simulate after unload");
                        }
                        EnergyReception real = oldHandler[0].receive(packet, false);
                        if (real.acceptedPackets() != 0) {
                            throw new GameTestAssertException("stale handler accepted real after unload");
                        }
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("stale handler loaded chunk");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenIdle(45)
                .thenExecute(() -> {
                    try {
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("chunk reloaded unexpectedly during idle window");
                        }
                        EnergyPacket packet = new EnergyPacket(type, 16, 1);
                        EnergyReception sim = oldHandler[0].receive(packet, true);
                        if (sim.acceptedPackets() != 0) {
                            throw new GameTestAssertException("stale handler accepted simulate after idle window");
                        }
                        EnergyReception real = oldHandler[0].receive(packet, false);
                        if (real.acceptedPackets() != 0) {
                            throw new GameTestAssertException("stale handler accepted real after idle window");
                        }
                        if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                            throw new GameTestAssertException("stale handler loaded chunk during idle window");
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(() -> {
                    try {
                        level.setChunkForced(cx, cz, true);
                        level.getChunk(cx, cz);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenWaitUntil(() -> {
                    LevelChunk chunkNow = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunkNow == null) {
                        throw new GameTestAssertException("chunk not loaded after reload");
                    }
                    if (chunkNow == oldChunk[0]) {
                        throw new GameTestAssertException("old chunk identity retained after reload");
                    }
                    var be = chunkNow.getBlockEntities().get(wirePos);
                    if (!(be instanceof CatalogTransportBlockEntity fresh)) {
                        throw new GameTestAssertException("fresh catalog BE not present after reload");
                    }
                    if (fresh == oldNode[0]) {
                        throw new GameTestAssertException("old BE identity retained after reload");
                    }
                })
                .thenExecute(() -> {
                    try {
                        LevelChunk chunkNow = level.getChunkSource().getChunkNow(cx, cz);
                        if (chunkNow == null) {
                            throw new GameTestAssertException("chunk missing at post-reload verify");
                        }
                        if (chunkNow == oldChunk[0]) {
                            throw new GameTestAssertException("old chunk identity retained");
                        }
                        if (!(level.getBlockEntity(wirePos) instanceof CatalogTransportBlockEntity fresh)) {
                            throw new GameTestAssertException("fresh catalog BE not present");
                        }
                        if (fresh == oldNode[0]) {
                            throw new GameTestAssertException("old BE identity retained");
                        }
                        if (fresh.isRemoved()) {
                            throw new GameTestAssertException("fresh BE already removed");
                        }
                        if (!(level.getBlockEntity(batteryPos) instanceof PassiveBatteryBlockEntity freshBat)) {
                            throw new GameTestAssertException("fresh battery BE not present");
                        }
                        if (freshBat.energyStored() != expectedFirst) {
                            throw new GameTestAssertException(
                                    "sink not preserved after reload: " + freshBat.energyStored());
                        }

                        assertFreshTelemetry(isEu, fresh);

                        EnergyPacket packet = new EnergyPacket(type, 16, 1);
                        EnergyReception staleSim = oldHandler[0].receive(packet, true);
                        if (staleSim.acceptedPackets() != 0) {
                            throw new GameTestAssertException("stale handler accepted simulate after reload");
                        }
                        EnergyReception staleReal = oldHandler[0].receive(packet, false);
                        if (staleReal.acceptedPackets() != 0) {
                            throw new GameTestAssertException("stale handler accepted real after reload");
                        }

                        Gt6EnergyHandler freshHandler = level.getCapability(
                                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                                wirePos,
                                Direction.WEST);
                        if (freshHandler == null) {
                            throw new GameTestAssertException("no fresh WEST native energy capability");
                        }
                        EnergyReception freshReception = freshHandler.receive(packet, false);
                        if (freshReception.acceptedPackets() != 1) {
                            throw new GameTestAssertException(
                                    "fresh handler rejected packet: " + freshReception.acceptedPackets());
                        }
                        if (freshBat.energyStored() != expectedSecond) {
                            throw new GameTestAssertException(
                                    "sink not doubled after reload: " + freshBat.energyStored()
                                            + " expected " + expectedSecond);
                        }
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenExecute(cleanup)
                .thenSucceed();
    }

    private static void assertCurrentTelemetry(boolean isEu, CatalogTransportBlockEntity node, int expected) {
        long actual = isEu
            ? node.energyRuntime().state().wattsThisTick()
            : node.laserRuntime().state().transferredThisTick();
        if (actual != expected) {
            throw new GameTestAssertException("current telemetry mismatch: actual=" + actual + ", expected=" + expected);
        }
    }

    private static void assertFreshTelemetry(boolean isEu, CatalogTransportBlockEntity node) {
        long current = isEu
            ? node.energyRuntime().state().wattsThisTick()
            : node.laserRuntime().state().transferredThisTick();
        long last = isEu
            ? node.energyRuntime().state().lastWattage()
            : node.laserRuntime().state().lastTransferred();
        if (current != 0 || last != 0) {
            throw new GameTestAssertException("fresh telemetry not zero: current=" + current + ", last=" + last);
        }
    }

}
