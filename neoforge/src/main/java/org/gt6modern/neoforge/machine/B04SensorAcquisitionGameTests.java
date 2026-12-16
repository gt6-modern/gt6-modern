// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.placeMachine;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;
import static org.gt6modern.neoforge.machine.B04TachometerGameTests.TEMPLATE;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Pinned Loader_MultiTileEntities:1979-1995,1997,1999 at 3703e403.
 * Exact upstream parts are supplied, never sensor outputs. In particular the
 * 10000/10003/12141 manufacturers remain B02 dependencies. All measured samples
 * below come from natural tick/Post consumers, not telemetry setters or manual
 * dispatcher calls. The only invented history is hostile reset-input metadata.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04SensorAcquisitionGameTests {
    private static final String BATCH = "b04_sensor_acquisition";
    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    private static final BlockPos SOURCE = SENSOR.north();
    private static final BlockPos LAMP = SENSOR.south();
    private static final int[] IDS = {31000, 31001, 31002, 31003, 31004, 31005, 31006, 31007,
        31010, 31011, 31012, 31013, 31015, 31016, 31017, 31018, 31021, 31022, 31023};

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidThermometerReadsRealMoldAndEnvironment(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        MachineBlockEntity sensor = f.assembleAndPlace(31000);
        var moldEntry = org.gt6modern.core.machine.MachineCatalog.loadDefault().getByLegacyId(1755).getFirst();
        helper.setBlock(SOURCE, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(moldEntry.id().toString())).get());
        ToolMoldBlockEntity mold = (ToolMoldBlockEntity) helper.getBlockEntity(SOURCE);
        long maximum = ToolThermalCatalog.all().get(moldEntry.id()).maximumTemperatureKelvin();
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, mold.temperatureKelvin(), maximum);
            control(helper, sensor, true);
        }).thenExecute(() -> {
            helper.setBlock(SOURCE, Blocks.AIR);
            helper.setBlock(SOURCE.below(), Blocks.NETHERRACK);
            helper.setBlock(SOURCE, Blocks.FIRE);
        }).thenWaitUntil(() -> {
            expect(sensor, 473, 0); control(helper, sensor, true);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidGibblometerReadsRealPipeAndConservesFluid(GameTestHelper helper) {
        pressure(helper, 31001, 1000);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void paidLuminometerReadsWorldLightAndControlsLamp(GameTestHelper helper) {
        // Keep the GameTest controller at relative (0, 1, 3) outside the dark room.
        for (int x = 1; x <= 5; x++) for (int y = 0; y <= 5; y++) for (int z = 1; z <= 5; z++) {
            boolean wall = x == 1 || x == 5 || y == 0 || y == 5 || z == 1 || z == 5;
            helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.AIR);
        }
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(31002);
        // The lamp's light reaches the target at <15, so it cannot latch itself on.
        sensor.sensorState().setSetPoint(14); sensor.sensorPanelChanged(false);
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, 0, 15); control(helper, sensor, false);
        }).thenExecute(() -> helper.setBlock(SOURCE, Blocks.GLOWSTONE))
            .thenWaitUntil(() -> { expect(sensor, 15, 15); control(helper, sensor, true); })
            .thenExecute(() -> helper.setBlock(SOURCE, Blocks.AIR))
            .thenWaitUntil(() -> { expect(sensor, 0, 15); control(helper, sensor, false); })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_sensor_acquisition_time", timeoutTicks = 80)
    public static void paidChronometerReadsActualDayTimeAndRestoresWorld(GameTestHelper helper) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(31003);
        long saved = helper.getLevel().getDayTime();
        registerCleanup(helper, () -> helper.getLevel().setDayTime(saved));
        helper.getLevel().setDayTime(6000);
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, 720, 1440); control(helper, sensor, true);
        }).thenExecute(() -> helper.getLevel().setDayTime(18000))
            .thenWaitUntil(() -> { expect(sensor, 0, 1440); control(helper, sensor, false); })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidItemometerCountsActualChestItemsWithoutConsumption(GameTestHelper helper) {
        inventory(helper, 31004, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidStackometerCountsActualOccupiedChestSlots(GameTestHelper helper) {
        inventory(helper, 31005, true);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidFluidometerReadsActualDrumMillibuckets(GameTestHelper helper) {
        fluid(helper, 31006, 1);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidBucketometerReadsActualDrumBuckets(GameTestHelper helper) {
        fluid(helper, 31007, 1000);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidLightweightometerReadsActualMaterialGrams(GameTestHelper helper) {
        weight(helper, 31010, "aluminium", "nugget", MaterialAmount.UNITS_PER_WHOLE / 9, 1, 1, 1000);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidMediumweightometerReadsActualMaterialKilograms(GameTestHelper helper) {
        weight(helper, 31011, "copper", "ingot", MaterialAmount.UNITS_PER_WHOLE, 3, 1, 1);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidHeavyweightometerReadsActualMaterialTonnes(GameTestHelper helper) {
        weight(helper, 31012, "copper", "block_solid", 9 * MaterialAmount.UNITS_PER_WHOLE, 1, 1, .001);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidSuperheavyweightometerReadsActualMaterialKilotonnes(GameTestHelper helper) {
        weight(helper, 31013, "copper", "block_solid", 9 * MaterialAmount.UNITS_PER_WHOLE, 64, 3, .000001);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void paidElectrometerReadsPaidNativeEuTransport(GameTestHelper helper) {
        transport(helper, 31015, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void paidTpsmeterReadsNaturalServerTickBoundary(GameTestHelper helper) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(31016);
        configure(sensor, SensorMode.SMALLER, 2001);
        require(sensor.sensorReading().isEmpty(), "TPS cannot sample before a natural boundary");
        helper.startSequence().thenIdle(25).thenWaitUntil(() -> {
            require(sensor.sensorReading().isPresent(), "waiting for natural TPS Post");
            var reading = GameTestAssertions.present(sensor.sensorReading(), "B04SensorAcquisitionGameTests.java:193: sensor.sensorReading()");
            require(reading.max() == 2000 && reading.value() >= 0,
                "actual server ring must yield a nonnegative TPS with the fixed reporting maximum");
            expect(sensor, reading.value(), 2000);
            control(helper, sensor, sensor.sensorState().currentValue() < sensor.sensorState().setPoint());
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "b04_sensor_acquisition_players", timeoutTicks = 120)
    public static void paidPlayercounterTracksActualConnectedPlayerDelta(GameTestHelper helper) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(31017);
        var server = helper.getLevel().getServer(); int before = server.getPlayerCount();
        ServerPlayer[] added = {null};
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, before, server.getMaxPlayers()); control(helper, sensor, true);
        }).thenExecute(() -> {
            added[0] = GameTestPlayers.create(helper);
            require(server.getPlayerCount() == before + 1, "real player-list admission must add exactly one");
        }).thenWaitUntil(() -> expect(sensor, before + 1, server.getMaxPlayers()))
            .thenExecute(() -> GameTestPlayers.release(added[0]))
            .thenWaitUntil(() -> {
                require(server.getPlayerCount() == before, "owned player cleanup changed other players");
                expect(sensor, before, server.getMaxPlayers()); control(helper, sensor, true);
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 240)
    public static void paidProgressmeterReadsActualCannerRecipeAndCompletion(GameTestHelper helper) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(31018);
        MachineBlockEntity canner = placeMachine(helper.getLevel(), helper.absolutePos(SOURCE), 20161);
        var probe = new B04BasicProcessingProgressSensorGameTests.PostProbe(helper, sensor, canner);
        UniversalProcessingRecipe[] recipe = {null};
        helper.startSequence()
            .thenWaitUntil(() -> require(canner.observedServerTicks() > 0, "waiting for ordinary Canner admission"))
            .thenExecute(() -> B04BasicProcessingProgressSensorGameTests.insertCannerInputs(canner))
            .thenWaitUntil(() -> {
                var state = canner.basicProcessing().state();
                require(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() == 0,
                    "real unpaid recipe must pause at zero");
                expect(sensor, 0, state.durationTicks()); control(helper, sensor, false);
            }).thenExecute(() -> {
                recipe[0] = B04BasicProcessingProgressSensorGameTests.selectedRecipe(canner);
                require(recipe[0].id().toString().contains("f05_food_l41"), "expected actual source Food L41");
                B04BasicProcessingProgressSensorGameTests.supplyCanner(canner, 1);
            }).thenWaitUntil(() -> {
                var state = canner.basicProcessing().state();
                require(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() > 0
                    && canner.basicProcessing().energyBuffer().storedUnits() < state.energyUnitsPerTick(),
                    "waiting for naturally paid then energy-shortage-paused progress");
                expect(sensor, state.progressTicks(), state.durationTicks()); control(helper, sensor, true);
            }).thenExecute(() -> B04BasicProcessingProgressSensorGameTests.supplyCanner(canner, 16))
            .thenWaitUntil(() -> require(probe.completionTime != Long.MIN_VALUE, "waiting for genuine completion Post"))
            .thenWaitUntil(() -> {
                require(helper.getLevel().getGameTime() > probe.completionTime, "waiting for pulse expiry");
                expect(sensor, 0, 1); control(helper, sensor, false);
            }).thenExecute(() -> B04BasicProcessingProgressSensorGameTests.verifyOutputs(canner, recipe[0]))
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void paidLaserometerReadsPaidNativeLuTransport(GameTestHelper helper) {
        transport(helper, 31021, true);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidKilobucketometerReadsActualDrumKilobuckets(GameTestHelper helper) {
        fluid(helper, 31022, 1_000_000);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void paidKilogibblometerReadsRealPipeAndConservesFluid(GameTestHelper helper) {
        pressure(helper, 31023, 1_000_000);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void allNineteenPaidSensorsResetToCanonicalIdentityAndPlacement(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        for (int id : IDS) {
            ItemStack input = f.assemble(id); customize(helper, input, id);
            input = ItemStack.parseOptional(helper.getLevel().registryAccess(),
                (CompoundTag) input.save(helper.getLevel().registryAccess()));
            require(input.has(DataComponents.CUSTOM_NAME) && input.has(DataComponents.BLOCK_ENTITY_DATA),
                id + ": hostile custom name/settings/history did not survive stack save");
            var grid = emptyGrid(); grid.set(8, input); grid.set(0, new ItemStack(Items.STICK));
            f.reject(id, true, grid); grid.set(0, ItemStack.EMPTY); f.grid(grid);
            ItemStack output = f.take(id, true);
            require(ItemStack.matches(output, canonical(id)), id + ": reset must equal canonical defaults, not strip every component");
            MachineBlockEntity sensor = f.place(output); assertDefault(sensor, id);
            helper.setBlock(SENSOR, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void allNineteenRejectEveryMissingAndWrongAssemblyCell(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        for (int id : IDS) for (int slot = 0; slot < 9; slot++) {
            var missing = f.assemblyGrid(id); missing.set(slot, ItemStack.EMPTY); f.reject(id, false, missing);
            var wrong = f.assemblyGrid(id); wrong.set(slot, new ItemStack(Items.DIRT)); f.reject(id, false, wrong);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void resolvedAnyNativeWireGlassChestAndGearAlternativesPayExactlyOnce(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        for (var row : List.of(new Alternative(31001, "SiO2", "gem", 4),
                new Alternative(31023, "Diamond", "gem", 4), new Alternative(31002, "Si", "plate", 4),
                new Alternative(31002, "Cu", "wire_fine", 3), new Alternative(31021, "Cu", "wire_fine", 5),
                new Alternative(31015, "Cu", "wire_gt01", 3))) {
            List<ItemStack> alternatives = f.alternatives(row.group(), row.form());
            require(!alternatives.isEmpty(), row + ": no real providers");
            for (ItemStack alternative : alternatives) {
                var grid = f.assemblyGrid(row.id()); grid.set(row.slot(), alternative);
                f.grid(grid); require(ItemStack.matches(f.take(row.id(), false), canonical(row.id())), row + ": resolved alternative failed");
            }
        }
        require(f.alternatives("Diamond", "gem").stream().anyMatch(stack -> stack.is(Items.DIAMOND)), "ANY.Diamond lost vanilla binding");
        for (int id : new int[]{31004, 31005}) {
            var grid = f.assemblyGrid(id); grid.set(1, new ItemStack(Items.TRAPPED_CHEST)); f.grid(grid); f.take(id, false);
            grid = f.assemblyGrid(id); grid.set(1, new ItemStack(Items.BARREL)); f.reject(id, false, grid);
        }
        int glassBlocks = 0;
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM,
                ResourceLocation.parse("c:glass_blocks/colorless")))) {
            var grid = f.assemblyGrid(31002); grid.set(1, new ItemStack(holder.value())); f.grid(grid); f.take(31002, false); glassBlocks++;
        }
        require(glassBlocks > 0, "actual colorless glass tag has no providers");
        int wooden = 0;
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.WOODEN_PRESSURE_PLATES)) {
            var grid = f.assemblyGrid(31010); grid.set(4, new ItemStack(holder.value())); f.grid(grid); f.take(31010, false); wooden++;
        }
        require(wooden > 1, "wood pressure plate native alternatives were not enumerated");
        for (int id : new int[]{31002, 31003, 31015, 31016, 31017, 31018, 31021})
            for (var glass : List.of(Items.GLASS_PANE, Items.WHITE_STAINED_GLASS, Items.TINTED_GLASS)) {
                var grid = f.assemblyGrid(id); grid.set(1, new ItemStack(glass)); f.reject(id, false, grid);
            }
        for (int id : new int[]{31006, 31011, 31017}) {
            var grid = f.assemblyGrid(id); grid.set(4, new ItemStack(Items.POLISHED_BLACKSTONE_PRESSURE_PLATE)); f.reject(id, false, grid);
        }
        for (var wrong : List.of(part("gear_gt", "brass"), part("gear_gt_small", "iron"))) {
            var grid = f.assemblyGrid(31018); grid.set(4, wrong); f.reject(31018, false, grid);
        }
        ItemStack counterfeitWire = item("gt6modern:form_wire_gt01");
        counterfeitWire.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:copper");
        for (var wrong : List.of(part("wire_fine", "copper"), counterfeitWire)) {
            var grid = f.assemblyGrid(31015); grid.set(3, wrong); f.reject(31015, false, grid);
        }
        for (var wrong : List.of(new ItemStack(Items.SAND), new ItemStack(Items.GLASS), part("dust", "quartzite"))) {
            var grid = f.assemblyGrid(31001); grid.set(4, wrong); f.reject(31001, false, grid);
        }
        for (var wrong : List.of(part("plate", "tin_alloy"), part("plate_double", "tin"), new ItemStack(Items.IRON_INGOT))) {
            var grid = f.assemblyGrid(31000); grid.set(7, wrong); f.reject(31000, false, grid);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void allNineteenRawShiftStaleAndRepeatedTakesPreservePayment(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        for (int id : IDS) {
            var grid = f.assemblyGrid(id); f.grid(grid); f.rejectRawClicks();
            int stale = f.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
            f.table.inventory().setStackInSlot(25, ItemStack.EMPTY); f.rejectRequest(stale);
            f.grid(grid); f.rejectRequest(stale);
            ItemStack acquired = f.take(id, false);
            grid = emptyGrid(); grid.set(4, acquired); f.grid(grid); f.rejectRawClicks();
            stale = f.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
            f.table.inventory().setStackInSlot(25, ItemStack.EMPTY); f.rejectRequest(stale);
            f.grid(grid); f.rejectRequest(stale);
            require(ItemStack.matches(f.take(id, true), canonical(id)), id + ": reset after stale requests failed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void allNineteenPaidIdentitiesAndPanelsSurviveNativeSaveReconstruction(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        for (int id : IDS) {
            ItemStack paid = f.assemble(id);
            ItemStack parsed = ItemStack.parseOptional(helper.getLevel().registryAccess(),
                (CompoundTag) paid.save(helper.getLevel().registryAccess()));
            require(ItemStack.matches(parsed, paid), id + ": paid stack serialization changed identity/defaults");
            MachineBlockEntity original = f.place(parsed); assertDefault(original, id);
            original.setSensorFacings(Direction.EAST, Direction.NORTH);
            configure(original, SensorMode.EQUAL, id - 31000 + 4);
            original.sensorState().setAveragingLength(3); original.sensorState().toggleHexadecimal();
            CompoundTag saved = original.saveWithoutMetadata(helper.getLevel().registryAccess());
            CompoundTag panel = panel(original); var block = original.getBlockState();
            helper.setBlock(SENSOR, Blocks.AIR); helper.setBlock(SENSOR, block);
            MachineBlockEntity restored = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
            restored.loadWithComponents(saved, helper.getLevel().registryAccess());
            require(original != restored && original.isRemoved(), id + ": reconstruction reused old host");
            require(restored.entry().legacyId() == id && panel(restored).equals(panel), id + ": identity/panel roundtrip changed");
            require(restored.sensorReading().isEmpty(), id + ": transient reading must await a fresh natural sample");
            helper.setBlock(SENSOR, Blocks.AIR);
        }
        helper.succeed();
    }

    private static void pressure(GameTestHelper helper, int id, long divisor) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(id);
        helper.setBlock(SOURCE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/26604")));
        var pipe = (CatalogTransportBlockEntity) helper.getBlockEntity(SOURCE);
        require(pipe.definition().channelCount() == 1 && pipe.definition().capacity() == 24_000_000_000L, "source pipe capacity changed");
        IFluidHandler input = fluids(helper); int amount = 1_999_999;
        require(input.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE) == amount, "pipe rejected real fill");
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, amount / divisor, 24_000_000_000L / divisor); control(helper, sensor, true);
        }).thenIdle(3).thenExecute(() -> {
            require(pipe.pressureReading().equals(Optional.of(new SensorReading(amount, 24_000_000_000L))), "sensor consumed pipe source");
            require(input.drain(amount, IFluidHandler.FluidAction.EXECUTE).getAmount() == amount, "pipe quantity not conserved");
        }).thenWaitUntil(() -> { expect(sensor, 0, 24_000_000_000L / divisor); control(helper, sensor, false); })
            .thenSucceed();
    }

    private static void fluid(GameTestHelper helper, int id, long divisor) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(id);
        helper.setBlock(SOURCE, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32067")).get());
        IFluidHandler input = fluids(helper); int amount = 1_999_999, capacity = input.getTankCapacity(0);
        require(input.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE) == amount, "drum rejected real fill");
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, amount / divisor, capacity / divisor); control(helper, sensor, true);
        }).thenIdle(3).thenExecute(() -> {
            require(input.getFluidInTank(0).getAmount() == amount, "sensor consumed drum contents");
            require(input.drain(amount, IFluidHandler.FluidAction.EXECUTE).getAmount() == amount, "drum quantity not conserved");
        }).thenWaitUntil(() -> { expect(sensor, 0, capacity / divisor); control(helper, sensor, false); })
            .thenSucceed();
    }

    private static IFluidHandler fluids(GameTestHelper helper) {
        var input = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(SOURCE), Direction.UP);
        require(input != null, "actual source fluid capability missing"); return input;
    }

    private static void inventory(GameTestHelper helper, int id, boolean stacks) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(id);
        IItemHandler chest = chest(helper);
        require(chest.insertItem(0, new ItemStack(Items.STONE, 64), false).isEmpty()
            && chest.insertItem(1, new ItemStack(Items.DIRT, 63), false).isEmpty()
            && chest.insertItem(2, new ItemStack(Items.COBBLESTONE), false).isEmpty(), "chest refused actual inserts");
        long itemCapacity = 0;
        for (int slot = 0; slot < chest.getSlots(); slot++) itemCapacity += chest.getSlotLimit(slot);
        conservedInventory(helper, sensor, chest, stacks ? 3 : 128, stacks ? chest.getSlots() : itemCapacity);
    }

    private static void weight(GameTestHelper helper, int id, String material, String form,
            long units, int count, int slots, double multiplier) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(id); IItemHandler chest = chest(helper);
        double kg = RuleMaterialProfiles.require(MaterialId.gt6Modern(material)).weight(new MaterialAmount(units));
        long expected = (long) (kg * count * slots * multiplier);
        require(expected > 0 && expected < 65535, id + ": nonvacuous source-derived weight required");
        for (int slot = 0; slot < slots; slot++) require(chest.insertItem(slot,
            part(form, material).copyWithCount(count), false).isEmpty(), "material stack insert rejected");
        conservedInventory(helper, sensor, chest, expected, 65535);
    }

    private static IItemHandler chest(GameTestHelper helper) {
        helper.setBlock(SOURCE, Blocks.CHEST);
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(SOURCE), Direction.SOUTH);
        require(handler != null && handler.getSlots() == 27, "actual single chest capability missing"); return handler;
    }

    private static void conservedInventory(GameTestHelper helper, MachineBlockEntity sensor,
            IItemHandler source, long value, long maximum) {
        var before = new ArrayList<ItemStack>();
        for (int slot = 0; slot < source.getSlots(); slot++) before.add(source.getStackInSlot(slot).copy());
        helper.startSequence().thenWaitUntil(() -> { expect(sensor, value, maximum); control(helper, sensor, true); })
            .thenIdle(3).thenExecute(() -> {
                for (int slot = 0; slot < source.getSlots(); slot++) {
                    require(ItemStack.matches(before.get(slot), source.getStackInSlot(slot)), "sensor mutated source slot " + slot);
                    require(ItemStack.matches(before.get(slot), source.extractItem(slot, 64, false)), "source extraction not conserved");
                }
            }).thenWaitUntil(() -> { expect(sensor, 0, maximum); control(helper, sensor, false); }).thenSucceed();
    }

    private static void transport(GameTestHelper helper, int id, boolean laser) {
        Fixture f = new Fixture(helper); MachineBlockEntity sensor = f.assembleAndPlace(id);
        helper.setBlock(SOURCE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(laser
            ? "gt6modern:transport/laser_wire/24900" : "gt6modern:transport/electric_cable/28066")));
        BlockPos batteryPos = SOURCE.east();
        helper.setBlock(batteryPos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(laser
            ? "gt6modern:machine/battery_box/14500" : "gt6modern:machine/battery_box/14000"))
            .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        var wire = (CatalogTransportBlockEntity) helper.getBlockEntity(SOURCE);
        var battery = (PassiveBatteryBlockEntity) helper.getBlockEntity(batteryPos);
        long amount = laser ? 16 : 8, delivered = laser ? 16 : 7;
        int[] positivePosts = {0};
        sensor.observeChangedForTest(() -> {
            if (sensor.sensorReading().isPresent() && sensor.sensorReading().orElseThrow().value() == delivered) positivePosts[0]++;
        });
        registerCleanup(helper, () -> sensor.observeChangedForTest(null));
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            var cap = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(SOURCE), Direction.WEST);
            require(cap != null, "native transport input missing");
            var accepted = cap.receive(new EnergyPacket(laser ? StarterEnergyTypes.LIGHT : StarterEnergyTypes.ELECTRICITY,
                amount, 1), false);
            require(accepted.acceptedPackets() == 1 && battery.energyStored() == delivered, "real packet/loss/sink conservation failed");
        }).thenWaitUntil(() -> {
            long maximum = laser ? 65535 : wire.energyRuntime().state().maximumPacketSize() * wire.energyRuntime().state().packetBandwidth();
            require(positivePosts[0] > 0, "missing genuine positive transport Post");
            expect(sensor, delivered, maximum); control(helper, sensor, true);
            require(battery.energyStored() == delivered, "sensor consumed or duplicated delivered energy");
        }).thenWaitUntil(() -> {
            require(sensor.sensorReading().isPresent() && GameTestAssertions.present(sensor.sensorReading(), "B04SensorAcquisitionGameTests.java:498: sensor.sensorReading()").value() == 0, "flow must expire on natural idle tick");
            control(helper, sensor, false); require(battery.energyStored() == delivered, "idle observation changed sink energy");
        }).thenSucceed();
    }

    private static void expect(MachineBlockEntity sensor, long value, long maximum) {
        require(sensor.sensorReading().equals(Optional.of(new SensorReading(value, maximum))),
            sensor.entry().legacyId() + ": waiting for natural " + value + "/" + maximum + ", got " + sensor.sensorReading());
        require(sensor.sensorState().currentValue() == (int) Math.min(Integer.MAX_VALUE, value)
            && sensor.sensorState().currentMax() == (int) Math.min(Integer.MAX_VALUE, maximum), "natural sample did not update panel values");
    }

    private static void control(GameTestHelper helper, MachineBlockEntity sensor, boolean on) {
        require(sensor.sensorState().displayed() == sensor.sensorState().setPoint(), "comparison display lost configured set point");
        for (Direction side : Direction.values()) require(sensor.sensorRedstoneOn(side) ==
            (side == sensor.sensorInputFacing() || !on ? 0 : 15), "wrong sensor signal face " + side);
        require(helper.getBlockState(LAMP).getValue(BlockStateProperties.LIT) == on, "actual neighboring lamp did not follow sensor");
    }

    private static void configure(MachineBlockEntity sensor, SensorMode mode, int setPoint) {
        while (sensor.sensorState().mode() != mode) sensor.sensorState().cycleMode();
        sensor.sensorState().setSetPoint(setPoint); sensor.sensorState().setAveragingLength(1);
        sensor.sensorPanelChanged(false);
    }

    private static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    private static void assertDefault(MachineBlockEntity sensor, int id) {
        require(sensor.entry().legacyId() == id, id + ": placed identity changed");
        require(panel(sensor).equals(SensorPanelCodec.save(new SensorState(), sensor.facing().getOpposite(), sensor.facing())),
            id + ": fresh placement retained custom panel/history");
    }

    private static void customize(GameTestHelper helper, ItemStack stack, int id) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("untrusted sensor " + id));
        var state = new SensorState(SensorMode.GREATER, 37);
        state.toggleHexadecimal(); state.setAveragingLength(3); state.tick(900, 1234); state.tick(901, 1234);
        var machine = new CompoundTag(); machine.putInt("schema_version", MachineBlockEntity.PERSISTENCE_SCHEMA_VERSION);
        machine.putString("machine_id", sensorId(id)); machine.put("sensor", SensorPanelCodec.save(state, Direction.EAST, Direction.WEST));
        var root = new CompoundTag(); root.put("gt6modern_machine", machine);
        var block = ((BlockItem) stack.getItem()).getBlock();
        BlockItem.setBlockEntityData(stack, ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState()).getType(), root);
    }

    private record Alternative(int id, String group, String form, int slot) { }
    private static String sensorId(int id) { return "gt6modern:machine/sensor/" + id; }
    private static ItemStack canonical(int id) { return item(sensorId(id)); }
    private static ItemStack item(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    private static ItemStack part(String form, String material) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1); }
    private static List<ItemStack> emptyGrid() { return new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY)); }
    private static String stem(int id) {
        return switch (id) {
            case 31000 -> "thermometer"; case 31001 -> "gibblometer"; case 31002 -> "luminometer";
            case 31003 -> "chronometer"; case 31004 -> "itemometer"; case 31005 -> "stackometer";
            case 31006 -> "fluidometer"; case 31007 -> "bucketometer"; case 31010 -> "lightweightometer";
            case 31011 -> "mediumweightometer"; case 31012 -> "heavyweightometer"; case 31013 -> "superheavyweightometer";
            case 31015 -> "electrometer"; case 31016 -> "tpsmeter"; case 31017 -> "playercounter";
            case 31018 -> "progressmeter"; case 31021 -> "laserometer"; case 31022 -> "kilobucketometer";
            case 31023 -> "kilogibblometer"; default -> throw new IllegalArgumentException("outside nineteen-sensor scope: " + id);
        };
    }

    /** Bounded class-local counterpart of the private Tachometer acquisition fixture. */
    private static final class Fixture {
        final GameTestHelper helper; final ServerPlayer player;
        final ToolCraftingTableBlockEntity table; final ToolCraftingTableMenu menu;
        Fixture(GameTestHelper helper) {
            this.helper = helper;
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "b04-sensors"), false);
            player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
            var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(connection);
            helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
            registerCleanup(helper, () -> GameTestPlayers.release(player)); player.setGameMode(GameType.SURVIVAL);
            require(!player.isCreative() && !player.isSpectator(), "actual Survival player required");
            var pos = new BlockPos(1, 1, 1); var absolute = helper.absolutePos(pos);
            helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get());
            table = (ToolCraftingTableBlockEntity) helper.getBlockEntity(pos); player.setPos(absolute.getCenter());
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
            require(player.containerMenu instanceof ToolCraftingTableMenu, "actual table interaction did not open menu");
            menu = (ToolCraftingTableMenu) player.containerMenu;
        }
        CraftingRecipe recipe(int id, boolean reset) {
            return (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(
                "gt6modern:b04/sensor/" + stem(id) + (reset ? "_reset" : ""))).orElseThrow().value();
        }
        List<ItemStack> alternatives(String group, String form) {
            var adapter = new ItemStackRecipeAdapter();
            return RuleMaterialProfiles.members(group).stream()
                .flatMap(profile -> CatalogRecipeFormResolver.resolve(profile.materialId(), form, 1).stream())
                .map(stack -> adapter.toMinecraftOutput(stack, helper.getLevel().registryAccess())).toList();
        }
        List<ItemStack> assemblyGrid(int id) {
            ItemStack top = part("plate_double", "tin_alloy"), left = part("bolt", "tin_alloy"), center;
            switch (id) {
                case 31000 -> { top = new ItemStack(Items.REDSTONE); left = top.copy(); center = item("gt6modern:standalone_multi_item_random_tools_10000"); }
                case 31001 -> center = alternatives("SiO2", "gem").getFirst();
                case 31023 -> center = new ItemStack(Items.DIAMOND);
                case 31002 -> { top = new ItemStack(Items.GLASS); left = alternatives("Cu", "wire_fine").getFirst(); center = alternatives("Si", "plate").getFirst(); }
                case 31003 -> { top = new ItemStack(Items.GLASS); left = top.copy(); center = new ItemStack(Items.CLOCK); }
                case 31004, 31005 -> { top = new ItemStack(Items.CHEST); center = new ItemStack(id == 31004 ? Items.LIGHT_WEIGHTED_PRESSURE_PLATE : Items.HEAVY_WEIGHTED_PRESSURE_PLATE); }
                case 31006, 31007, 31022 -> { top = new ItemStack(Items.BUCKET); center = new ItemStack(id == 31006 ? Items.STONE_PRESSURE_PLATE : id == 31007 ? Items.LIGHT_WEIGHTED_PRESSURE_PLATE : Items.HEAVY_WEIGHTED_PRESSURE_PLATE); }
                case 31010 -> center = new ItemStack(Items.OAK_PRESSURE_PLATE);
                case 31011 -> center = new ItemStack(Items.STONE_PRESSURE_PLATE);
                case 31012 -> center = new ItemStack(Items.LIGHT_WEIGHTED_PRESSURE_PLATE);
                case 31013 -> center = new ItemStack(Items.HEAVY_WEIGHTED_PRESSURE_PLATE);
                case 31015 -> { top = new ItemStack(Items.GLASS); left = alternatives("Cu", "wire_gt01").getFirst(); center = item("gt6modern:standalone_multi_item_random_tools_10003"); }
                case 31016 -> { top = new ItemStack(Items.GLASS); left = new ItemStack(Items.CLOCK); center = left.copy(); }
                case 31017, 31018 -> { top = new ItemStack(Items.GLASS); left = new ItemStack(Items.COMPARATOR); center = id == 31017 ? new ItemStack(Items.STONE_PRESSURE_PLATE) : part("gear_gt_small", "brass"); }
                case 31021 -> { top = new ItemStack(Items.GLASS); left = alternatives("Cu", "wire_fine").getFirst(); center = item("gt6modern:standalone_multi_item_technological_12141"); }
                default -> throw new IllegalArgumentException("outside sensor scope " + id);
            }
            return new ArrayList<>(List.of(part("wire_fine", "red_alloy"), top, part("wire_fine", "red_alloy"),
                left, center, left.copy(), part("wire_fine", "red_alloy"), part("plate_double", "tin_alloy"), part("wire_fine", "red_alloy")));
        }
        void grid(List<ItemStack> inputs) {
            require(menu.getCarried().isEmpty(), "fixture must not overwrite paid cursor");
            for (int i = 0; i < 9; i++) table.inventory().setStackInSlot(21 + i, inputs.get(i).copy());
            menu.broadcastChanges();
        }
        ItemStack assemble(int id) { grid(assemblyGrid(id)); return take(id, false); }
        MachineBlockEntity assembleAndPlace(int id) {
            MachineBlockEntity sensor = place(assemble(id)); assertDefault(sensor, id);
            sensor.setSensorFacings(Direction.SOUTH, Direction.NORTH); configure(sensor, SensorMode.GREATER, 0);
            helper.setBlock(LAMP, Blocks.REDSTONE_LAMP); return sensor;
        }
        ItemStack take(int id, boolean reset) {
            var inputs = new ArrayList<ItemStack>();
            for (int i = 0; i < 9; i++) inputs.add(table.inventory().getStackInSlot(21 + i).copy());
            var input = CraftingInput.of(3, 3, inputs); var recipe = recipe(id, reset);
            require(recipe.matches(input, helper.getLevel()), id + ": named real recipe did not match");
            var expected = recipe.assemble(input, helper.getLevel().registryAccess());
            require(ItemStack.matches(expected, canonical(id)), id + ": real recipe did not return one canonical sensor");
            for (int i = 0; i < menu.matchingResultCount() && !ItemStack.matches(menu.getSlot(33).getItem(), expected); i++)
                menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT));
            require(ItemStack.matches(menu.getSlot(33).getItem(), expected), id + ": actual result not selectable");
            int request = menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
            require(menu.clickMenuButton(player, request), id + ": valid Survival TAKE rejected");
            ItemStack result = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
            require(ItemStack.matches(result, expected), id + ": paid cursor differs from recipe");
            for (int slot = 0; slot < table.inventory().getSlots(); slot++)
                require(table.inventory().getStackInSlot(slot).isEmpty(), id + ": ingredient/remainder leaked into table " + slot);
            require(player.getInventory().isEmpty(), id + ": consumed component was returned to player inventory");
            rejectRequest(request); menu.broadcastChanges(); rejectRequest(menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            return result;
        }
        void rejectRequest(int request) {
            var before = table.inventory().serializeNBT(helper.getLevel().registryAccess());
            var playerBefore = player.getInventory().save(new ListTag());
            menu.clickMenuButton(player, request);
            require(menu.getCarried().isEmpty() && before.equals(table.inventory().serializeNBT(helper.getLevel().registryAccess()))
                && playerBefore.equals(player.getInventory().save(new ListTag())), "rejected TAKE spent or minted items");
        }
        void rejectRawClicks() {
            var before = table.inventory().serializeNBT(helper.getLevel().registryAccess());
            var playerBefore = player.getInventory().save(new ListTag());
            menu.clicked(33, 0, ClickType.PICKUP, player); menu.clicked(33, 0, ClickType.QUICK_MOVE, player);
            require(menu.getCarried().isEmpty() && before.equals(table.inventory().serializeNBT(helper.getLevel().registryAccess()))
                && playerBefore.equals(player.getInventory().save(new ListTag())), "raw/shift click authorized payment");
        }
        void reject(int id, boolean reset, List<ItemStack> inputs) {
            require(!recipe(id, reset).matches(CraftingInput.of(3, 3, inputs), helper.getLevel()), id + ": invalid grid matched");
            grid(inputs); rejectRequest(menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        }
        MachineBlockEntity place(ItemStack stack) {
            var pos = helper.absolutePos(SENSOR); helper.setBlock(SENSOR.below(), Blocks.STONE);
            player.setPos(pos.getCenter().add(2, 0, 0)); player.setYRot(0); player.setXRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
            require(((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction(), "paid sensor placement failed");
            require(player.getMainHandItem().isEmpty(), "Survival placement did not consume exactly one paid sensor");
            return (MachineBlockEntity) helper.getBlockEntity(SENSOR);
        }
    }
}
