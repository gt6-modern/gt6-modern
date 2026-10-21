// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;
import static org.gt6modern.neoforge.machine.B04TachometerGameTests.TEMPLATE;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.gametest.GameTestPlayers;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Supplied exact upstream parts; actual assembly/reset transactions and placed control consumer. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04TachometerAcquisitionGameTests {
    private static final String SENSOR = "gt6modern:machine/sensor/31019";
    private static final String HANDHELD = "gt6modern:standalone_multi_item_random_tools_10004";

    @GameTest(template = TEMPLATE, timeoutTicks = 180)
    public static void assembledSensorPaysNineInputsAndControlsRealAxleLamp(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        f.grid(assemblyGrid());
        f.assertRejectedClicksPreserveGrid();
        ItemStack output = f.take("tachometer");
        require(ItemStack.matches(output, item(SENSOR)), "assembly did not create canonical sensor");
        f.assertEmptyGrid(); // In particular10004 was consumed, not returned as a tool.
        BlockPos crank = new BlockPos(2, 2, 3), axlePos = crank.east(), pump = axlePos.east();
        helper.setBlock(crank, B04TachometerGameTests.machineState("placeable/32111", Direction.EAST));
        helper.setBlock(axlePos, B04TachometerGameTests.axleState(24800, Direction.EAST));
        helper.setBlock(pump, B04TachometerGameTests.machineState("fluid_pump/16001", Direction.EAST));
        var water = pump.east();
        for (var pos : List.of(water.below(), water.east(), water.north(), water.south())) helper.setBlock(pos, Blocks.STONE);
        helper.setBlock(water, Blocks.WATER);
        var sensor = f.place(output, axlePos.south());
        assertDefault(sensor);
        sensor.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        while (sensor.sensorState().mode() != SensorMode.GREATER) sensor.sensorState().cycleMode();
        sensor.sensorState().setSetPoint(0); sensor.sensorState().setAveragingLength(1);
        sensor.sensorPanelChanged(false);
        var axle = (CatalogTransportBlockEntity) helper.getBlockEntity(axlePos);
        var probe = new B04TachometerGameTests.Probe(helper, sensor, axle);
        BlockPos lamp = axlePos.south(2); helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        for (int tick = 3; tick <= 100; tick++) helper.runAtTickTime(tick, () -> {
            f.player.setPos(helper.absolutePos(crank).getCenter()); helper.useBlock(crank, f.player);
        });
        helper.runAtTickTime(80, () -> {
            B04TachometerGameTests.expect(sensor, 16, 16);
            require(probe.positiveCommits > 0, "assembled sensor missed real Post RU publication");
            require(helper.getBlockState(lamp).getValue(BlockStateProperties.LIT), "assembled sensor did not drive lamp");
            require(sensor.sensorRedstoneOn(Direction.NORTH) == 0, "sensor emitted into input face");
        });
        helper.runAtTickTime(150, () -> {
            B04TachometerGameTests.expect(sensor, 0, 16);
            require(!helper.getBlockState(lamp).getValue(BlockStateProperties.LIT), "stopped crank left lamp on");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void wrongMaterialsFormsGlassAndMissingInputsCannotAssemble(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        var recipe = f.recipe("tachometer");
        require(recipe.matches(CraftingInput.of(3, 3, assemblyGrid()), helper.getLevel()), "exact source grid rejected");
        for (int slot = 0; slot < 9; slot++) {
            var grid = assemblyGrid(); grid.set(slot, ItemStack.EMPTY); f.reject(recipe, grid);
        }
        for (ItemStack glass : List.of(new ItemStack(Items.WHITE_STAINED_GLASS), new ItemStack(Items.GLASS_PANE),
                new ItemStack(Items.TINTED_GLASS))) {
            var grid = assemblyGrid(); grid.set(1, glass); f.reject(recipe, grid);
        }
        for (var wrong : List.of(part("gear_gt_small", "brass"), part("gear_gt", "iron"))) {
            var grid = assemblyGrid(); grid.set(3, wrong); f.reject(recipe, grid);
        }
        for (var wrong : List.of(part("wire_gt01", "red_alloy"), part("wire_fine", "copper"))) {
            var grid = assemblyGrid(); grid.set(0, wrong); f.reject(recipe, grid);
        }
        for (var wrong : List.of(part("plate", "tin_alloy"), part("plate_double", "tin"), new ItemStack(Items.IRON_INGOT))) {
            var grid = assemblyGrid(); grid.set(7, wrong); f.reject(recipe, grid);
        }
        var grid = assemblyGrid(); grid.set(4, item("gt6modern:standalone_multi_item_random_tools_10003")); f.reject(recipe, grid);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void customizedAssembledSensorResetsToCanonicalStackAndPlacement(GameTestHelper helper) {
        Fixture f = new Fixture(helper); f.grid(assemblyGrid());
        ItemStack input = f.take("tachometer");
        input.set(DataComponents.CUSTOM_NAME, Component.literal("custom Tachometer"));
        var state = new SensorState(SensorMode.GREATER, 7);
        state.setAveragingLength(3); state.toggleHexadecimal(); state.tick(16, 128); state.tick(32, 128);
        var machine = new CompoundTag(); machine.putInt("schema_version", MachineBlockEntity.PERSISTENCE_SCHEMA_VERSION); machine.putString("machine_id", SENSOR);
        machine.put("sensor", SensorPanelCodec.save(state, Direction.EAST, Direction.WEST));
        var root = new CompoundTag(); root.put("gt6modern_machine", machine);
        // Use the existing block-item component/save format, not a new generic state carrier.
        BlockItem.setBlockEntityData(input, ((net.minecraft.world.level.block.EntityBlock) Gt6Blocks.machineBlocks().get(ResourceLocation.parse(SENSOR)).get())
            .newBlockEntity(BlockPos.ZERO, Gt6Blocks.machineBlocks().get(ResourceLocation.parse(SENSOR)).get().defaultBlockState()).getType(), root);
        input = ItemStack.parseOptional(helper.getLevel().registryAccess(), (CompoundTag) input.save(helper.getLevel().registryAccess()));
        require(input.has(DataComponents.CUSTOM_NAME) && input.has(DataComponents.BLOCK_ENTITY_DATA), "custom input did not survive native stack save");
        var grid = emptyGrid(); grid.set(8, input); f.grid(grid);
        ItemStack output = f.take("tachometer_reset");
        require(ItemStack.matches(output, item(SENSOR)), "reset copied custom state instead of canonical identity default");
        f.assertEmptyGrid();
        assertDefault(f.place(output, new BlockPos(4, 2, 4)));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void resetExtraItemsAndStaleTransactionsCannotPayOrDuplicate(GameTestHelper helper) {
        Fixture f = new Fixture(helper); f.grid(assemblyGrid());
        ItemStack sensor = f.take("tachometer"); var recipe = f.recipe("tachometer_reset");
        var grid = emptyGrid(); grid.set(0, sensor); grid.set(8, new ItemStack(Items.STICK)); f.reject(recipe, grid);
        grid = emptyGrid(); grid.set(0, item(HANDHELD)); f.reject(recipe, grid);
        grid = emptyGrid(); grid.set(4, sensor); f.grid(grid); f.assertRejectedClicksPreserveGrid();
        int stale = f.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
        f.table.inventory().setStackInSlot(25, ItemStack.EMPTY);
        f.menu.clickMenuButton(f.player, stale);
        require(f.menu.getCarried().isEmpty(), "removed reset input paid stale request");
        f.grid(grid);
        f.menu.clickMenuButton(f.player, stale);
        require(f.menu.getCarried().isEmpty() && f.table.inventory().getStackInSlot(25).getCount() == 1, "old reset revision consumed new input");
        require(ItemStack.matches(f.take("tachometer_reset"), item(SENSOR)), "valid reset after stale requests failed");
        f.assertEmptyGrid(); helper.succeed();
    }

    private static void assertDefault(MachineBlockEntity sensor) {
        require(sensor.entry().id().toString().equals(SENSOR), "placed sensor identity changed");
        Direction input = sensor.facing();
        var actual = SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
        var expected = SensorPanelCodec.save(new SensorState(), input.getOpposite(), input);
        require(actual.equals(expected), "freshly placed sensor retained custom panel/history");
    }
    private static ItemStack item(String id) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))); }
    private static ItemStack part(String form, String material) { return MaterialFormStacks.create(MaterialId.parse("gt6modern:" + material), form, 1); }
    private static List<ItemStack> emptyGrid() { return new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY)); }
    private static List<ItemStack> assemblyGrid() {
        return new ArrayList<>(List.of(part("wire_fine", "red_alloy"), new ItemStack(Items.GLASS), part("wire_fine", "red_alloy"),
            part("gear_gt", "brass"), item(HANDHELD), part("gear_gt", "brass"), part("wire_fine", "red_alloy"),
            part("plate_double", "tin_alloy"), part("wire_fine", "red_alloy")));
    }

    private static final class Fixture {
        final GameTestHelper helper; final ServerPlayer player;
        final ToolCraftingTableBlockEntity table; final ToolCraftingTableMenu menu;
        Fixture(GameTestHelper helper) {
            this.helper = helper;
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "b04-assembly"), false);
            player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
            var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(connection);
            helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
            registerCleanup(helper, () -> GameTestPlayers.release(player));
            player.setGameMode(GameType.SURVIVAL);
            require(!player.isCreative() && !player.isSpectator(), "must use actual Survival player");
            var pos = new BlockPos(1, 1, 1); var absolute = helper.absolutePos(pos);
            helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
            table = (ToolCraftingTableBlockEntity) helper.getBlockEntity(pos);
            player.setPos(absolute.getCenter());
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
            require(player.containerMenu instanceof ToolCraftingTableMenu, "actual table interaction did not open menu");
            menu = (ToolCraftingTableMenu) player.containerMenu;
        }
        CraftingRecipe recipe(String name) {
            return (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/" + name)).orElseThrow().value();
        }
        void grid(List<ItemStack> grid) {
            require(menu.getCarried().isEmpty(), "test would overwrite paid cursor");
            for (int i = 0; i < 9; i++) table.inventory().setStackInSlot(21 + i, grid.get(i).copy());
            menu.broadcastChanges();
        }
        ItemStack take(String name) {
            var inputs = new ArrayList<ItemStack>(); for (int i = 0; i < 9; i++) inputs.add(table.inventory().getStackInSlot(21 + i).copy());
            var input = CraftingInput.of(3, 3, inputs); var recipe = recipe(name);
            require(recipe.matches(input, helper.getLevel()), "named real recipe does not match");
            var expected = recipe.assemble(input, helper.getLevel().registryAccess());
            for (int i = 0; i < menu.matchingResultCount() && !ItemStack.matches(menu.getSlot(33).getItem(), expected); i++)
                menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT));
            require(ItemStack.matches(menu.getSlot(33).getItem(), expected), "named recipe output not selectable");
            int request = menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
            require(menu.clickMenuButton(player, request), "valid TAKE rejected");
            var output = menu.getCarried().copy(); menu.setCarried(ItemStack.EMPTY);
            require(ItemStack.matches(output, expected), "paid result differs from actual recipe");
            menu.clickMenuButton(player, request); menu.broadcastChanges();
            menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            require(menu.getCarried().isEmpty(), "stale/empty TAKE duplicated result");
            return output;
        }
        void assertEmptyGrid() {
            for (int i = 21; i < 30; i++) require(table.inventory().getStackInSlot(i).isEmpty(), "input/remainder remained at " + i);
        }
        void assertRejectedClicksPreserveGrid() {
            var before = table.inventory().serializeNBT(helper.getLevel().registryAccess());
            menu.clicked(33, 0, ClickType.PICKUP, player); menu.clicked(33, 0, ClickType.QUICK_MOVE, player);
            require(menu.getCarried().isEmpty() && before.equals(table.inventory().serializeNBT(helper.getLevel().registryAccess())), "raw/shift result click paid inputs");
        }
        void reject(CraftingRecipe recipe, List<ItemStack> inputs) {
            require(!recipe.matches(CraftingInput.of(3, 3, inputs), helper.getLevel()), "wrong recipe inputs matched");
            grid(inputs); var before = table.inventory().serializeNBT(helper.getLevel().registryAccess());
            menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
            require(menu.getCarried().isEmpty() && before.equals(table.inventory().serializeNBT(helper.getLevel().registryAccess())), "invalid inputs spent or minted items");
        }
        MachineBlockEntity place(ItemStack stack, BlockPos relative) {
            BlockPos pos = helper.absolutePos(relative); helper.setBlock(relative.below(), Blocks.STONE);
            player.setPos(pos.getCenter().add(2, 0, 0)); player.setYRot(0); player.setXRot(0);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
            require(((BlockItem) stack.getItem()).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit)).consumesAction(), "actual acquired item placement failed");
            require(player.getMainHandItem().isEmpty(), "Survival placement failed to debit acquired item");
            return (MachineBlockEntity) helper.getBlockEntity(relative);
        }
    }
}
