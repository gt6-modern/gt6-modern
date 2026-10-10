// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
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
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04WeightSensorGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    private static final BlockPos TARGET = SENSOR.north();
    private static final long U = MaterialAmount.UNITS_PER_WHOLE;

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void lightWeightReadsPersistsAndSignals(GameTestHelper helper) {
        runTier(helper, 31010, "aluminium", "nugget", U / 9, 1, 1, 1000.0D);
    }

    @GameTest(template=TEMPLATE, timeoutTicks=120)
    public void mediumWeightReadsPersistsAndSignals(GameTestHelper helper) {
        runTier(helper, 31011, "copper", "ingot", U, 3, 1, 1.0D);
    }
    
    @GameTest(template=TEMPLATE, timeoutTicks=120)
    public void heavyWeightReadsPersistsAndSignals(GameTestHelper helper) {
        runTier(helper, 31012, "copper", "block_solid", 9 * U, 1, 1, 0.001D);
    }
    
    @GameTest(template=TEMPLATE, timeoutTicks=120)
    public void superHeavyWeightReadsPersistsAndSignals(GameTestHelper helper) {
        runTier(helper, 31013, "copper", "block_solid", 9 * U, 64, 3, 0.000001D);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void doubleChestReadsOnlyAdjacentHalf(GameTestHelper helper) {
        net.minecraft.world.level.block.state.BlockState leftState = Blocks.CHEST.defaultBlockState()
            .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH)
            .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT);
        net.minecraft.world.level.block.state.BlockState rightState = Blocks.CHEST.defaultBlockState()
            .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.NORTH)
            .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT);

        helper.setBlock(TARGET, leftState);
        helper.setBlock(TARGET.east(), rightState);

        BlockState placedLeft = helper.getBlockState(TARGET);
        BlockState placedRight = helper.getBlockState(TARGET.east());
        require(
            placedLeft.is(Blocks.CHEST) && placedRight.is(Blocks.CHEST),
            "chest placement block type invalid");
        require(
            placedLeft.getValue(net.minecraft.world.level.block.ChestBlock.FACING) == Direction.NORTH
                && placedLeft.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.LEFT
                && net.minecraft.world.level.block.ChestBlock.getConnectedDirection(placedLeft) == Direction.EAST,
            "left chest placement state invalid");
        require(
            placedRight.getValue(net.minecraft.world.level.block.ChestBlock.FACING) == Direction.NORTH
                && placedRight.getValue(net.minecraft.world.level.block.ChestBlock.TYPE) == net.minecraft.world.level.block.state.properties.ChestType.RIGHT
                && net.minecraft.world.level.block.ChestBlock.getConnectedDirection(placedRight) == Direction.WEST,
            "right chest placement state invalid");

        Container leftContainer = (Container) helper.getBlockEntity(TARGET);
        Container rightContainer = (Container) helper.getBlockEntity(TARGET.east());
        require(leftContainer.getContainerSize() == 27, "left container size not 27");
        require(rightContainer.getContainerSize() == 27, "right container size not 27");

        MachineBlockEntity sensor = placeSensor(helper, 31011, SensorMode.GREATER);

        long expected = (long) RuleMaterialProfiles.require(MaterialId.gt6Modern("copper")).weight(new MaterialAmount(U));
        require(expected > 0, "expected copper weight must be positive");

        leftContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
        rightContainer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
        leftContainer.setChanged();
        rightContainer.setChanged();
        ItemStack[] leftBefore = snapshot(leftContainer);
        ItemStack[] rightBefore = snapshot(rightContainer);

        tickSensor(helper, sensor);
        assertReading(sensor, expected);
        assertUnchanged(leftContainer, leftBefore);
        assertUnchanged(rightContainer, rightBefore);

        leftContainer.setItem(0, ItemStack.EMPTY);
        leftContainer.setChanged();
        ItemStack[] leftEmpty = snapshot(leftContainer);
        require(leftEmpty[0].isEmpty(), "near slot not cleared");

        tickSensor(helper, sensor);
        assertReading(sensor, 0L);
        assertUnchanged(leftContainer, leftEmpty);
        assertUnchanged(rightContainer, rightBefore);

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void worldlyFurnaceReadsOnlyAccessibleSlots(GameTestHelper helper) {
        BlockPos sensorPos = SENSOR;
        MachineBlockEntity sensor = placeSensor(helper, 31011, SensorMode.GREATER);

        net.minecraft.core.Direction[] inputs = new net.minecraft.core.Direction[]{
                net.minecraft.core.Direction.DOWN,
                net.minecraft.core.Direction.UP,
                net.minecraft.core.Direction.NORTH
        };
        net.minecraft.core.Direction[] furnaceReadFaces = new net.minecraft.core.Direction[]{
                net.minecraft.core.Direction.UP,
                net.minecraft.core.Direction.DOWN,
                net.minecraft.core.Direction.SOUTH
        };
        net.minecraft.core.BlockPos[] furnacePositions = new net.minecraft.core.BlockPos[]{
                sensorPos.below(),
                sensorPos.above(),
                sensorPos.north()
        };
        int[] visibleCounts = new int[]{1, 5, 2};

        for (int i = 0; i < 3; i++) {
            net.minecraft.core.BlockPos furnacePos = furnacePositions[i];
            net.minecraft.core.Direction input = inputs[i];
            net.minecraft.core.Direction readFace = furnaceReadFaces[i];

            helper.setBlock(furnacePos, net.minecraft.world.level.block.Blocks.FURNACE);
            net.minecraft.world.level.block.entity.BlockEntity furnaceBe = helper.getBlockEntity(furnacePos);
            require(furnaceBe instanceof net.minecraft.world.WorldlyContainer, "furnace is WorldlyContainer");
            net.minecraft.world.WorldlyContainer furnace = (net.minecraft.world.WorldlyContainer) furnaceBe;

            int count0 = 1;
            int count1 = 2;
            int count2 = 3;

            ItemStack stack0 = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", count0);
            ItemStack stack1 = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", count1);
            ItemStack stack2 = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", count2);

            furnace.setItem(0, stack0);
            furnace.setItem(1, stack1);
            furnace.setItem(2, stack2);
            furnace.setChanged();

            int[] actualSlots = furnace.getSlotsForFace(readFace);
            int[] expectedSlots;
            if (readFace == net.minecraft.core.Direction.UP) {
                expectedSlots = new int[]{0};
            } else if (readFace == net.minecraft.core.Direction.DOWN) {
                expectedSlots = new int[]{2, 1};
            } else {
                expectedSlots = new int[]{1};
            }
            require(java.util.Arrays.equals(expectedSlots, actualSlots), "furnace getSlotsForFace(" + readFace + ")");

            sensor.setSensorFacings(net.minecraft.core.Direction.EAST, input);

            ItemStack[] snapshotBefore = snapshot(furnace);

            long expected = (long) (RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
                    .weight(new MaterialAmount(U)) * visibleCounts[i]);

            tickSensor(helper, sensor);
            assertReading(sensor, expected);
            assertUnchanged(furnace, snapshotBefore);
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public static void actualGt6DrawerUsesSidedCapability(GameTestHelper helper) {
        MachineBlockEntity sensor = placeSensor(helper, 31011, SensorMode.GREATER);

        MachineCatalogEntry entry = MachineCatalog.loadDefault().entries().stream()
                .filter(e -> e.legacyClass().equals("MultiTileEntityDrawerQuad"))
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException("MultiTileEntityDrawerQuad not found in catalog"));

        Block drawerBlock = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();

        double perItem = RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
                .weight(new MaterialAmount(U));

        for (int i = 0; i < 2; i++) {
            BlockPos drawerPos = (i == 0) ? SENSOR.below() : SENSOR.above();
            helper.setBlock(drawerPos, drawerBlock.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

            MachineBlockEntity source = helper.getBlockEntity(drawerPos);
            CatalogDrawerRuntime drawer = source.drawer();
            require(drawer != null, "drawer runtime missing at " + drawerPos);

            drawer.setSidedAccess(true);
            drawer.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
            drawer.setItem(72, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
            drawer.setChanged();

            ItemStack[] afterFill = snapshot(drawer);

            long visibleCount;
            if (i == 0) {
                sensor.setSensorFacings(Direction.EAST, Direction.DOWN);
                visibleCount = 1;
            } else {
                sensor.setSensorFacings(Direction.EAST, Direction.UP);
                visibleCount = 3;
            }

            long expected = (long) (perItem * visibleCount);

            tickSensor(helper, sensor);
            assertReading(sensor, expected);
            assertUnchanged(drawer, afterFill);

            drawer.setSidedAccess(false);
            tickSensor(helper, sensor);
            long unsidedExpected = (long) (perItem * 4);
            assertReading(sensor, unsidedExpected);
            assertUnchanged(drawer, afterFill);
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void emptySmelteryExcludesVesselWeight(GameTestHelper helper) {
        MachineBlockEntity sensor = placeSensor(helper, 31010, SensorMode.GREATER);
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(1022).stream().findFirst()
                .orElseThrow(() -> new GameTestAssertException("No machine entry for legacyId 1022"));
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path())).get();
        helper.setBlock(TARGET, block);
        require(helper.getBlockEntity(TARGET) instanceof ToolSmelteryBlockEntity,
                "Expected ToolSmelteryBlockEntity at TARGET");
        tickSensor(helper, sensor);
        assertReading(sensor, 0L);
        assertSixFaces(helper, sensor, 0L);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void smelteryReadsContentsAndPreservesPendingInput(GameTestHelper helper) {
        // Place a real sensor of the GREATER mode at MEDIUM31011.
        MachineBlockEntity sensor = placeSensor(helper, 31011, SensorMode.GREATER);

        // Resolve the smeltery block from the 1022 legacy registry entry, exactly as supplied context.
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(1022).stream()
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException("missing 1022 smeltery entry"));
        Block block = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        helper.setBlock(TARGET, block);

        // Get the actual ToolSmelteryBlockEntity source.
        ToolSmelteryBlockEntity source = helper.getBlockEntity(TARGET);

        // Fixture NBT: a legal saved-state snapshot for loading, NOT a complete player melting workflow.
        long U = MaterialAmount.UNITS_PER_WHOLE;
        CompoundTag saved = new CompoundTag();
        CompoundTag data = new CompoundTag();
        data.putInt("version", 1);
        data.putString("machine_id", entry.id().toString());
        ItemStack pending = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 5);
        data.put("pending_input", pending.save(helper.getLevel().registryAccess()));
        CompoundTag thermal = new CompoundTag();
        thermal.putInt("version", 1);
        thermal.putLong("temperature", 293L);
        thermal.putLong("previous_temperature", 293L);
        thermal.putLong("heat", 0L);
        thermal.putInt("cooldown", 100);
        thermal.putBoolean("new_content", false);
        thermal.putBoolean("destroyed", false);
        CompoundTag content = new CompoundTag();
        content.putString("material", "gt6modern:copper");
        content.putLong("amount", U);
        net.minecraft.nbt.ListTag contents = new net.minecraft.nbt.ListTag();
        contents.add(content);
        thermal.put("contents", contents);
        data.put("thermal", thermal);
        saved.put("gt6modern_smeltery", data);

        source.loadWithComponents(saved, helper.getLevel().registryAccess());

        // Capture the pre-tick saved state.
        CompoundTag before = source.saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_smeltery")
                .copy();

        // Assert restored contents are non-vacuous: first material copper, amount U.
        CompoundTag restoredThermal = before.getCompound("thermal");
        net.minecraft.nbt.ListTag restoredContents = restoredThermal.getList("contents", 10);
        CompoundTag restoredFirst = restoredContents.getCompound(0);
        if (!"gt6modern:copper".equals(restoredFirst.getString("material"))
                || restoredFirst.getLong("amount") != U) {
            throw new GameTestAssertException("restored contents mismatch");
        }
        if (!before.contains("pending_input")) {
            throw new GameTestAssertException("pending_input absent after load");
        }

        // Expected weight from copper ingot of U units.
        long expected = (long) RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
                .weight(new MaterialAmount(U));
        require(expected > 0, "expected weight must be positive");

        // Tick the sensor production once.
        tickSensor(helper, sensor);
        assertReading(sensor, expected);
        assertSixFaces(helper, sensor, expected);

        // Capture the post-tick saved state and require no mutation.
        CompoundTag after = source.saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_smeltery");
        require(before.equals(after), "smeltery saved state mutated");

        // Parse after pending_input and assert it matches the original pending stack.
        ItemStack afterPending = ItemStack.parse(helper.getLevel().registryAccess(),
                after.getCompound("pending_input"))
                .orElseThrow(() -> new GameTestAssertException("pending_input unparseable"));
        require(ItemStack.matches(pending, afterPending), "pending_input mutated");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void absentNeighborChunkIsNotLoadedByWeightHelper(GameTestHelper helper) {
        // NOTE: This uses a real ServerLevel and the production SensorWeightMeasurements.measure(...)
        // helper boundary. There is no placed/live sensor at the remote target position, so this
        // exercises the measurement entry point against an unloaded neighbor chunk and asserts it
        // performs a non-loading lookup only.
        BlockPos target = new BlockPos(1200000, 200, 1200000);
        BlockPos sensorPos = target.south();
        Direction inputSide = Direction.NORTH;

        // Sanity: the target chunk must not be loaded before we call the measurement helper.
        require(
                helper.getLevel().getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4) == null,
                "Expected target chunk to be unloaded before measurement calls");

        // Fully qualified because SensorMeasurementKind is not imported.
        org.gt6modern.core.machine.sensor.SensorMeasurementKind[] kinds = new org.gt6modern.core.machine.sensor.SensorMeasurementKind[] {
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.WEIGHTOMETER_LIGHT,
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.WEIGHTOMETER_MEDIUM,
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.WEIGHTOMETER_HEAVY,
                org.gt6modern.core.machine.sensor.SensorMeasurementKind.WEIGHTOMETER_SUPER_HEAVY
        };

        for (org.gt6modern.core.machine.sensor.SensorMeasurementKind kind : kinds) {
            SensorReading reading = SensorWeightMeasurements.measure(kind, helper.getLevel(), sensorPos, Direction.NORTH);

            require(reading.value() == 0, "Expected reading value 0 for " + kind);
            require(reading.max() == 65535, "Expected reading max 65535 for " + kind);

            // The measurement must not have loaded the remote neighbor chunk.
            require(
                    helper.getLevel().getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4) == null,
                    "Target chunk must remain unloaded after measurement for " + kind);
        }

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public void lightWeightNotifiesRealLampOnAndOff(GameTestHelper helper) {
        BlockPos lamp = SENSOR.east();
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        MachineBlockEntity sensor = placeSensor(helper, 31010, SensorMode.GREATER);
        helper.setBlock(TARGET, Blocks.CHEST);
        Container chest = (Container) helper.getBlockEntity(TARGET);

        if (helper.getBlockState(lamp).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
            require(false, "lamp lit before fill");
        }

        chest.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("aluminium"), "nugget", 1));
        chest.setChanged();
        ItemStack[] filled = snapshot(chest);

        long expected = (long) (RuleMaterialProfiles.require(MaterialId.gt6Modern("aluminium")).weight(new MaterialAmount(U / 9)) * 1000.0D);
        if (!(expected > 0 && expected < 65535)) {
            require(false, "expected out of range: " + expected);
        }

        tickSensor(helper, sensor);
        assertReading(sensor, expected);
        assertSixFaces(helper, sensor, expected);

        if (!helper.getBlockState(lamp).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
            require(false, "lamp not lit after fill");
        }
        assertUnchanged(chest, filled);

        chest.setItem(0, ItemStack.EMPTY);
        chest.setChanged();
        ItemStack[] empty = snapshot(chest);

        tickSensor(helper, sensor);
        assertReading(sensor, 0L);
        assertSixFaces(helper, sensor, 0L);

        helper.runAfterDelay(8, () -> {
            if (helper.getBlockState(lamp).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
                require(false, "lamp still lit after clear");
            }
            assertUnchanged(chest, empty);
            helper.succeed();
        });
    }

    private static void runTier(
        GameTestHelper helper,
        int legacyId,
        String material,
        String form,
        long unitsPerItem,
        int count,
        int occupiedSlots,
        double multiplier) {

        MaterialId materialId = MaterialId.gt6Modern(material);
        double perItem = RuleMaterialProfiles.require(materialId)
            .weight(new MaterialAmount(unitsPerItem));
        double rawExpected = perItem * (double) count * (double) occupiedSlots;
        long scaledExpected = (long) (rawExpected * multiplier);
        long expected = Math.max(0L, Math.min(65535L, scaledExpected));
        require(perItem > 0.0D, "fixture per-item weight must be positive");
        require(expected > 0L && expected < 65535L,
            "fixture expected reading must be inside 0..65535, saw " + expected);
        int itemMaxStack = new ItemStack(
            MaterialFormStacks.create(materialId, form, 1).getItem()).getMaxStackSize();
        require(count <= itemMaxStack,
            "fixture count " + count + " exceeds item max stack size " + itemMaxStack);
        require(occupiedSlots <= 27, "fixture occupied slots must fit the chest");

        MachineBlockEntity be = placeSensor(helper, legacyId, SensorMode.GREATER);
        require(be.sensorMeasurementSupported(),
            "weight sensor " + legacyId + " must be a supported measurement source");
        require(be.sensorReading().isEmpty(),
            "the reading must be empty before the first real sample");

        SensorState state = be.sensorState();
        state.setSetPoint(0);
        state.setAveragingLength(3);
        state.toggleHexadecimal();
        be.setSensorFacings(Direction.EAST, Direction.NORTH);

        helper.setBlock(TARGET, Blocks.CHEST);
        Container chest = (Container) helper.getBlockEntity(TARGET);
        if (chest == null) throw new GameTestAssertException("fixture chest carries no container");
        for (int slot = 0; slot < occupiedSlots; slot++) {
            chest.setItem(slot, MaterialFormStacks.create(materialId, form, count));
        }
        chest.setChanged();
        ItemStack[] before = snapshot(chest);

        for (int i = 0; i < 3; i++) tickSensor(helper, be);
        assertReading(be, expected);
        assertSixFaces(helper, be, expected);
        assertUnchanged(chest, before);

        // Same-process fresh-BE NBT roundtrip, not a JVM restart.
        CompoundTag saved = be.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(saved.contains("gt6modern_machine"),
            "the saved machine root must be gt6modern_machine");
        CompoundTag savedMachine = saved.getCompound("gt6modern_machine").copy();
        require(savedMachine.contains("sensor"),
            "the saved machine must carry its sensor subtree");
        CompoundTag savedSensor = savedMachine.getCompound("sensor").copy();

        BlockState sensorBlock = helper.getBlockState(SENSOR);
        helper.setBlock(SENSOR, Blocks.AIR);
        helper.setBlock(SENSOR, sensorBlock);
        MachineBlockEntity restored = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        require(restored != be, "the reloaded fixture must be a distinct block entity");
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(restored.sensorReading().isEmpty(),
            "a freshly loaded sensor must report an empty reading until the next sample");
        CompoundTag restoredAll = restored.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(restoredAll.contains("gt6modern_machine"),
            "the restored machine must still carry its root");
        CompoundTag restoredMachine = restoredAll.getCompound("gt6modern_machine");
        require(restoredMachine.contains("sensor"),
            "the restored machine must still carry its sensor subtree");
        require(savedSensor.equals(restoredMachine.getCompound("sensor")),
            "the persisted sensor subtree must roundtrip unchanged");

        SensorState restoredState = restored.sensorState();
        require(restoredState.mode() == SensorMode.GREATER, "persisted mode must survive");
        require(restoredState.setPoint() == 0, "persisted set point must survive");
        require(restoredState.hexadecimal(), "persisted hex flag must survive");
        require(restoredState.averagingLength() == 3, "persisted averaging length must survive");
        require(restored.sensorFrontFacing() == Direction.EAST,
            "persisted front face must be EAST");
        require(restored.sensorInputFacing() == Direction.NORTH,
            "persisted input face must be NORTH");

        tickSensor(helper, restored);
        assertReading(restored, expected);
        assertSixFaces(helper, restored, expected);
        assertUnchanged(chest, before);

        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, ItemStack.EMPTY);
        }
        chest.setChanged();
        for (int i = 0; i < 3; i++) tickSensor(helper, restored);
        assertReading(restored, 0L);
        assertSixFaces(helper, restored, 0L);
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            require(chest.getItem(slot).isEmpty(), "chest slot " + slot + " must stay empty");
        }

        helper.succeed();
    }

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

    private static SensorReading requireReading(MachineBlockEntity be) {
        Optional<SensorReading> reading = be.sensorReading();
        if (reading.isEmpty()) {
            throw new GameTestAssertException("a supported sensor must expose a reading after sampling");
        }
        return reading.get();
    }

    private static void assertReading(MachineBlockEntity be, long expected) {
        SensorReading reading = requireReading(be);
        require(reading.value() == expected,
            "raw reading must be " + expected + ", saw " + reading.value());
        require(reading.max() == 65535L,
            "raw reading maximum must be 65535, saw " + reading.max());
        SensorState state = be.sensorState();
        require(state.currentValue() == (int) expected,
            "sensor currentValue must be " + expected + ", saw " + state.currentValue());
        require(state.currentMax() == 65535,
            "sensor currentMax must be 65535, saw " + state.currentMax());
    }

    private static void assertSixFaces(GameTestHelper helper, MachineBlockEntity be, long value) {
        BlockPos absolute = helper.absolutePos(SENSOR);
        SensorState state = be.sensorState();
        int on = value > state.setPoint() ? 15 : 0;
        BlockState sensorBlock = be.getBlockState();
        for (Direction physicalFace : Direction.values()) {
            int faceSignal = physicalFace == be.sensorInputFacing() ? 0 : on;
            require(be.sensorRedstoneOn(physicalFace) == faceSignal,
                "sensorRedstoneOn(" + physicalFace + ") must be " + faceSignal);
            require(sensorBlock.getSignal(helper.getLevel(), absolute, physicalFace.getOpposite())
                    == faceSignal,
                "getSignal(" + physicalFace.getOpposite() + ") must be " + faceSignal);
        }
    }

    private static ItemStack[] snapshot(Container container) {
        ItemStack[] slots = new ItemStack[container.getContainerSize()];
        for (int slot = 0; slot < slots.length; slot++) {
            slots[slot] = container.getItem(slot).copy();
        }
        return slots;
    }

    private static void assertUnchanged(Container container, ItemStack[] before) {
        require(before.length == container.getContainerSize(),
            "snapshot size must match the container size");
        for (int slot = 0; slot < before.length; slot++) {
            require(ItemStack.matches(before[slot], container.getItem(slot)),
                "container slot " + slot + " changed during sampling");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}


