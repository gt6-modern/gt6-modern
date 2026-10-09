// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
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
 * B04 sensor stage 2: real-machine coverage for the five container-backed
 * sensor families wired through {@link MachineBlockEntity#sensorMeasurementSupported()}
 * and {@link MachineBlockEntity#sensorReading()}.
 *
 * <p>Every case places the actual catalog machine block (resolved by legacy id
 * from the real machine catalog into the real {@link Gt6Blocks} registry),
 * samples through the production server tick, and asserts both the raw
 * container counts and the Optional reading. No {@code SensorState.tick} call is
 * used to fake a sample: the real production ticker ({@code MachineBlockEntity}'s
 * server tick) drives the sensor, advanced by GameTest idle steps or an explicit
 * {@code MachineBlockEntity.serverTick(...)} call on the actual level.</p>
 *
 * <p>Only the five supported families report {@code (value, max)} once a real
 * adjacent container is present. The real GeigerCounter (legacy id 31020) is an
 * unsupported source: it must report {@code supported=false} with an empty
 * {@code Optional} even next to a chest, and must not light a lamp, because
 * this phase does not implement neutron measurement.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04SensorContainerGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    /** Sensor at the center of the fixture. */
    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    /** Connection side (the sensor's FACING) where the sampled container sits. */
    private static final BlockPos CONTAINER = SENSOR.north();
    /** Not the connection side, so the sensor's weak redstone reaches this consumer. */
    private static final BlockPos LAMP = SENSOR.east();

    // ------------------------------------------------------------------
    // ITEMOMETER 31004: items across a real chest inventory.
    // ------------------------------------------------------------------

    /**
     * Itemometer sums stack counts and exposed per-slot handler limits. A chest
     * with a max stack in slot 0, a max stack in slot 1 and a single item in
     * slot 2 must read {@code value=64+63+1=128}. The expected maximum is not
     * 27*64: NeoForge's {@code InvWrapper#getSlotLimit(int)} delegates to
     * {@code getInv().getMaxStackSize()}, which for the modern
     * {@link Container} default (1.21.1) is 99, so the summed slot limits are
     * 27*99=2673. The expected max is derived independently from the real bottom
     * container's own {@code getContainerSize()*getMaxStackSize()} (long
     * arithmetic) after asserting the fixture has 27 slots. The real chest counts
     * must remain unchanged after sampling.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void itemometerSumsChestCountsAgainstSlotLimits(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31004, SensorMode.DISPLAY);
        helper.setBlock(CONTAINER, Blocks.CHEST);
        require(be.sensorMeasurementSupported(), "Itemometer must be a supported measurement source");
        require(be.sensorReading().isEmpty(), "the reading must be empty before a real sample");
        fillChest(helper, 64, 63, 1);
        tickSensor(helper, be);
        SensorReading reading = requireReading(be);
        require(reading.value() == 128L,
            "Itemometer must sum 64+63+1=128, saw " + reading.value());
        Container chest = (Container) helper.getBlockEntity(CONTAINER);
        require(chest.getContainerSize() == 27,
            "fixture chest must expose 27 slots, saw " + chest.getContainerSize());
        long expectedMax = (long) chest.getContainerSize() * (long) chest.getMaxStackSize();
        require(reading.max() == expectedMax,
            "Itemometer max must equal the summed exposed slot limits "
                + chest.getContainerSize() + "*" + chest.getMaxStackSize() + "=" + expectedMax
                + " (InvWrapper delegates to Container#getMaxStackSize, 99 here), saw "
                + reading.max());
        assertChestCounts(helper, 64, 63, 1);
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // STACKOMETER 31005: nonempty stack count vs exposed slot count.
    // ------------------------------------------------------------------

    /**
     * Stackometer counts nonempty stacks and uses the exposed slot count as max
     * (legacy {@code getCurrentMax} returns {@code getSizeInventory()}, not the
     * summed per-slot limits). Three nonempty chest stacks read {@code (3, 27)}.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void stackometerCountsNonemptyChestStacks(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31005, SensorMode.DISPLAY);
        helper.setBlock(CONTAINER, Blocks.CHEST);
        require(be.sensorMeasurementSupported(), "Stackometer must be a supported measurement source");
        fillChest(helper, 64, 63, 1);
        tickSensor(helper, be);
        SensorReading reading = requireReading(be);
        require(reading.value() == 3L,
            "Stackometer must count 3 nonempty stacks, saw " + reading.value());
        require(reading.max() == 27L,
            "Stackometer max must be the exposed slot count 27, saw " + reading.max());
        assertChestCounts(helper, 64, 63, 1);
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // FLUIDOMETER 31006 / BUCKETOMETER 31007 / KILO_BUCKETOMETER 31022.
    // ------------------------------------------------------------------

    /**
     * The three fluid families share one real source (the unsealed default
     * Infinity Drum 32067, confirmed real capacity 10 b) and differ only by unit
     * divisor: 1_999_999 mB reads 1999999 / 1999 / 1 mB respectively.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void fluidometerReadsRawMillibuckets(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31006, SensorMode.DISPLAY);
        require(be.sensorMeasurementSupported(), "Fluidometer must be a supported measurement source");
        IFluidHandler drum = placeDrumWithWater(helper);
        require(drum.getFluidInTank(0).getAmount() == 1_999_999,
            "fixture must hold exactly 1_999_999 mB");
        tickSensor(helper, be);
        SensorReading reading = requireReading(be);
        require(reading.value() == 1_999_999L,
            "Fluidometer reads raw mB, saw " + reading.value());
        require(reading.max() == (long) drum.getTankCapacity(0),
            "Fluidometer max must be the raw tank capacity, saw " + reading.max());
        require(drum.getFluidInTank(0).getAmount() == 1_999_999,
            "sampling must not mutate the source fluid quantity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void bucketometerDividesTotalMillibucketsBy1000(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31007, SensorMode.DISPLAY);
        require(be.sensorMeasurementSupported(), "Bucketometer must be a supported measurement source");
        IFluidHandler drum = placeDrumWithWater(helper);
        tickSensor(helper, be);
        SensorReading reading = requireReading(be);
        require(reading.value() == 1999L,
            "Bucketometer divides the summed total by 1000, saw " + reading.value());
        require(reading.max() == drum.getTankCapacity(0) / 1000L,
            "Bucketometer max must be the raw tank capacity divided by 1000, saw " + reading.max());
        require(drum.getFluidInTank(0).getAmount() == 1_999_999,
            "sampling must not mutate the source fluid quantity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void kiloBucketometerDividesTotalMillibucketsBy1000000(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31022, SensorMode.DISPLAY);
        require(be.sensorMeasurementSupported(), "KiloBucketometer must be a supported measurement source");
        IFluidHandler drum = placeDrumWithWater(helper);
        tickSensor(helper, be);
        SensorReading reading = requireReading(be);
        require(reading.value() == 1L,
            "KiloBucketometer divides the summed total by 1_000_000, saw " + reading.value());
        require(reading.max() == drum.getTankCapacity(0) / 1_000_000L,
            "KiloBucketometer max must be the raw tank capacity divided by 1_000_000, saw " + reading.max());
        require(drum.getFluidInTank(0).getAmount() == 1_999_999,
            "sampling must not mutate the source fluid quantity");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Source-faithful absent container: (0, 0) but still a real reading.
    // ------------------------------------------------------------------

    /**
     * A supported itemometer with no adjacent container reports a real
     * {@code (0, 0)} reading (absent relevant source), which is distinct from the
     * unsupported empty-Optional case.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void supportedSensorWithAbsentContainerReadsZeroZero(GameTestHelper helper) {
        MachineBlockEntity be = placeSensor(helper, 31004, SensorMode.DISPLAY);
        require(be.sensorMeasurementSupported(), "Itemometer must be supported");
        tickSensor(helper, be);
        SensorReading reading = requireReading(be);
        require(reading.value() == 0L && reading.max() == 0L,
            "an absent relevant container is a faithful (0,0), saw " + reading.value() + "/" + reading.max());
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Real lamp behaviour: threshold crossing then removal.
    // ------------------------------------------------------------------

    /**
     * The sensor only lights an adjacent lamp through the real production tick
     * once the sampled count crosses the set point, and re-evaluates after the
     * source item is removed. The lamp's vanilla scheduled turn-off needs a few
     * game ticks of idle time after the source is cleared.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void itemometerLightsAndRelightsLampAcrossRealSamples(GameTestHelper helper) {
        helper.setBlock(LAMP, Blocks.REDSTONE_LAMP);
        MachineBlockEntity be = placeSensor(helper, 31004, SensorMode.GREATER);
        SensorState state = be.sensorState();
        state.setSetPoint(0);
        helper.setBlock(CONTAINER, Blocks.CHEST);
        if (lampLit(helper)) throw new GameTestAssertException("fixture lamp was lit before any sample");
        fillChest(helper, 64, 63, 1);
        tickSensor(helper, be);
        tickSensor(helper, be);
        require(lampLit(helper), "an item above the set point must light the adjacent lamp");
        clearChest(helper);
        tickSensor(helper, be);
        tickSensor(helper, be);
        // Vanilla redstone lamp turn-off is scheduled; allow at least 6 game ticks.
        helper.runAfterDelay(8, () -> {
            require(!lampLit(helper), "removing the source item must drop the sensor level and the lamp");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------
    // Unsupported real GeigerCounter 31020.
    // ------------------------------------------------------------------

    /**
     * The real GeigerCounter (legacy id 31020) is not one of the five
     * container-backed families. Even beside a chest in FULL mode it reports
     * {@code supported=false}, an empty Optional, and no lamp; this phase does
     * not implement neutron measurement.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void geigerCounterIsUnsupportedAndEmitsNoSourceSignal(GameTestHelper helper) {
        helper.setBlock(LAMP, Blocks.REDSTONE_LAMP);
        MachineBlockEntity be = placeSensor(helper, 31020, SensorMode.FULL);
        helper.setBlock(CONTAINER, Blocks.CHEST);
        fillChest(helper, 64, 63, 1);
        require(!be.sensorMeasurementSupported(), "the GeigerCounter is not a supported container source");
        tickSensor(helper, be);
        require(be.sensorReading().isEmpty(), "an unsupported source must never surface a reading");
        require(!lampLit(helper), "an unsupported source must not emit a source-derived signal");
        require(be.sensorRedstoneOn(Direction.EAST) == 0,
            "unsupported sources must not fake a FULL-mode signal");
        helper.succeed();
    }

    // ------------------------------------------------------------------
    // Persistence: mode/set point survive, reading re-derives next tick.
    // ------------------------------------------------------------------

    /**
     * Persists mode/set point of a supported sensor, loads into a fresh block
     * entity, and verifies the reading starts empty and is re-derived from the
     * next real measurement. This is an in-process save/reload, not a separate
     * JVM restart.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void supportedSensorPersistsStateAndRederivesReading(GameTestHelper helper) {
        MachineBlockEntity original = placeSensor(helper, 31004, SensorMode.GREATER);
        SensorState state = original.sensorState();
        state.setSetPoint(64);
        helper.setBlock(CONTAINER, Blocks.CHEST);
        fillChest(helper, 64, 63, 1);
        tickSensor(helper, original);
        require(requireReading(original).value() == 128L, "original must measure the real chest");

        net.minecraft.nbt.CompoundTag saved =
            original.saveWithoutMetadata(helper.getLevel().registryAccess());

        BlockState sensorState = helper.getBlockState(SENSOR);
        helper.setBlock(SENSOR, Blocks.AIR);
        helper.setBlock(SENSOR, sensorState);
        MachineBlockEntity restored = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(restored.sensorState().mode() == SensorMode.GREATER,
            "persisted mode must survive a reload");
        require(restored.sensorState().setPoint() == 64,
            "persisted set point must survive a reload");
        require(restored.sensorReading().isEmpty(),
            "a freshly loaded sensor must report an empty reading until the next sample");
        tickSensor(helper, restored);
        require(requireReading(restored).value() == 128L,
            "the reading must be re-derived from the next real measurement");
        helper.succeed();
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

    /**
     * Drives one real production sample via the actual server tick on the live
     * level. This calls ONLY the production {@code MachineBlockEntity.serverTick}
     * so any missing neighbour/output notification inside the ticker is exposed
     * rather than masked. Never calls {@code SensorState.tick}.
     */
    private static void tickSensor(GameTestHelper helper, MachineBlockEntity be) {
        BlockPos absolute = helper.absolutePos(SENSOR);
        MachineBlockEntity.serverTick(helper.getLevel(), absolute, helper.getBlockState(SENSOR), be);
    }

    /** Places the real unsealed Infinity Drum 32067 and puts 1_999_999 mB of water in it. */
    private static IFluidHandler placeDrumWithWater(GameTestHelper helper) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(32067).stream()
            .findFirst().orElseThrow(() -> new GameTestAssertException("no catalog machine for legacy id 32067"));
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
            .get();
        helper.setBlock(CONTAINER, block);
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
            helper.absolutePos(CONTAINER), Direction.SOUTH);
        if (handler == null) throw new GameTestAssertException("the drum exposes no fluid handler");
        int filled = handler.fill(new FluidStack(Fluids.WATER, 1_999_999), IFluidHandler.FluidAction.EXECUTE);
        if (filled != 1_999_999) throw new GameTestAssertException(
            "drum accepted only " + filled + " mB of water, expected 1_999_999");
        return handler;
    }

    private static void fillChest(GameTestHelper helper, int slot0, int slot1, int slot2) {
        Container container = (Container) helper.getBlockEntity(CONTAINER);
        container.setItem(0, new ItemStack(Items.STONE, slot0));
        container.setItem(1, new ItemStack(Items.STONE, slot1));
        container.setItem(2, new ItemStack(Items.STONE, slot2));
        container.setChanged();
    }

    private static void assertChestCounts(GameTestHelper helper, int slot0, int slot1, int slot2) {
        Container container = (Container) helper.getBlockEntity(CONTAINER);
        require(container.getItem(0).getCount() == slot0,
            "source slot 0 count must be unchanged at " + slot0);
        require(container.getItem(1).getCount() == slot1,
            "source slot 1 count must be unchanged at " + slot1);
        require(container.getItem(2).getCount() == slot2,
            "source slot 2 count must be unchanged at " + slot2);
    }

    private static void clearChest(GameTestHelper helper) {
        Container container = (Container) helper.getBlockEntity(CONTAINER);
        for (int slot = 0; slot < container.getContainerSize(); slot++) container.setItem(slot, ItemStack.EMPTY);
        container.setChanged();
    }

    private static SensorReading requireReading(MachineBlockEntity be) {
        Optional<SensorReading> reading = be.sensorReading();
        if (reading.isEmpty()) throw new GameTestAssertException("a supported sensor must expose a reading after sampling");
        return reading.get();
    }

    private static boolean lampLit(GameTestHelper helper) {
        return helper.getBlockState(LAMP).getValue(BlockStateProperties.LIT);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
