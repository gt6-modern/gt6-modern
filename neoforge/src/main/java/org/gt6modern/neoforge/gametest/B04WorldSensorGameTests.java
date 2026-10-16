// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 world-backed sensor coverage: Chronometer 31003, PlayerCounter 31017 and
 * TPSmeter 31016.
 *
 * <p>Every case places the actual catalog machine block (resolved by legacy id
 * into the real {@link Gt6Blocks} registry) and drives it through the real
 * production server tick ({@code MachineBlockEntity.serverTick}); no
 * {@code SensorState.tick} call is used to fabricate a sample. TPS coverage uses
 * real GameTest idle sequences ({@code thenIdle}) so the actual block-entity
 * ticker runs; no extra {@code serverTick} calls are made to manufacture the
 * 20-tick cadence.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04WorldSensorGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    private static final BlockPos CONTAINER = SENSOR.north();

    // ------------------------------------------------------------------
    // Chronometer 31003
    // ------------------------------------------------------------------

    /**
     * Dedicated batch: day time is a level-wide value, so this test saves and
     * restores it in a finally block and does not share a batch with other
     * clock-sensitive assertions. An adjacent chest is present to prove the
     * chronometer is a world source, not a container source.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "b04_chronometer")
    public void chronometerMeasuresDayTime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long saved = level.getDayTime();
        try {
            MachineBlockEntity be = placeSensor(helper, 31003, SensorMode.DISPLAY);
            helper.setBlock(CONTAINER, Blocks.CHEST);
            fillChest(helper);
            require(be.sensorMeasurementSupported(), "Chronometer must be a supported source");

            level.setDayTime(0L);
            tickSensor(helper, be);
            requireReading(be, 360L, 1440L, "dayTime 0");

            level.setDayTime(6000L);
            tickSensor(helper, be);
            requireReading(be, 720L, 1440L, "dayTime 6000");

            level.setDayTime(17999L);
            tickSensor(helper, be);
            requireReading(be, 1439L, 1440L, "dayTime 17999");

            level.setDayTime(18000L);
            tickSensor(helper, be);
            requireReading(be, 0L, 1440L, "dayTime 18000 wraps to 0");

            level.setDayTime(23999L);
            tickSensor(helper, be);
            requireReading(be, 359L, 1440L, "dayTime 23999");

            level.setDayTime(24000L);
            tickSensor(helper, be);
            requireReading(be, 360L, 1440L, "dayTime 24000 wraps to 360");
            helper.succeed();
        } finally {
            level.setDayTime(saved);
        }
    }

    // ------------------------------------------------------------------
    // PlayerCounter 31017
    // ------------------------------------------------------------------

    /**
     * The counter reads the actual server player count, not nearby or
     * current-dimension entities. The starting count is captured, not assumed
     * to be zero. A mock player is added via the GameTest helper (which calls
     * {@code PlayerList.placeNewPlayer}) and removed in a finally block.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void playerCounterTracksRealServerPlayers(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        if (server == null) throw new GameTestAssertException("GameTest requires a server");
        int before = server.getPlayerCount();
        int max = server.getMaxPlayers();

        MachineBlockEntity be = placeSensor(helper, 31017, SensorMode.DISPLAY);
        require(be.sensorMeasurementSupported(), "PlayerCounter must be a supported source");
        tickSensor(helper, be);
        requireReading(be, before, max, "baseline player count");

        net.minecraft.server.level.ServerPlayer player =
            org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        try {
            tickSensor(helper, be);
            requireReading(be, before + 1, max, "count after adding a real connected player");
            helper.succeed();
        } finally {
            server.getPlayerList().remove(player);
            player.discard();
        }
    }

    // ------------------------------------------------------------------
    // TPSmeter 31016
    // ------------------------------------------------------------------

    /**
     * The TPS meter only surfaces a reading on the legacy 20-tick cadence
     * boundary derived from the real server tick count. This test idles real
     * game ticks and asserts a supported reading appears; it does not assert an
     * exact wall-clock TPS (that would be flaky).
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void tpsMeterSurfacesReadingOnTickBoundary(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31016, SensorMode.DISPLAY);
        require(be.sensorMeasurementSupported(), "TPSmeter must be a supported source");
        require(be.sensorReading().isEmpty(), "the reading must be empty before the first permitted sample");

        helper.startSequence()
            .thenIdle(25)
            .thenExecute(() -> {
                Optional<SensorReading> reading = be.sensorReading();
                require(reading.isPresent(),
                    "the TPS meter must surface a reading after real idle ticks");
                require(reading.get().max() == 2000L,
                    "TPS meter max must be 2000, saw " + reading.get().max());
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------
    // Fresh BE resets the per-instance TPS window by real reconstruction
    // ------------------------------------------------------------------

    /**
     * Idles real game ticks so the original measures, then reconstructs the
     * block entity (real block break + place, then load) to prove the TPS window
     * is per-instance and a reconstructed BE starts with a fresh window, while
     * configured mode/set point survive. This is an in-process reconstruction,
     * not a process restart.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void tpsMeterFreshBlockEntityResetsWindow(GameTestHelper helper) {
        MachineBlockEntity original = placeSensor(helper, 31016, SensorMode.GREATER);
        SensorState state = original.sensorState();
        state.setSetPoint(800);

        helper.startSequence()
            .thenIdle(25)
            .thenExecute(() -> {
                Optional<SensorReading> originalReading = original.sensorReading();
                require(originalReading.isPresent(),
                    "the original TPS meter must surface a reading after real idle ticks");
                require(originalReading.get().max() == 2000L,
                    "original TPS meter max must be 2000, saw " + originalReading.get().max());
            })
            .thenExecute(() -> {
                net.minecraft.nbt.CompoundTag saved =
                    original.saveWithoutMetadata(helper.getLevel().registryAccess());
                BlockState sensorState = helper.getBlockState(SENSOR);
                helper.setBlock(SENSOR, Blocks.AIR);
                helper.setBlock(SENSOR, sensorState);
                MachineBlockEntity restored = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
                restored.loadWithComponents(saved, helper.getLevel().registryAccess());

                require(restored.sensorState().mode() == SensorMode.GREATER,
                    "configured mode must survive reconstruction");
                require(restored.sensorState().setPoint() == 800,
                    "configured set point must survive reconstruction");
                require(restored.sensorReading().isEmpty(),
                    "a freshly reconstructed sensor must start with an empty reading");
            })
            .thenIdle(25)
            .thenExecute(() -> {
                MachineBlockEntity restored = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
                Optional<SensorReading> reading = restored.sensorReading();
                require(reading.isPresent(),
                    "the reconstructed TPS meter must surface a reading after real idle ticks");
                require(reading.get().max() == 2000L,
                    "reconstructed TPS meter max must be 2000, saw " + reading.get().max());
            })
            .thenSucceed();
    }

    // ------------------------------------------------------------------
    // Fixtures.
    // ------------------------------------------------------------------

    private static MachineBlockEntity placeSensor(GameTestHelper helper, int legacyId, SensorMode mode) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
            .findFirst().orElseThrow(() -> new GameTestAssertException(
                "no catalog machine for legacy id " + legacyId));
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
            .get();
        if (!(block instanceof MachineBlock machineBlock)) {
            throw new GameTestAssertException("the catalog sensor block is not a MachineBlock");
        }
        helper.setBlock(SENSOR, machineBlock.defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        if (be == null) throw new GameTestAssertException("placed sensor carries no block entity");
        SensorState state = be.sensorState();
        if (state == null) throw new GameTestAssertException("the placed sensor carries no sensor runtime");
        while (state.mode() != mode) state.cycleMode();
        return be;
    }

    private static void tickSensor(GameTestHelper helper, MachineBlockEntity be) {
        BlockPos absolute = helper.absolutePos(SENSOR);
        MachineBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(SENSOR), be);
    }

    private static void fillChest(GameTestHelper helper) {
        Container container = (Container) helper.getBlockEntity(CONTAINER);
        container.setItem(0, new ItemStack(Items.STONE, 64));
        container.setChanged();
    }

    private static void requireReading(MachineBlockEntity be, long value, long max, String message) {
        Optional<SensorReading> reading = be.sensorReading();
        if (reading.isEmpty()) throw new GameTestAssertException(
            message + ": a supported sensor must expose a reading after sampling");
        require(reading.get().value() == value,
            message + ": expected value " + value + ", saw " + reading.get().value());
        require(reading.get().max() == max,
            message + ": expected max " + max + ", saw " + reading.get().max());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
