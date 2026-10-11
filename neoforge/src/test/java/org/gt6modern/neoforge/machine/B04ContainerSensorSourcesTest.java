// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.worldgen.OverworldSurfaceWaters;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class B04ContainerSensorSourcesTest {

    private static final class FluidHandlerFixture implements IFluidHandler {
        private final List<FluidStack> stacks;
        private final List<Integer> capacities;
        private int getTanksCalls;
        private int getFluidInTankCalls;
        private int getTankCapacityCalls;

        FluidHandlerFixture(List<FluidStack> stacks, List<Integer> capacities) {
            this.stacks = new ArrayList<>(stacks);
            this.capacities = new ArrayList<>(capacities);
            if (this.stacks.size() != this.capacities.size()) {
                throw new IllegalArgumentException("stack/capacity size mismatch");
            }
        }

        int getTanksCalls() {
            return getTanksCalls;
        }

        int getFluidInTankCalls() {
            return getFluidInTankCalls;
        }

        int getTankCapacityCalls() {
            return getTankCapacityCalls;
        }

        @Override
        public int getTanks() {
            getTanksCalls++;
            return stacks.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            getFluidInTankCalls++;
            return stacks.get(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            getTankCapacityCalls++;
            return capacities.get(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            throw new AssertionError("fill must not be called");
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            throw new AssertionError("drain(FluidStack) must not be called");
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            throw new AssertionError("drain(int) must not be called");
        }
    }

    private static FluidStack water(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    private static boolean isFluidFamily(SensorMeasurementKind kind) {
        return kind == SensorMeasurementKind.FLUIDOMETER
                || kind == SensorMeasurementKind.BUCKETOMETER
                || kind == SensorMeasurementKind.KILO_BUCKETOMETER;
    }

    @Test
    void nonContainerKindsRejectMeasureBeforeReadingHandlers() {
        IFluidHandler throwingFluid = new IFluidHandler() {
            @Override
            public int getTanks() {
                throw new AssertionError("fluid handler must not be read");
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                throw new AssertionError("fluid handler must not be read");
            }

            @Override
            public int getTankCapacity(int tank) {
                throw new AssertionError("fluid handler must not be read");
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                throw new AssertionError("fluid handler must not be read");
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                throw new AssertionError("fluid handler must not be read");
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                throw new AssertionError("fluid handler must not be read");
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                throw new AssertionError("fluid handler must not be read");
            }
        };

        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isContainerFamily()) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                    () -> SensorContainerMeasurements.measure(kind, null, throwingFluid),
                    "measure must reject non-container kind " + kind);
        }
    }

    @Test
    void nonFluidKindsRejectFluidSourceBeforeSupplierRead() {
        Supplier<IFluidHandler> throwingSupplier = () -> {
            throw new AssertionError("supplier must not be invoked");
        };

        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (isFluidFamily(kind)) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                    () -> SensorContainerMeasurements.measureFluidSource(
                            kind, null, null, throwingSupplier),
                    "measureFluidSource must reject non-fluid kind " + kind);
        }
    }

    @Test
    void nonFluidKindsRejectBlockFluidBeforeStateRead() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (isFluidFamily(kind)) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                    () -> SensorContainerMeasurements.measureBlockFluid(kind, null),
                    "measureBlockFluid must reject non-fluid kind " + kind);
        }
    }

    @Test
    void measureTargetRejectsNonContainerKindBeforeTargetRead() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (kind.isContainerFamily()) {
                continue;
            }
            assertThrows(IllegalArgumentException.class,
                    () -> SensorContainerMeasurements.measureTarget(
                            kind, null, BlockPos.ZERO),
                    "measureTarget must reject non-container kind " + kind);
        }
    }

    @Test
    void nullStateDoesNotQuerySupplier() {
        Supplier<IFluidHandler> throwingSupplier = () -> {
            throw new AssertionError("supplier must not be invoked for null state");
        };
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, null, null, throwingSupplier);
        assertEquals(SensorReading.ZERO, reading);
    }

    @Test
    void chestStateWithNullBlockEntityDoesNotQuerySupplier() {
        BlockState chestState = Blocks.CHEST.defaultBlockState();
        Supplier<IFluidHandler> throwingSupplier = () -> {
            throw new AssertionError("supplier must not be invoked for masked source");
        };
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, chestState, null, throwingSupplier);
        assertEquals(SensorReading.ZERO, reading);
    }

    @Test
    void removedBlockEntityDoesNotQuerySupplier() {
        BlockState chestState = Blocks.CHEST.defaultBlockState();
        ChestBlockEntity removed = new ChestBlockEntity(BlockPos.ZERO, chestState);
        removed.setRemoved();
        Supplier<IFluidHandler> throwingSupplier = () -> {
            throw new AssertionError("supplier must not be invoked for removed BE");
        };
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, chestState, removed, throwingSupplier);
        assertEquals(SensorReading.ZERO, reading);
    }

    @Test
    void measureTargetMaskedTargetYieldsZero() {
        ExtenderTargetResolver.Target masked = new ExtenderTargetResolver.Target(
                null, BlockPos.ZERO, Blocks.CHEST.defaultBlockState(), null, Direction.NORTH);
        SensorReading reading = SensorContainerMeasurements.measureTarget(
                SensorMeasurementKind.FLUIDOMETER, masked, BlockPos.ZERO);
        assertEquals(SensorReading.ZERO, reading);
    }

    @Test
    void measureTargetNullTargetYieldsZeroForValidKind() {
        SensorReading reading = SensorContainerMeasurements.measureTarget(
                SensorMeasurementKind.FLUIDOMETER, null, BlockPos.ZERO);
        assertEquals(SensorReading.ZERO, reading);
    }

    @Test
    void measureTargetNullLevelAndRemovedBlockEntityYieldZero() {
        BlockState chestState = Blocks.CHEST.defaultBlockState();
        ChestBlockEntity removed = new ChestBlockEntity(BlockPos.ZERO, chestState);
        removed.setRemoved();
        ExtenderTargetResolver.Target removedTarget = new ExtenderTargetResolver.Target(
                null, BlockPos.ZERO, chestState, removed, Direction.NORTH);
        SensorReading reading = SensorContainerMeasurements.measureTarget(
                SensorMeasurementKind.FLUIDOMETER, removedTarget, BlockPos.ZERO);
        assertEquals(SensorReading.ZERO, reading);
    }

    @Test
    void noBeWaterStateQueriesSupplierOnceAndUsesCapability() {
        BlockState waterState = Blocks.WATER.defaultBlockState();
        FluidHandlerFixture fixture = new FluidHandlerFixture(
                List.of(water(1000)), List.of(1000));
        int[] supplierCalls = {0};
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, waterState, null, () -> {
                    supplierCalls[0]++;
                    return fixture;
                });
        assertEquals(new SensorReading(1000, 1000), reading);
        assertEquals(1, supplierCalls[0]);
        assertEquals(1, fixture.getTanksCalls());
        assertEquals(1, fixture.getFluidInTankCalls());
        assertEquals(1, fixture.getTankCapacityCalls());
    }

    @Test
    void noBeWaterStateNullHandlerFallsBackToBlockFluid() {
        BlockState waterState = Blocks.WATER.defaultBlockState();
        int[] supplierCalls = {0};
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, waterState, null, () -> {
                    supplierCalls[0]++;
                    return null;
                });
        assertEquals(new SensorReading(1000, 0), reading);
        assertEquals(1, supplierCalls[0]);
    }

    @Test
    void nonNullHandlerWithZeroTanksIsAuthoritative() {
        BlockState waterState = Blocks.WATER.defaultBlockState();
        FluidHandlerFixture fixture = new FluidHandlerFixture(List.of(), List.of());
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, waterState, null, () -> fixture);
        assertEquals(SensorReading.ZERO, reading);
        assertEquals(1, fixture.getTanksCalls());
    }

    @Test
    void singleEmptyTankReportsCapacityAsMax() {
        BlockState waterState = Blocks.WATER.defaultBlockState();
        FluidHandlerFixture fixture = new FluidHandlerFixture(
                List.of(FluidStack.EMPTY), List.of(4000));
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.FLUIDOMETER, waterState, null, () -> fixture);
        assertEquals(new SensorReading(0, 4000), reading);
    }

    @Test
    void twoTanksWithBucketKindReportBucketMeasurement() {
        BlockState waterState = Blocks.WATER.defaultBlockState();
        FluidHandlerFixture fixture = new FluidHandlerFixture(
                List.of(water(999), water(999)), List.of(999, 999));
        SensorReading reading = SensorContainerMeasurements.measureFluidSource(
                SensorMeasurementKind.BUCKETOMETER, waterState, null, () -> fixture);
        assertEquals(new SensorReading(1, 1), reading);
    }

    @Test
    void knownSourceBlocksClassifyAcrossLevelsAndKinds() {
        Block river = Gt6Blocks.surfaceWaterBlock(
                OverworldSurfaceWaters.Kind.RIVER.blockId());
        Block ocean = Gt6Blocks.surfaceWaterBlock(
                OverworldSurfaceWaters.Kind.OCEAN.blockId());
        Block swamp = Gt6Blocks.surfaceWaterBlock(
                OverworldSurfaceWaters.Kind.SWAMP.blockId());

        List<Block> known = new ArrayList<>();
        known.add(Blocks.WATER);
        known.add(Blocks.LAVA);
        known.add(river);
        known.add(ocean);
        known.add(swamp);

        Map<ResourceLocation, Supplier<Block>> body = Gt6Blocks.fluidBodyBlocks();
        assertEquals(6, body.size(), "fluidBodyBlocks must expose exactly six suppliers");
        for (Supplier<Block> supplier : body.values()) {
            known.add(supplier.get());
        }
        assertEquals(11, known.size(), "known source block list must have eleven identities");
        assertEquals(11, new HashSet<>(known).size(),
                "known source block identities must be unique");

        int[] levels = new int[] {0, 1, 8, 15};
        for (Block block : known) {
            String id = block.toString();
            for (int level : levels) {
                BlockState state = block.defaultBlockState()
                        .setValue(LiquidBlock.LEVEL, level);
                boolean expectedSource = block == ocean
                        || block == swamp
                        || level == 0;
                int expectedFluid = expectedSource ? 1000 : 0;
                int expectedBucket = expectedSource ? 1 : 0;

                SensorReading fluid = SensorContainerMeasurements.measureBlockFluid(
                        SensorMeasurementKind.FLUIDOMETER, state);
                assertEquals(new SensorReading(expectedFluid, 0), fluid,
                        id + " FLUIDOMETER @level " + level);

                SensorReading bucket = SensorContainerMeasurements.measureBlockFluid(
                        SensorMeasurementKind.BUCKETOMETER, state);
                assertEquals(new SensorReading(expectedBucket, 0), bucket,
                        id + " BUCKETOMETER @level " + level);

                SensorReading kilo = SensorContainerMeasurements.measureBlockFluid(
                        SensorMeasurementKind.KILO_BUCKETOMETER, state);
                assertEquals(SensorReading.ZERO, kilo,
                        id + " KILO_BUCKETOMETER @level " + level);
            }
        }
    }

    private static final ResourceLocation UNKNOWN_LIQUID_ID =
            ResourceLocation.fromNamespaceAndPath("gt6modern_test", "b04_unrecognized_water");

    @net.neoforged.fml.common.EventBusSubscriber(
            modid = "gt6modern",
            bus = net.neoforged.fml.common.EventBusSubscriber.Bus.MOD)
    public static final class UnknownLiquidFixture {
        @net.neoforged.bus.api.SubscribeEvent
        public static void register(net.neoforged.neoforge.registries.RegisterEvent event) {
            event.register(
                    Registries.BLOCK,
                    UNKNOWN_LIQUID_ID,
                    () -> new LiquidBlock(
                            Fluids.WATER,
                            BlockBehaviour.Properties.of()
                                    .replaceable()
                                    .liquid()
                                    .noLootTable()));
        }
    }

    @Test
    void unknownBlocksAreNotFluidSources() {
        Block fixtureBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(UNKNOWN_LIQUID_ID);
        assertEquals(UNKNOWN_LIQUID_ID, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(fixtureBlock));
        org.junit.jupiter.api.Assertions.assertTrue(fixtureBlock instanceof LiquidBlock);
        org.junit.jupiter.api.Assertions.assertTrue(
                fixtureBlock.defaultBlockState().getFluidState().isSource());

        HashSet<Block> known = new HashSet<>();
        known.add(Blocks.WATER);
        known.add(Blocks.LAVA);
        known.add(Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.OCEAN.blockId()));
        known.add(Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.RIVER.blockId()));
        known.add(Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.SWAMP.blockId()));
        for (Supplier<Block> supplier : Gt6Blocks.fluidBodyBlocks().values()) {
            known.add(supplier.get());
        }
        assertEquals(11, known.size());
        org.junit.jupiter.api.Assertions.assertFalse(known.contains(fixtureBlock));

        java.util.Set<Block> registeredLiquids = new java.util.LinkedHashSet<>();
        for (Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            if (block instanceof LiquidBlock) {
                registeredLiquids.add(block);
            }
        }
        HashSet<Block> expected = new HashSet<>(known);
        expected.add(fixtureBlock);
        assertEquals(expected, registeredLiquids);

        ArrayList<BlockState> negativeStates = new ArrayList<>();
        negativeStates.add(Blocks.AIR.defaultBlockState());
        negativeStates.add(Blocks.KELP.defaultBlockState());
        negativeStates.add(Blocks.SEAGRASS.defaultBlockState());
        negativeStates.add(Blocks.BUBBLE_COLUMN.defaultBlockState());
        negativeStates.add(Blocks.OAK_SLAB.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, Boolean.TRUE));
        negativeStates.add(fixtureBlock.defaultBlockState());

        for (BlockState state : negativeStates) {
            for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
                if (kind != SensorMeasurementKind.FLUIDOMETER
                        && kind != SensorMeasurementKind.BUCKETOMETER
                        && kind != SensorMeasurementKind.KILO_BUCKETOMETER) {
                    continue;
                }
                SensorReading reading = SensorContainerMeasurements.measureBlockFluid(kind, state);
                assertEquals(SensorReading.ZERO, reading, "state=" + state + " kind=" + kind);
            }
        }
    }

    @Test
    void nonItemKindsRejectedBeforeSources() {
        for (SensorMeasurementKind kind : SensorMeasurementKind.values()) {
            if (!kind.isItemFamily()) {
                assertThrows(IllegalArgumentException.class,
                    () -> SensorContainerMeasurements.measureInventorySource(kind, null, () -> {
                        throw new AssertionError("supplier must not be invoked");
                    }));
                assertThrows(IllegalArgumentException.class,
                    () -> SensorContainerMeasurements.measureEnderGarbageDump(kind, null, null, 0));
            }
        }
    }

    @Test
    void pendingOrRemovedInventoryNeverQueriesCapability() {
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.parse("minecraft:chests/simple_dungeon"));

        var pending = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        pending.setLootTable(key);
        pending.setLootTableSeed(42L);

        Supplier<IItemHandler> throwing = () -> {
            throw new AssertionError("capability must not be queried");
        };

        for (SensorMeasurementKind kind : List.of(
                SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measureInventorySource(kind, pending, throwing));
            assertEquals(key, pending.getLootTable());
            assertEquals(42L, pending.getLootTableSeed());
        }

        var removed = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        removed.setRemoved();
        for (SensorMeasurementKind kind : List.of(
                SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measureInventorySource(kind, removed, throwing));
        }

        var target = new ExtenderTargetResolver.Target(
            null, BlockPos.ZERO, Blocks.CHEST.defaultBlockState(), null, Direction.NORTH);
        for (SensorMeasurementKind kind : List.of(
                SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            assertEquals(SensorReading.ZERO,
                SensorContainerMeasurements.measureTarget(kind, target, BlockPos.ZERO));
        }
    }

    @Test
    void nullablePhysicalIdentityPreservesOriginalFacade() {
        SensorMeasurementKind[] kinds = {SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER};
        int[] expectedValues = {30, 2};
        int[] expectedMaxes = {81, 3};
        for (int i = 0; i < kinds.length; i++) {
            SensorMeasurementKind kind = kinds[i];
            SensorReading expected = new SensorReading(expectedValues[i], expectedMaxes[i]);

            for (int pass = 0; pass < 2; pass++) {
                BlockEntity terminal = pass == 0 ? null
                        : new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
                CountingItems items = new CountingItems(
                        List.of(new ItemStack(Items.STONE, 10), new ItemStack(Items.DIRT, 20), ItemStack.EMPTY),
                        List.of(1, 16, 64));
                int[] supplierCalls = new int[1];
                SensorReading actual = SensorContainerMeasurements.measureInventorySource(
                        kind, terminal, () -> {
                            supplierCalls[0]++;
                            return items;
                        });
                assertEquals(expected, actual);
                assertEquals(1, supplierCalls[0]);
                assertEquals(1, items.slotCalls);
            }

            assertEquals(SensorReading.ZERO,
                    SensorContainerMeasurements.measureInventorySource(kind, null, () -> null));
        }
    }

    static final class CountingItems implements IItemHandler {
        private final List<ItemStack> stacks;
        private final List<Integer> limits;
        int slotCalls;

        CountingItems(List<ItemStack> stacks, List<Integer> limits) {
            this.stacks = stacks;
            this.limits = limits;
        }

        @Override
        public int getSlots() {
            slotCalls++;
            return stacks.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return stacks.get(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return limits.get(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            throw new AssertionError("read-only");
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            throw new AssertionError("read-only");
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            throw new AssertionError("read-only");
        }
    }

    static EnderGarbageItemPool newDumpPool() {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        pool.deposit(new ItemStack(Items.STONE), Integer.MAX_VALUE);
        pool.deposit(new ItemStack(Items.DIRT), Integer.MAX_VALUE);
        pool.deposit(new ItemStack(Items.SNOWBALL), 3);
        pool.extractItem(2, 3, false);
        pool.deposit(new ItemStack(Items.IRON_SWORD), 1);
        return pool;
    }

    static final class DumpRouteHandler implements IItemHandler {
        private final EnderGarbageItemPool pool;
        private final List<Integer> hiddenSlots;
        final List<Integer> stackReads = new ArrayList<>();
        final List<Integer> limitReads = new ArrayList<>();

        DumpRouteHandler(EnderGarbageItemPool pool, List<Integer> hiddenSlots) {
            this.pool = pool;
            this.hiddenSlots = hiddenSlots;
        }

        @Override
        public int getSlots() {
            return pool.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            stackReads.add(slot);
            if (hiddenSlots.contains(slot)) {
                return ItemStack.EMPTY;
            }
            return pool.getStackInSlot(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            limitReads.add(slot);
            return pool.getSlotLimit(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            throw new AssertionError("insertItem");
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            throw new AssertionError("extractItem");
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            throw new AssertionError("isItemValid");
        }
    }

    private static void assertDumpQuantitiesUnchanged(EnderGarbageItemPool pool) {
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(0));
        assertEquals(Integer.MAX_VALUE, pool.getQuantityInSlot(1));
        assertEquals(0, pool.getQuantityInSlot(2));
        assertEquals(1, pool.getQuantityInSlot(3));
    }

    @Test
    void dumpFullQuantitiesUseLongAndPreserveTombstoneLimits() {
        EnderGarbageItemPool itemometerPool = newDumpPool();
        DumpRouteHandler itemometerRoute = new DumpRouteHandler(itemometerPool, List.of());
        SensorReading itemometerReading = SensorContainerMeasurements.measureEnderGarbageDump(
                SensorMeasurementKind.ITEMOMETER, itemometerPool, itemometerRoute, 4);
        assertEquals(new SensorReading(4294967295L, 145L), itemometerReading);
        assertEquals(List.of(0, 1, 3), itemometerRoute.stackReads);
        assertEquals(List.of(0, 1, 2, 3), itemometerRoute.limitReads);

        EnderGarbageItemPool stackometerPool = newDumpPool();
        DumpRouteHandler stackometerRoute = new DumpRouteHandler(stackometerPool, List.of());
        SensorReading stackometerReading = SensorContainerMeasurements.measureEnderGarbageDump(
                SensorMeasurementKind.STACKOMETER, stackometerPool, stackometerRoute, 4);
        assertEquals(new SensorReading(3L, 4L), stackometerReading);
        assertEquals(List.of(0, 1, 3), stackometerRoute.stackReads);
        assertEquals(List.of(), stackometerRoute.limitReads);

        assertDumpQuantitiesUnchanged(itemometerPool);
        assertDumpQuantitiesUnchanged(stackometerPool);
    }

    @Test
    void dumpHiddenEntryDoesNotContributeQuantityAndKeepsNativeLimits() {
        for (SensorMeasurementKind kind : List.of(SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            EnderGarbageItemPool pool = newDumpPool();
            DumpRouteHandler route = new DumpRouteHandler(pool, List.of(1));
            SensorReading expected = kind == SensorMeasurementKind.ITEMOMETER
                    ? new SensorReading(2147483648L, 145L)
                    : new SensorReading(2L, 4L);

            SensorReading actual = SensorContainerMeasurements.measureEnderGarbageDump(kind, pool, route, 4);

            assertEquals(expected, actual);
            assertEquals(List.of(0, 1, 3), route.stackReads);
            if (kind == SensorMeasurementKind.ITEMOMETER) {
                assertEquals(List.of(0, 1, 2, 3), route.limitReads);
            } else {
                assertEquals(List.of(), route.limitReads);
            }
            assertDumpQuantitiesUnchanged(pool);
        }
    }

    @Test
    void dumpSparseCursorHonoursSavedSlotUpperBound() {
        for (SensorMeasurementKind kind : List.of(SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            EnderGarbageItemPool pool = newDumpPool();
            DumpRouteHandler route = new DumpRouteHandler(pool, List.of());
            SensorReading expected = kind == SensorMeasurementKind.ITEMOMETER
                    ? new SensorReading(Integer.MAX_VALUE, 64L)
                    : new SensorReading(1L, 1L);

            SensorReading actual = SensorContainerMeasurements.measureEnderGarbageDump(kind, pool, route, 1);

            assertEquals(expected, actual);
            assertEquals(List.of(0), route.stackReads);
            if (kind == SensorMeasurementKind.ITEMOMETER) {
                assertEquals(List.of(0), route.limitReads);
            } else {
                assertEquals(List.of(), route.limitReads);
            }
            assertDumpQuantitiesUnchanged(pool);
        }
    }

    @Test
    void dumpZeroSlotsAndNullFacadeReturnZeroWithoutHandlerReads() {
        for (SensorMeasurementKind kind : List.of(SensorMeasurementKind.ITEMOMETER, SensorMeasurementKind.STACKOMETER)) {
            SensorReading zero = new SensorReading(0L, 0L);

            DumpRouteHandler nullPoolRoute = new DumpRouteHandler(null, List.of());
            assertEquals(zero, SensorContainerMeasurements.measureEnderGarbageDump(kind, null, nullPoolRoute, 0));
            assertEquals(List.of(), nullPoolRoute.stackReads);
            assertEquals(List.of(), nullPoolRoute.limitReads);

            EnderGarbageItemPool pool = newDumpPool();
            assertEquals(zero, SensorContainerMeasurements.measureEnderGarbageDump(kind, pool, null, 4));
            assertDumpQuantitiesUnchanged(pool);
        }
    }
}
