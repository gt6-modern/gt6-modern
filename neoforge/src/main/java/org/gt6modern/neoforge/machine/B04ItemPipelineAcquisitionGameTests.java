// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Natural source Welder and Roll Bender cycles supply both Platinum casings and
 * all 36 curved plates. An ordinary survival ServerPlayer crafts the twelve real
 * registered item pipes, two endpoints and one segment, places them with BlockItems,
 * and inserts into a native chest. Supplied plates, rods, energy and usable tools
 * are the starting boundary; mining, chemistry and tool manufacture are not claimed.
 * The in-process packet listener is not an independent TCP client.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ItemPipelineAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String WELDER = "gt6modern:machine/basic_processing/20333";
    private static final String BENDER = "gt6modern:machine/basic_processing/20123";
    private static final String PLATINUM_PIPE = "gt6modern:transport/item_pipe/25202";
    private static final String ELECTRUM_PIPE = "gt6modern:transport/item_pipe/25102";
    private static final String ENDPOINT = "gt6modern:machine/storage_item/10060";
    private static final String SEGMENT = "gt6modern:longdistpipe_01";
    // MT.java L635 qual(3, 15.0, 64, 2): the fourth argument is tool quality2.
    // Pinned Handlers L351: 8U * 64 * (2 + 1); L298: 1U * 256 * (2 + 1).
    private static final int PLATINUM_CASING_TICKS = 1536;
    private static final int PLATINUM_BEND_TICKS = 768;
    private static final int ELECTRUM_BEND_TICKS = 16;

    /** Fixture-only preflight: supplied endpoint/segment blocks do not prove acquisition. */
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_item_pipeline_acquisition")
    public static void suppliedPipelineBlockItemsPlaceAndConserveIntoARealChest(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            placeAndTransfer(f, List.of(item(ENDPOINT), item(ENDPOINT)), item(SEGMENT));
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 6000, batch = "b04_item_pipeline_acquisition")
    public static void naturalWeldingAndBendingSupplySurvivalCraftedPipelineAndChestConsumer(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { f.close(); }
        });
        List<MachineBlockEntity> welders = new ArrayList<>();
        List<MachineBlockEntity> platinumBenders = new ArrayList<>();
        MachineBlockEntity electrumBender;
        try {
            welders.add(f.machine(helper.absolutePos(new BlockPos(1, 2, 1)), WELDER));
            welders.add(f.machine(helper.absolutePos(new BlockPos(3, 2, 1)), WELDER));
            for (BlockPos relative : List.of(new BlockPos(5, 2, 1), new BlockPos(1, 2, 3),
                    new BlockPos(3, 2, 3), new BlockPos(5, 2, 3), new BlockPos(1, 2, 5), new BlockPos(3, 2, 5))) {
                platinumBenders.add(f.machine(helper.absolutePos(relative), BENDER));
            }
            electrumBender = f.machine(helper.absolutePos(new BlockPos(5, 2, 5)), BENDER);
        } catch (RuntimeException failed) { f.close(); throw failed; }
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (MachineBlockEntity welder : welders) {
                insert(welder, 0, form("platinum", "plate", 6));
                insert(welder, 1, form("platinum", "stick_long", 2));
                welder.basicProcessing().setRecipeSelector(0);
                charge(welder, Direction.UP, "light", PLATINUM_CASING_TICKS * 16);
            }
            for (MachineBlockEntity bender : platinumBenders) {
                insert(bender, 0, form("platinum", "plate", 4));
                charge(bender, bender.facing().getOpposite(), "kinetic_rotation", 4 * PLATINUM_BEND_TICKS * 16);
            }
            insert(electrumBender, 0, form("electrum", "plate", 12));
            charge(electrumBender, electrumBender.facing().getOpposite(), "kinetic_rotation", 12 * ELECTRUM_BEND_TICKS * 16);
        }).thenIdle(1).thenExecute(() -> {
            for (MachineBlockEntity welder : welders) assertActive(welder, "forming/handlers_351/platinum", PLATINUM_CASING_TICKS, 16);
            for (MachineBlockEntity bender : platinumBenders) assertActive(bender, "forming/handlers_298/platinum", PLATINUM_BEND_TICKS, 16);
            assertActive(electrumBender, "forming/handlers_303/electrum", ELECTRUM_BEND_TICKS, 16);
        }).thenIdle(4 * PLATINUM_BEND_TICKS + 32).thenExecute(() -> {
            List<ItemStack> casings = new ArrayList<>(), platinumPlates = new ArrayList<>();
            for (MachineBlockEntity welder : welders) casings.add(takeOutput(welder, "platinum", "casing_machine", 1));
            for (MachineBlockEntity bender : platinumBenders) platinumPlates.add(takeOutput(bender, "platinum", "plate_curved", 4));
            ItemStack electrumPlates = takeOutput(electrumBender, "electrum", "plate_curved", 12);
            List<MachineBlockEntity> machines = new ArrayList<>(welders);
            machines.addAll(platinumBenders); machines.add(electrumBender);
            for (MachineBlockEntity machine : machines) {
                require(machine.basicProcessing().energyBuffer().storedUnits() == 0, "source processing energy was not conserved");
                f.set(machine.getBlockPos(), Blocks.AIR.defaultBlockState());
            }
            craftAndUse(f, casings, collect(platinumPlates), electrumPlates);
        }).thenSucceed();
    }

    private static void charge(MachineBlockEntity machine, Direction side, String energy, int units) {
        require(units % 512 == 0, "source budget must use whole packets");
        int packets = units / 512;
        var handler = machine.getLevel().getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, machine.getBlockPos(), side);
        require(handler != null, "source machine energy capability missing on " + side);
        require(handler.receive(
            new EnergyPacket(EnergyTypeId.gt6Modern(energy), 512, packets), false).acceptedPackets() == packets,
            "real machine rejected exact " + energy + " budget");
    }

    private static void craftAndUse(Fixture f, List<ItemStack> actualCasings, ItemStack platinumPlates, ItemStack electrumPlates) {
        BlockPos table = f.anchor;
        f.set(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        f.actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(click(f.actor, table, Direction.SOUTH).consumesAction(), "survival table click failed");
        require(f.actor.containerMenu instanceof CraftingMenu, "ordinary player did not open native CraftingMenu");
        CraftingMenu menu = (CraftingMenu) f.actor.containerMenu;
        Map<Character, ItemStack> tools = new LinkedHashMap<>();
        tools.put('h', tool("hardhammer")); tools.put('w', tool("wrench")); tools.put('z', tool("bending_cylinder"));
        List<ItemStack> platinumPipes = new ArrayList<>(), electrumPipes = new ArrayList<>();
        for (int i = 0; i < 8; i++) platinumPipes.add(craft(f, menu, "b04/item_pipeline/platinum_medium_item_pipe",
            List.of("PPP", "wzh"), PLATINUM_PIPE, tools, Map.of('P', platinumPlates)));
        for (int i = 0; i < 4; i++) electrumPipes.add(craft(f, menu, "b04/filter_blocks/electrum_medium_item_pipe",
            List.of("PPP", "wzh"), ELECTRUM_PIPE, tools, Map.of('P', electrumPlates)));
        require(platinumPlates.isEmpty() && electrumPlates.isEmpty(), "twelve real pipes did not consume all36 machine-produced curved plates");
        ItemStack platinumPool = collect(platinumPipes), electrumPool = collect(electrumPipes);
        ItemStack plasticPlates = form("plastic", "plate", 12);
        ItemStack segment = craft(f, menu, "b04/item_pipeline/segment", List.of("SPS", "PwP", "SPS"), SEGMENT,
            tools, Map.of('S', plasticPlates, 'P', electrumPool));
        List<ItemStack> endpoints = new ArrayList<>();
        for (ItemStack casing : actualCasings) {
            endpoints.add(craft(f, menu, "b04/item_pipeline/endpoint", List.of("ZPZ", "PMP", "ZPZ"), ENDPOINT,
                tools, Map.of('Z', plasticPlates, 'P', platinumPool, 'M', casing)));
            require(casing.isEmpty(), "endpoint did not consume real welded Platinum casing");
        }
        require(platinumPool.isEmpty() && electrumPool.isEmpty() && plasticPlates.isEmpty(),
            "two endpoints and one segment did not consume exactly8 Platinum pipes,4 Electrum pipes and12 plastic plates");
        require(ToolItemStateAdapter.read(tools.get('h')).orElseThrow().damage() == 5_000 + 12 * 400, "hammer crafting wear");
        require(ToolItemStateAdapter.read(tools.get('w')).orElseThrow().damage() == 5_000 + 13 * 800, "wrench crafting wear");
        require(ToolItemStateAdapter.read(tools.get('z')).orElseThrow().damage() == 5_000 + 12 * 100, "bending-cylinder crafting wear");
        f.actor.closeContainer();
        require(f.actor.containerMenu == f.actor.inventoryMenu, "crafting left stale menu");
        f.set(table, Blocks.AIR.defaultBlockState());
        placeAndTransfer(f, endpoints, segment);
    }

    private static void placeAndTransfer(Fixture f, List<ItemStack> endpoints, ItemStack segment) {
        BlockPos source = f.anchor, middle = source.east(), receiver = source.east(2), chest = source.east(3);
        place(f, source, endpoints.get(0), ENDPOINT);
        place(f, middle, segment, SEGMENT);
        place(f, receiver, endpoints.get(1), ENDPOINT);
        require(f.level.getBlockState(source).getValue(BlockStateProperties.FACING) == Direction.WEST
            && f.level.getBlockState(receiver).getValue(BlockStateProperties.FACING) == Direction.WEST,
            "real endpoint placement did not align source back and receiver front with the one segment");
        require(f.level.getBlockEntity(source) instanceof LongDistanceItemPipelineBlockEntity
            && f.level.getBlockEntity(receiver) instanceof LongDistanceItemPipelineBlockEntity, "crafted endpoints lack dedicated native hosts");
        f.set(chest, Blocks.CHEST.defaultBlockState());
        IItemHandler facade = f.level.getCapability(Capabilities.ItemHandler.BLOCK, source, Direction.UP);
        IItemHandler target = f.level.getCapability(Capabilities.ItemHandler.BLOCK, chest, Direction.WEST);
        require(facade != null && target != null && facade.getSlots() == target.getSlots(), "crafted single-segment route did not reach chest");
        ItemStack offered = new ItemStack(Items.STONE, 7);
        offered.set(DataComponents.CUSTOM_NAME, Component.literal("Survival-crafted pipeline payload"));
        ItemStack before = offered.copy();
        require(facade.insertItem(0, offered, true).isEmpty() && target.getStackInSlot(0).isEmpty(), "pipeline simulation mutated chest");
        require(facade.insertItem(0, offered, false).isEmpty(), "crafted pipeline rejected real chest insertion");
        require(ItemStack.matches(offered, before) && ItemStack.matches(target.getStackInSlot(0), before),
            "pipeline lost payload components/count or mutated caller ownership");
        require(facade.extractItem(0, 7, true).isEmpty() && facade.extractItem(0, 7, false).isEmpty(),
            "insertion-only pipeline enabled extraction");
        require(ItemStack.matches(target.extractItem(0, 7, false), before) && target.getStackInSlot(0).isEmpty(),
            "real receiver chest did not retain exactly one payload");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(f.actor, source, Direction.SOUTH);
        require(f.actor.containerMenu == f.actor.inventoryMenu, "pipeline invented a remote inventory menu");
    }

    private static void place(Fixture f, BlockPos pos, ItemStack crafted, String id) {
        f.set(pos, Blocks.AIR.defaultBlockState());
        f.set(pos.below(), Blocks.STONE.defaultBlockState());
        f.actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
        f.actor.setXRot(0); f.actor.setYRot(-90);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, crafted);
        require(click(f.actor, pos.below(), Direction.UP).consumesAction(), "real BlockItem placement failed " + id);
        require(f.actor.getMainHandItem().isEmpty(), "survival placement did not consume actual crafted stack " + id);
        require(BuiltInRegistries.BLOCK.getKey(f.level.getBlockState(pos).getBlock()).toString().equals(id), "placed block identity mismatch " + id);
    }

    private static void assertActive(MachineBlockEntity machine, String recipe, long ticks, long energy) {
        var state = machine.basicProcessing().state();
        require(state.phase() == ProcessingPhase.PROCESSING, "real machine did not start " + recipe);
        require(state.selectedRecipeId().orElseThrow().toString().equals("gt6modern:" + recipe),
            "wrong real source recipe " + state.selectedRecipeId());
        require(state.durationTicks() == ticks && state.energyUnitsPerTick() == energy && state.batchCount() == 1,
            "source cycle was changed for " + recipe + ": " + state);
        require(state.progressTicks() < state.durationTicks(), "source cycle completed prematurely");
    }

    private static void insert(MachineBlockEntity machine, int slot, ItemStack actual) {
        require(machine.itemHandler(Direction.UP).insertItem(slot, actual, false).isEmpty(),
            "real machine rejected supplied/source-produced item " + actual);
    }

    private static ItemStack takeOutput(MachineBlockEntity machine, String material, String form, int expected) {
        require(machine.basicProcessing().state().phase() == ProcessingPhase.IDLE, "source machine cycle remains active");
        IItemHandler input = machine.itemHandler(Direction.UP);
        for (int slot = 0; slot < input.getSlots(); slot++) require(input.getStackInSlot(slot).isEmpty(), "source inputs not conserved");
        IItemHandler output = machine.itemHandler(Direction.DOWN);
        ItemStack canonical = form(material, form, 1);
        ItemStack result = ItemStack.EMPTY;
        int total = 0;
        for (int slot = 0; slot < output.getSlots(); slot++) {
            ItemStack actual = output.getStackInSlot(slot);
            if (actual.isEmpty()) continue;
            require(ItemStack.isSameItemSameComponents(canonical, actual), "source machine produced wrong material/form " + actual);
            int count = actual.getCount();
            ItemStack extracted = output.extractItem(slot, count, false);
            require(extracted.getCount() == count && ItemStack.isSameItemSameComponents(canonical, extracted), "source output extraction mismatch");
            total += count;
            if (result.isEmpty()) result = extracted; else result.grow(count);
            require(output.getStackInSlot(slot).isEmpty(), "source output was not removed");
        }
        require(total == expected, "source machine output count " + total + "/" + expected);
        return result;
    }

    private static ItemStack craft(Fixture f, CraftingMenu menu, String name, List<String> pattern, String result,
                                   Map<Character, ItemStack> tools, Map<Character, ItemStack> supplies) {
        var holder = f.level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:" + name)).orElseThrow();
        require(holder.value() instanceof SourceCraftingRecipe, "wrong source serializer for " + name);
        SourceCraftingRecipe recipe = (SourceCraftingRecipe) holder.value();
        require(recipe.pattern().equals(pattern) && !recipe.mirrored(), "wrong pinned recipe shape for " + name);
        require(menu.getCarried().isEmpty(), "craft begins with occupied cursor");
        Map<Integer, Character> toolSlots = new LinkedHashMap<>();
        Map<Integer, ItemStack> expectedRemainders = new LinkedHashMap<>();
        for (int slot = 1; slot <= 9; slot++) require(menu.getSlot(slot).getItem().isEmpty(), "uncleared crafting grid");
        for (int y = 0; y < pattern.size(); y++) for (int x = 0; x < pattern.get(y).length(); x++) {
            char symbol = pattern.get(y).charAt(x);
            if (symbol == ' ') continue;
            int slot = y * 3 + x + 1;
            if (tools.containsKey(symbol)) {
                ItemStack tool = tools.get(symbol);
                ItemStack expected = tool.copy();
                long wear = symbol == 'w' ? 800 : symbol == 'z' ? 100 : 400;
                ToolItemStateAdapter.write(expected, ToolItemStateAdapter.read(tool).orElseThrow().use(wear, true).orElseThrow());
                expectedRemainders.put(slot, expected); toolSlots.put(slot, symbol);
                menu.getSlot(slot).set(tool);
            } else {
                ItemStack supplied = supplies.get(symbol);
                require(supplied != null && !supplied.isEmpty(), "missing real produced input " + symbol + " for " + name);
                menu.getSlot(slot).set(supplied.split(1));
            }
        }
        menu.clicked(0, 0, ClickType.PICKUP, f.actor);
        ItemStack acquired = menu.getCarried().copy();
        require(acquired.getCount() == 1 && acquired.is(item(result).getItem()), "survival result click failed " + name);
        menu.setCarried(ItemStack.EMPTY);
        for (int slot = 1; slot <= 9; slot++) {
            ItemStack remainder = menu.getSlot(slot).getItem();
            if (toolSlots.containsKey(slot)) {
                require(remainder.getCount() == 1 && ItemStack.isSameItemSameComponents(remainder, expectedRemainders.get(slot)),
                    "source tool wear/components mismatch for " + name);
                tools.put(toolSlots.get(slot), remainder.copy());
                menu.getSlot(slot).set(ItemStack.EMPTY);
            } else require(remainder.isEmpty(), "material not consumed exactly once for " + name);
        }
        return acquired;
    }

    private static ItemStack collect(List<ItemStack> stacks) {
        int total = 0;
        for (ItemStack stack : stacks) {
            require(ItemStack.isSameItemSameComponents(stacks.getFirst(), stack), "mixed source output pool");
            total += stack.getCount();
        }
        ItemStack combined = stacks.getFirst().copyWithCount(total);
        for (ItemStack stack : stacks) stack.setCount(0);
        return combined;
    }

    private static final class Fixture implements AutoCloseable {
        final ServerLevel level;
        final BlockPos anchor;
        final ServerPlayer actor;
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        boolean closed;
        Fixture(GameTestHelper helper) {
            level = helper.getLevel(); anchor = helper.absolutePos(new BlockPos(1, 2, 3));
            var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-item-craft"), false);
            actor = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            new ServerGamePacketListenerImpl(level.getServer(), connection, actor, cookie);
            actor.setGameMode(GameType.SURVIVAL);
            actor.setPos(Vec3.atCenterOf(anchor).add(0, 0, 2));
            require(actor.getClass() == ServerPlayer.class && !actor.isCreative() && !actor.isSpectator(), "ordinary survival actor required");
        }
        void set(BlockPos pos, BlockState state) {
            original.putIfAbsent(pos.immutable(), level.getBlockState(pos));
            level.setBlockAndUpdate(pos, state);
        }
        MachineBlockEntity machine(BlockPos pos, String id) {
            var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(id));
            require(block != null, "missing native machine " + id);
            BlockState state = block.get().defaultBlockState();
            if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
                state = state.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
            }
            set(pos, state);
            require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "missing native machine host");
            return (MachineBlockEntity) level.getBlockEntity(pos);
        }
        @Override public void close() {
            if (closed) return;
            closed = true;
            actor.containerMenu.setCarried(ItemStack.EMPTY);
            if (actor.containerMenu != actor.inventoryMenu) actor.closeContainer();
            actor.getInventory().clearContent();
            actor.connection.getConnection().disconnect(Component.literal("GameTest fixture complete"));
            actor.discard();
            List<BlockPos> touched = new ArrayList<>(original.keySet());
            for (BlockPos pos : touched) if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
            for (int i = touched.size() - 1; i >= 0; i--) level.setBlockAndUpdate(touched.get(i), original.get(touched.get(i)));
        }
    }

    private static InteractionResult click(ServerPlayer player, BlockPos source, Direction face) {
        Vec3 hit = Vec3.atCenterOf(source).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, face, source, false));
    }
    private static ItemStack tool(String role) {
        ItemStack stack = item("gt6modern:standalone_tool_" + role);
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("spruce"),
            100_000, 5_000, 0, 0, 0, "default"));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Pipeline acquisition " + role));
        return stack;
    }
    private static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing native item " + id);
        return stack;
    }
    private static ItemStack form(String material, String form, int count) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count); }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
