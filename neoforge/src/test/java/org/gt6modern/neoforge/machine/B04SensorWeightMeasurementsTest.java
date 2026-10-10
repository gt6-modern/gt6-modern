// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.machine.tool.SmelteryState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class B04SensorWeightMeasurementsTest {

    private static final SensorMeasurementKind MEDIUM = SensorMeasurementKind.WEIGHTOMETER_MEDIUM;
    private static final SensorMeasurementKind LIGHT = SensorMeasurementKind.WEIGHTOMETER_LIGHT;
    private static final long MAX = 65535L;

    private static SensorReading read(SensorMeasurementKind kind, BlockEntity be, Direction from,
            java.util.function.Supplier<IItemHandler> supplier) {
        return SensorWeightMeasurements.measureSource(kind, be, from, supplier);
    }

    static ItemStack iron(int count) {
        return new ItemStack(Items.IRON_INGOT, count);
    }

    static Field field(Class<?> type, String name) {
        try {
            Field f = type.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static void assertStackInvariant(ItemStack expected, ItemStack actual) {
        assertTrue(ItemStack.isSameItemSameComponents(expected, actual));
        assertEquals(expected.getCount(), actual.getCount());
    }

    static final class HeavyHandler implements IItemHandler {
        final ItemStack stack;
        int stackReads;

        HeavyHandler(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            stackReads++;
            return stack;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack s, boolean simulate) {
            throw new AssertionError("measurement must not insert");
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            throw new AssertionError("measurement must not extract");
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack s) {
            return true;
        }
    }

    static final class CountingSupplier implements java.util.function.Supplier<IItemHandler> {
        final java.util.function.Supplier<IItemHandler> delegate;
        int calls;

        CountingSupplier(java.util.function.Supplier<IItemHandler> delegate) {
            this.delegate = delegate;
        }

        @Override
        public IItemHandler get() {
            calls++;
            return delegate.get();
        }
    }

    static class ContainerFixture extends BlockEntity implements Container {
        final ItemStack[] items;
        final List<Integer> readOrder = new ArrayList<>();

        ContainerFixture(ItemStack[] items) {
            super(BlockEntityType.SIGN, BlockPos.ZERO, Blocks.OAK_SIGN.defaultBlockState());
            this.items = items;
        }

        @Override
        public int getContainerSize() {
            return items.length;
        }

        @Override
        public boolean isEmpty() {
            for (ItemStack s : items) {
                if (!s.isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            readOrder.add(slot);
            return items[slot];
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            throw new AssertionError("measurement must not extract");
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            throw new AssertionError("measurement must not extract");
        }

        @Override
        public void setItem(int slot, ItemStack s) {
            throw new AssertionError("measurement must not mutate");
        }

        @Override
        public void setChanged() {
            throw new AssertionError("measurement must not mutate");
        }

        @Override
        public boolean stillValid(Player p) {
            return true;
        }

        @Override
        public void clearContent() {
            throw new AssertionError("measurement must not mutate");
        }
    }

    static final class SidedContainerFixture extends ContainerFixture implements WorldlyContainer {
        final List<Direction> sidesQueried = new ArrayList<>();

        SidedContainerFixture(ItemStack[] items) {
            super(items);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            sidesQueried.add(side);
            return side == Direction.EAST ? new int[]{2, 0} : new int[0];
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack s, Direction d) {
            throw new AssertionError("measurement must not consult insertion permissions");
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack s, Direction d) {
            throw new AssertionError("measurement must not consult extraction permissions");
        }
    }

    // 1) uninitialized smeltery: zero, capability untouched, materials null
    @Test
    void uninitializedSmelteryReadsZeroAndKeepsMaterialsNull() throws Exception {
        ToolSmelteryBlockEntity smeltery =
                new ToolSmelteryBlockEntity(BlockPos.ZERO, Gt6Blocks.machineBlocks().get(
                        ResourceLocation.parse("gt6modern:machine/tool_machine/1022")).get().defaultBlockState());
        CountingSupplier supplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));

        SensorReading reading = read(MEDIUM, smeltery, Direction.EAST, supplier);

        assertEquals(0L, reading.value());
        assertEquals(MAX, reading.max());
        assertEquals(0, supplier.calls, "capability must not be consulted for a smeltery");
        assertNull(field(ToolSmelteryBlockEntity.class, "materials").get(smeltery));
    }

    // 2) contents-only getter seam excludes vessel and pending input
    @Test
    void smelteryContentsWeightExcludesVesselAndPendingInput() throws Exception {
        ToolSmelteryBlockEntity smeltery =
                new ToolSmelteryBlockEntity(BlockPos.ZERO, Gt6Blocks.machineBlocks().get(
                        ResourceLocation.parse("gt6modern:machine/tool_machine/1022")).get().defaultBlockState());

        var profile = ToolThermalCatalog.all().get(NamespacedId.parse(
                BuiltInRegistries.BLOCK.getKey(smeltery.getBlockState().getBlock()).toString()));
        MaterialId iron = MaterialId.gt6Modern("iron");
        SmelteryState state = new SmelteryState(profile, 293, RuleMaterialProfiles::require);
        assertTrue(state.add(List.of(new MoltenMaterialState(iron, MaterialAmount.ONE_WHOLE)), 293));

        ItemStack pending = iron(64);
        ItemStack pendingCopy = pending.copy();
        var snapshot = state.snapshot();

        field(ToolSmelteryBlockEntity.class, "materials").set(smeltery, state);
        field(ToolSmelteryBlockEntity.class, "pendingInput").set(smeltery, pending);

        double expected = RuleMaterialProfiles.require(iron).weight(MaterialAmount.ONE_WHOLE);
        assertEquals(expected, smeltery.contentsWeightKg(), 1.0e-9);

        SensorReading reading = read(MEDIUM, smeltery, Direction.EAST, new CountingSupplier(() -> null));
        assertEquals(org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(MEDIUM, expected).value(), reading.value());
        assertEquals(MAX, reading.max());

        assertEquals(snapshot, state.snapshot());
        assertStackInvariant(pendingCopy, (ItemStack) field(ToolSmelteryBlockEntity.class, "pendingInput").get(smeltery));
    }

    // 3) plain container sums all slots and skips capability
    @Test
    void containerSourceSumsAllSlotsAndSkipsCapability() {
        ContainerFixture fixture = new ContainerFixture(new ItemStack[]{iron(1), iron(2), iron(3)});
        CountingSupplier supplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));

        double summed = ItemStackWeightAdapter.weightKg(fixture.items[0])
                + ItemStackWeightAdapter.weightKg(fixture.items[1])
                + ItemStackWeightAdapter.weightKg(fixture.items[2]);
        ItemStack copy0 = fixture.items[0].copy();
        ItemStack copy1 = fixture.items[1].copy();

        SensorReading reading = read(MEDIUM, fixture, Direction.EAST, supplier);

        assertEquals(List.of(0, 1, 2), fixture.readOrder);
        assertEquals(org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(MEDIUM, summed).value(), reading.value());
        assertEquals(MAX, reading.max());
        assertEquals(0, supplier.calls, "container source must not consult capability");
        assertStackInvariant(copy0, fixture.items[0]);
        assertStackInvariant(copy1, fixture.items[1]);
    }

    // 4) WorldlyContainer side gating: face slots only, in returned order
    @Test
    void worldlyContainerReadsOnlyFaceSlotsInReturnedOrder() {
        SidedContainerFixture fixture = new SidedContainerFixture(new ItemStack[]{iron(1), iron(2), iron(3)});

        double summed = ItemStackWeightAdapter.weightKg(fixture.items[2])
                + ItemStackWeightAdapter.weightKg(fixture.items[0]);
        ItemStack copy0 = fixture.items[0].copy();

        SensorReading reading = read(MEDIUM, fixture, Direction.EAST, new CountingSupplier(() -> null));

        assertEquals(List.of(Direction.EAST), fixture.sidesQueried);
        assertEquals(List.of(2, 0), fixture.readOrder);
        assertEquals(org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(MEDIUM, summed).value(), reading.value());
        assertEquals(MAX, reading.max());
        assertStackInvariant(copy0, fixture.items[0]);

        int before = fixture.readOrder.size();
        SensorReading west = read(MEDIUM, fixture, Direction.WEST, new CountingSupplier(() -> null));
        assertEquals(0L, west.value());
        assertEquals(MAX, west.max());
        assertEquals(before, fixture.readOrder.size(), "no slots should be read for WEST");
        assertEquals(List.of(Direction.EAST, Direction.WEST), fixture.sidesQueried);
    }

    // 5) light iron saturates output at the weight threshold
    @Test
    void heavyIronSaturatesOutput() {
        ContainerFixture fixture = new ContainerFixture(new ItemStack[]{iron(1), ItemStack.EMPTY, ItemStack.EMPTY});
        double weight = ItemStackWeightAdapter.weightKg(fixture.items[0]);
        assertTrue(weight >= 65.535D, "genuine fixture: one stack must reach the saturation threshold");

        SensorReading reading = read(LIGHT, fixture, Direction.EAST, new CountingSupplier(() -> null));

        assertEquals(65535L, reading.value());
        assertEquals(MAX, reading.max());
        assertEquals(List.of(0), fixture.readOrder);
    }

    // 6) coinage source resolves lazily through its itemHandler capability seam
    @Test
    void coinageSourceUsesHandlerAndPreservesContent() throws Exception {
        ToolCoinageBlockEntity coinage =
                new ToolCoinageBlockEntity(BlockPos.ZERO, BuiltInRegistries.BLOCK.get(
                        ResourceLocation.parse("gt6modern:machine/tool_machine/32701")).defaultBlockState());

        Field content = field(ToolCoinageBlockEntity.class, "content");
        ItemStack seeded = iron(1);
        content.set(coinage, seeded);
        ItemStack seededCopy = seeded.copy();

        CountingSupplier supplier = new CountingSupplier(() -> coinage.itemHandler(Direction.EAST));
        assertNotNull(coinage.itemHandler(Direction.EAST));

        SensorReading reading = read(MEDIUM, coinage, Direction.EAST, supplier);

        assertEquals(1, supplier.calls, "coinage must resolve through its capability handler");
        double expected = ItemStackWeightAdapter.weightKg(coinage.itemHandler(Direction.EAST).getStackInSlot(0));
        assertEquals(org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(MEDIUM, expected).value(), reading.value());
        assertEquals(MAX, reading.max());
        assertStackInvariant(seededCopy, (ItemStack) content.get(coinage));
    }

    // 7) absent sources are inert: null BE, null side, removed BE
    @Test
    void absentSourcesReadZeroWithoutCapability() {
        CountingSupplier supplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));

        SensorReading nullBe = read(MEDIUM, null, Direction.EAST, supplier);
        assertEquals(0L, nullBe.value());
        assertEquals(MAX, nullBe.max());

        BlockEntity be = new SignBlockEntity(BlockPos.ZERO, Blocks.OAK_SIGN.defaultBlockState());
        SensorReading nullSide = read(MEDIUM, be, null, supplier);
        assertEquals(0L, nullSide.value());
        assertEquals(MAX, nullSide.max());

        BlockEntity removed = new SignBlockEntity(BlockPos.ZERO, Blocks.OAK_SIGN.defaultBlockState());
        removed.setRemoved();
        SensorReading removedReading = read(MEDIUM, removed, Direction.EAST, supplier);
        assertEquals(0L, removedReading.value());
        assertEquals(MAX, removedReading.max());

        assertEquals(0, supplier.calls);
    }

    // 8) ordinary source and null level are inert
    @Test
    void ordinarySourceAndNullLevelAreInert() {
        BlockEntity be = new SignBlockEntity(BlockPos.ZERO, Blocks.OAK_SIGN.defaultBlockState());
        CountingSupplier supplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));
        SensorReading reading = read(MEDIUM, be, Direction.EAST, supplier);
        assertEquals(new SensorReading(0L, MAX), reading);
        assertEquals(0, supplier.calls);

        SensorReading productionNullLevel = SensorWeightMeasurements.measure(MEDIUM, null, BlockPos.ZERO, Direction.EAST);
        SensorReading productionNullSide = SensorWeightMeasurements.measure(MEDIUM, null, BlockPos.ZERO, null);
        assertEquals(reading, productionNullLevel);
        assertEquals(reading, productionNullSide);

        assertThrows(IllegalArgumentException.class,
                () -> SensorWeightMeasurements.measure(SensorMeasurementKind.CHRONOMETER, null, BlockPos.ZERO, Direction.EAST));
    }

    // 9) measureSource rejects non-weight kinds before consulting the world
    @Test
    void measureSourceRejectsNonWeightKind() {
        assertThrows(IllegalArgumentException.class,
                () -> SensorWeightMeasurements.measureSource(
                        SensorMeasurementKind.CHRONOMETER, null, Direction.EAST,
                        new CountingSupplier(() -> null)));
    }

    // 10) runtime sampling seam: samples supported kind, skips unsupported
    @Test
    void runtimeSamplesSupportedKindAndLeavesUnsupportedUnsampled() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityWeightometerMedium");
        runtime.tick(null, BlockPos.ZERO, Direction.EAST);

        assertTrue(runtime.sampledThisTick());
        SensorReading sampled = runtime.lastReading().orElseThrow();
        assertEquals(0L, sampled.value());
        assertEquals(MAX, sampled.max());
        assertFalse(runtime.isPostTickMeasurement());

        SensorRuntime unsupported = new SensorRuntime("MultiTileEntityNoSuchVariant");
        unsupported.tick(null, BlockPos.ZERO, Direction.EAST);
        assertFalse(unsupported.sampledThisTick());
    }
}
