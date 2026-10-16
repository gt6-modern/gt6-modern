// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.neoforge.machine.B04ForwardedSensorLifecycleGameTests.Remote;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;

import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.blockFor;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ContainerSensorSourceLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_container_sensor_source_lifecycle";

    private static final long PENDING_SEED_BASE = 602214076000L;

    private static SensorRuntime runtime(MachineBlockEntity sensor) {
        try {
            Field f = MachineBlockEntity.class.getDeclaredField("sensor");
            f.setAccessible(true);
            return (SensorRuntime) f.get(sensor);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    // Measurement-layer controlled normal runtime only: invokes the real SensorRuntime.tick
    // entrypoint once. This is not evidence about whole-MBE no-load behavior, and excludes
    // attachment/lid or container-open side effects that a natural tick path might perform.
    private static boolean controlledTick(MachineBlockEntity sensor) {
        SensorRuntime r = runtime(sensor);
        r.tick(sensor.getLevel(), sensor.getBlockPos(), sensor.sensorInputFacing());
        boolean sampled = r.sampledThisTick();
        require(sampled, "controlled tick did not sample");
        return sampled;
    }

    private static void expect(MachineBlockEntity sensor, long value, long max) {
        SensorReading r = sensor.sensorReading().orElseThrow(
            () -> new GameTestAssertException("awaiting sensor"));
        require(r.equals(new SensorReading(value, max)),
            "sensor reading " + r + " != " + new SensorReading(value, max));
    }

    private static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    private static void setMode(MachineBlockEntity sensor, SensorMode mode) {
        var state = sensor.sensorState();
        for (int i = 0; i < SensorMode.values().length && state.mode() != mode; i++) {
            state.cycleMode();
        }
        require(state.mode() == mode, "mode did not reach " + mode);
    }

    private static long copperWeight(int count) {
        return (long) (RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
            .weight(new MaterialAmount(MaterialAmount.UNITS_PER_WHOLE)) * count);
    }

    // Installs a fresh sensor via the incoming registered id, then applies the FULL-mode baseline
    // (setpoint17, avg3, hex true, panelChanged(false)). Front is WEST unless input is WEST.
    private static MachineBlockEntity setSensor(B04ForwardedSensorLifecycleGameTests.Remote f,
        int blockId, Direction input) {
        f.put(f.sensorPos, blockFor(blockId));
        MachineBlockEntity sensor = (MachineBlockEntity) f.level.getBlockEntity(f.sensorPos);
        require(sensor != null, "sensor block entity missing after placement");
        setMode(sensor, SensorMode.FULL);
        sensor.sensorState().setSetPoint(17);
        sensor.sensorState().setAveragingLength(3);
        if (!sensor.sensorState().hexadecimal()) {
            sensor.sensorState().toggleHexadecimal();
        }
        Direction front = input == Direction.WEST ? Direction.SOUTH : Direction.WEST;
        sensor.setSensorFacings(front, input);
        sensor.sensorPanelChanged(false);
        f.sensor = sensor;
        return sensor;
    }

    private static void enableNatural(B04ForwardedSensorLifecycleGameTests.Remote f) {
        registerCleanup(f.helper, () -> f.level.setChunkForced(f.ownerChunk.x, f.ownerChunk.z, false));
        f.level.setChunkForced(f.ownerChunk.x, f.ownerChunk.z, true);
    }


    // Builds a paired chest fixture. nearLeft decides which side of the double chest is near;
    // the far half is placed via f.put so it is tracked and cleaned up. sensorPos is south of
    // near for direct (relayId==0) or two south for relay. relay front NORTH, second SOUTH,
    // sensor input NORTH.
    private static B04ForwardedSensorLifecycleGameTests.Remote pairFixture(
        GameTestHelper helper, BlockPos near, int relayId, int sensorId,
        net.minecraft.world.level.block.Block block, boolean nearLeft, boolean ticking) {
        BlockPos far = nearLeft ? near.east() : near.west();
        BlockPos source = near;
        BlockPos sensorPos;
        BlockPos relayPos;
        if (relayId == 0) {
            sensorPos = near.south();
            relayPos = near.south(2);
        } else {
            sensorPos = near.south(2);
            relayPos = near.south();
        }

        int effectiveRelay = relayId == 0 ? 30255 : relayId;
        B04ForwardedSensorLifecycleGameTests.Remote f = new B04ForwardedSensorLifecycleGameTests.Remote(
            helper, sensorPos, relayPos, source, sensorId, effectiveRelay, ticking);
        f.setup();

        // Both chest positions are tracked by the existing owned-block fixture.
        f.put(source, block.defaultBlockState());
        f.put(far, block.defaultBlockState());

        // Block shape updates can collapse a freshly placed half to SINGLE. Restore explicit
        // LEFT/RIGHT afterwards so the pair stays connected.
        BlockState leftState = block.defaultBlockState()
        .setValue(ChestBlock.FACING, Direction.NORTH)
        .setValue(ChestBlock.TYPE, ChestType.LEFT);
        BlockState rightState = block.defaultBlockState()
        .setValue(ChestBlock.FACING, Direction.NORTH)
        .setValue(ChestBlock.TYPE, ChestType.RIGHT);
        BlockPos leftPos = nearLeft ? near : far;
        BlockPos rightPos = nearLeft ? far : near;
        f.put(leftPos, leftState);
        f.put(rightPos, rightState);

        BlockState placedLeft = f.level.getBlockState(leftPos);
        BlockState placedRight = f.level.getBlockState(rightPos);
        require(placedLeft.is(block) && placedRight.is(block), "paired chest block type invalid");
        require(placedLeft.getValue(ChestBlock.FACING) == Direction.NORTH
            && placedLeft.getValue(ChestBlock.TYPE) == ChestType.LEFT
            && ChestBlock.getConnectedDirection(placedLeft) == Direction.EAST,
            "left chest placement invalid");
        require(placedRight.getValue(ChestBlock.FACING) == Direction.NORTH
            && placedRight.getValue(ChestBlock.TYPE) == ChestType.RIGHT
            && ChestBlock.getConnectedDirection(placedRight) == Direction.WEST,
            "right chest placement invalid");

        f.source = f.level.getBlockEntity(near);
        require(f.source instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity,
            "near half must be a RandomizableContainerBlockEntity");

        MachineBlockEntity relay = f.relay;
        relay.extender().setFront(Direction.NORTH);
        relay.extender().setSecond(Direction.SOUTH);

        setSensor(f, sensorId, Direction.NORTH);

        // Authored contents: near Cu1, far Cu3.
        Container nearContainer = (Container) f.level.getBlockEntity(near);
        Container farContainer = (Container) f.level.getBlockEntity(far);
        nearContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
        farContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
        nearContainer.setChanged();
        farContainer.setChanged();

        return f;
    }

    private static SensorReading mediumWeight(B04ForwardedSensorLifecycleGameTests.Remote f, Direction input) {
        return SensorWeightMeasurements.measure(SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
            f.level, f.sensorPos, input);
    }

    // ---- resolved matrix ----

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void resolvedDoubleChestMatrix(GameTestHelper helper) {
        int[] routes = { 0, 30000, 30002, 30255, 30500, 30502, 30755 };
        int caseIndex = 0;
        for (net.minecraft.world.level.block.Block block : List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST)) {
            for (boolean nearLeft : List.of(true, false)) {
                for (int route : routes) {
                    int baseX = 684004 + caseIndex * 160;
                    int z = 684004;
                    BlockPos near = new BlockPos(baseX, 200, z);
                    int sensorId = 31004;
                    B04ForwardedSensorLifecycleGameTests.Remote f =
                    pairFixture(helper, near, route, sensorId, block, nearLeft, false);

                    try {
                        long expectedWeight = copperWeight(1);

                        CompoundTag nearBefore = f.level.getBlockEntity(near)
                        .saveWithoutMetadata(f.level.registryAccess()).copy();
                        BlockPos far = nearLeft ? near.east() : near.west();
                        CompoundTag farBefore = f.level.getBlockEntity(far)
                        .saveWithoutMetadata(f.level.registryAccess()).copy();

                        MachineBlockEntity itemSensor = setSensor(f, 31004, Direction.NORTH);
                        controlledTick(itemSensor);
                        long nativeMax = (long) (54 * ((Container) f.level.getBlockEntity(near)).getMaxStackSize());
                        expect(itemSensor, 4L, nativeMax);

                        MachineBlockEntity stackSensor = setSensor(f, 31005, Direction.NORTH);
                        controlledTick(stackSensor);
                        expect(stackSensor, 2L, 54L);

                        SensorReading measured =
                        mediumWeight(f, Direction.NORTH);
                        require(measured.equals(new SensorReading(expectedWeight, 65535L)),
                            "medium weight " + measured + " != " + new SensorReading(expectedWeight, 65535L));

                        require(f.level.getBlockEntity(near).saveWithoutMetadata(f.level.registryAccess())
                            .equals(nearBefore), "near NBT mutated by reads");
                        require(f.level.getBlockEntity(far).saveWithoutMetadata(f.level.registryAccess())
                            .equals(farBefore), "far NBT mutated by reads");
                    } finally {
                        f.close();
                    }
                    caseIndex++;
                }
            }
        }
        helper.succeed();
    }

    // ---- pending loot, normal-open resolution ----

    private record PendingCheck(
        B04ForwardedSensorLifecycleGameTests.Remote fixture,
        BlockPos far,
        SensorReading expected,
        long baseline,
        CompoundTag nearNbt,
        CompoundTag farNbt) {}

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public static void pendingLootNearResolvedFarPending(GameTestHelper helper) {
        runPending(helper, true, 686004);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 240)
    public static void pendingLootNearPendingFarResolved(GameTestHelper helper) {
        runPending(helper, false, 688004);
    }

    private static void runPending(GameTestHelper helper, boolean farPending, int baseZ) {
        net.minecraft.world.level.block.Block[] blocks = { Blocks.CHEST, Blocks.TRAPPED_CHEST };
        int[] sensors = { 31004, 31005 };
        int[] routes = { 0, 30255, 30000 };
        int index = 0;
        List<PendingCheck> checks = new ArrayList<>();
        for (net.minecraft.world.level.block.Block block : blocks) {
            for (int sensorId : sensors) {
                for (int route : routes) {
                    int baseX = 684004 + index * 160;
                    BlockPos near = new BlockPos(baseX, 200, baseZ);
                    boolean nearLeft = index % 2 == 0;
                    B04ForwardedSensorLifecycleGameTests.Remote f =
                    pairFixture(helper, near, route, sensorId, block, nearLeft, false);

                    try {
                        BlockPos far = nearLeft ? near.east() : near.west();
                        Container nearContainer = (Container) f.level.getBlockEntity(near);
                        Container farContainer = (Container) f.level.getBlockEntity(far);

                        BlockPos pendingPos = farPending ? far : near;

                        var randomizable = (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity)
                        f.level.getBlockEntity(pendingPos);
                        randomizable.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
                        randomizable.setLootTableSeed(PENDING_SEED_BASE + index);
                        randomizable.setChanged();

                        require(randomizable.getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON,
                            "loot table key not retained before open");
                        require(randomizable.getLootTableSeed() == PENDING_SEED_BASE + index,
                            "loot table seed not retained before open");

                        CompoundTag nearAfterKey = f.level.getBlockEntity(near)
                        .saveWithoutMetadata(f.level.registryAccess()).copy();
                        CompoundTag farAfterKey = f.level.getBlockEntity(far)
                        .saveWithoutMetadata(f.level.registryAccess()).copy();

                        // Three controlled ticks: pending half must never resolve.
                        MachineBlockEntity pendingSensor = setSensor(f, sensorId, Direction.NORTH);
                        for (int tick = 0; tick < 3; tick++) {

                            int before = pendingSensor.sensorState().averagingIndex();
                            controlledTick(pendingSensor);
                            require(
                                pendingSensor.sensorState().averagingIndex() == (before + 1) % 3,
                                "averaging index should advance by one modulo 3");
                            expect(pendingSensor, 0L, 0L);
                            require(pendingSensor.sensorState().redstone() == 15, "redstone should be 15");

                            require(randomizable.getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON,
                                "loot key changed on tick " + tick);
                            require(randomizable.getLootTableSeed() == PENDING_SEED_BASE + index,
                                "loot seed changed on tick " + tick);
                            require(f.level.getBlockEntity(near).saveWithoutMetadata(f.level.registryAccess())
                                .equals(nearAfterKey), "near NBT mutated pending tick " + tick);
                            require(f.level.getBlockEntity(far).saveWithoutMetadata(f.level.registryAccess())
                                .equals(farAfterKey), "far NBT mutated pending tick " + tick);
                        }

                        // Normal open installs a CompoundContainer over both halves of 54 slots.
                        ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
                        SensorReading checkExpected;
                        try {
                            player.setPos(pendingPos.getX() + 0.5D, pendingPos.getY() + 1.0D,
                                pendingPos.getZ() + 0.5D);
                            BlockState state = f.level.getBlockState(pendingPos);
                            BlockHitResult hit = new BlockHitResult(
                                Vec3.atCenterOf(pendingPos), Direction.UP, pendingPos, false);
                            require(state.useWithoutItem(f.level, player, hit).consumesAction(),
                                "normal open must consume action");

                            require(player.containerMenu instanceof ChestMenu,
                                "normal open must install a ChestMenu");
                            ChestMenu menu = (ChestMenu) player.containerMenu;
                            require(menu.getContainer() instanceof CompoundContainer,
                                "double chest menu must back a CompoundContainer");
                            CompoundContainer compound = (CompoundContainer) menu.getContainer();
                            require(compound.contains(nearContainer),
                                "compound container must contain near half");
                            require(compound.contains(farContainer),
                                "compound container must contain far half");
                            require(compound.getContainerSize() == 54,
                                "compound container size not 54");

                            require(randomizable.getLootTable() == null,
                                "loot key must clear after open");
                            require(((net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity)
                                f.level.getBlockEntity(near)).getLootTable() == null,
                                "near loot key must clear after open");
                            require(((net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity)
                                f.level.getBlockEntity(far)).getLootTable() == null,
                                "far loot key must clear after open");

                            // Only now may the pending half contents be observed.
                            long items = 0L;
                            long stacks = 0L;
                            for (int slot = 0; slot < compound.getContainerSize(); slot++) {
                                ItemStack stack = compound.getItem(slot);
                                if (!stack.isEmpty()) {
                                    items += stack.getCount();
                                    stacks++;
                                }
                            }

                            require(items > 0L, "expected item count must be positive");
                            require(stacks > 0L, "expected stack count must be positive");
                            if (sensorId == 31004) {
                                checkExpected = new SensorReading(items,
                                    54L * compound.getMaxStackSize());
                            } else {
                                checkExpected = new SensorReading(stacks, 54L);
                            }
                        } finally {
                            player.closeContainer();
                            f.level.getServer().getPlayerList().remove(player);
                        }

                        // Capture post-open NBT only after the menu closed; lid-open data is
                        // not persisted and must not be compared.
                        CompoundTag nearAfterClose = f.level.getBlockEntity(near)
                        .saveWithoutMetadata(f.level.registryAccess()).copy();
                        CompoundTag farAfterClose = f.level.getBlockEntity(far)
                        .saveWithoutMetadata(f.level.registryAccess()).copy();

                        enableNatural(f);
                        long baseline = pendingSensor.observedServerTicks();
                        checks.add(new PendingCheck(f, far, checkExpected, baseline,
                            nearAfterClose, farAfterClose));
                    } catch (RuntimeException | Error e) {
                        f.close();
                        throw e;
                    }
                    index++;
                }
            }
        }

        helper.startSequence()
        .thenWaitUntil(() -> {
                for (PendingCheck c : checks) {
                    require(c.fixture().sensor.observedServerTicks() > c.baseline(),
                    "natural runtime did not advance");
                    expect(c.fixture().sensor, c.expected().value(), c.expected().max());
                }
            })
        .thenExecute(() -> {
                for (PendingCheck c : checks) {
                    require(c.fixture().level.getBlockEntity(c.fixture().sourcePos)
                    .saveWithoutMetadata(c.fixture().level.registryAccess())
                    .equals(c.nearNbt()),
                    "near NBT mutated after natural reads");
                    require(c.fixture().level.getBlockEntity(c.far())
                    .saveWithoutMetadata(c.fixture().level.registryAccess())
                    .equals(c.farNbt()),
                    "far NBT mutated after natural reads");
                }
            })
        .thenSucceed();

    }


    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void directPartnerNonFull(GameTestHelper helper) {
        runPartnerMissing(helper, 0, 684015);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void universalPartnerNonFull(GameTestHelper helper) {
        runPartnerMissing(helper, 30255, 684655);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void inventoryPartnerNonFull(GameTestHelper helper) {
        runPartnerMissing(helper, 30000, 685295);
    }

    // Controlled real-runtime observation across 45 natural server ticks with the far chest
    // half non-FULL (getChunkNow == null). This is not evidence of whole-MBE no-load behavior:
    // only the real SensorRuntime.tick entrypoint is invoked; the MBE is not whole-ticked.
    // After the window the far chunk is re-ticketed and the MBE ticks naturally (no manual tick).
    private static void runPartnerMissing(GameTestHelper helper, int relayId, int x) {
        final int FIXTURE_COUNT = 2;
        final int SEA_LEVEL_Y = 200;
        final int RESERVED_Z = 690008;

        B04ForwardedSensorLifecycleGameTests.Remote[] fs =
        new B04ForwardedSensorLifecycleGameTests.Remote[FIXTURE_COUNT];
        BlockPos[] farPos = new BlockPos[FIXTURE_COUNT];
        net.minecraft.world.level.ChunkPos[] farChunk =
        new net.minecraft.world.level.ChunkPos[FIXTURE_COUNT];
        net.minecraft.world.level.block.entity.BlockEntity[] farEntities =
        new net.minecraft.world.level.block.entity.BlockEntity[FIXTURE_COUNT];
        CompoundTag[] nearNbt = new CompoundTag[FIXTURE_COUNT];
        CompoundTag[] farNbt = new CompoundTag[FIXTURE_COUNT];
        SensorReading[] expected = new SensorReading[FIXTURE_COUNT];

        for (int i = 0; i < FIXTURE_COUNT; i++) {
            BlockPos near = new BlockPos(x + i * 160, SEA_LEVEL_Y, RESERVED_Z);
            int sensorId = i == 0 ? 31004 : 31005;
            B04ForwardedSensorLifecycleGameTests.Remote f = pairFixture(
                helper, near, relayId, sensorId, Blocks.CHEST, true, false);
            fs[i] = f;

            BlockPos far = f.sourcePos.east();
            farPos[i] = far;
            farChunk[i] = new net.minecraft.world.level.ChunkPos(far);
            require(!farChunk[i].equals(f.ownerChunk),
                "far chunk must differ from owner chunk");

            Container sourceContainer = (Container) f.source;
            expected[i] = sensorId == 31004
            ? new SensorReading(4L, 54L * sourceContainer.getMaxStackSize())
            : new SensorReading(2L, 54L);

            MachineBlockEntity sensor = setSensor(f, sensorId, Direction.NORTH);
            for (int tick = 0; tick < 3; tick++) {
                controlledTick(sensor);
            }
            expect(sensor, expected[i].value(), expected[i].max());

            nearNbt[i] = f.level.getBlockEntity(f.sourcePos)
            .saveWithoutMetadata(f.level.registryAccess()).copy();
            net.minecraft.world.level.block.entity.BlockEntity farEntity =
            f.level.getBlockEntity(far);
            require(farEntity != null, "far block entity must exist before drop i=" + i);
            farEntities[i] = farEntity;
            farNbt[i] = farEntity
            .saveWithoutMetadata(f.level.registryAccess()).copy();

            f.drop(farChunk[i]);
        }

        final int[][] dirty = new int[FIXTURE_COUNT][1];
        final int[] observations = { 0 };
        final long[] lastTick = { -1 };
        final int[] lastDirty = new int[FIXTURE_COUNT];
        final int[] lastIndex = new int[FIXTURE_COUNT];

        helper.startSequence()
        .thenWaitUntil(() -> {
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    require(fs[i].level.getChunkSource().getChunkNow(
                    farChunk[i].x, farChunk[i].z) == null,
                    "far chunk must be non-FULL before window i=" + i);
                }
            })
        .thenExecuteFor(45, () -> {
                long now = helper.getLevel().getServer().getTickCount();
                if (lastTick[0] >= 0) {
                    require(now > lastTick[0], "global server tick must advance");
                }
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    B04ForwardedSensorLifecycleGameTests.Remote f = fs[i];
                    require(f.level.getChunkSource().getChunkNow(
                    farChunk[i].x, farChunk[i].z) == null,
                    "far chunk must remain non-FULL i=" + i);
                    B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(
                    f.level, farChunk[i]);

                    var owner = f.level.getChunkSource().getChunkNow(
                    f.ownerChunk.x, f.ownerChunk.z);
                    require(owner != null, "owner chunk must be loaded i=" + i);
                    require(owner.getBlockEntities().get(f.sourcePos) == f.source,
                    "source must be the retained block entity instance i=" + i);
                    require(owner.getBlockEntities().get(f.sensorPos) == f.sensor,
                    "sensor must be the retained block entity instance i=" + i);
                    require(owner.getBlockEntities().get(f.relayPos) == f.relay,
                    "relay must be the retained block entity instance i=" + i);
                    require(!f.source.isRemoved(), "source must not be removed i=" + i);
                    require(!f.sensor.isRemoved(), "sensor must not be removed i=" + i);
                    require(!f.relay.isRemoved(), "relay must not be removed i=" + i);

                    int before = f.sensor.sensorState().averagingIndex();
                    controlledTick(f.sensor);
                    require(f.sensor.sensorState().averagingIndex() == (before + 1) % 3,
                    "averaging index must advance by one modulo 3 i=" + i);
                    expect(f.sensor, 0L, 0L);
                    require(f.sensor.sensorState().redstone() == 15,
                    "FULL redstone must read 15 i=" + i);

                    SensorReading measured = mediumWeight(f, Direction.NORTH);
                    require(measured.equals(new SensorReading(copperWeight(1), 65535L)),
                    "medium weight " + measured + " != "
                    + new SensorReading(copperWeight(1), 65535L) + " i=" + i);

                    require(f.source.saveWithoutMetadata(f.level.registryAccess())
                    .equals(nearNbt[i]),
                    "source NBT must be unchanged across the window i=" + i);
                    require(farEntities[i].saveWithoutMetadata(f.level.registryAccess())
                    .equals(farNbt[i]),
                    "far NBT must be unchanged across the window i=" + i);
                    require(f.level.getChunkSource().getChunkNow(
                    farChunk[i].x, farChunk[i].z) == null,
                    "far chunk must stay non-FULL i=" + i);
                    B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(
                    f.level, farChunk[i]);
                }
                lastTick[0] = now;
                observations[0]++;
            })
        .thenExecute(() -> {
                require(observations[0] >= 45,
                "must observe at least 45 natural server ticks");
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    B04ForwardedSensorLifecycleGameTests.Remote f = fs[i];
                    f.add(farChunk[i]);
                    final int n = i;
                    f.sensor.observeChangedForTest(() -> dirty[n][0]++);
                    enableNatural(f);
                }
                lastTick[0] = -1;
            })
        .thenWaitUntil(() -> {
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    B04ForwardedSensorLifecycleGameTests.Remote f = fs[i];
                    require(f.sensor.observedServerTicks() > 0,
                    "natural block tick after recovery i=" + i);
                    expect(f.sensor, expected[i].value(), expected[i].max());

                    var chunk = f.level.getChunkSource().getChunkNow(
                    farChunk[i].x, farChunk[i].z);
                    require(chunk != null, "far chunk must be FULL after recovery i=" + i);
                    var loadedFar = chunk.getBlockEntities().get(farPos[i]);
                    require(loadedFar instanceof Container,
                    "far block entity must be a container i=" + i);
                    Container farContainer = (Container) loadedFar;
                    require(farContainer.getItem(0).getCount() == 3,
                    "far chest slot 0 must hold 3 items i=" + i);
                    require(((Container) f.source).getItem(0).getCount() == 1,
                    "source chest slot 0 must hold 1 item i=" + i);
                }
            })
        .thenExecuteFor(8, () -> {
                long now = helper.getLevel().getServer().getTickCount();
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    if (lastTick[0] >= 0) {
                        long delta = now - lastTick[0];
                        require(delta > 0, "global server tick must advance");
                        require(dirty[i][0] - lastDirty[i] == delta,
                        "one natural sample per tick i=" + i);
                        require(fs[i].sensor.sensorState().averagingIndex()
                        == Math.floorMod(lastIndex[i] + (int) delta, 3),
                        "one ring advance per tick i=" + i);
                    }
                    lastDirty[i] = dirty[i][0];
                    lastIndex[i] = fs[i].sensor.sensorState().averagingIndex();
                    expect(fs[i].sensor, expected[i].value(), expected[i].max());

                    require(fs[i].source.saveWithoutMetadata(
                    fs[i].level.registryAccess()).equals(nearNbt[i]),
                    "source NBT must be unchanged after recovery i=" + i);
                    require(fs[i].level.getBlockEntity(farPos[i])
                    .saveWithoutMetadata(fs[i].level.registryAccess()).equals(farNbt[i]),
                    "far NBT must be unchanged after recovery i=" + i);
                }
                lastTick[0] = now;
            })
        .thenSucceed();
    }


    private record UnavailableFixture(Remote remote, ChunkPos missingChunk, SensorReading expected,
        CompoundTag sourceNbt, CompoundTag relayNbt) {}

    private static int[][] dirtyCounter(int count) {
        return new int[count][1];
    }

    private static UnavailableFixture unavailableObservation(GameTestHelper helper, int sensorId, int row, int mode) {
        int sensorX;
        int sensorZ;
        boolean relayMissing;
        switch (mode) {
            case 0 -> {
                sensorX = 696015;
                sensorZ = 690008 + row * 160;
                relayMissing = false;
            }
            case 1 -> {
                sensorX = 696008;
                sensorZ = 692016 + row * 160;
                relayMissing = false;
            }
            case 2 -> {
                sensorX = 696335;
                sensorZ = 694016 + row * 160;
                relayMissing = true;
            }
            default -> throw new AssertionError("mode " + mode);
        }
        BlockPos sensorPos = new BlockPos(sensorX, 200, sensorZ);
        BlockPos relayPos = mode == 0 ? sensorPos.west() : sensorPos.east();
        BlockPos sourcePos = mode == 0 ? sensorPos.east() : relayPos.north();

        Remote f = new Remote(helper, sensorPos, relayPos, sourcePos, sensorId, 30255, false);
        f.setup();
        if (mode == 0) {
            require(!f.ownerChunk.equals(f.sourceChunk), "source chunk must differ from owner chunk");
            require(f.ownerChunk.equals(f.relayChunk), "relay chunk must equal owner chunk");
        } else if (mode == 1) {
            require(f.ownerChunk.equals(f.relayChunk), "relay chunk must equal owner chunk");
            require(!f.ownerChunk.equals(f.sourceChunk), "source chunk must differ from owner chunk");
            f.relay.extender().setFront(Direction.NORTH);
            f.relay.extender().setSecond(Direction.DOWN);
        } else {
            require(!f.ownerChunk.equals(f.relayChunk)
                && !f.ownerChunk.equals(f.sourceChunk)
                && !f.relayChunk.equals(f.sourceChunk), "three distinct chunks");
            f.relay.extender().setFront(Direction.NORTH);
            f.relay.extender().setSecond(Direction.DOWN);
        }

        MachineBlockEntity sensor = setSensor(f, sensorId, Direction.EAST);
        for (int tick = 0; tick < 3; tick++) {
            controlledTick(sensor);
        }
        Container sourceContainer = (Container) f.source;
        SensorReading expected = sensorId == 31004
        ? new SensorReading(1L, 27L * sourceContainer.getMaxStackSize())
        : new SensorReading(1L, 27L);
        expect(sensor, expected.value(), expected.max());

        CompoundTag sourceNbt = f.source.saveWithoutMetadata(f.level.registryAccess()).copy();
        CompoundTag relayNbt = f.relay.extender().save().copy();

        ChunkPos missingChunk = relayMissing ? f.relayChunk : f.sourceChunk;
        if (relayMissing) {
            require(!f.sourceChunk.equals(f.relayChunk), "source chunk must be kept in mode 2");
        }
        f.drop(missingChunk);
        return new UnavailableFixture(f, missingChunk, expected, sourceNbt, relayNbt);
    }

    private static void assertUnavailableRetained(UnavailableFixture fx, int row, int mode) {
        Remote f = fx.remote();
        require(f.level.getChunkSource().getChunkNow(fx.missingChunk().x, fx.missingChunk().z) == null,
            "missing chunk must be non-FULL i=" + row);
        assertNoUnknownTicket(f.level, fx.missingChunk());

        LevelChunk owner = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
        require(owner != null, "owner chunk must be FULL i=" + row);
        require(owner.getBlockEntities().get(f.sensorPos) == f.sensor,
            "sensor must be the retained block entity instance i=" + row);
        require(!f.sensor.isRemoved(), "sensor must not be removed i=" + row);
        require(!f.relay.isRemoved(), "relay must not be removed i=" + row);
        require(!f.source.isRemoved(), "source must not be removed i=" + row);
        require(ExtenderTargetResolver.sensorTarget(f.level, mode == 0 ? f.sourcePos : f.relayPos, Direction.WEST) == null,
            "unavailable context must resolve to no target i=" + row);


        if (mode == 2) {
            LevelChunk sourceChunk = f.level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z);
            require(sourceChunk != null, "source chunk must remain FULL i=" + row);
            require(sourceChunk.getBlockEntities().get(f.sourcePos) == f.source,
                "source must be the retained block entity instance i=" + row);
            assertNoUnknownTicket(f.level, fx.missingChunk());
            require(f.level.getChunkSource().getChunkNow(fx.missingChunk().x, fx.missingChunk().z) == null,
                "relay chunk must stay non-FULL i=" + row);
        } else {
            LevelChunk relayChunk = f.level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z);
            require(relayChunk != null, "relay chunk must remain FULL i=" + row);
            require(relayChunk.getBlockEntities().get(f.relayPos) == f.relay,
                "relay must be the retained block entity instance i=" + row);
        }
    }

    private static void assertUnavailableSample(UnavailableFixture fx, int row) {
        Remote f = fx.remote();
        int before = f.sensor.sensorState().averagingIndex();
        require(controlledTick(f.sensor), "unavailable source must sample i=" + row);
        require(f.sensor.sensorState().averagingIndex() == (before + 1) % 3,
            "averaging index must advance by one modulo 3 i=" + row);
        expect(f.sensor, 0L, 0L);
        require(f.sensor.sensorState().redstone() == 15,
            "FULL redstone must read 15 i=" + row);
    }

    private static void assertUnavailableFrozen(UnavailableFixture fx, int row) {
        Remote f = fx.remote();
        require(f.source.saveWithoutMetadata(f.level.registryAccess()).equals(fx.sourceNbt()),
            "source NBT must be unchanged across the window i=" + row);
        require(f.relay.extender().save().equals(fx.relayNbt()),
            "relay extender NBT must be unchanged across the window i=" + row);
        require(f.level.getChunkSource().getChunkNow(fx.missingChunk().x, fx.missingChunk().z) == null,
            "missing chunk must stay non-FULL i=" + row);
        assertNoUnknownTicket(f.level, fx.missingChunk());
    }

    private static void runUnavailable(GameTestHelper helper, int mode) {
        final int FIXTURE_COUNT = 2;
        final int[] ids = { 31004, 31005 };

        UnavailableFixture[] fixtures = new UnavailableFixture[FIXTURE_COUNT];
        for (int i = 0; i < FIXTURE_COUNT; i++) {
            fixtures[i] = unavailableObservation(helper, ids[i], i, mode);
        }

        final int[][] dirty = dirtyCounter(FIXTURE_COUNT);
        final int[] observations = { 0 };
        final long[] lastTick = { -1 };
        final int[] lastDirty = new int[FIXTURE_COUNT];
        final int[] lastIndex = new int[FIXTURE_COUNT];

        helper.startSequence()
        .thenWaitUntil(() -> {
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    UnavailableFixture fx = fixtures[i];
                    require(fx.remote().level.getChunkSource().getChunkNow(
                    fx.missingChunk().x, fx.missingChunk().z) == null,
                    "missing chunk must be non-FULL before window i=" + i);
                }
            })
        .thenExecuteFor(45, () -> {
                long now = helper.getLevel().getServer().getTickCount();
                if (lastTick[0] >= 0) {
                    require(now > lastTick[0], "global server tick must advance");
                }
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    UnavailableFixture fx = fixtures[i];
                    assertUnavailableRetained(fx, i, mode);
                    assertUnavailableSample(fx, i);
                    assertUnavailableFrozen(fx, i);
                }
                lastTick[0] = now;
                observations[0]++;
            })
        .thenExecute(() -> {
                require(observations[0] >= 45,
                "must observe at least 45 natural server ticks");
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    UnavailableFixture fx = fixtures[i];
                    Remote f = fx.remote();
                    f.add(fx.missingChunk());
                    final int n = i;
                    f.sensor.observeChangedForTest(() -> dirty[n][0]++);
                    enableNatural(f);
                }
                lastTick[0] = -1;
            })
        .thenWaitUntil(() -> {
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    UnavailableFixture fx = fixtures[i];
                    Remote f = fx.remote();
                    require(f.sensor.observedServerTicks() > 0,
                    "natural block tick after recovery i=" + i);
                    SensorReading raw = f.sensor.sensorReading().orElseThrow(
                    () -> new GameTestAssertException("awaiting sensor recovery"));
                    require(raw.equals(fx.expected()),
                    "recovered raw " + raw + " != " + fx.expected() + " i=" + i);
                }
            })
        .thenExecuteFor(8, () -> {
                long now = helper.getLevel().getServer().getTickCount();
                for (int i = 0; i < FIXTURE_COUNT; i++) {
                    UnavailableFixture fx = fixtures[i];
                    Remote f = fx.remote();
                    if (lastTick[0] >= 0) {
                        long delta = now - lastTick[0];
                        require(delta > 0, "global server tick must advance");
                        require(dirty[i][0] - lastDirty[i] == delta,
                        "one natural sample per tick i=" + i);
                        require(f.sensor.sensorState().averagingIndex()
                        == Math.floorMod(lastIndex[i] + (int) delta, 3),
                        "one ring advance per tick i=" + i);
                    }
                    lastDirty[i] = dirty[i][0];
                    lastIndex[i] = f.sensor.sensorState().averagingIndex();
                    expect(f.sensor, fx.expected().value(), fx.expected().max());
                    require(f.source.saveWithoutMetadata(f.level.registryAccess())
                    .equals(fx.sourceNbt()),
                    "source NBT must be unchanged after recovery i=" + i);
                    require(f.relay.extender().save()
                    .equals(fx.relayNbt()),
                    "relay extender NBT must be unchanged after recovery i=" + i);
                }
                lastTick[0] = now;
            })
        .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void sourceNonFullDirect(GameTestHelper helper) {
        runUnavailable(helper, 0);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void sourceNonFullUniversal(GameTestHelper helper) {
        runUnavailable(helper, 1);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void relayNonFullUniversal(GameTestHelper helper) {
        runUnavailable(helper, 2);
    }


    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void itemometerPhysicalReconstruction(GameTestHelper helper) {
        runContainerPhysical(helper, 31004, 30255, 688004);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void stackometerPhysicalReconstruction(GameTestHelper helper) {
        runContainerPhysical(helper, 31005, 30755, 688164);
    }

    private static void runContainerPhysical(GameTestHelper helper, int sensorId, int relayId, int x) {
        Remote f = new Remote(helper, new BlockPos(x, 200, 692004), new BlockPos(x + 1, 200, 692004), new BlockPos(x + 2, 200, 692004), sensorId, relayId, true);
        f.setup();
        setSensor(f, sensorId, Direction.EAST);
        setMode(f.sensor, SensorMode.GREATER);
        f.sensor.sensorState().setSetPoint(0);
        f.sensor.sensorPanelChanged(false);
        require(f.ownerChunk.equals(f.relayChunk) && f.ownerChunk.equals(f.sourceChunk),
            "positions must share a chunk");
        net.minecraft.world.Container sourceContainer = (net.minecraft.world.Container) f.source;
        sourceContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 4));
        sourceContainer.setItem(1, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
        sourceContainer.setChanged();
        SensorReading expected = sensorId == 31004
        ? new SensorReading(7L, 27 * sourceContainer.getMaxStackSize())
        : new SensorReading(2L, 27);
        require(f.sensor.sensorInputFacing() == Direction.EAST, "sensor input east");
        require(f.sensor.sensorFrontFacing() == Direction.WEST, "sensor front west");
        require(f.relay.extender().front() == Direction.EAST && f.relay.extender().second() == Direction.DOWN, "relay facings");
        MachineBlockEntity oldSensor = f.sensor, oldRelay = f.relay;
        BlockEntity oldSource = f.source;
        LevelChunk oldChunk = f.initialChunk;
        int[] oldDirty = {0}, liveDirty = {0};
        oldSensor.observeChangedForTest(() -> oldDirty[0]++);
        registerCleanup(helper, () -> oldSensor.observeChangedForTest(null));
        FrozenSensor[] frozen = {null};
        CompoundTag[] sourceNbt = {null}, relayNbt = {null};
        long[] lastTick = {-1};
        int[] lastDirty = {0}, lastIndex = {0};
        helper.startSequence().thenWaitUntil(() -> {
                expect(f.sensor, expected.value(), expected.max());
                require(f.sensor.sensorState().redstone() == 15, "positive container output");
                require(oldDirty[0] >= 3, "three natural positive samples before save");
                require(f.sensor.sensorState().currentValue() == expected.value(), "positive full averaging ring before unload");
            })
        .thenExecute(() -> {
                f.level.getChunkSource().save(true);
                f.drop(f.ownerChunk);
            })
        .thenWaitUntil(() -> {
                require(
                f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
                "owner non-FULL"
            );
                require(
                oldSensor.isRemoved() && oldRelay.isRemoved() && oldSource.isRemoved(),
                "all three physically removed"
            );
            })
        .thenExecute(() -> {
                frozen[0] = FrozenSensor.capture(oldSensor, oldDirty);
                sourceNbt[0] = oldSource.saveWithFullMetadata(f.level.registryAccess());
                relayNbt[0] = oldRelay.extender().save();
                require(
                ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null,
                "removed relay"
            );
            })
        .thenExecuteFor(30, () -> {
                frozen[0].check();
                require(
                oldSource.isRemoved() && oldRelay.isRemoved(),
                "still removed"
            );
                require(
                f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
                "no early load"
            );
                assertNoUnknownTicket(f.level, f.ownerChunk);
                require(
                sourceNbt[0].equals(oldSource.saveWithFullMetadata(f.level.registryAccess())),
                "source frozen"
            );
                require(
                relayNbt[0].equals(oldRelay.extender().save()),
                "relay frozen"
            );
            })
        .thenExecute(() -> {
                f.add(f.ownerChunk);
                LevelChunk chunk = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
                require(chunk != null && chunk != oldChunk, "fresh chunk");
                f.sensor = (MachineBlockEntity) chunk.getBlockEntities().get(f.sensorPos);
                f.relay = (MachineBlockEntity) chunk.getBlockEntities().get(f.relayPos);
                f.source = chunk.getBlockEntities().get(f.sourcePos);
                require(f.sensor != oldSensor && f.relay != oldRelay && f.source != oldSource, "three new identities");
                require(!f.sensor.isRemoved() && !f.relay.isRemoved() && !f.source.isRemoved(), "fresh hosts");
                require(panel(f.sensor).equals(frozen[0].savedPanel()), "persisted last panel/ring");
                require(f.relay.extender().save().equals(relayNbt[0]), "persisted relay");
                require(f.relay.extender().front() == Direction.EAST && f.relay.extender().second() == Direction.DOWN, "persisted two facings");
                require(f.source.saveWithFullMetadata(f.level.registryAccess()).equals(sourceNbt[0]), "persisted inventory");
                require(f.sensor.sensorFrontFacing() == Direction.WEST && f.sensor.sensorInputFacing() == Direction.EAST, "persisted sensor facings");
                require(f.sensor.sensorReading().isEmpty(), "ephemeral raw before natural sample");
                f.sensor.observeChangedForTest(() -> liveDirty[0]++);
            })
        .thenWaitUntil(() -> {
                expect(f.sensor, expected.value(), expected.max());
                require(f.sensor.sensorState().redstone() == 15, "recovered container output");
            })
        .thenExecuteFor(8, () -> {
                long now = f.level.getServer().getTickCount();
                if (lastTick[0] >= 0) {
                    long delta = now - lastTick[0];
                    require(delta > 0, "tick advances");
                    require(liveDirty[0] - lastDirty[0] == delta, "one natural sample after reconstruction");
                    require(f.sensor.sensorState().averagingIndex() == Math.floorMod(lastIndex[0] + (int) delta, 3), "one ring advance after reconstruction");
                }
                lastTick[0] = now;
                lastDirty[0] = liveDirty[0];
                lastIndex[0] = f.sensor.sensorState().averagingIndex();
                frozen[0].check();
                require(ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null, "old relay inert");
                expect(f.sensor, expected.value(), expected.max());
            }).thenSucceed();
    }

    private record FrozenSensor(MachineBlockEntity sensor, CompoundTag savedPanel, Optional<SensorReading> raw, int[] counter, int count) {

        static FrozenSensor capture(MachineBlockEntity sensor, int[] counter) {
            return new FrozenSensor(sensor, panel(sensor), sensor.sensorReading(), counter, counter[0]);
        }

        void check() {
            require(sensor.isRemoved(), "sensor must be removed");
            require(savedPanel.equals(panel(sensor)), "panel changed");
            require(raw.equals(sensor.sensorReading()), "raw changed");
            require(counter[0] == count, "removed sensor sampled");
        }
    }


    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void removedContainerAndRelayUseFreshIdentities(GameTestHelper helper) {
        int[] index = {0};
        for (int route : new int[]{0, 30255, 30000}) {
            for (int sensorId : new int[]{31004, 31005}) {
                int i = index[0]++;
                BlockPos sensorPos = new BlockPos(690004 + i * 160, 200, 696004);
                BlockPos relayPos = route == 0 ? sensorPos.west() : sensorPos.east();
                BlockPos sourcePos = route == 0 ? sensorPos.east() : sensorPos.east(2);
                int relayId = route == 0 ? 30255 : route;
                B04ForwardedSensorLifecycleGameTests.Remote f = new B04ForwardedSensorLifecycleGameTests.Remote(
                    helper, sensorPos, relayPos, sourcePos, sensorId, relayId, false);
                f.setup();
                try {
                    MachineBlockEntity sensor = setSensor(f, sensorId, Direction.EAST);
                    require(sensor.sensorState().mode() == SensorMode.FULL, "mode not FULL");
                    long capacity = sensorId == 31004 ? 27L * ((Container) f.source).getMaxStackSize() : 27L;
                    controlledTick(sensor);
                    expect(sensor, 1L, capacity);
                    BlockEntity oldSource = f.source;
                    CompoundTag oldSourceNbt = oldSource.saveWithFullMetadata(f.level.registryAccess());
                    f.level.removeBlockEntity(f.sourcePos);
                    require(oldSource.isRemoved(), "old source not removed");
                    LevelChunk loaded = f.level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z);
                    require(loaded != null, "source chunk not loaded");
                    require(loaded.getBlockEntities().get(f.sourcePos) == null, "source block entity still present");
                    controlledTick(sensor);
                    expect(sensor, 0L, 0L);
                    f.putSource(Blocks.AIR.defaultBlockState());
                    f.putSource(Blocks.BARREL.defaultBlockState());
                    require(f.source != oldSource, "source reused");
                    require(!f.source.isRemoved(), "new source removed");
                    Container container = (Container) f.source;
                    container.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 2));
                    container.setItem(1, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
                    f.source.setChanged();
                    controlledTick(sensor);
                    long recoveredValue = sensorId == 31004 ? 5L : 2L;
                    expect(sensor, recoveredValue, capacity);
                    if (route != 0) {
                        MachineBlockEntity oldRelay = f.relay;
                        CompoundTag oldRelayNbt = oldRelay.saveWithFullMetadata(f.level.registryAccess());
                        f.level.removeBlockEntity(relayPos);
                        require(oldRelay.isRemoved(), "old relay not removed");
                        controlledTick(sensor);
                        expect(sensor, 0L, 0L);
                        require(ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null,
                            "stale relay still resolves");
                        f.put(relayPos, Blocks.AIR.defaultBlockState());
                        f.put(relayPos, blockFor(route));
                        f.relay = (MachineBlockEntity) f.level.getBlockEntity(relayPos);
                        require(f.relay != null && f.relay != oldRelay, "relay not fresh");
                        require(!f.relay.isRemoved(), "new relay removed");
                        f.relay.extender().setFront(Direction.EAST);
                        f.relay.extender().setSecond(Direction.DOWN);
                        controlledTick(sensor);
                        expect(sensor, recoveredValue, capacity);
                        require(oldRelay.isRemoved(), "old relay resurrected");
                        require(ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null,
                            "old relay re-resolved");
                        require(oldRelayNbt.equals(oldRelay.saveWithFullMetadata(f.level.registryAccess())),
                            "old relay state mutated");
                    }
                    require(oldSourceNbt.equals(oldSource.saveWithFullMetadata(f.level.registryAccess())),
                        "old source state mutated");
                    require(oldSource.isRemoved(), "old source resurrected");
                } finally {
                    f.close();
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void noBlockEntityFluidTransitionsClearOldValue(GameTestHelper helper) {
        int[] index = {0};
        for (int route : new int[]{0, 30255, 30755}) {
            for (int[] pair : new int[][]{{31006, 1000}, {31007, 1}}) {
                int sensorId = pair[0];
                long expected = pair[1];
                int i = index[0]++;
                BlockPos sensorPos = new BlockPos(690004 + i * 160, 200, 698004);
                BlockPos relayPos = route == 0 ? sensorPos.west() : sensorPos.east();
                BlockPos sourcePos = route == 0 ? sensorPos.east() : sensorPos.east(2);
                int relayId = route == 0 ? 30255 : route;
                B04ForwardedSensorLifecycleGameTests.Remote f = new B04ForwardedSensorLifecycleGameTests.Remote(
                    helper, sensorPos, relayPos, sourcePos, sensorId, relayId, false);
                f.setup();
                try {
                    MachineBlockEntity sensor = setSensor(f, sensorId, Direction.EAST);
                    require(sensor.sensorState().mode() == SensorMode.FULL, "mode not FULL");
                    f.putSource(Blocks.WATER.defaultBlockState());
                    require(!f.level.getBlockState(sourcePos).hasBlockEntity(), "water has block entity");
                    require(f.source == null, "water source not null");
                    ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(f.level, sensorPos.east(), Direction.WEST);
                    require(target != null, "no target for water");
                    require(target.pos().equals(sourcePos), "target pos mismatch");
                    require(target.blockEntity() == null, "water target has block entity");
                    controlledTick(sensor);
                    expect(sensor, expected, 0L);
                    BlockState sourceState = f.level.getBlockState(sourcePos);
                    controlledTick(sensor);
                    require(sourceState.equals(f.level.getBlockState(sourcePos)), "water state mutated");
                    f.putSource(Blocks.WATER.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 1));
                    controlledTick(sensor);
                    expect(sensor, 0L, 0L);
                    BlockState levelOne = f.level.getBlockState(sourcePos);
                    require(levelOne.getValue(net.minecraft.world.level.block.LiquidBlock.LEVEL) == 1,
                        "water level changed");
                    f.putSource(Blocks.AIR.defaultBlockState());
                    controlledTick(sensor);
                    expect(sensor, 0L, 0L);
                    ExtenderTargetResolver.Target airTarget = ExtenderTargetResolver.sensorTarget(f.level, sensorPos.east(), Direction.WEST);
                    require(airTarget != null, "no target for air");
                    require(airTarget.pos().equals(sourcePos), "air target pos mismatch");
                    require(airTarget.blockEntity() == null, "air target has block entity");
                    f.putSource(Blocks.WATER.defaultBlockState());
                    controlledTick(sensor);
                    expect(sensor, expected, 0L);
                    require(f.source == null, "fake block entity created");
                    require(f.source == null, "source materialized");
                } finally {
                    f.close();
                }
            }
        }
        helper.succeed();
    }


    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 240)
    public static void malformedLoadedDoubleChestNeverFallsBackToNearHalf(GameTestHelper helper) {
        List<net.minecraft.world.level.block.Block> blockChoices =
            List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST);
        int[] routes = {0, 30255, 30000};
        int[] sensorIds = {31004, 31005};
        boolean[] nearLefts = {true, false};
        int index = 0;
        for (net.minecraft.world.level.block.Block block : blockChoices) {
            for (boolean nearLeft : nearLefts) {
                for (int route : routes) {
                    for (int sensorId : sensorIds) {
                        BlockPos near = new BlockPos(698004, 200, 684004 + index * 160);
                        index++;
                        B04ForwardedSensorLifecycleGameTests.Remote f = null;
                        try {
                            f = pairFixture(helper, near, route, sensorId, block, nearLeft, false);

                            BlockPos farPos = nearLeft ? near.east() : near.west();

                            // Verify both halves are in the same FULL chunk.
                            net.minecraft.world.level.chunk.LevelChunk nearChunk =
                                f.level.getChunkSource().getChunkNow(near.getX() >> 4, near.getZ() >> 4);
                            net.minecraft.world.level.chunk.LevelChunk farChunk =
                                f.level.getChunkSource().getChunkNow(farPos.getX() >> 4, farPos.getZ() >> 4);
                            require(nearChunk != null && farChunk != null && nearChunk == farChunk,
                                "both chest halves must be in same FULL chunk");

                            long nativeMax = ((Container) f.source).getMaxStackSize();
                            long expectedFullValue = sensorId == 31004 ? 4L : 2L;
                            long fullMax = sensorId == 31004 ? 54L * nativeMax : 54L;

                            // Baseline: full double chest reading.
                            controlledTick(f.sensor);
                            expect(f.sensor, expectedFullValue, fullMax);

                            BlockState nearState = f.level.getBlockState(near);
                            BlockState validFarState = f.level.getBlockState(farPos);
                            ChestType nearType = nearLeft ? ChestType.LEFT : ChestType.RIGHT;
                            ChestType partnerType = nearLeft ? ChestType.RIGHT : ChestType.LEFT;
                            require(nearState.getValue(ChestBlock.TYPE) == nearType, "near type mismatch baseline");
                            require(validFarState.getValue(ChestBlock.TYPE) == partnerType,
                                "far type mismatch baseline");

                            // Build 4 malformed FAR-only states.
                            net.minecraft.world.level.block.Block otherBlock =
                                block == Blocks.CHEST ? Blocks.TRAPPED_CHEST : Blocks.CHEST;
                            BlockState badOtherIdentity = otherBlock.defaultBlockState()
                                .setValue(ChestBlock.FACING, Direction.NORTH)
                                .setValue(ChestBlock.TYPE, partnerType);
                            BlockState badSingle = block.defaultBlockState()
                                .setValue(ChestBlock.FACING, Direction.NORTH)
                                .setValue(ChestBlock.TYPE, ChestType.SINGLE);
                            BlockState badSameType = block.defaultBlockState()
                                .setValue(ChestBlock.FACING, Direction.NORTH)
                                .setValue(ChestBlock.TYPE, nearType);
                            BlockState badFacing = block.defaultBlockState()
                                .setValue(ChestBlock.FACING, Direction.SOUTH)
                                .setValue(ChestBlock.TYPE, partnerType);
                            List<BlockState> badStates = List.of(
                                badOtherIdentity, badSingle, badSameType, badFacing);

                            for (BlockState badState : badStates) {
                                // Deliberate fixed-state assembly: flags2 with recursionLeft 0.
                                f.level.setBlock(farPos, badState, 2, 0);
                                f.level.setBlock(near, nearState, 2, 0);

                                BlockState actualNear = f.level.getBlockState(near);
                                BlockState actualFar = f.level.getBlockState(farPos);
                                require(actualNear.equals(nearState), "near state drifted after malformed far");
                                require(actualFar.equals(badState), "far state drifted after malformed edit");
                                require(actualNear.getValue(ChestBlock.TYPE) == nearType,
                                    "near type must stay LEFT/RIGHT not SINGLE");
                                require(ChestBlock.getConnectedDirection(actualNear)
                                    == (nearLeft ? Direction.EAST : Direction.WEST),
                                    "near connected direction mismatch");

                                net.minecraft.world.level.chunk.LevelChunk nChunk =
                                    f.level.getChunkSource().getChunkNow(near.getX() >> 4, near.getZ() >> 4);
                                net.minecraft.world.level.chunk.LevelChunk fChunk =
                                    f.level.getChunkSource().getChunkNow(farPos.getX() >> 4, farPos.getZ() >> 4);
                                require(nChunk != null && fChunk != null && nChunk == fChunk,
                                    "near/far must stay in same FULL chunk");

                                // Read actual current BEs.
                                net.minecraft.world.level.block.entity.BlockEntity nearBE =
                                    f.level.getBlockEntity(near);
                                net.minecraft.world.level.block.entity.BlockEntity farBE =
                                    f.level.getBlockEntity(farPos);
                                require(nearBE == f.source && !nearBE.isRemoved(),
                                    "near BE must remain the original tracked instance");
                                require(farBE instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
                                    && !farBE.isRemoved(),
                                    "far BE must be a live RandomizableContainerBlockEntity");

                                // Reset contents on the actual far BE before snapshot.
                                ((Container) farBE).setItem(0,
                                    MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
                                ((Container) farBE).setChanged();

                                // Metadata-only fallback check at the resolver level.
                                var terminal = ExtenderTargetResolver.sensorTarget(
                                    f.level, near, Direction.SOUTH);
                                require(terminal != null, "terminal target null for actual near BE");
                                require(terminal.pos().equals(near), "terminal pos must be actual near");
                                require(terminal.blockEntity() == nearBE,
                                    "terminal BE must be actual current near BE");
                                require(terminal.state().equals(actualNear),
                                    "terminal state must equal actual near state");
                                net.neoforged.neoforge.items.IItemHandler h =
                                    ExtenderTargetResolver.items(terminal);
                                require(h instanceof net.neoforged.neoforge.items.wrapper.InvWrapper,
                                    "expected InvWrapper fallback");
                                net.neoforged.neoforge.items.wrapper.InvWrapper wrapper =
                                    (net.neoforged.neoforge.items.wrapper.InvWrapper) h;
                                require(!(wrapper.getInv() instanceof CompoundContainer),
                                    "wrapper must not be a CompoundContainer");
                                Container nearContainer = (Container) nearBE;
                                require(wrapper.getInv() == nearContainer,
                                    "wrapper must wrap the near half container");
                                require(wrapper.getSlots() == 27,
                                    "malformed endpoint exposes near-only 27 slots");

                                // NBT snapshots of actual current BEs.
                                CompoundTag nearSnap =
                                    nearBE.saveWithoutMetadata(f.level.registryAccess()).copy();
                                CompoundTag farSnap =
                                    farBE.saveWithoutMetadata(f.level.registryAccess()).copy();
                                net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity nearR =
                                    (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) nearBE;
                                net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity farR =
                                    (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) farBE;
                                require(nearR.getLootTable() == null && nearR.getLootTableSeed() == 0L,
                                    "near loot keys must be null/0 before");
                                require(farR.getLootTable() == null && farR.getLootTableSeed() == 0L,
                                    "far loot keys must be null/0 before");

                                // Real runtime tick must not read near half.
                                controlledTick(f.sensor);
                                expect(f.sensor, 0L, 0L);

                                SensorReading w = mediumWeight(f, Direction.NORTH);
                                require(w.equals(new SensorReading(copperWeight(1), 65535L)),
                                    "weight must be near Cu1 only, got " + w);

                                // NBT and loot keys unchanged after the read.
                                CompoundTag nearAfter =
                                    nearBE.saveWithoutMetadata(f.level.registryAccess()).copy();
                                CompoundTag farAfter =
                                    farBE.saveWithoutMetadata(f.level.registryAccess()).copy();
                                require(nearAfter.equals(nearSnap), "near NBT must be unchanged");
                                require(farAfter.equals(farSnap), "far NBT must be unchanged");
                                require(nearR.getLootTable() == null && nearR.getLootTableSeed() == 0L,
                                    "near loot keys must stay null/0 after");
                                require(farR.getLootTable() == null && farR.getLootTableSeed() == 0L,
                                    "far loot keys must stay null/0 after");
                                require(actualNear.equals(f.level.getBlockState(near))
                                    && actualFar.equals(f.level.getBlockState(farPos)),
                                    "fixed states must persist through read");
                            }

                            // Independent actual SINGLE control.
                            f.level.setBlock(farPos, Blocks.AIR.defaultBlockState(), 2, 0);
                            BlockState nearSingle = nearState.setValue(ChestBlock.TYPE, ChestType.SINGLE);
                            f.level.setBlock(near, nearSingle, 2, 0);

                            require(f.level.getBlockState(farPos).isAir(), "far must be air");
                            require(f.level.getBlockEntity(farPos) == null, "far BE must be null");
                            BlockState nearNow = f.level.getBlockState(near);
                            require(nearNow.getValue(ChestBlock.TYPE) == ChestType.SINGLE,
                                "near must be SINGLE in control");

                            net.minecraft.world.level.block.entity.BlockEntity nearCtrl =
                                f.level.getBlockEntity(near);
                            require(nearCtrl == f.source && !nearCtrl.isRemoved(),
                                "near tracked BE must survive control");
                            net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity nearCtrlR =
                                (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) nearCtrl;
                            require(nearCtrlR.getLootTable() == null && nearCtrlR.getLootTableSeed() == 0L,
                                "near loot keys must stay null in control");

                            CompoundTag nearCtrlSnap =
                                nearCtrl.saveWithoutMetadata(f.level.registryAccess()).copy();
                            controlledTick(f.sensor);
                            long singleMax = sensorId == 31004 ? 27L * nativeMax : 27L;
                            expect(f.sensor, 1L, singleMax);

                            SensorReading wCtrl = mediumWeight(f, Direction.NORTH);
                            require(wCtrl.equals(new SensorReading(copperWeight(1), 65535L)),
                                "control weight must be near Cu1 only, got " + wCtrl);
                            require(nearCtrl.saveWithoutMetadata(f.level.registryAccess()).equals(nearCtrlSnap),
                                "near NBT must be unchanged in control");

                            // Restore real pair.
                            f.level.setBlock(farPos, validFarState, 2, 0);
                            f.level.setBlock(near, nearState, 2, 0);
                            require(f.level.getBlockState(farPos).equals(validFarState),
                                "restored far state mismatch");
                            require(f.level.getBlockState(near).equals(nearState),
                                "restored near state mismatch");
                            require(f.level.getBlockState(near).getValue(ChestBlock.TYPE) == nearType,
                                "restored near type mismatch");

                            net.minecraft.world.level.block.entity.BlockEntity farNew =
                                f.level.getBlockEntity(farPos);
                            require(farNew instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity
                                && !farNew.isRemoved(), "restored far BE must be live");
                            ((Container) farNew).setItem(0,
                                MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
                            ((Container) farNew).setChanged();

                            // Near half still holds its original authored Cu1.
                            net.minecraft.world.level.block.entity.BlockEntity nearRestoredBE =
                                f.level.getBlockEntity(near);
                            Container nearRestoredContainer = (Container) nearRestoredBE;
                            require(nearRestoredContainer.getItem(0) != null
                                && nearRestoredContainer.getItem(0).getCount() == 1,
                                "near Cu1 must remain after restore");

                            BlockState nearRestoreState = f.level.getBlockState(near);
                            var termRestore = ExtenderTargetResolver.sensorTarget(
                                f.level, near, Direction.SOUTH);
                            require(termRestore != null, "restored terminal null");
                            require(termRestore.pos().equals(near), "restored terminal pos must be near");
                            require(termRestore.blockEntity() == nearRestoredBE,
                                "restored terminal BE must be actual current near BE");
                            require(termRestore.state().equals(nearRestoreState),
                                "restored terminal state must equal actual near state");
                            net.neoforged.neoforge.items.IItemHandler hRestore =
                                ExtenderTargetResolver.items(termRestore);
                            require(hRestore instanceof net.neoforged.neoforge.items.wrapper.InvWrapper,
                                "restored wrapper type mismatch");
                            net.neoforged.neoforge.items.wrapper.InvWrapper wrapperRestore =
                                (net.neoforged.neoforge.items.wrapper.InvWrapper) hRestore;
                            require(wrapperRestore.getInv() instanceof CompoundContainer,
                                "restored wrapper must be CompoundContainer");
                            CompoundContainer compound = (CompoundContainer) wrapperRestore.getInv();
                            require(compound.contains(nearRestoredContainer),
                                "compound missing actual near container");
                            require(compound.contains((Container) farNew), "compound missing far");
                            require(wrapperRestore.getSlots() == 54, "restored slots must be 54");

                            net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity farNewR =
                                (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) farNew;
                            require(nearCtrlR.getLootTable() == null && nearCtrlR.getLootTableSeed() == 0L,
                                "near loot keys must stay null after restore");
                            require(farNewR.getLootTable() == null && farNewR.getLootTableSeed() == 0L,
                                "far loot keys must stay null after restore");

                            CompoundTag nearRestoreSnap =
                                f.level.getBlockEntity(near).saveWithoutMetadata(f.level.registryAccess()).copy();
                            CompoundTag farRestoreSnap =
                                farNew.saveWithoutMetadata(f.level.registryAccess()).copy();

                            controlledTick(f.sensor);
                            expect(f.sensor, expectedFullValue, fullMax);

                            SensorReading wRestore = mediumWeight(f, Direction.NORTH);
                            require(wRestore.equals(new SensorReading(copperWeight(1), 65535L)),
                                "restored weight must be near Cu1 only, got " + wRestore);
                            require(f.level.getBlockEntity(near)
                                .saveWithoutMetadata(f.level.registryAccess()).equals(nearRestoreSnap),
                                "near NBT must be unchanged after restore read");
                            require(f.level.getBlockEntity(farPos)
                                .saveWithoutMetadata(f.level.registryAccess()).equals(farRestoreSnap),
                                "far NBT must be unchanged after restore read");
                        } finally {
                            if (f != null) {
                                f.close();
                            }
                        }
                    }
                }
            }
        }
        helper.succeed();
    }
}
