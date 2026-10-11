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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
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

    static class RandomizableContainerFixture extends ContainerFixture implements RandomizableContainer {
        ResourceKey<LootTable> lootTable;
        long lootTableSeed;

        RandomizableContainerFixture(ItemStack[] items, ResourceKey<LootTable> lootTable, long lootTableSeed) {
            super(items);
            this.lootTable = lootTable;
            this.lootTableSeed = lootTableSeed;
        }

        boolean unresolved() {
            return lootTable != null;
        }

        @Override
        public ResourceKey<LootTable> getLootTable() {
            return lootTable;
        }

        @Override
        public void setLootTable(ResourceKey<LootTable> table) {
            this.lootTable = table;
        }

        @Override
        public long getLootTableSeed() {
            return lootTableSeed;
        }

        @Override
        public void setLootTableSeed(long seed) {
            this.lootTableSeed = seed;
        }

        @Override
        public int getContainerSize() {
            if (unresolved()) {
                throw new AssertionError("unresolved loot must not query container size");
            }
            return super.getContainerSize();
        }

        @Override
        public boolean isEmpty() {
            if (unresolved()) {
                throw new AssertionError("unresolved loot must not query emptiness");
            }
            return super.isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            if (unresolved()) {
                throw new AssertionError("unresolved loot must not read slots");
            }
            return super.getItem(slot);
        }
    }

    static final class SidedRandomizableContainerFixture extends RandomizableContainerFixture implements WorldlyContainer {
        final List<Direction> sidesQueried = new ArrayList<>();

        SidedRandomizableContainerFixture(ItemStack[] items, ResourceKey<LootTable> lootTable, long lootTableSeed) {
            super(items, lootTable, lootTableSeed);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            if (unresolved()) {
                throw new AssertionError("unresolved loot must not query sided slots");
            }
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

    private static ResourceKey<LootTable> lootKey(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse("gt6modern:" + path));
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

    private static final class PoolReadOnlyHandler implements IItemHandler {
        private final EnderGarbageItemPool pool;
        private final java.util.List<Integer> readOrder = new ArrayList<>();

        PoolReadOnlyHandler(EnderGarbageItemPool pool) {
            this.pool = pool;
        }

        @Override
        public int getSlots() {
            return pool.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            readOrder.add(slot);
            return pool.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            throw new AssertionError("insertItem must not be called");
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            throw new AssertionError("extractItem must not be called");
        }

        @Override
        public int getSlotLimit(int slot) {
            return pool.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }

    @Test
    void measureEnderGarbageDumpReadsRevivedAboveNativeMaxWithoutSaturation() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        for (int i = 0; i < 128; i++) {
            ItemStack template = iron(1);
            template.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.literal("dump-" + i));
            assertTrue(pool.deposit(template, 1));
        }
        for (int slot = 0; slot < 128; slot++) {
            assertEquals(1, pool.extractItem(slot, 1, false).getCount());
            assertEquals(0, pool.getQuantityInSlot(slot));
        }

        int[] slots = {4, 40, 100};
        int[] counts = {129, 3, 5};
        for (int i = 0; i < slots.length; i++) {
            ItemStack template = iron(1);
            template.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    net.minecraft.network.chat.Component.literal("dump-" + slots[i]));
            assertTrue(pool.deposit(template, counts[i]));
            assertEquals(counts[i], pool.getQuantityInSlot(slots[i]));
        }
        pool.setDirty(false);

        PoolReadOnlyHandler handler = new PoolReadOnlyHandler(pool);
        double expectedKg = ItemStackWeightAdapter.weightKg(iron(129))
                + ItemStackWeightAdapter.weightKg(iron(3))
                + ItemStackWeightAdapter.weightKg(iron(5));

        SensorReading expected = org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(
                SensorMeasurementKind.WEIGHTOMETER_HEAVY, expectedKg);
        SensorReading capped = org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(
                SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                ItemStackWeightAdapter.weightKg(iron(64))
                        + ItemStackWeightAdapter.weightKg(iron(3))
                        + ItemStackWeightAdapter.weightKg(iron(5)));
        assertTrue(expected.value() != capped.value());

        List<ItemStack> before = new ArrayList<>();
        List<Integer> quantities = new ArrayList<>();
        for (int slot : slots) {
            ItemStack live = pool.getStackInSlot(slot);
            ItemStack saved = live.copy();
            before.add(saved);
            quantities.add(pool.getQuantityInSlot(slot));
        }

        SensorReading reading = SensorWeightMeasurements.measureEnderGarbageDump(
                SensorMeasurementKind.WEIGHTOMETER_HEAVY, pool, handler, 128);

        assertEquals(expected, reading);
        assertEquals(List.of(4, 40, 100), handler.readOrder);
        assertEquals(128, pool.getSlots());
        for (int i = 0; i < slots.length; i++) {
            assertStackInvariant(before.get(i), pool.getStackInSlot(slots[i]));
            assertEquals(quantities.get(i).intValue(), pool.getQuantityInSlot(slots[i]));
            assertEquals(counts[i], pool.getQuantityInSlot(slots[i]));
        }
        for (int slot = 0; slot < 128; slot++) {
            boolean bound = false;
            for (int s : slots) {
                if (s == slot) {
                    bound = true;
                    break;
                }
            }
            if (!bound) {
                assertEquals(0, pool.getQuantityInSlot(slot));
            }
        }
        assertFalse(pool.isDirty());
    }

    @Test
    void measureEnderGarbageDumpSaturatesOnIronBlockAndSkipsTrailingSlot() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        ItemStack barrier = new ItemStack(Items.BARRIER);
        assertEquals(0.0, ItemStackWeightAdapter.weightKg(barrier), 0.0);
        assertTrue(pool.deposit(barrier, 1));
        assertTrue(pool.deposit(iron(1), 1));
        assertTrue(pool.deposit(new ItemStack(Items.IRON_BLOCK), 1));
        pool.setDirty(false);

        assertTrue(ItemStackWeightAdapter.weightKg(iron(1)) >= 65.535);

        PoolReadOnlyHandler handler = new PoolReadOnlyHandler(pool);
        List<Integer> quantities = List.of(
                pool.getQuantityInSlot(0),
                pool.getQuantityInSlot(1),
                pool.getQuantityInSlot(2));

        SensorReading reading = SensorWeightMeasurements.measureEnderGarbageDump(
                SensorMeasurementKind.WEIGHTOMETER_LIGHT, pool, handler, 3);

        assertEquals(65535L, reading.value());
        assertEquals(MAX, reading.max());
        assertEquals(List.of(0, 1), handler.readOrder);
        assertEquals(quantities.get(0).intValue(), pool.getQuantityInSlot(0));
        assertEquals(quantities.get(1).intValue(), pool.getQuantityInSlot(1));
        assertEquals(quantities.get(2).intValue(), pool.getQuantityInSlot(2));
        assertFalse(pool.isDirty());
    }

    @Test
    void measureEnderGarbageDumpWithNoBoundSlotsReadsNothing() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        assertTrue(pool.deposit(iron(129), 129));
        pool.setDirty(false);

        PoolReadOnlyHandler handler = new PoolReadOnlyHandler(pool);
        int quantity = pool.getQuantityInSlot(0);

        SensorReading reading = SensorWeightMeasurements.measureEnderGarbageDump(
                SensorMeasurementKind.WEIGHTOMETER_MEDIUM, pool, handler, 0);

        assertEquals(0L, reading.value());
        assertTrue(handler.readOrder.isEmpty());
        assertFalse(pool.isDirty());
        assertEquals(129, pool.getQuantityInSlot(0));
        assertEquals(quantity, pool.getQuantityInSlot(0));
    }

    @Test
    void gateTest() {
        MachineBlockEntity dump = new MachineBlockEntity(
            BlockPos.ZERO,
            Gt6Blocks.machineBlocks()
                .get(ResourceLocation.parse("gt6modern:machine/storage_item/32710"))
                .get()
                .defaultBlockState()
        );

        CountingSupplier supplier = new CountingSupplier(() -> dump.itemHandler(Direction.EAST));
        SensorReading result = read(MEDIUM, dump, Direction.EAST, supplier);

        assertEquals(new SensorReading(0L, MAX), result);
        assertEquals(1, supplier.calls);
        assertNotNull(dump.enderGarbageDump());
        assertNull(dump.getLevel());

        CountingSupplier nullSupplier = new CountingSupplier(() -> null);
        SensorReading nullResult = read(MEDIUM, dump, Direction.EAST, nullSupplier);

        assertEquals(new SensorReading(0L, MAX), nullResult);
        assertEquals(1, nullSupplier.calls);
    }

    // 11) unresolved loot: read-only zero across all weight kinds, side ignored, loot key/seed and raw items preserved
    @Test
    void unresolvedLootReadsZeroAcrossWeightKindsWithoutTouchingInventory() {
        ResourceKey<LootTable> key = lootKey("chests/unresolved_fixture");
        long seed = 0x5DEECE66DL;
        ItemStack[] raw = new ItemStack[]{iron(1), iron(2)};
        ItemStack rawCopy0 = raw[0].copy();
        ItemStack rawCopy1 = raw[1].copy();

        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (!kind.isWeightFamily()) {
                continue;
            }

            RandomizableContainerFixture plain =
                    new RandomizableContainerFixture(new ItemStack[]{raw[0].copy(), raw[1].copy()}, key, seed);
            CountingSupplier plainSupplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));
            SensorReading plainReading = read(kind, plain, Direction.EAST, plainSupplier);

            assertEquals(0L, plainReading.value());
            assertEquals(MAX, plainReading.max());
            assertEquals(0, plainSupplier.calls, "capability must not be probed for unresolved loot");
            assertEquals(key, plain.getLootTable());
            assertEquals(seed, plain.getLootTableSeed());
            assertEquals(List.of(), plain.readOrder);
            assertStackInvariant(rawCopy0, plain.items[0]);
            assertStackInvariant(rawCopy1, plain.items[1]);

            SidedRandomizableContainerFixture sided =
                    new SidedRandomizableContainerFixture(new ItemStack[]{raw[0].copy(), raw[1].copy()}, key, seed);
            CountingSupplier sidedSupplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));
            SensorReading sidedReading = read(kind, sided, Direction.EAST, sidedSupplier);

            assertEquals(0L, sidedReading.value());
            assertEquals(MAX, sidedReading.max());
            assertEquals(0, sidedSupplier.calls, "capability must not be probed for unresolved sided loot");
            assertEquals(key, sided.getLootTable());
            assertEquals(seed, sided.getLootTableSeed());
            assertEquals(List.of(), sided.sidesQueried);
            assertEquals(List.of(), sided.readOrder);
            assertStackInvariant(rawCopy0, sided.items[0]);
            assertStackInvariant(rawCopy1, sided.items[1]);
        }
    }

    // 12) resolved null-key containers read normally with max65535 and untouched inventory
    @Test
    void resolvedNullKeyContainersReadNormallyAcrossWeightKinds() {
        ItemStack[] raw = new ItemStack[]{iron(1), iron(2), iron(3)};
        double plainSum = ItemStackWeightAdapter.weightKg(raw[0])
                + ItemStackWeightAdapter.weightKg(raw[1])
                + ItemStackWeightAdapter.weightKg(raw[2]);
        double sidedSum = ItemStackWeightAdapter.weightKg(raw[2])
                + ItemStackWeightAdapter.weightKg(raw[0]);

        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (!kind.isWeightFamily()) {
                continue;
            }

            RandomizableContainerFixture plain =
                    new RandomizableContainerFixture(new ItemStack[]{raw[0].copy(), raw[1].copy(), raw[2].copy()},
                            null, 0x1234ABCDL);
            CountingSupplier plainSupplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));
            ItemStack plainCopy0 = plain.items[0].copy();
            ItemStack plainCopy1 = plain.items[1].copy();
            ItemStack plainCopy2 = plain.items[2].copy();
            SensorReading plainReading = read(kind, plain, Direction.EAST, plainSupplier);

            assertEquals(org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, plainSum).value(),
                    plainReading.value());
            assertEquals(MAX, plainReading.max());
            assertEquals(0, plainSupplier.calls, "null-key container must not consult capability");
            if (kind == LIGHT) {
                assertEquals(List.of(0), plain.readOrder);
            } else {
                assertEquals(List.of(0, 1, 2), plain.readOrder);
            }
            assertEquals(null, plain.getLootTable());
            assertEquals(0x1234ABCDL, plain.getLootTableSeed());
            assertStackInvariant(plainCopy0, plain.items[0]);
            assertStackInvariant(plainCopy1, plain.items[1]);
            assertStackInvariant(plainCopy2, plain.items[2]);

            SidedRandomizableContainerFixture sided =
                    new SidedRandomizableContainerFixture(new ItemStack[]{raw[0].copy(), raw[1].copy(), raw[2].copy()},
                            null, 0x1234ABCDL);
            CountingSupplier sidedSupplier = new CountingSupplier(() -> new HeavyHandler(iron(64)));
            ItemStack sidedCopy0 = sided.items[2].copy();
            ItemStack sidedCopy1 = sided.items[0].copy();
            ItemStack sidedCopy2 = sided.items[1].copy();
            SensorReading sidedReading = read(kind, sided, Direction.EAST, sidedSupplier);

            assertEquals(org.gt6modern.core.machine.sensor.SensorWeightMeasurements.reading(kind, sidedSum).value(),
                    sidedReading.value());
            assertEquals(MAX, sidedReading.max());
            assertEquals(0, sidedSupplier.calls, "null-key sided container must not consult capability");
            assertEquals(List.of(Direction.EAST), sided.sidesQueried);
            if (kind == LIGHT) {
                assertEquals(List.of(2), sided.readOrder);
            } else {
                assertEquals(List.of(2, 0), sided.readOrder);
            }
            assertEquals(null, sided.getLootTable());
            assertEquals(0x1234ABCDL, sided.getLootTableSeed());
            assertStackInvariant(sidedCopy0, sided.items[2]);
            assertStackInvariant(sidedCopy1, sided.items[0]);
            assertStackInvariant(sidedCopy2, sided.items[1]);
        }
    }
}
