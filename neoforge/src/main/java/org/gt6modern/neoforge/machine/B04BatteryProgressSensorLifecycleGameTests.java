// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * B04 battery-box progress-sensor lifecycle coverage.
 *
 * <p>Two deliberately separated fixture families:</p>
 *
 * <ul>
 *   <li><b>Controlled FULL-status availability</b> (non-FULL cases). The owner chunk
 *       (and a live relay chunk where present) are held FULL by radius-0 region tickets
 *       that never tick and never force. Only the selected target chunk's own ticket is
 *       removed, so the sensor host stays live while the target window is genuinely
 *       not-FULL. The sensor is registered exactly once with {@link SensorPostTickEvents}
 *       after absence is proven; every subsequent commit is a natural server Post. No
 *       synthetic Post is invoked, and no world query is allowed to force-load the
 *       missing chunk before the explicit recovery step.</li>
 *   <li><b>Physical save/unload/reconstruction</b>: all participants live in one
 *       isolated, chunk-forced, ticking chunk. A real {@code save(true)} plus release
 *       of the forced ticket drives a real unload; the reload acquires fresh
 *       {@link LevelChunk} and block-entity identities from the world. This is a
 *       same-JVM physical reconstruction, not a server restart.</li>
 * </ul>
 *
 * <p>The battery source is a tier-0 EU host (10080) or tier-0 LU host (10130); the
 * actual buffer maximum is {@code 8 * 320 * 4 = 10240}. Seed energy is 5000 so the
 * per-second scan runs at band 3, leaving installed cells untouched; the seed is
 * explicit setup through the box's own payload, not natural physics evidence.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BatteryProgressSensorLifecycleGameTests {
    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_battery_progress_lifecycle";
    private static final int TIMEOUT = 900;

    private static final int SENSOR_ID = 31018;
    private static final int RELAY_EXTENDER_ID = 30255;
    private static final int RELAY_BRIDGE_ID = 30755;

    /** Tier-0 EU battery box host (8*320*4 buffer, band 3 at 5000). */
    private static final int EU_HOST_ID = 10080;
    /** Tier-0 LU crystal charger host. */
    private static final int LU_HOST_ID = 10130;
    /** Portable EU battery item. */
    private static final int EU_ITEM_ID = 14010;
    /** Portable LU battery item. */
    private static final int LU_ITEM_ID = 14500;

    /** Tier-0 host buffer: 8 * 320 * 4. */
    private static final long TIER0_BUFFER = 10240L;
    private static final long SEED_ENERGY = 5000L;
    private static final long SEED_TOTAL_EMITTED = 77L;

    private static final long EU_ITEM_CAPACITY = 32_000L;
    private static final long LU_ITEM_CAPACITY = 3_200_000L;

    private B04BatteryProgressSensorLifecycleGameTests() {
    }

    // ------------------------------------------------------------------
    // Fixture
    // ------------------------------------------------------------------

    /**
     * Sensor + optional relay + battery source. Radius-0 region tickets or forced
     * ticking chunks are tracked and released exactly once; placed blocks are cleared
     * before tickets are released. When {@code relayId == 0} there is no relay and the
     * sensor delegates straight to its east neighbour.
     */
    static final class Fixture {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos sensorPos;
        final BlockPos relayPos;
        final BlockPos sourcePos;
        final ChunkPos ownerChunk;
        final ChunkPos relayChunk;
        final ChunkPos sourceChunk;
        final int relayId;
        final boolean ticking;
        final TicketType<ChunkPos> ticket;
        final Set<ChunkPos> ownedChunks = new HashSet<>();
        final Set<ChunkPos> ownedForcings = new HashSet<>();
        MachineBlockEntity sensor;
        MachineBlockEntity relay;
        BatteryBoxBlockEntity source;
        LevelChunk initialChunk;
        boolean placed;
        boolean closed;

        Fixture(GameTestHelper helper, BlockPos sensorPos, BlockPos relayPos, BlockPos sourcePos,
                int relayId, boolean ticking) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.sensorPos = sensorPos;
            this.relayPos = relayPos;
            this.sourcePos = sourcePos;
            this.relayId = relayId;
            this.ticking = ticking;
            this.ownerChunk = new ChunkPos(this.sensorPos);
            this.relayChunk = relayPos == null ? this.ownerChunk : new ChunkPos(this.relayPos);
            this.sourceChunk = new ChunkPos(this.sourcePos);
            this.ticket = TicketType.create(
                    "b04_battery_" + this.relayId + "_" + this.ticking,
                    Comparator.comparingLong(ChunkPos::toLong));
        }

        boolean hasRelay() {
            return relayId != 0;
        }

        void add(ChunkPos chunk) {
            if (!ownedChunks.add(chunk)) {
                return;
            }
            if (ticking) {
                level.setChunkForced(chunk.x, chunk.z, true);
                ownedForcings.add(chunk);
            } else {
                level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk);
            }
            level.getChunk(chunk.x, chunk.z);
        }

        void drop(ChunkPos chunk) {
            if (!ownedChunks.remove(chunk)) {
                return;
            }
            if (ticking) {
                if (ownedForcings.remove(chunk)) {
                    level.setChunkForced(chunk.x, chunk.z, false);
                }
            } else {
                level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk);
            }
        }

        void setup() {
            B04ForwardedProgressSensorLifecycleGameTests.registerCleanup(helper, this::close);

            try {
                Set<ChunkPos> needed = new HashSet<>();
                needed.add(ownerChunk);
                needed.add(sourceChunk);
                if (hasRelay()) {
                    needed.add(relayChunk);
                }
                for (ChunkPos chunk : needed) {
                    require(!level.getForcedChunks().contains(chunk.toLong()),
                            "chunk already forced " + chunk);
                }

                for (ChunkPos chunk : needed) {
                    add(chunk);
                }

                initialChunk = level.getChunk(ownerChunk.x, ownerChunk.z);
                require(level.getBlockState(sensorPos).isAir(), "sensor pos not air");
                require(level.getBlockState(sourcePos).isAir(), "source pos not air");
                if (hasRelay()) {
                    require(level.getBlockState(relayPos).isAir(), "relay pos not air");
                }
                placed = true;

                sensor = placeSensor(level, sensorPos);
                if (hasRelay()) {
                    relay = placeMachine(level, relayPos, relayId);
                }
                source = placeBattery(level, sourcePos, EU_HOST_ID);
                seedBattery(source, EU_HOST_ID);

                if (hasRelay()) {
                    relay.extender().setFront(Direction.EAST);
                    relay.extender().setSecond(Direction.DOWN);
                }

                configureSensor(sensor);
            } catch (RuntimeException | Error t) {
                close();
                throw t;
            }
        }

        void close() {
            if (closed) {
                return;
            }
            closed = true;

            try {
                if (sensor != null) {
                    sensor.observeChangedForTest(null);
                }
                if (placed) {
                    level.getChunk(ownerChunk.x, ownerChunk.z);
                    if (hasRelay()) {
                        level.getChunk(relayChunk.x, relayChunk.z);
                    }
                    level.getChunk(sourceChunk.x, sourceChunk.z);
                    level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                    if (hasRelay()) {
                        level.setBlock(relayPos, Blocks.AIR.defaultBlockState(), 3);
                    }
                    level.setBlock(sensorPos, Blocks.AIR.defaultBlockState(), 3);
                }
            } finally {
                for (ChunkPos chunk : Set.copyOf(ownedChunks)) {
                    drop(chunk);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Placement / seed helpers (exact proven API)
    // ------------------------------------------------------------------

    static MachineBlockEntity placeSensor(ServerLevel level, BlockPos pos) {
        return placeMachine(level, pos, SENSOR_ID);
    }

    static MachineBlockEntity placeMachine(ServerLevel level, BlockPos pos, int legacyId) {
        BlockState state = blockFor(legacyId)
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING,
                        Direction.SOUTH);
        level.setBlock(pos, state, 3);
        BlockEntity be = level.getBlockEntity(pos);
        require(be instanceof MachineBlockEntity, "placed machine not MachineBlockEntity at " + pos);
        return (MachineBlockEntity) be;
    }

    static BatteryBoxBlockEntity placeBattery(ServerLevel level, BlockPos pos, int legacyId) {
        BlockState state = blockFor(legacyId)
                .setValue(BlockStateProperties.FACING, Direction.SOUTH);
        level.setBlock(pos, state, 3);
        BlockEntity be = level.getBlockEntity(pos);
        require(be instanceof BatteryBoxBlockEntity, "placed battery not BatteryBoxBlockEntity at " + pos);
        return (BatteryBoxBlockEntity) be;
    }

    static BlockState blockFor(int legacyId) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException("missing legacy id " + legacyId));
        var holder = Gt6Blocks.machineBlocks().get(
                ResourceLocation.parse(entry.id().toString()));
        require(holder != null, "missing block " + entry.id());
        return holder.get().defaultBlockState();
    }

    /**
     * Explicitly seeds the box's own versioned payload and inventory. All four slots
     * carry portable cells of the host family with distinct stored values and custom
     * names. This is fixture setup, never natural physics evidence.
     */
    static void seedBattery(BatteryBoxBlockEntity box, int hostId) {
        boolean lu = hostId == LU_HOST_ID;
        int itemId = lu ? LU_ITEM_ID : EU_ITEM_ID;
        long capacity = lu ? LU_ITEM_CAPACITY : EU_ITEM_CAPACITY;
        String family = lu ? "LU-" : "EU-";

        require(box.itemHandler(null).insertItem(0,
                batteryItem(itemId, capacity, 200, family + itemId), false).isEmpty(),
                "slot 0 insert remainder must be empty");
        require(box.itemHandler(null).insertItem(1,
                batteryItem(itemId, capacity, 1500, family + itemId + "-late"), false).isEmpty(),
                "slot 1 insert remainder must be empty");
        require(box.itemHandler(null).insertItem(2,
                batteryItem(itemId, capacity, 500, family + itemId + "-mid"), false).isEmpty(),
                "slot 2 insert remainder must be empty");
        require(box.itemHandler(null).insertItem(3,
                batteryItem(itemId, capacity, 250, family + itemId + "-early"), false).isEmpty(),
                "slot 3 insert remainder must be empty");

        CompoundTag root = box.saveWithoutMetadata(box.getLevel().registryAccess());
        CompoundTag data = root.getCompound("gt6modern_battery_box");
        data.putLong("energy", SEED_ENERGY);
        data.putInt("mode", 2);
        data.putBoolean("stopped", true);
        data.putLong("total_emitted", SEED_TOTAL_EMITTED);
        root.put("gt6modern_battery_box", data);
        box.loadWithComponents(root, box.getLevel().registryAccess());
        box.setChanged();
    }

    /** Builds a portable battery item with a real battery component, custom name and stored charge. */
    static ItemStack batteryItem(int legacyId, long capacity, long stored, String name) {
        ItemStack stack = new ItemStack(blockFor(legacyId).getBlock());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(),
                new BatteryItemEnergy(stored, capacity));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    // ------------------------------------------------------------------
    // Sensor configuration and observation
    // ------------------------------------------------------------------

    static void configureSensor(MachineBlockEntity sensor) {
        while (sensor.sensorState().mode() != SensorMode.GREATER) {
            sensor.sensorState().cycleMode();
        }
        sensor.sensorState().setSetPoint(17);
        sensor.sensorState().setAveragingLength(3);
        if (!sensor.sensorState().hexadecimal()) {
            sensor.sensorState().toggleHexadecimal();
        }
        sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
        sensor.sensorPanelChanged(false);
    }

    static void setSensorModeFull(MachineBlockEntity sensor) {
        while (sensor.sensorState().mode() != SensorMode.FULL) {
            sensor.sensorState().cycleMode();
        }
        sensor.sensorPanelChanged(false);
    }

    static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(
                sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    static SensorReading measure(Fixture f) {
        return presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, f.level, f.sensorPos, Direction.EAST));
    }

    static void expectSensor(MachineBlockEntity sensor, long value, long max) {
        SensorReading r = sensor.sensorReading().orElseThrow(
                () -> new GameTestAssertException("awaiting sensor"));
        require(r.value() == value, "sensor value " + r.value() + " != " + value);
        require(r.max() == max, "sensor max " + r.max() + " != " + max);
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static void assertNoUnknownTicket(ServerLevel level, ChunkPos pos) {
        B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket(level, pos);
    }

    // ------------------------------------------------------------------
    // Persisted source observations (own versioned compound only)
    // ------------------------------------------------------------------

    private static CompoundTag payload(BatteryBoxBlockEntity box) {
        return box.saveWithoutMetadata(box.getLevel().registryAccess())
                .getCompound("gt6modern_battery_box");
    }

    static long persistedEnergy(BatteryBoxBlockEntity box) {
        return payload(box).getLong("energy");
    }

    static int persistedMode(BatteryBoxBlockEntity box) {
        return payload(box).getInt("mode");
    }

    static boolean persistedStopped(BatteryBoxBlockEntity box) {
        return payload(box).getBoolean("stopped");
    }

    static long persistedTotalEmitted(BatteryBoxBlockEntity box) {
        return payload(box).getLong("total_emitted");
    }

    private static void verifySeed(BatteryBoxBlockEntity box, int hostId) {
        require(persistedEnergy(box) == SEED_ENERGY, "seed energy must be " + SEED_ENERGY);
        require(persistedMode(box) == 2, "seed mode must be 2");
        require(persistedStopped(box), "seed stopped must be true");
        require(persistedTotalEmitted(box) == SEED_TOTAL_EMITTED, "seed total must be " + SEED_TOTAL_EMITTED);

        boolean lu = hostId == LU_HOST_ID;
        int itemId = lu ? LU_ITEM_ID : EU_ITEM_ID;
        long capacity = lu ? LU_ITEM_CAPACITY : EU_ITEM_CAPACITY;
        String family = lu ? "LU-" : "EU-";
        long[] stored = {200L, 1500L, 500L, 250L};
        String[] suffixes = {"", "-late", "-mid", "-early"};

        ItemStack[] expected = new ItemStack[4];
        expected[0] = batteryItem(itemId, capacity, stored[0], family + itemId + suffixes[0]);
        expected[1] = batteryItem(itemId, capacity, stored[1], family + itemId + suffixes[1]);
        expected[2] = batteryItem(itemId, capacity, stored[2], family + itemId + suffixes[2]);
        expected[3] = batteryItem(itemId, capacity, stored[3], family + itemId + suffixes[3]);

        for (int i = 0; i < 4; i++) {
            ItemStack actual = box.itemHandler(null).getStackInSlot(i);
            require(ItemStack.isSameItemSameComponents(actual, expected[i]),
                    "seed slot " + i + " item mismatch");
            require(actual.getCount() == 1, "seed slot " + i + " count must be 1");
        }
    }

    // ------------------------------------------------------------------
    // Controlled FULL-status availability (radius-0 region tickets)
    // ------------------------------------------------------------------

    private static void runNonFull(GameTestHelper helper, BlockPos sensorPos, BlockPos relayPos,
                                   BlockPos sourcePos, int relayId, int hostId, ChunkPos missingChunk,
                                   boolean relayMissing) {
        ServerLevel level = helper.getLevel();
        Fixture f = new Fixture(helper, sensorPos, relayPos, sourcePos, relayId, false);
        f.setup();

        if (hostId != EU_HOST_ID) {
            level.setBlock(f.sourcePos, Blocks.AIR.defaultBlockState(), 3);
            f.source = placeBattery(level, f.sourcePos, hostId);
            seedBattery(f.source, hostId);
        }

        if (relayMissing) {
            require(!f.ownerChunk.equals(f.relayChunk), "relay-missing relay chunk must differ from owner");
            require(f.relayChunk.equals(f.sourceChunk), "relay-missing source chunk must equal relay chunk");
            require(missingChunk.equals(f.relayChunk), "missing chunk must be relay chunk");
        } else if (f.hasRelay()) {
            require(f.relayChunk.equals(f.ownerChunk), "relay must share the owner chunk");
            require(!f.ownerChunk.equals(f.sourceChunk), "source chunk must differ from owner");
            require(missingChunk.equals(f.sourceChunk), "missing chunk must be source chunk");
        } else {
            require(!f.ownerChunk.equals(f.sourceChunk), "source chunk must differ from owner");
            require(missingChunk.equals(f.sourceChunk), "missing chunk must be source chunk");
        }

        verifySeed(f.source, hostId);

        if (f.hasRelay() && !relayMissing) {
            f.relay.extender().setFront(Direction.NORTH);
            f.relay.extender().setSecond(Direction.DOWN);
        }

        // Install an inverted SHUTTER cover on the source NORTH face; progress sensing must ignore it.
        var invertedShutter = Gt6Attachments.SHUTTER.defaultAttachment()
                .withState(AttachmentFields.of("mode", "inverted"));
        f.source.attachments().install(
                AttachmentSide.NORTH, invertedShutter);

        // FULL mode is the acceptance-required panel mode for the non-FULL cases.
        setSensorModeFull(f.sensor);
        require(f.sensor.sensorState().mode() == SensorMode.FULL, "sensor must be FULL");

        CompoundTag sourceNbt = f.source.saveWithFullMetadata(level.registryAccess());
        CompoundTag relayNbt = f.hasRelay() ? f.relay.extender().save() : null;
        BlockPos sourcePosFinal = f.sourcePos;
        BatteryBoxBlockEntity retainedSource = f.source;
        BlockPos relayPosFinal = f.relayPos;

        require(presentProgressReading(SensorProgressMeasurements.measureSource(
                        SensorMeasurementKind.PROGRESSMETER, retainedSource))
                        .equals(new SensorReading(SEED_ENERGY, TIER0_BUFFER)),
                "source leaf must be seed/buffer before drop");

        require(measure(f).equals(new SensorReading(SEED_ENERGY, TIER0_BUFFER)),
                "initial world measure must be seed/buffer before drop");

        int[] dirty = {0};
        long[] windowStartTick = {-1};
        int[] windowStartDirty = {-1};
        long[] lastTick = {-1};
        int[] lastDirty = {0};
        int[] lastIndex = {0};

        helper.startSequence()
                .thenExecute(() -> f.drop(missingChunk))
                .thenWaitUntil(() -> {
                    require(level.getChunkSource().getChunkNow(missingChunk.x, missingChunk.z) == null,
                            "missing chunk still loaded");
                    require(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) != null,
                            "owner chunk must stay loaded");
                    if (relayMissing) {
                        require(level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z) == null,
                                "relay-missing source chunk must stay not-FULL");
                    }
                    require(!f.sensor.isRemoved(), "retained sensor must not be removed");
                    if (f.hasRelay() && !relayMissing) {
                        require(!f.relay.isRemoved(), "retained relay must not be removed");
                    }
                    require(!retainedSource.isRemoved(), "retained source must not be removed");
                })
                .thenExecute(() -> {
                    f.sensor.observeChangedForTest(() -> dirty[0]++);
                    SensorPostTickEvents.register(f.sensor);
                })
                .thenWaitUntil(() -> {
                    assertNonFullState(f, missingChunk, relayMissing, sourceNbt, relayNbt);
                    expectSensor(f.sensor, 0, 0);
                })
                .thenExecute(() -> {
                    windowStartTick[0] = level.getServer().getTickCount();
                    windowStartDirty[0] = dirty[0];
                })
                .thenExecuteFor(45, () -> {
                    assertNonFullState(f, missingChunk, relayMissing, sourceNbt, relayNbt);
                    expectSensor(f.sensor, 0, 0);

                    long now = level.getServer().getTickCount();
                    if (lastTick[0] != -1) {
                        long delta = now - lastTick[0];
                        require(delta > 0, "tick delta must be positive");
                        require(dirty[0] - lastDirty[0] == delta, "dirty delta mismatch");
                        int expected = Math.floorMod(lastIndex[0] + (int) delta, 3);
                        require(f.sensor.sensorState().averagingIndex() == expected,
                                "sample index mismatch");
                    }
                    lastTick[0] = now;
                    lastDirty[0] = dirty[0];
                    lastIndex[0] = f.sensor.sensorState().averagingIndex();
                })
                .thenExecute(() -> {
                    long elapsed = level.getServer().getTickCount() - windowStartTick[0];
                    require(elapsed >= 45, "at least 45 natural ticks must elapse");
                    require(dirty[0] - windowStartDirty[0] >= 45,
                            "at least 45 natural commits must be observed");
                })
                .thenExecute(() -> {
                    f.add(missingChunk);
                    level.getChunk(missingChunk.x, missingChunk.z);
                    LevelChunk reloaded =
                            level.getChunkSource().getChunkNow(missingChunk.x, missingChunk.z);
                    require(reloaded != null, "missing chunk must reload");
                    if (relayMissing) {
                        require(reloaded.getBlockEntities().get(relayPosFinal) == f.relay,
                                "relay identity must be retained");
                        require(reloaded.getBlockEntities().get(sourcePosFinal) == f.source,
                                "source identity must be retained");
                    } else {
                        require(reloaded.getBlockEntities().get(sourcePosFinal) == retainedSource,
                                "source identity must be retained");
                    }
                })
                .thenWaitUntil(() -> {
                    expectSensor(f.sensor, SEED_ENERGY, TIER0_BUFFER);
                    require(f.sensor.sensorState().redstone() == 0,
                            "redstone must settle to 0 after recovery");
                    require(f.sensor.sensorState().mode() == SensorMode.FULL,
                            "mode must stay FULL");
                    require(f.sensor.sensorState().setPoint() == 17, "set point must persist");
                    require(f.sensor.sensorState().averagingLength() == 3,
                            "averaging length must persist");
                    require(f.sensor.sensorState().hexadecimal(), "hexadecimal must persist");
                    require(f.sensor.sensorFrontFacing() == Direction.SOUTH,
                            "front facing must persist");
                    require(f.sensor.sensorInputFacing() == Direction.EAST,
                            "input facing must persist");
                })
                .thenExecute(() -> {
                    require(retainedSource.saveWithFullMetadata(level.registryAccess()).equals(sourceNbt),
                            "source NBT must stay unchanged");
                    if (f.hasRelay()) {
                        require(f.relay.extender().save().equals(relayNbt),
                                "relay extender must stay unchanged");
                    }
                    require(presentProgressReading(SensorProgressMeasurements.measureSource(
                                    SensorMeasurementKind.PROGRESSMETER, retainedSource))
                                    .equals(new SensorReading(SEED_ENERGY, TIER0_BUFFER)),
                            "retained source leaf must stay seed/buffer");
                })
                .thenSucceed();
    }

    private static void assertNonFullState(Fixture f, ChunkPos missingChunk, boolean relayMissing,
                                           CompoundTag sourceNbt, CompoundTag relayNbt) {
        ServerLevel level = f.level;
        require(level.getChunkSource().getChunkNow(missingChunk.x, missingChunk.z) == null,
                "missing chunk must stay not-FULL");
        assertNoUnknownTicket(level, missingChunk);
        require(f.sensor.sensorState().mode() == SensorMode.FULL, "mode must stay FULL");
        require(f.sensor.sensorState().redstone() == 15, "FULL redstone output must hold 15");
        require(measure(f).equals(SensorReading.ZERO), "world measure must stay zero");
        require(!f.sensor.isRemoved(), "sensor must stay retained");

        LevelChunk owner = level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
        require(owner != null, "owner chunk must stay loaded");
        require(owner.getBlockEntities().get(f.sensorPos) == f.sensor,
                "sensor block entity identity must be retained");
        if (f.hasRelay() && !relayMissing) {
            require(owner.getBlockEntities().get(f.relayPos) == f.relay,
                    "relay block entity identity must be retained");
        }
        if (relayMissing) {
            LevelChunk sourceChunk = level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z);
            require(sourceChunk == null, "relay-missing source chunk must stay not-FULL");
            require(!f.relay.isRemoved(), "relay must not be removed");
            require(ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST) == null,
                    "relay-missing relay target must be null");
        }

        require(!f.source.isRemoved(), "source must stay retained");
        require(presentProgressReading(SensorProgressMeasurements.measureSource(
                        SensorMeasurementKind.PROGRESSMETER, f.source))
                        .equals(new SensorReading(SEED_ENERGY, TIER0_BUFFER)),
                "held source leaf must stay seed/buffer");
        require(f.source.saveWithFullMetadata(level.registryAccess()).equals(sourceNbt),
                "held source NBT must stay unchanged");
        if (f.hasRelay()) {
            require(f.relay.extender().save().equals(relayNbt),
                    "held relay extender must stay unchanged");
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void batteryDirectSourceNonFull(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(884015, 200, 884008);
        BlockPos sourcePos = sensorPos.east();
        runNonFull(helper, sensorPos, null, sourcePos, 0, EU_HOST_ID,
                new ChunkPos(sourcePos), false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void batteryUniversalExtenderSourceNonFull(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(888008, 200, 888016);
        BlockPos relayPos = sensorPos.east();
        BlockPos sourcePos = relayPos.north();
        runNonFull(helper, sensorPos, relayPos, sourcePos, RELAY_EXTENDER_ID, EU_HOST_ID,
                new ChunkPos(sourcePos), false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void batteryUniversalBridgeRelayNonFull(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(888335, 200, 888336);
        BlockPos relayPos = sensorPos.east();
        BlockPos sourcePos = relayPos.east();
        runNonFull(helper, sensorPos, relayPos, sourcePos, RELAY_BRIDGE_ID, LU_HOST_ID,
                new ChunkPos(relayPos), true);
    }

    // ------------------------------------------------------------------
    // Physical save / unload / reconstruction (forced ticking chunk)
    // ------------------------------------------------------------------

    private static void runPhysical(GameTestHelper helper, BlockPos sensorPos, BlockPos relayPos,
                                    BlockPos sourcePos, int relayId, int hostId) {
        ServerLevel level = helper.getLevel();
        Fixture f = new Fixture(helper, sensorPos, relayPos, sourcePos, relayId, true);
        f.setup();

        if (hostId != EU_HOST_ID) {
            level.setBlock(f.sourcePos, Blocks.AIR.defaultBlockState(), 3);
            f.source = placeBattery(level, f.sourcePos, hostId);
            seedBattery(f.source, hostId);
        }

        require(f.ownerChunk.equals(f.sourceChunk), "source must share the forced chunk");
        if (f.hasRelay()) {
            require(f.ownerChunk.equals(f.relayChunk), "relay must share the forced chunk");
        }

        verifySeed(f.source, hostId);

        var invertedShutter = Gt6Attachments.SHUTTER.defaultAttachment()
                .withState(AttachmentFields.of("mode", "inverted"));
        f.source.attachments().install(
                AttachmentSide.NORTH, invertedShutter);

        CompoundTag sourceNbt = f.source.saveWithFullMetadata(level.registryAccess());
        CompoundTag relayNbt = f.hasRelay() ? f.relay.extender().save() : null;

        MachineBlockEntity oldSensor = f.sensor;
        MachineBlockEntity oldRelay = f.relay;
        BatteryBoxBlockEntity oldSource = f.source;
        LevelChunk oldChunk = f.initialChunk;

        int[] oldDirty = {0};
        oldSensor.observeChangedForTest(() -> oldDirty[0]++);
        int[] liveDirty = {0};

        FrozenSensor[] frozenSensor = {null};
        FrozenSource[] frozenSource = {null};
        long[] lastTick = {-1};
        int[] lastDirty = {0};
        int[] lastIndex = {0};

        B04ForwardedProgressSensorLifecycleGameTests.registerCleanup(
                helper, () -> oldSensor.observeChangedForTest(null));

        helper.startSequence()
                .thenWaitUntil(() -> {
                    expectSensor(f.sensor, SEED_ENERGY, TIER0_BUFFER);
                    require(f.sensor.sensorState().redstone() == 15,
                            "seeded above set point must assert redstone");
                })
                .thenExecute(() -> {
                    level.getChunkSource().save(true);
                    f.drop(f.ownerChunk);
                })
                .thenWaitUntil(() -> {
                    require(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
                            "owner chunk still loaded");
                    require(oldSensor.isRemoved() && oldSource.isRemoved(),
                            "old sensor and source must be removed");
                    if (f.hasRelay()) {
                        require(oldRelay.isRemoved(), "old relay must be removed");
                    }
                })
                .thenExecute(() -> {
                    frozenSensor[0] = FrozenSensor.capture(oldSensor, oldDirty);
                    frozenSource[0] = FrozenSource.capture(oldSource, level);
                    require(presentProgressReading(SensorProgressMeasurements.measureSource(
                                    SensorMeasurementKind.PROGRESSMETER, oldSource))
                                    .equals(SensorReading.ZERO),
                            "removed source leaf must be ZERO");
                    if (f.hasRelay()) {
                        require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                                "removed relay target must be null");
                    }
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    frozenSensor[0].check();
                    frozenSource[0].check(level, SEED_ENERGY);
                    if (f.hasRelay()) {
                        require(oldRelay.extender().save().equals(relayNbt),
                                "old relay extender must stay frozen");
                        require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                                "old relay target must stay null");
                    }
                    require(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
                            "owner chunk reloaded early");
                })
                .thenExecute(() -> {
                    f.add(f.ownerChunk);
                    LevelChunk reloaded =
                            level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
                    require(reloaded != null && reloaded != oldChunk, "chunk must be a fresh instance");

                    BlockEntity sensorBe = reloaded.getBlockEntities().get(f.sensorPos);
                    BlockEntity sourceBe = reloaded.getBlockEntities().get(f.sourcePos);
                    require(sensorBe instanceof MachineBlockEntity, "rebuilt sensor type");
                    require(sourceBe instanceof BatteryBoxBlockEntity, "rebuilt source type");

                    f.sensor = (MachineBlockEntity) sensorBe;
                    f.source = (BatteryBoxBlockEntity) sourceBe;
                    if (f.hasRelay()) {
                        BlockEntity relayBe = reloaded.getBlockEntities().get(f.relayPos);
                        require(relayBe instanceof MachineBlockEntity, "rebuilt relay type");
                        f.relay = (MachineBlockEntity) relayBe;
                        require(f.relay != oldRelay && !f.relay.isRemoved(),
                                "rebuilt relay must be a fresh identity");
                        require(f.relay.extender().save().equals(relayNbt),
                                "rebuilt relay extender must persist");
                    }

                    require(f.sensor != oldSensor && !f.sensor.isRemoved(),
                            "rebuilt sensor must be a fresh identity");
                    require(f.source != oldSource && !f.source.isRemoved(),
                            "rebuilt source must be a fresh identity");

                    require(panel(f.sensor).equals(frozenSensor[0].panel()), "sensor panel must persist");
                    require(f.sensor.sensorState().mode() == SensorMode.GREATER, "mode must persist GREATER");
                    require(f.sensor.sensorState().setPoint() == 17, "set point must persist");
                    require(f.sensor.sensorState().averagingLength() == 3, "averaging length must persist");
                    require(f.sensor.sensorState().hexadecimal(), "hexadecimal must persist");
                    require(f.sensor.sensorFrontFacing() == Direction.SOUTH, "front facing must persist");
                    require(f.sensor.sensorInputFacing() == Direction.EAST, "input facing must persist");
                    require(f.sensor.sensorReading().isEmpty(),
                            "fresh raw reading must be empty before sample");

                    require(persistedEnergy(f.source) == SEED_ENERGY, "rebuilt energy mismatch");
                    require(persistedMode(f.source) == 2, "rebuilt mode mismatch");
                    require(persistedStopped(f.source), "rebuilt stopped mismatch");
                    require(persistedTotalEmitted(f.source) == SEED_TOTAL_EMITTED,
                            "rebuilt total mismatch");
                    require(f.source.saveWithFullMetadata(level.registryAccess()).equals(sourceNbt),
                            "rebuilt source NBT must match snapshot");
                    require(presentProgressReading(SensorProgressMeasurements.measureSource(
                                    SensorMeasurementKind.PROGRESSMETER, f.source))
                                    .equals(new SensorReading(SEED_ENERGY, TIER0_BUFFER)),
                            "rebuilt source leaf must be seed/buffer");

                    f.sensor.observeChangedForTest(() -> liveDirty[0]++);
                    // No explicit SensorPostTickEvents.register here: the restored ticking
                    // host must self-register through its normal block tick.
                })
                .thenWaitUntil(() -> {
                    expectSensor(f.sensor, SEED_ENERGY, TIER0_BUFFER);
                    require(f.sensor.sensorState().redstone() == 15, "redstone after reload");
                })
                .thenExecuteFor(8, () -> {
                    long now = level.getServer().getTickCount();
                    if (lastTick[0] != -1) {
                        long delta = now - lastTick[0];
                        require(delta > 0, "tick delta must be positive");
                        require(liveDirty[0] - lastDirty[0] == delta, "dirty delta mismatch");
                        int expected = Math.floorMod(lastIndex[0] + (int) delta, 3);
                        require(f.sensor.sensorState().averagingIndex() == expected,
                                "averaging index mismatch");
                    }
                    lastTick[0] = now;
                    lastDirty[0] = liveDirty[0];
                    lastIndex[0] = f.sensor.sensorState().averagingIndex();

                    frozenSensor[0].check();
                    frozenSource[0].check(level, SEED_ENERGY);
                    if (f.hasRelay()) {
                        require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                                "old relay target revived");
                    }
                    require(f.source.saveWithFullMetadata(level.registryAccess()).equals(sourceNbt),
                            "live source NBT must stay unchanged");
                    require(measure(f).equals(new SensorReading(SEED_ENERGY, TIER0_BUFFER)),
                            "world measure must read seed/buffer");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void batteryDirectPhysicalReconstruction(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(900004, 200, 900004);
        BlockPos sourcePos = sensorPos.east();
        runPhysical(helper, sensorPos, null, sourcePos, 0, EU_HOST_ID);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void batteryExtenderPhysicalReconstruction(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(900164, 200, 900004);
        BlockPos relayPos = sensorPos.east();
        BlockPos sourcePos = relayPos.east();
        runPhysical(helper, sensorPos, relayPos, sourcePos, RELAY_EXTENDER_ID, EU_HOST_ID);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void batteryBridgeCrystalPhysicalReconstruction(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(900324, 200, 900004);
        BlockPos relayPos = sensorPos.east();
        BlockPos sourcePos = relayPos.east();
        runPhysical(helper, sensorPos, relayPos, sourcePos, RELAY_BRIDGE_ID, LU_HOST_ID);
    }

    // ------------------------------------------------------------------
    // Frozen snapshots
    // ------------------------------------------------------------------

    private record FrozenSensor(MachineBlockEntity sensor, CompoundTag panel,
                                Optional<SensorReading> raw, int[] counter, int count, int ringIndex) {
        static FrozenSensor capture(MachineBlockEntity sensor, int[] counter) {
            return new FrozenSensor(sensor,
                    B04BatteryProgressSensorLifecycleGameTests.panel(sensor),
                    sensor.sensorReading(), counter, counter[0],
                    sensor.sensorState().averagingIndex());
        }

        void check() {
            require(sensor.isRemoved(), "sensor must be removed");
            require(panel.equals(B04BatteryProgressSensorLifecycleGameTests.panel(sensor)),
                    "panel must be unchanged");
            require(sensor.sensorReading().equals(raw), "raw reading must be frozen");
            require(counter[0] == count, "counter must not advance");
            require(sensor.sensorState().averagingIndex() == ringIndex,
                    "averaging index must be frozen");
        }
    }

    private record FrozenSource(BatteryBoxBlockEntity source, CompoundTag nbt) {
        static FrozenSource capture(BatteryBoxBlockEntity source, ServerLevel level) {
            return new FrozenSource(source, source.saveWithFullMetadata(level.registryAccess()));
        }

        void check(ServerLevel level, long expectedEnergy) {
            require(source.isRemoved(), "source must be removed");
            require(nbt.equals(source.saveWithFullMetadata(level.registryAccess())),
                    "removed source NBT must be frozen");
            require(presentProgressReading(SensorProgressMeasurements.measureSource(
                    SensorMeasurementKind.PROGRESSMETER, source)).equals(SensorReading.ZERO),
                    "removed source leaf must be ZERO");
            CompoundTag data = nbt.getCompound("gt6modern_battery_box");
            require(data.getLong("energy") == expectedEnergy,
                    "seed energy mismatch in frozen snapshot");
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

