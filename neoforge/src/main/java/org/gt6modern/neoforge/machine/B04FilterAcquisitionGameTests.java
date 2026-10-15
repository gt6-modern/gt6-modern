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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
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
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.SourceCraftingRecipe;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * Real source Welder/Bath cycles supply every casing and galvanized curved plate
 * consumed below. Ordinary survival ServerPlayers then craft, place, configure and
 * use all four Filters. Materials, zinc, light energy and usable tools are supplied
 * starting inputs; this is not B02 manufacturing or fresh-world progression proof.
 * The in-process packet listener does not establish TCP or concurrent-client play.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FilterAcquisitionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String WELDER = "gt6modern:machine/basic_processing/20333";
    private static final String BATH = "gt6modern:machine/basic_processing/22002";
    private static final String ITEM_PIPE = "gt6modern:transport/item_pipe/25102";
    private static final String FLUID_PIPE = "gt6modern:transport/fluid_pipe/26262";
    private static final int NORMAL_WELD_TICKS = 1536;
    private static final int ROBUST_WELD_TICKS = 2688;

    /** Fixture-only preflight; supplied Filter blocks do not establish manufacturing or recipes. */
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_filter_acquisition")
    public static void providedFilterBlocksConfigureAndConserveTransfersForAllFourProfiles(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            for (int id = 30256; id <= 30259; id++) {
                placeConfigureAndTransfer(f, item(filterId(id)), id);
            }
        }
        helper.succeed();
    }

    /** Source inputs are supplied; this closes detach/reset/reuse rather than upstream manufacture. */
    @GameTest(template = TEMPLATE, timeoutTicks = 240, batch = "b04_filter_acquisition")
    public static void detachedCoverAliasesResetAndCraftAllFourFiltersThroughSurvivalMenus(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            BlockPos hostPos = f.anchor.west(2);
            MachineBlockEntity host = f.machine(hostPos, "gt6modern:machine/placeable/30002");
            List<ItemStack> detachedItems = new ArrayList<>();
            List<ItemStack> detachedFluids = new ArrayList<>();
            for (int i = 0; i < 6; i++) detachedItems.add(detachCover(f, host, 1023));
            for (int i = 0; i < 4; i++) detachedFluids.add(detachCover(f, host, 1024));
            ItemStack itemCovers = collect(detachedItems);
            ItemStack fluidCovers = collect(detachedFluids);
            f.set(f.anchor, Blocks.CRAFTING_TABLE.defaultBlockState());
            f.actor.setPos(Vec3.atCenterOf(f.anchor).add(0, 0, 2));
            require(click(f.actor, f.anchor, Direction.SOUTH).consumesAction(), "table click failed");
            require(f.actor.containerMenu instanceof CraftingMenu, "native crafting menu missing");
            CraftingMenu menu = (CraftingMenu) f.actor.containerMenu;
            for (int coverId : new int[] {1023, 1024}) {
                ItemStack configured = (coverId == 1023 ? itemCovers : fluidCovers).split(1);
                configured.set(DataComponents.CUSTOM_NAME, Component.literal("Detached configuration"));
                CompoundTag data = new CompoundTag(); data.putBoolean("inverted", true);
                configured.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                menu.getSlot(1).set(configured);
                menu.clicked(0, 0, ClickType.PICKUP, f.actor);
                require(ItemStack.matches(menu.getCarried(), item(cover(coverId))),
                    "detached alias reset must yield one fresh canonical cover");
                require(menu.getSlot(1).getItem().isEmpty(), "reset must consume exactly one detached cover");
                menu.setCarried(ItemStack.EMPTY);
            }
            Map<Character, ItemStack> tools = new LinkedHashMap<>();
            tools.put('h', tool("hardhammer")); tools.put('w', tool("wrench"));
            String[] names = {"items", "fluids", "items_fluids", "prefix"};
            List<List<String>> patterns = List.of(List.of(" hY", "ZMZ", "Yw "), List.of("Xh ", "ZMZ", " wX"),
                List.of("XhY", "ZMF", "YwX"), List.of("XZY", "hMw", "YZX"));
            ItemStack itemPipes = item(ITEM_PIPE).copyWithCount(6);
            ItemStack fluidPipes = item(FLUID_PIPE).copyWithCount(6);
            for (int index = 0; index < names.length; index++) {
                Map<Character, ItemStack> supplies = new LinkedHashMap<>();
                supplies.put('M', form("steel_galvanized", index < 2 ? "casing_machine" : "casing_machine_double", 1));
                supplies.put('Z', index == 1 ? fluidCovers : itemCovers);
                supplies.put('F', fluidCovers); supplies.put('X', fluidPipes); supplies.put('Y', itemPipes);
                ItemStack result = craft(f, menu, names[index], patterns.get(index), filterId(30256 + index), tools, supplies);
                require(result.getComponentsPatch().isEmpty(), "detached cover configuration leaked into Filter output");
            }
            require(itemCovers.isEmpty() && fluidCovers.isEmpty(), "eight detached aliases were not consumed by four Filters");
            require(itemPipes.isEmpty() && fluidPipes.isEmpty(), "pipe quantities changed");
        }
        helper.succeed();
    }

    private static ItemStack detachCover(Fixture f, MachineBlockEntity host, int coverId) {
        BlockPos pos = host.getBlockPos();
        f.actor.setPos(Vec3.atCenterOf(pos).add(0, 0, 2));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, item(cover(coverId)));
        require(click(f.actor, pos, Direction.SOUTH).consumesAction(), "catalog cover install click failed");
        var side = org.gt6modern.neoforge.attachment.AttachmentDirections.attachmentSide(Direction.SOUTH);
        require(host.attachments().attachment(side).isPresent() && f.actor.getMainHandItem().isEmpty(),
            "catalog cover did not install and consume one");
        f.actor.setShiftKeyDown(true);
        try {
            require(click(f.actor, pos, Direction.SOUTH).consumesAction(), "cover removal click failed");
        } finally { f.actor.setShiftKeyDown(false); }
        require(host.attachments().attachment(side).isEmpty(), "cover remains installed after removal");
        String alias = "gt6modern:" + (coverId == 1023 ? "item" : "fluid") + "_filter_cover";
        ItemStack returned = ItemStack.EMPTY;
        for (int slot = 0; slot < f.actor.getInventory().getContainerSize(); slot++) {
            ItemStack stack = f.actor.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            require(returned.isEmpty() && stack.getCount() == 1 && stack.is(item(alias).getItem()),
                "removal must return exactly one functional cover alias");
            returned = f.actor.getInventory().removeItem(slot, 1);
        }
        require(!returned.isEmpty(), "detached cover was not returned to actor inventory");
        return returned;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 6000, batch = "b04_filter_acquisition")
    public static void naturalWeldingAndGalvanizingSupplyFourSurvivalCraftedConfiguredFilters(GameTestHelper helper) {
        Fixture f = new Fixture(helper);
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { f.close(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) { f.close(); }
        });
        List<MachineBlockEntity> welders = new ArrayList<>();
        List<MachineBlockEntity> casingBaths = new ArrayList<>();
        MachineBlockEntity plateBath;
        try {
            for (BlockPos relative : List.of(new BlockPos(1, 2, 1), new BlockPos(3, 2, 1),
                    new BlockPos(5, 2, 1), new BlockPos(1, 2, 3))) {
                welders.add(f.machine(helper.absolutePos(relative), WELDER));
            }
            for (BlockPos relative : List.of(new BlockPos(5, 2, 3), new BlockPos(1, 2, 5),
                    new BlockPos(3, 2, 5), new BlockPos(5, 2, 5))) {
                casingBaths.add(f.machine(helper.absolutePos(relative), BATH));
            }
            plateBath = f.machine(helper.absolutePos(new BlockPos(3, 2, 3)), BATH);
        } catch (RuntimeException failed) { f.close(); throw failed; }

        helper.startSequence().thenIdle(1).thenExecute(() -> {
            for (int index = 0; index < welders.size(); index++) {
                MachineBlockEntity welder = welders.get(index);
                insert(welder, 0, form("steel", index < 2 ? "plate" : "plate_double", 6));
                insert(welder, 1, form("steel", "stick_long", 2));
                welder.basicProcessing().setRecipeSelector(0);
                int ticks = index < 2 ? NORMAL_WELD_TICKS : ROBUST_WELD_TICKS;
                int packets = ticks * 16 / 512;
                require(welder.nativeEnergyHandler(Direction.UP).receive(
                    new EnergyPacket(EnergyTypeId.gt6Modern("light"), 512, packets), false).acceptedPackets() == packets,
                    "Welder rejected its exact LU16 source-cycle budget");
            }
            insert(plateBath, 0, form("steel", "plate_curved", 18));
            zinc(plateBath, 18 * 16);
        }).thenIdle(1).thenExecute(() -> {
            for (int index = 0; index < welders.size(); index++) {
                assertActive(welders.get(index), "forming/handlers_" + (index < 2 ? 351 : 352) + "/steel",
                    index < 2 ? NORMAL_WELD_TICKS : ROBUST_WELD_TICKS, 16);
            }
            assertActive(plateBath, "forming/handlers_722/steel/plate_curved", 144, 0);
        }).thenIdle(NORMAL_WELD_TICKS + 5).thenExecute(() -> {
            for (int index = 0; index < 2; index++) {
                ItemStack actual = takeOutput(welders.get(index), "steel", "casing_machine", 1);
                require(welders.get(index).basicProcessing().energyBuffer().storedUnits() == 0, "normal Welder source energy conservation");
                insert(casingBaths.get(index), 0, actual);
                zinc(casingBaths.get(index), 128);
            }
        }).thenIdle(1).thenExecute(() -> {
            for (int index = 0; index < 2; index++) {
                assertActive(casingBaths.get(index), "forming/handlers_722/steel/casing_machine", 1152, 0);
            }
        }).thenIdle(ROBUST_WELD_TICKS - NORMAL_WELD_TICKS + 5).thenExecute(() -> {
            for (int index = 2; index < 4; index++) {
                ItemStack actual = takeOutput(welders.get(index), "steel", "casing_machine_double", 1);
                require(welders.get(index).basicProcessing().energyBuffer().storedUnits() == 0, "robust Welder source energy conservation");
                insert(casingBaths.get(index), 0, actual);
                zinc(casingBaths.get(index), 224);
            }
        }).thenIdle(1).thenExecute(() -> {
            for (int index = 2; index < 4; index++) {
                assertActive(casingBaths.get(index), "forming/handlers_722/steel/casing_machine_double", 2016, 0);
            }
        }).thenIdle(2016 + 5).thenExecute(() -> {
            List<ItemStack> casings = new ArrayList<>();
            for (int index = 0; index < 4; index++) {
                casings.add(takeOutput(casingBaths.get(index), "steel_galvanized",
                    index < 2 ? "casing_machine" : "casing_machine_double", 1));
                emptyFluidInputs(casingBaths.get(index));
            }
            ItemStack galvanizedPlates = takeOutput(plateBath, "steel_galvanized", "plate_curved", 18);
            emptyFluidInputs(plateBath);
            // Every production item above is extracted from a completed real machine.
            // Clearing empty machines makes room for the player-facing consumer chain.
            for (MachineBlockEntity machine : welders) f.set(machine.getBlockPos(), Blocks.AIR.defaultBlockState());
            for (MachineBlockEntity machine : casingBaths) f.set(machine.getBlockPos(), Blocks.AIR.defaultBlockState());
            f.set(plateBath.getBlockPos(), Blocks.AIR.defaultBlockState());
            List<ItemStack> filters = craftAll(f, casings, galvanizedPlates);
            for (int index = 0; index < filters.size(); index++) {
                placeConfigureAndTransfer(f, filters.get(index), 30256 + index);
            }
        }).thenSucceed();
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

    private static void zinc(MachineBlockEntity machine, int amount) {
        FluidStack zinc = new FluidStackAdapter().toPlatform(new FluidVolume(FluidId.gt6Modern("molten_zinc"), amount));
        require(machine.fluidHandler(Direction.UP).fill(zinc, IFluidHandler.FluidAction.EXECUTE) == amount,
            "Bath rejected exact molten zinc quantity");
        require(zinc.getAmount() == amount, "Bath mutated caller's zinc stack");
    }

    private static void emptyFluidInputs(MachineBlockEntity machine) {
        IFluidHandler input = machine.fluidHandler(Direction.UP);
        for (int tank = 0; tank < input.getTanks(); tank++) require(input.getFluidInTank(tank).isEmpty(), "Bath left zinc input");
        IFluidHandler output = machine.fluidHandler(Direction.DOWN);
        for (int tank = 0; tank < output.getTanks(); tank++) require(output.getFluidInTank(tank).isEmpty(), "Bath invented fluid output");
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

    private static List<ItemStack> craftAll(Fixture f, List<ItemStack> actualCasings, ItemStack actualGalvanizedPlates) {
        BlockPos table = f.anchor;
        f.set(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        f.actor.setPos(Vec3.atCenterOf(table).add(0, 0, 2));
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        require(click(f.actor, table, Direction.SOUTH).consumesAction(), "survival table click was rejected");
        require(f.actor.containerMenu instanceof CraftingMenu, "table click did not open real CraftingMenu");
        CraftingMenu menu = (CraftingMenu) f.actor.containerMenu;
        Map<Character, ItemStack> tools = new LinkedHashMap<>();
        tools.put('h', tool("hardhammer")); tools.put('w', tool("wrench"));
        tools.put('d', tool("screwdriver")); tools.put('z', tool("bending_cylinder"));
        ItemStack aluminiumScrews = form("aluminium", "screw", 8);
        ItemStack aluminiumPlates = form("aluminium", "plate", 8);
        ItemStack zincFoils = form("zinc", "foil", 32);
        List<ItemStack> blanks = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            blanks.add(craft(f, menu, "blank_cover", List.of("Sh", "Pd"), cover(1000), tools,
                Map.of('S', aluminiumScrews, 'P', aluminiumPlates)));
        }
        require(aluminiumScrews.isEmpty() && aluminiumPlates.isEmpty(), "eight blank covers did not consume exact aluminium");
        List<ItemStack> itemCovers = new ArrayList<>();
        List<ItemStack> fluidCovers = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            boolean item = i < 5;
            ItemStack cover = craft(f, menu, item ? "item_filter_cover" : "fluid_filter_cover",
                item ? List.of(" Z ", "ZQZ", " Z ") : List.of("Z Z", " Q ", "Z Z"), cover(item ? 1023 : 1024), tools,
                Map.of('Z', zincFoils, 'Q', blanks.get(i)));
            require(blanks.get(i).isEmpty(), "cover recipe did not consume its real crafted blank");
            (item ? itemCovers : fluidCovers).add(cover);
        }
        require(zincFoils.isEmpty(), "eight filter covers did not consume32 zinc foil");
        ItemStack electrumPlates = form("electrum", "plate_curved", 18);
        List<ItemStack> itemPipes = new ArrayList<>();
        List<ItemStack> fluidPipes = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            itemPipes.add(craft(f, menu, "electrum_medium_item_pipe", List.of("PPP", "wzh"), ITEM_PIPE, tools,
                Map.of('P', electrumPlates)));
            fluidPipes.add(craft(f, menu, "galvanized_medium_fluid_pipe", List.of("PPP", "wzh"), FLUID_PIPE, tools,
                Map.of('P', actualGalvanizedPlates)));
        }
        require(electrumPlates.isEmpty() && actualGalvanizedPlates.isEmpty(), "six pipes per material did not consume18 actual curved plates");
        ItemStack itemCoverPool = collect(itemCovers), fluidCoverPool = collect(fluidCovers);
        ItemStack itemPipePool = collect(itemPipes), fluidPipePool = collect(fluidPipes);
        String[] names = {"items", "fluids", "items_fluids", "prefix"};
        List<List<String>> patterns = List.of(List.of(" hY", "ZMZ", "Yw "), List.of("Xh ", "ZMZ", " wX"),
            List.of("XhY", "ZMF", "YwX"), List.of("XZY", "hMw", "YZX"));
        List<ItemStack> filters = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            filters.add(craft(f, menu, names[i], patterns.get(i), filterId(30256 + i), tools,
                Map.of('M', actualCasings.get(i), 'Z', i == 1 ? fluidCoverPool : itemCoverPool,
                    'F', fluidCoverPool, 'X', fluidPipePool, 'Y', itemPipePool)));
            require(actualCasings.get(i).isEmpty(), "Filter did not consume actual galvanized casing");
        }
        require(itemCoverPool.isEmpty() && fluidCoverPool.isEmpty() && itemPipePool.isEmpty() && fluidPipePool.isEmpty(),
            "four Filters did not conserve all8covers and12pipes");
        // Eight blanks + twelve pipes + four Filters: source400 hammer wear each.
        require(ToolItemStateAdapter.read(tools.get('h')).orElseThrow().damage() == 5_000 + 24 * 400, "accumulated hammer wear");
        require(ToolItemStateAdapter.read(tools.get('w')).orElseThrow().damage() == 5_000 + 16 * 800, "accumulated wrench wear");
        require(ToolItemStateAdapter.read(tools.get('d')).orElseThrow().damage() == 5_000 + 8 * 400, "accumulated screwdriver wear");
        require(ToolItemStateAdapter.read(tools.get('z')).orElseThrow().damage() == 5_000 + 12 * 100, "accumulated cylinder wear");
        f.actor.closeContainer();
        require(f.actor.containerMenu == f.actor.inventoryMenu, "crafting close left stale menu");
        f.set(table, Blocks.AIR.defaultBlockState());
        return filters;
    }

    private static ItemStack craft(Fixture f, CraftingMenu menu, String name, List<String> pattern, String result,
                                   Map<Character, ItemStack> tools, Map<Character, ItemStack> supplies) {
        var holder = f.level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b04/filter_blocks/" + name)).orElseThrow();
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

    private static void placeConfigureAndTransfer(Fixture f, ItemStack crafted, int id) {
        BlockPos source = f.anchor;
        f.set(source, Blocks.AIR.defaultBlockState());
        f.set(source.below(), Blocks.STONE.defaultBlockState());
        f.actor.setPos(Vec3.atCenterOf(source).add(0, 0, 2));
        f.actor.setXRot(0); f.actor.setYRot(0);
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, crafted);
        require(click(f.actor, source.below(), Direction.UP).consumesAction(), "crafted Filter placement rejected " + id);
        require(f.actor.getMainHandItem().isEmpty(), "survival placement did not consume crafted Filter " + id);
        require(f.level.getBlockEntity(source) instanceof MachineBlockEntity, "crafted Filter has no native host");
        MachineBlockEntity host = (MachineBlockEntity) f.level.getBlockEntity(source);
        require(f.level.getBlockState(source).getBlock() == Gt6Blocks.machineBlocks().get(ResourceLocation.parse(filterId(id))).get(),
            "placement changed Filter identity");
        require(host.filter() != null, "crafted Filter has no runtime");
        require(click(f.actor, source, Direction.SOUTH).consumesAction() && f.actor.containerMenu instanceof FilterMenu,
            "ordinary player did not open crafted Filter menu " + id);
        FilterMenu menu = (FilterMenu) f.actor.containerMenu;
        ItemStack sample = id == 30259 ? form("steel", "plate", 7) : new ItemStack(Items.STONE, 7);
        sample.set(DataComponents.CUSTOM_NAME, Component.literal("Acquired Filter sample"));
        if (id != 30257) ghostSample(menu, f.actor, 0, sample, false);
        if (id == 30257 || id == 30258) {
            ghostSample(menu, f.actor, id == 30257 ? 0 : 1, new ItemStack(Items.WATER_BUCKET), id == 30258);
        }
        menu.setCarried(ItemStack.EMPTY);
        f.actor.closeContainer();
        require(f.actor.containerMenu == f.actor.inventoryMenu, "Filter close left stale current menu");
        Direction front = host.filter().front();
        Direction access = front.getOpposite();
        BlockPos endpoint = source.relative(front);
        if (id != 30257) {
            f.set(endpoint, Blocks.CHEST.defaultBlockState());
            IItemHandler facade = f.level.getCapability(Capabilities.ItemHandler.BLOCK, source, access);
            IItemHandler target = f.level.getCapability(Capabilities.ItemHandler.BLOCK, endpoint, front.getOpposite());
            require(facade != null && target != null, "crafted Filter item capabilities absent");
            ItemStack offered = sample.copy();
            require(facade.insertItem(0, offered, true).isEmpty() && target.getStackInSlot(0).isEmpty(), "item simulation mutated destination");
            require(facade.insertItem(0, new ItemStack(Items.DIRT, 7), false).getCount() == 7, "configured Filter admitted wrong item");
            invertTwice(f, source, () -> require(facade.insertItem(0, offered, false).getCount() == 7,
                "real screwdriver inversion did not reject configured item"));
            require(facade.insertItem(0, offered, false).isEmpty(), "crafted configured Filter rejected matching item");
            require(offered.getCount() == 7 && target.getStackInSlot(0).getCount() == 7
                && ItemStack.isSameItemSameComponents(target.getStackInSlot(0), offered), "item transfer lost count/components");
            ItemStack simulated = facade.extractItem(0, 3, true);
            require(simulated.getCount() == 3 && target.getStackInSlot(0).getCount() == 7, "extract simulation mutated chest");
            ItemStack drained = facade.extractItem(0, 7, false);
            require(drained.getCount() == 7 && ItemStack.isSameItemSameComponents(sample, drained)
                && target.getStackInSlot(0).isEmpty(), "item extraction failed source conservation");
            require(ItemStack.matches(offered, sample), "crafted Filter extraction mutated caller-owned sample");
            f.set(endpoint, Blocks.AIR.defaultBlockState());
        } else require(f.level.getCapability(Capabilities.ItemHandler.BLOCK, source, access) == null, "fluid-only Filter exposes items");
        if (id != 30256) {
            // A real bronze drum has its own block entity and no horizontal FACING property.
            var drum = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32716"));
            require(drum != null, "missing native bronze drum");
            f.set(endpoint, drum.get().defaultBlockState());
            IFluidHandler facade = f.level.getCapability(Capabilities.FluidHandler.BLOCK, source, access);
            IFluidHandler target = f.level.getCapability(Capabilities.FluidHandler.BLOCK, endpoint, front.getOpposite());
            require(facade != null && target != null, "crafted Filter fluid capabilities absent");
            FluidStack water = new FluidStack(Fluids.WATER, 1000);
            water.set(DataComponents.CUSTOM_NAME, Component.literal("Acquired Filter fluid"));
            require(facade.fill(water, IFluidHandler.FluidAction.SIMULATE) == 1000 && totalFluid(target) == 0, "fluid simulation mutated drum");
            if (id != 30259) {
                require(facade.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.SIMULATE) == 0, "fluid rule admitted wrong fluid");
                invertTwice(f, source, () -> require(facade.fill(water, IFluidHandler.FluidAction.EXECUTE) == 0,
                    "real screwdriver inversion did not reject configured fluid"));
            }
            require(facade.fill(water, IFluidHandler.FluidAction.EXECUTE) == 1000 && water.getAmount() == 1000, "matching fluid transfer failed");
            require(totalFluid(target) == 1000, "fluid transfer quantity changed");
            FluidStack simulated = facade.drain(1000, IFluidHandler.FluidAction.SIMULATE);
            require(simulated.getAmount() == 1000 && FluidStack.isSameFluidSameComponents(water, simulated)
                && totalFluid(target) == 1000, "amount drain simulation/components changed");
            FluidStack drained = facade.drain(water, IFluidHandler.FluidAction.EXECUTE);
            require(drained.getAmount() == 1000 && FluidStack.isSameFluidSameComponents(water, drained)
                && totalFluid(target) == 0, "typed fluid drain violated conservation");
            f.set(endpoint, Blocks.AIR.defaultBlockState());
        } else require(f.level.getCapability(Capabilities.FluidHandler.BLOCK, source, access) == null, "item-only Filter exposes fluids");
        f.set(source, Blocks.AIR.defaultBlockState());
    }

    private static void ghostSample(FilterMenu menu, ServerPlayer player, int slot, ItemStack sample, boolean convertFluid) {
        ItemStack before = sample.copy();
        menu.setCarried(sample);
        menu.clicked(slot, 0, ClickType.PICKUP, player);
        require(menu.getCarried().getCount() == before.getCount() && ItemStack.isSameItemSameComponents(menu.getCarried(), before),
            "Filter ghost sampling consumed or changed held input");
        menu.setCarried(ItemStack.EMPTY);
        if (convertFluid) menu.clicked(slot, 1, ClickType.PICKUP, player);
    }

    private static void invertTwice(Fixture f, BlockPos source, Runnable invertedAssertion) {
        ItemStack screwdriver = tool("screwdriver");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, screwdriver);
        require(click(f.actor, source, Direction.SOUTH).consumesAction(), "real screwdriver inversion click failed");
        require(ToolItemStateAdapter.read(f.actor.getMainHandItem()).orElseThrow().damage() == 5020,
            "screwdriver inversion must use source2000 work at100/10000 ratio");
        invertedAssertion.run();
        require(click(f.actor, source, Direction.SOUTH).consumesAction(), "second screwdriver inversion click failed");
        require(ToolItemStateAdapter.read(f.actor.getMainHandItem()).orElseThrow().damage() == 5040, "second inversion wear");
        f.actor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static int totalFluid(IFluidHandler handler) {
        int total = 0;
        for (int tank = 0; tank < handler.getTanks(); tank++) total += handler.getFluidInTank(tank).getAmount();
        return total;
    }

    private static final class Fixture implements AutoCloseable {
        final ServerLevel level;
        final BlockPos anchor;
        final ServerPlayer actor;
        final Map<BlockPos, BlockState> original = new LinkedHashMap<>();
        boolean closed;
        Fixture(GameTestHelper helper) {
            level = helper.getLevel(); anchor = helper.absolutePos(new BlockPos(3, 2, 3));
            var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "b04-filter-craft"), false);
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
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Filter acquisition " + role));
        return stack;
    }
    private static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        require(!stack.isEmpty(), "missing native item " + id);
        return stack;
    }
    private static ItemStack form(String material, String form, int count) { return MaterialFormStacks.create(MaterialId.gt6Modern(material), form, count); }
    private static String cover(int id) { return "gt6modern:standalone_multi_item_technological_" + id; }
    private static String filterId(int id) { return "gt6modern:machine/storage_item/" + id; }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
