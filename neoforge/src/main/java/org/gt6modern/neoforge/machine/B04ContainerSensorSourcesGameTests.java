// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.worldgen.OverworldSurfaceWaters;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 real container-source operating evidence. Matrices explicitly invoke the
 * normal production sensor tick; only the pending-loot ring/lamp case relies on
 * natural world ticking. Dump lifecycle hooks below are synchronous active-owner
 * gates, not physical unload evidence. Each Dump fixture owns UUID-tagged entries
 * and preserves the pre-existing overworld-global pool.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ContainerSensorSourcesGameTests {

    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    public static final BlockPos SENSOR = new BlockPos(3, 3, 4);
    public static final BlockPos RELAY = new BlockPos(3, 3, 3);
    public static final BlockPos SOURCE = new BlockPos(3, 3, 2);

    private static final int ID_DRUM = 32067;
    private static final int SENSOR_ITEM = 31004;
    private static final int SENSOR_STACK = 31005;
    private static final int SENSOR_MB = 31006;
    private static final int SENSOR_BUCKET = 31007;
    private static final int SENSOR_KILO = 31022;

    private static final Direction[] ALL_DIRECTIONS = {
        Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN
    };

    private static Block catalogBlock(int id) {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(id).stream()
            .findFirst().orElseThrow(() -> new GameTestAssertException(
                "no catalog machine for legacy id " + id));
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        if (block == null) {
            throw new GameTestAssertException("catalog block unresolved for legacy id " + id);
        }
        return block;
    }

    private static MachineBlockEntity place(GameTestHelper helper, BlockPos pos, int id) {
        helper.setBlock(pos, Blocks.AIR);
        Block block = catalogBlock(id);
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        }
        helper.setBlock(pos, state);
        if (!(helper.getBlockEntity(pos) instanceof MachineBlockEntity be)) {
            throw new GameTestAssertException("no MachineBlockEntity placed at " + pos + " id " + id);
        }
        return be;
    }

    private static MachineBlockEntity sensor(GameTestHelper helper, BlockPos pos, int id, Direction input) {
        MachineBlockEntity be = place(helper, pos, id);
        Direction display = input == Direction.EAST ? Direction.SOUTH : Direction.EAST;
        be.setSensorFacings(display, input);
        SensorState state = be.sensorState();
        require(state != null, "sensor runtime missing for id " + id);
        state.setAveragingLength(3);
        while (state.mode() != SensorMode.DISPLAY) {
            state.cycleMode();
        }
        return be;
    }

    private static MachineBlockEntity relay(GameTestHelper helper, BlockPos pos, int id,
                                            Direction front, Direction second) {
        MachineBlockEntity be = place(helper, pos, id);
        Object runtime = be.extender();
        require(runtime != null, "relay runtime missing for id " + id);
        be.extender().setFront(front);
        be.extender().setSecond(second);
        return be;
    }

    private static void sample(GameTestHelper helper, MachineBlockEntity be) {
        long oldTicks = be.observedServerTicks();
        int oldIndex = be.sensorState().averagingIndex();
        int length = be.sensorState().averagingLength();
        require(length > 1, "averagingLength must be > 1");
        MachineBlockEntity.serverTick(helper.getLevel(), be.getBlockPos(), be.getBlockState(), be);
        require(be.observedServerTicks() == oldTicks + 1, "observedServerTicks must advance by exactly 1");
        require(be.sensorState().averagingIndex() == (oldIndex + 1) % length, "averagingIndex must advance modulo averagingLength");
        require(!be.sensorIsPostTickMeasurement(), "measurement must be taken before post-tick");
    }

    private static void expect(MachineBlockEntity sensor, long value, long max, String label) {
        Optional<SensorReading> optional = sensor.sensorReading();
        if (optional.isEmpty()) {
            throw new GameTestAssertException(label + ": supported sensor must expose a reading");
        }
        SensorReading reading = optional.get();
        require(reading.value() == value,
            label + ": reading value must be " + value + ", saw " + reading.value());
        require(reading.max() == max,
            label + ": reading max must be " + max + ", saw " + reading.max());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void shutter(MachineBlockEntity host, boolean closed) {
        if (closed) {
            host.attachments().install(
                org.gt6modern.core.attachment.AttachmentSide.SOUTH,
                org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment().withState(
                    org.gt6modern.core.attachment.AttachmentFields.of(
                        org.gt6modern.core.attachment.covers.ShutterCoverBehavior.MODE_FIELD,
                        "inverted")));
        } else {
            host.attachments().remove(org.gt6modern.core.attachment.AttachmentSide.SOUTH);
        }
        host.invalidateCapabilities();
    }

    private static void clearCross(GameTestHelper helper) {
        for (int x = 2; x <= 4; x++) {
            for (int y = 2; y <= 4; y++) {
                for (int z = 2; z <= 4; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    private static CompoundTag snapshot(GameTestHelper helper, BlockPos pos) {
        BlockEntity be = helper.getBlockEntity(pos);
        require(be != null, "no block entity at " + pos + " for snapshot");
        return be.saveWithoutMetadata(helper.getLevel().registryAccess()).copy();
    }

// Synchronous normal production tick matrix: run each route x input x sensor combination in one batch.
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void fiveSensorDirectAndEightRelayMatrix(GameTestHelper helper) {
        int[] routes = {0, 30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755};
        for (Direction input : ALL_DIRECTIONS) {
            for (int route : routes) {
                runItemMatrix(helper, input, route);
                runFluidMatrix(helper, input, route);
            }
        }
        helper.succeed();
    }

    private static void runItemMatrix(GameTestHelper helper, Direction input, int route) {
        clearCross(helper);

        BlockPos center = RELAY;
        BlockPos sensorPos = center.relative(input.getOpposite());
        BlockPos sourcePos = route == 0 ? center : center.relative(input);

        helper.setBlock(sourcePos, Blocks.CHEST);
        BlockEntity sourceBe = helper.getBlockEntity(sourcePos);
        require(sourceBe instanceof Container, "chest source at " + sourcePos + " is not a Container");
        Container container = (Container) sourceBe;
        container.setItem(0, new ItemStack(Blocks.STONE.asItem(), 64));
        container.setItem(1, new ItemStack(Blocks.STONE.asItem(), 63));
        container.setItem(2, new ItemStack(Blocks.STONE.asItem(), 1));

        if (route != 0) {
            relay(helper, center, route, input, input.getOpposite());
        }

        CompoundTag before = snapshot(helper, sourcePos);
        BlockState stateBefore = helper.getBlockState(sourcePos);
        FluidState fluidBefore = helper.getBlockState(sourcePos).getFluidState();

        String tag = "item route=" + route + " input=" + input;

        boolean supported = route != 30001 && route != 30501;

        int[] ids = {SENSOR_ITEM, SENSOR_STACK};
        long[] values = {128L, 3L};
        for (int i = 0; i < ids.length; i++) {
            MachineBlockEntity sensorBe = sensor(helper, sensorPos, ids[i], input);
            for (int repeat = 0; repeat < 3; repeat++) {
                sample(helper, sensorBe);
                long expected = supported ? values[i] : 0L;
                long max = supported
                    ? (i == 0
                        ? (long) container.getContainerSize() * container.getMaxStackSize()
                        : (long) container.getContainerSize())
                    : 0L;
                expect(sensorBe, expected, max, tag + " sensor=" + ids[i]);
                require(before.equals(snapshot(helper, sourcePos)),
                    tag + ": source NBT mutated after sensor " + ids[i]);
                require(stateBefore.equals(helper.getBlockState(sourcePos)),
                    tag + ": source BlockState mutated after sensor " + ids[i]);
                require(fluidBefore.equals(helper.getBlockState(sourcePos).getFluidState()),
                    tag + ": source FluidState mutated after sensor " + ids[i]);
            }
        }
    }

    private static void runFluidMatrix(GameTestHelper helper, Direction input, int route) {
        clearCross(helper);

        BlockPos center = RELAY;
        BlockPos sensorPos = center.relative(input.getOpposite());
        BlockPos sourcePos = route == 0 ? center : center.relative(input);
        Direction access = input.getOpposite();

        helper.setBlock(sourcePos, Blocks.AIR);
        helper.setBlock(sourcePos, catalogBlock(ID_DRUM));

        if (route != 0) {
            relay(helper, center, route, input, input.getOpposite());
        }

        IFluidHandler handler = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, helper.absolutePos(sourcePos), access);
        require(handler != null, "drum exposes no fluid handler route=" + route);
        int capacity = handler.getTankCapacity(0);
        require(capacity > 0, "drum capacity must be positive, saw " + capacity);
        int filled = handler.fill(new FluidStack(Fluids.WATER, 1999999), IFluidHandler.FluidAction.EXECUTE);
        require(filled == 1999999,
            "drum accepted " + filled + " mB, expected 1999999");

        CompoundTag before = snapshot(helper, sourcePos);
        BlockState stateBefore = helper.getBlockState(sourcePos);
        FluidState fluidBefore = helper.getBlockState(sourcePos).getFluidState();

        String tag = "fluid route=" + route + " input=" + input;

        boolean supported = route != 30000 && route != 30500;

        int[] ids = {SENSOR_MB, SENSOR_BUCKET, SENSOR_KILO};
        long[] divisors = {1L, 1000L, 1_000_000L};
        for (int i = 0; i < ids.length; i++) {
            MachineBlockEntity sensorBe = sensor(helper, sensorPos, ids[i], input);
            long expected = supported ? filled / divisors[i] : 0L;
            long max = supported ? capacity / divisors[i] : 0L;
            for (int repeat = 0; repeat < 3; repeat++) {
                sample(helper, sensorBe);
                expect(sensorBe, expected, max, tag + " sensor=" + ids[i]);
                require(before.equals(snapshot(helper, sourcePos)),
                    tag + ": source NBT mutated after sensor " + ids[i]);
                require(stateBefore.equals(helper.getBlockState(sourcePos)),
                    tag + ": source BlockState mutated after sensor " + ids[i]);
                require(fluidBefore.equals(helper.getBlockState(sourcePos).getFluidState()),
                    tag + ": source FluidState mutated after sensor " + ids[i]);
            }
        }
    }

    static void assertFluidState(GameTestHelper helper, BlockState sourceState, int route, long mb, long buckets, long kilos) {
        clearCross(helper);
        BlockPos actualSource = route == 0 ? RELAY : SOURCE;
        if (route != 0) {
            relay(helper, RELAY, route, Direction.NORTH, Direction.SOUTH);
        }
        long[] expected = new long[]{mb, buckets, kilos};
        int[] ids = new int[]{31006, 31007, 31022};
        for (int i = 0; i < ids.length; i++) {
            MachineBlockEntity sensorBe = sensor(helper, SENSOR, ids[i], Direction.NORTH);
            helper.getLevel().setBlock(helper.absolutePos(actualSource), sourceState, Block.UPDATE_CLIENTS);
            BlockState capturedState = helper.getLevel().getBlockState(helper.absolutePos(actualSource));
            net.minecraft.world.level.material.FluidState capturedFluid = capturedState.getFluidState();
            net.minecraft.nbt.CompoundTag capturedNbt = null;
            net.minecraft.world.level.block.entity.BlockEntity capturedBe = helper.getLevel().getBlockEntity(helper.absolutePos(actualSource));
            if (capturedBe != null) {
                capturedNbt = capturedBe.saveWithoutMetadata(helper.getLevel().registryAccess());
            }
            require(capturedState.equals(sourceState), "captured state mismatch for sensor " + ids[i]);
            for (int rep = 0; rep < 3; rep++) {
                sample(helper, sensorBe);
                expect(sensorBe, expected[i], 0, "sensor " + ids[i]);
                require(helper.getLevel().getBlockState(helper.absolutePos(actualSource)).equals(capturedState), "state changed sensor " + ids[i]);
                require(helper.getLevel().getBlockState(helper.absolutePos(actualSource)).getFluidState().equals(capturedFluid), "fluid changed sensor " + ids[i]);
                net.minecraft.world.level.block.entity.BlockEntity afterBe = helper.getLevel().getBlockEntity(helper.absolutePos(actualSource));
                if (capturedNbt == null) {
                    require(afterBe == null, "unexpected BE sensor " + ids[i]);
                } else {
                    require(afterBe != null, "missing BE sensor " + ids[i]);
                    require(capturedNbt.equals(afterBe.saveWithoutMetadata(helper.getLevel().registryAccess())), "NBT changed sensor " + ids[i]);
                }
                if (sourceState.is(Blocks.CHEST)) {
                    require(afterBe != null, "chest BE null sensor " + ids[i]);
                }
            }
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void exactElevenFluidBlockIdentitiesAndStates(GameTestHelper helper) {
        ArrayList<Block> identities = new ArrayList<>();
        identities.add(Blocks.WATER);
        identities.add(Blocks.LAVA);
        identities.add(Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.RIVER.blockId()));
        identities.add(Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.OCEAN.blockId()));
        identities.add(Gt6Blocks.surfaceWaterBlock(OverworldSurfaceWaters.Kind.SWAMP.blockId()));

        Map<ResourceLocation, Supplier<Block>> map = Gt6Blocks.fluidBodyBlocks();
        require(map.size() == 6, "fluid body map size");
        List<String> paths = List.of("liquid_extra_heavy_oil", "liquid_heavy_oil", "liquid_medium_oil",
                "liquid_light_oil", "gas_natural_gas", "watergeothermal");
        for (String p : paths) {
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath("gt6modern", p);
            Supplier<Block> sup = map.get(key);
            require(sup != null, "fluid body key " + p);
            identities.add(sup.get());
        }
        require(identities.size() == 11, "eleven identities");
        for (Block b : identities) {
            require(b instanceof LiquidBlock, "LiquidBlock " + b);
            require(b.defaultBlockState().hasProperty(LiquidBlock.LEVEL), "LEVEL property");
        }
        // D169 spring modern source 1000 differs pinned 2000, finite not restored
        int[] levels = {0, 1, 7, 8, 15};
        int[] routes = {0, 30255, 30755};
        for (int index = 0; index < 11; index++) {
            for (int level : levels) {
                for (int route : routes) {
                    Block block = identities.get(index);
                    BlockState state = block.defaultBlockState().setValue(LiquidBlock.LEVEL, level);
                    boolean positive = (level == 0 || index == 3 || index == 4);
                    assertFluidState(helper, state, route,
                            positive ? 1000 : 0, positive ? 1 : 0, 0);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void nonFluidWaterStatesAndEmptyTankPriority(GameTestHelper helper) {
        List<BlockState> states = new ArrayList<>();
        states.add(Blocks.AIR.defaultBlockState());
        states.add(Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        states.add(Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        states.add(Blocks.KELP.defaultBlockState());
        for (BlockState state : states) {
            require(state.is(Blocks.AIR) || state.getFluidState().isSource(), "nonfluid source check");
            for (int route : new int[] {0, 30255, 30755}) {
                assertFluidState(helper, state, route, 0, 0, 0);
            }
        }
        for (int id : new int[] {30001, 30002, 30501, 30502}) {
            clearCross(helper);
            MachineBlockEntity be = relay(helper, RELAY, id, Direction.NORTH, Direction.SOUTH);
            helper.setBlock(SOURCE, Blocks.WATER);
            var fh = be.fluidHandler(Direction.SOUTH);
            require(fh != null && fh.getTanks() == 0, "empty tank id " + id);
            for (int sensorId : new int[] {31006, 31007, 31022}) {
                MachineBlockEntity beSensor = sensor(helper, SENSOR, sensorId, Direction.NORTH);
                sample(helper, beSensor);
                expect(beSensor, 0, 0, "sensor " + sensorId + " relay " + id);
                sample(helper, beSensor);
                expect(beSensor, 0, 0, "sensor " + sensorId + " relay " + id);
                sample(helper, beSensor);
                expect(beSensor, 0, 0, "sensor " + sensorId + " relay " + id);
            }
        }
        for (int route : new int[] {30255, 30755}) {
            assertFluidState(helper, Blocks.WATER.defaultBlockState(), route, 1000, 1, 0);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void dumpFullQuantitySparseLimitsAndGates(GameTestHelper helper) {
        exerciseDumpFullQuantitySparseLimitsAndGates(helper);
        helper.succeed();
    }

    private static void exerciseDumpFullQuantitySparseLimitsAndGates(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        EnderGarbageItemPool pool = EnderGarbageItemPool.get(level);

        int oldSlots = pool.getSlots();
        long oldQuantity = 0L;
        long oldLimit = 0L;
        int oldActive = 0;
        int[] oldQ = new int[oldSlots];
        int[] oldLim = new int[oldSlots];
        for (int s = 0; s < oldSlots; s++) {
            int q = pool.getQuantityInSlot(s);
            int lim = pool.getSlotLimit(s);
            oldQ[s] = q;
            oldLim[s] = lim;
            oldQuantity += (long) q;
            oldLimit += (long) lim;
            if (q > 0) {
                oldActive++;
            }
        }

        java.util.UUID prefix = java.util.UUID.randomUUID();
        java.util.List<Integer> ownSlots = new java.util.ArrayList<>();
        java.util.List<net.minecraft.world.item.ItemStack> stacks = new java.util.ArrayList<>();
        int[] limits = new int[]{16, 1, 64, 1, 16, 64};
        int[] deposits = new int[]{1, 1, 1, 3, 33, 1000};

        try {
            for (int i = 0; i < limits.length; i++) {
                int before = pool.getSlots();
                net.minecraft.world.item.ItemStack stack = makeDumpEntry(prefix.toString(), i, limits[i]);
                helper.assertTrue(stack.getCount() == 1, "created stack count must be 1 at index " + i);
                int slot = pool.getSlots();
                ownSlots.add(slot);
                stacks.add(stack);
                boolean ok = pool.deposit(stack, deposits[i]);
                helper.assertTrue(ok, "deposit should succeed at index " + i);
                helper.assertTrue(pool.getSlots() == before + 1, "getSlots should increase by one at index " + i);
            }

            helper.assertTrue(stacks.size() == 6, "must have 6 own stacks");
            for (int i = 0; i < 3; i++) {
                net.minecraft.world.item.ItemStack extracted = pool.extractItem(ownSlots.get(i), 1, false);
                helper.assertTrue(extracted != null && !extracted.isEmpty(), "extract 1 should produce non-empty at index " + i);
            }

            net.minecraft.world.item.ItemStack resurrect = stacks.get(0);
            boolean revOk = pool.deposit(resurrect, 7);
            helper.assertTrue(revOk, "resurrect deposit should succeed");
            helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(0)) == 7, "first own slot quantity must be 7");

            helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(1)) == 0, "second own slot quantity must be 0");
            helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(2)) == 0, "third own slot quantity must be 0");
            helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(5)) == 1000, "last own slot quantity must be 1000");

            net.minecraft.world.item.ItemStack lastStack = pool.getStackInSlot(ownSlots.get(5));
            helper.assertTrue(lastStack.getCount() == 64, "last own slot public display count must be 64");

            helper.assertTrue(pool.getStackInSlot(ownSlots.get(3)).getCount() == 1, "active limit 1 should display count 1");
            helper.assertTrue(pool.getSlotLimit(ownSlots.get(3)) == 1, "active limit 1 should display 1");
            helper.assertTrue(pool.getStackInSlot(ownSlots.get(4)).getCount() == 16, "active limit 16 should display count 16");
            helper.assertTrue(pool.getSlotLimit(ownSlots.get(4)) == 16, "limit 16 should display 16");

            for (int i = 0; i < stacks.size(); i++) {
                helper.assertTrue(stacks.get(i).getCount() == 1, "input stack count must remain 1 at index " + i);
            }

            long newQuantity = 0L;
            long newLimit = 0L;
            int newActive = 0;
            for (int s = 0; s < pool.getSlots(); s++) {
                int q = pool.getQuantityInSlot(s);
                newQuantity += (long) q;
                newLimit += (long) pool.getSlotLimit(s);
                if (q > 0) {
                    newActive++;
                }
            }
            helper.assertTrue(newQuantity == oldQuantity + 1043L, "total quantity must be oldQuantity + 1043");
            helper.assertTrue(newActive == oldActive + 4, "active count must be oldActive + 4");
            helper.assertTrue(newLimit == oldLimit + 162L, "total limit must be oldLimit + 162");
            helper.assertTrue(pool.getSlots() == oldSlots + 6, "all slots must be oldSlots + 6");

            int[] routeIDs = new int[]{0, 30255, 30755, 30000, 30002, 30500, 30502};
            for (int r = 0; r < routeIDs.length; r++) {
                assertDumpRoute(helper, routeIDs[r], pool, oldQuantity + 1043L, oldLimit + 162L, oldActive + 4L, oldSlots + 6L);
                helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(0)) == 7, "route " + routeIDs[r] + " first own slot quantity must stay 7");
                helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(1)) == 0, "route " + routeIDs[r] + " second own slot quantity must stay 0");
                helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(2)) == 0, "route " + routeIDs[r] + " third own slot quantity must stay 0");
                helper.assertTrue(pool.getQuantityInSlot(ownSlots.get(5)) == 1000, "route " + routeIDs[r] + " last own slot quantity must stay 1000");
                helper.assertTrue(pool.getSlotLimit(ownSlots.get(1)) == 1, "route " + routeIDs[r] + " active limit must stay 1");
                helper.assertTrue(pool.getSlotLimit(ownSlots.get(4)) == 16, "route " + routeIDs[r] + " limit 16 must stay 16");
            }

        } finally {
            for (int i = 0; i < ownSlots.size(); i++) {
                int slot = ownSlots.get(i);
                while (pool.getQuantityInSlot(slot) > 0) {
                    net.minecraft.world.item.ItemStack out = pool.extractItem(slot, Integer.MAX_VALUE, false);
                    helper.assertTrue(out != null && !out.isEmpty(), "cleanup extract must produce non-empty");
                }
            }

            for (int s = 0; s < oldSlots; s++) {
                helper.assertTrue(pool.getQuantityInSlot(s) == oldQ[s], "old slot quantity must be preserved at slot " + s);
                helper.assertTrue(pool.getSlotLimit(s) == oldLim[s], "old slot limit must be preserved at slot " + s);
            }
        }
    }

    private static net.minecraft.world.item.ItemStack makeDumpEntry(String prefix, int index, int limit) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE, 1);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(prefix + index));
        stack.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, limit);
        return stack;
    }

    private static void assertDumpRoute(GameTestHelper helper, int route, EnderGarbageItemPool pool, long itemValue, long itemMax, long stackValue, long stackMax) {
        clearCross(helper);
        BlockPos sourcePos = route == 0 ? RELAY : SOURCE;
        helper.setBlock(sourcePos.below(2), Blocks.STONE.defaultBlockState());
        helper.setBlock(sourcePos.below(), Blocks.RAIL.defaultBlockState());
        var source = place(helper, sourcePos, 32710);
        MachineBlockEntity relayBe = route == 0 ? null : relay(helper, RELAY, route, Direction.NORTH, Direction.SOUTH);
        CompoundTag poolNBT = pool.save(new CompoundTag(), helper.getLevel().registryAccess());
        boolean poolDirty = pool.isDirty();

        try {
            for (int sensorId : new int[] { 31004, 31005 }) {
                long value = sensorId == 31004 ? itemValue : stackValue;
                long max = sensorId == 31004 ? itemMax : stackMax;
                var sensor = sensor(helper, SENSOR, sensorId, Direction.NORTH);
                CompoundTag base = source.saveWithoutMetadata(helper.getLevel().registryAccess());

                for (int i = 0; i < 3; i++) {
                    sample(helper, sensor);
                    expect(sensor, value, max, "route" + route + " sensor" + sensorId + " sample" + i);
                    require(source.saveWithoutMetadata(helper.getLevel().registryAccess()).equals(base), "source NBT changed at sensor" + sensorId);
                }

                shutter(source, true);
                CompoundTag closed = source.saveWithoutMetadata(helper.getLevel().registryAccess());
                sample(helper, sensor);
                expect(sensor, 0, 0, "route" + route + " sensor" + sensorId + " closed");
                require(source.saveWithoutMetadata(helper.getLevel().registryAccess()).equals(closed), "source NBT changed while closed");
                shutter(source, false);
                sample(helper, sensor);
                expect(sensor, value, max, "route" + route + " sensor" + sensorId + " reopened");

                if (relayBe != null) {
                    shutter(relayBe, true);
                    sample(helper, sensor);
                    if (route == 30255 || route == 30755) {
                        expect(sensor, value, max, "route" + route + " sensor" + sensorId + " transparent closed");
                    } else {
                        expect(sensor, 0, 0, "route" + route + " sensor" + sensorId + " relay closed");
                    }
                    shutter(relayBe, false);
                    sample(helper, sensor);
                    expect(sensor, value, max, "route" + route + " sensor" + sensorId + " relay reopened");
                }

                IItemHandler cached = source.itemHandler(Direction.SOUTH);
                require(cached != null, "source south handler null at sensor" + sensorId);

                source.onChunkUnloaded();
                require(cached.getSlots() == 0, "cached slots after chunk unload at sensor" + sensorId);
                sample(helper, sensor);
                expect(sensor, 0, 0, "route" + route + " sensor" + sensorId + " after unload");
                source.clearRemoved();
                sample(helper, sensor);
                expect(sensor, value, max, "route" + route + " sensor" + sensorId + " after clearRemoved");

                source.setRemoved();
                require(source.isRemoved(), "source not removed at sensor" + sensorId);
                require(cached.getSlots() == 0, "cached slots after setRemoved at sensor" + sensorId);
                sample(helper, sensor);
                expect(sensor, 0, 0, "route" + route + " sensor" + sensorId + " after setRemoved");
                source.clearRemoved();
                sample(helper, sensor);
                expect(sensor, value, max, "route" + route + " sensor" + sensorId + " after remove clearRemoved");

                require(pool.save(new CompoundTag(), helper.getLevel().registryAccess()).equals(poolNBT), "pool NBT changed at sensor" + sensorId);
                require(pool.isDirty() == poolDirty, "pool dirty changed at sensor" + sensorId);
            }
        } finally {
            source.clearRemoved();
            shutter(source, false);
            if (relayBe != null) {
                shutter(relayBe, false);
            }
            helper.setBlock(sourcePos, Blocks.AIR.defaultBlockState());
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void singleChestAndBarrelLootOnlyAfterNormalOpen(GameTestHelper helper) {
        clearCross(helper);
        Block[] blocks = new Block[]{Blocks.CHEST, Blocks.BARREL};
        int[] routes = new int[]{0, 30255, 30755, 30000, 30002, 30500, 30502};
        int[] sensors = new int[]{31004, 31005};
        for (Block block : blocks) {
            for (int route : routes) {
                for (int sensorId : sensors) {
                    clearCross(helper);
                    BlockPos actualSource = route == 0 ? RELAY : SOURCE;
                    helper.setBlock(actualSource, Blocks.AIR);
                    helper.setBlock(actualSource.above(), Blocks.AIR);
                    helper.setBlock(actualSource, block);
                    if (route != 0) {
                        relay(helper, RELAY, route, Direction.NORTH, Direction.SOUTH);
                    } else {
                        helper.setBlock(SOURCE, Blocks.AIR);
                    }
                    MachineBlockEntity sensor = sensor(helper, SENSOR, sensorId, Direction.NORTH);
                    net.minecraft.world.level.block.entity.BlockEntity be = helper.getBlockEntity(actualSource);
                    if (!(be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity)) {
                        throw new AssertionError("target BE not RandomizableContainerBlockEntity at " + actualSource);
                    }
                    net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity targetBE =
                            (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) be;
                    targetBE.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
                    targetBE.setLootTableSeed(602214076000L);
                    targetBE.setChanged();

                    net.minecraft.nbt.CompoundTag baseline = snapshot(helper, actualSource);
                    require(baseline.contains("LootTable"), "baseline missing LootTable");
                    require(BuiltInLootTables.SIMPLE_DUNGEON.location().toString()
                            .equals(baseline.getString("LootTable")), "baseline LootTable mismatch");
                    require(baseline.contains("LootTableSeed"), "baseline missing LootTableSeed");
                    require(baseline.getLong("LootTableSeed") == 602214076000L, "baseline LootTableSeed mismatch");

                    for (int i = 0; i < 3; i++) {
                        sample(helper, sensor);
                        require(targetBE.getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON,
                                "pre-open LootTable changed");
                        require(targetBE.getLootTableSeed() == 602214076000L,
                                "pre-open LootTableSeed changed");
                        require(snapshot(helper, actualSource).equals(baseline),
                                "pre-open NBT changed");
                        expect(sensor, 0L, 0L, "pre-open quantity");
                    }
                    net.minecraft.nbt.CompoundTag preOpenNBT = snapshot(helper, actualSource);
                    require(preOpenNBT.equals(baseline), "pre-open NBT changed");

                    net.minecraft.server.level.ServerPlayer player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
                    try {
                        // Simulated creative player with the helper's EmbeddedChannel connection.
                        BlockPos abs = helper.absolutePos(actualSource);
                        player.setPos(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 0.5);
                        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                                net.minecraft.world.phys.Vec3.atCenterOf(abs), Direction.UP, abs, false);
                        boolean consumed = helper.getBlockState(actualSource)
                                .useWithoutItem(helper.getLevel(), player, hit).consumesAction();
                        require(consumed, "useWithoutItem did not consume action");
                        require(targetBE.getLootTable() == null, "LootTable not cleared after open");
                        require(player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu,
                                "menu not ChestMenu");
                        net.minecraft.world.inventory.ChestMenu menu =
                                (net.minecraft.world.inventory.ChestMenu) player.containerMenu;
                        require(menu.getContainer() == (net.minecraft.world.Container) targetBE,
                                "menu container mismatch");

                        net.minecraft.world.Container container = menu.getContainer();
                        int size = container.getContainerSize();
                        long quantity = 0L;
                        int nonempty = 0;
                        for (int slot = 0; slot < size; slot++) {
                            net.minecraft.world.item.ItemStack stack = container.getItem(slot);
                            if (!stack.isEmpty()) {
                                quantity += stack.getCount();
                                nonempty++;
                            }
                        }
                        require(quantity > 0L && nonempty > 0, "loot not populated");
                        long itemsmax = (long) size * container.getMaxStackSize();
                        long stackmax = size;

                        net.minecraft.nbt.CompoundTag afterOpenNBT = snapshot(helper, actualSource);
                        for (int i = 0; i < 3; i++) {
                            sample(helper, sensor);
                            require(snapshot(helper, actualSource).equals(afterOpenNBT)
                                    && targetBE.getLootTable() == null, "post-open NBT changed");
                            if (sensorId == 31004) {
                                expect(sensor, quantity, itemsmax, "post-open item quantity");
                            } else {
                                expect(sensor, (long) nonempty, stackmax, "post-open nonempty slots");
                            }
                        }
                        net.minecraft.nbt.CompoundTag afterSamples = snapshot(helper, actualSource);
                        require(afterSamples.equals(afterOpenNBT), "post-open NBT changed");
                        require(targetBE.getLootTable() == null, "LootTable not null after samples");

                    } finally {
                        try {
                            player.closeContainer();
                        } finally {
                            helper.getLevel().getServer().getPlayerList().remove(player);
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void naturalPendingLootAveragesLatestMaxAndLamp(GameTestHelper helper) {
        clearCross(helper);

        helper.setBlock(RELAY, Blocks.BARREL);
        RandomizableContainerBlockEntity barrel =
                (RandomizableContainerBlockEntity) helper.getBlockEntity(RELAY);
        Container container = (Container) barrel;
        container.setItem(0, new ItemStack(Items.STONE, 12));
        final long max = (long) container.getContainerSize() * container.getMaxStackSize();

        MachineBlockEntity sensor = sensor(helper, SENSOR, 31004, Direction.NORTH);
        SensorState state = sensor.sensorState();
        state.setAveragingLength(3);
        while (state.mode() != SensorMode.FULL) {
            state.cycleMode();
        }

        BlockPos lampPos = SENSOR.south();
        helper.setBlock(lampPos, Blocks.REDSTONE_LAMP);

        CompoundTag[] pending = { null };
        int[] oldIndex = { 0 };

        helper.startSequence()
                .thenIdle(6)
                .thenExecute(() -> {
                    require(sensor.observedServerTicks() > 0, "observed server ticks should be > 0");
                    require(!sensor.sensorIsPostTickMeasurement(),
                            "sensor should not be a post-tick measurement");
                    expect(sensor, 12L, max, "steady state: value 12 / max " + max);
                    require(state.currentValue() == 12L, "currentValue should be 12");
                    require(state.currentMax() == max, "currentMax should be " + max);
                    int[] ring = state.averagingValues();
                    for (int i = 0; i < ring.length; i++) {
                        require(ring[i] == 12L, "ring entry " + i + " should be 12");
                    }
                    require(state.redstone() == 0, "redstone should be 0 before pending loot");
                    require(!helper.getBlockState(lampPos).getValue(BlockStateProperties.LIT),
                            "lamp should be unlit before pending loot");

                    // Tear out the inventory and attach pending loot in the SAME callback.
                    container.setItem(0, ItemStack.EMPTY);
                    barrel.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
                    barrel.setLootTableSeed(602214076000L);
                    barrel.setChanged();
                    pending[0] = barrel.saveWithoutMetadata(helper.getLevel().registryAccess());
                    oldIndex[0] = state.averagingIndex();

                    require(state.currentValue() == 12L,
                            "currentValue should stay 12 within the same tick");
                    require(state.currentMax() == max,
                            "currentMax should stay " + max + " within the same tick");
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    expect(sensor, 0L, 0L, "pending-loot guard tick: value 0 / max 0");
                    require(state.averagingIndex() == (oldIndex[0] + 1) % 3,
                            "ring index should advance by exactly one");
                    require(state.currentValue() == 8L,
                            "currentValue should be 8 after pending-loot rejection");
                    require(state.currentMax() == 0L,
                            "currentMax should be 0 after pending-loot rejection");
                    require(state.redstone() == 15, "redstone should be 15 after drop");

                    CompoundTag now =
                            barrel.saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(now.equals(pending[0]), "pending barrel NBT should be unchanged");
                    require(now.contains("LootTable"), "pending barrel should have a LootTable key");
                    require(now.getString("LootTable").equals(
                                    BuiltInLootTables.SIMPLE_DUNGEON.location().toString()),
                            "LootTable key should be SIMPLE_DUNGEON");
                    require(now.contains("LootTableSeed"), "pending barrel should have a seed");
                    require(now.getLong("LootTableSeed") == 602214076000L, "pending seed unchanged");
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    expect(sensor, 0L, 0L, "settled: value 0 / max 0");
                    require(state.currentValue() == 0L, "currentValue should be 0");
                    require(state.currentMax() == 0L, "currentMax should be 0");
                    require(state.redstone() == 15, "redstone should be 15");
                    require(helper.getBlockState(lampPos).getValue(BlockStateProperties.LIT),
                            "lamp should be lit");

                    CompoundTag now =
                            barrel.saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(now.equals(pending[0]), "pending barrel NBT should remain unchanged");
                })
                .thenSucceed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void legalNoBlockEntityComposterRemainsReadable(GameTestHelper helper) {
        for (int routeId : new int[]{0, 30000, 30002, 30255, 30500, 30502, 30755}) {
            clearCross(helper);

            BlockPos sourcePos = routeId == 0 ? RELAY : RELAY.above();

            helper.setBlock(sourcePos, Blocks.COMPOSTER.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.ComposterBlock.LEVEL, 8));

            if (routeId != 0) {
                relay(helper, RELAY, routeId, Direction.UP, Direction.DOWN);
            }

            net.neoforged.neoforge.items.IItemHandler handler =
                    helper.getLevel().getCapability(
                            net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                            helper.absolutePos(sourcePos),
                            Direction.DOWN);
            require(handler != null, "native item handler must be present");
            require(handler.getSlots() == 1, "native handler must expose exactly 1 slot");
            require(handler.getStackInSlot(0).is(net.minecraft.world.item.Items.BONE_MEAL), "slot 0 must be bone meal");
            require(handler.getStackInSlot(0).getCount() == 1, "slot 0 count must be 1");
            require(handler.getSlotLimit(0) == 1, "slot 0 limit must be 1");

            for (int sensorId : new int[]{31004, 31005}) {
                MachineBlockEntity be = sensor(helper, RELAY.below(), sensorId, Direction.UP);
                be.sensorState().setAveragingLength(3);

                for (int i = 0; i < 3; i++) {
                    sample(helper, be);
                }

                expect(be, 1, 1, "sensorId=" + sensorId + " routeId=" + routeId + " bone meal count");
                require(helper.getBlockState(sourcePos).getValue(
                                net.minecraft.world.level.block.ComposterBlock.LEVEL) == 8,
                        "source composter LEVEL must remain 8");
                require(helper.getLevel().getBlockEntity(helper.absolutePos(sourcePos)) == null,
                        "source composter must have no block entity");
            }
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void containerRelayLiveFacingSelection(GameTestHelper helper) {
        int[] ids = {30000, 30002, 30255, 30500, 30502, 30755};
        for (int id : ids) {
            clearCross(helper);
            helper.setBlock(SOURCE, Blocks.CHEST);
            helper.setBlock(RELAY.east(), Blocks.CHEST);
            ChestBlockEntity beN = (ChestBlockEntity) helper.getBlockEntity(SOURCE);
            ChestBlockEntity beE = (ChestBlockEntity) helper.getBlockEntity(RELAY.east());
            beN.setItem(0, new ItemStack(Items.STONE, 2));
            beE.setItem(0, new ItemStack(Items.STONE, 5));
            long maxN = (long) beN.getContainerSize() * beN.getMaxStackSize();
            long maxE = (long) beE.getContainerSize() * beE.getMaxStackSize();
            MachineBlockEntity relay = relay(helper, RELAY, id, Direction.NORTH, Direction.EAST);
            MachineBlockEntity sensor = sensor(helper, SENSOR, 31004, Direction.NORTH);
            CompoundTag snapN = snapshot(helper, SOURCE);
            CompoundTag snapE = snapshot(helper, RELAY.east());
            sample(helper, sensor);
            expect(sensor, 2L, maxN, "sensor frontN secondE");
            relay.extender().setFront(Direction.SOUTH);
            relay.extender().setSecond(Direction.EAST);
            sample(helper, sensor);
            long expected = id < 30500L ? 5L : 2L;
            long bound = id < 30500L ? maxE : maxN;
            expect(sensor, expected, bound, "sensor frontS secondE");
            relay.extender().setSecond(Direction.NORTH);
            sample(helper, sensor);
            expect(sensor, 2L, maxN, "sensor secondN");
            require(snapN.equals(snapshot(helper, SOURCE)), "sourceNBT unchanged");
            require(snapE.equals(snapshot(helper, RELAY.east())), "eastNBT unchanged");
        }
        helper.succeed();
    }
}

