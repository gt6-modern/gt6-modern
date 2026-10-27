// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.ToolCraftingTransaction;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import static org.gt6modern.neoforge.gametest.B02HandFormingSurvivalGameTests.*;

/** Supplied raw items and placed rock/log fixtures, never a worldgen or complete-survival claim. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02HandToolSupplyGameTests {
    static final String TEMPLATE = B02ToolManufacturingGameTests.TEMPLATE;
    private static final BlockPos FURNACES = new BlockPos(602000, 300, 602000);

    @GameTest(template = TEMPLATE, timeoutTicks = 8500, manualOnly = true)
    public void rawInputsSmeltOnWorldTicksAndManufactureEmitterTools(GameTestHelper helper) {
        manufacture(helper, FURNACES, chain -> {
            emitter(chain);
            check(chain.damage("screwdriver") == 800 && chain.damage("wirecutter") == 400, "emitter must pay both acquired tools");
            force(helper.getLevel(), FURNACES, false);
            helper.succeed();
        });
    }

    static void manufacture(GameTestHelper helper, BlockPos base, Consumer<Chain> done) {
        Chain chain = new Chain(helper);
        // Exact declared raw inputs. No tool, head, plate, rod, bolt, screw or furnace is supplied.
        supply(chain, Items.COBBLESTONE, 130);
        supply(chain, Items.RAW_IRON, 25);
        supply(chain, Items.COAL, 16);
        supply(chain, Items.OAK_LOG, 8);
        supply(chain, Items.FLINT, 1);
        for (int i = 0; i < 8; i++) {
            var grid = grid(); grid.set(0, chain.take(Items.OAK_LOG, 1)); chain.give(chain.craft("minecraft:oak_planks", grid));
        }
        check(chain.count(Items.OAK_PLANKS) == 16, "source ordinary logs must produce two planks each");
        for (int i = 0; i < 4; i++) {
            var grid = grid(); grid.set(0, chain.take(Items.OAK_PLANKS, 1)); grid.set(3, chain.take(Items.OAK_PLANKS, 1));
            chain.give(chain.craft("minecraft:stick", grid));
        }
        force(helper.getLevel(), base, true);
        for (int lane = 0; lane < 4; lane++) {
            var grid = grid();
            for (int slot : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) grid.set(slot, chain.take(Items.COBBLESTONE, 1));
            chain.place(chain.craft("minecraft:furnace", grid), base.offset(lane * 2, 0, 0));
            var furnace = furnace(helper.getLevel(), base, lane);
            furnace.setItem(0, chain.take(Items.COBBLESTONE, lane == 3 ? 2 : 32));
            furnace.setItem(1, chain.take(Items.COAL, 4));
            furnace.setChanged();
        }
        check(chain.count(Items.COBBLESTONE) == 0 && chain.count(Items.COAL) == 0, "furnaces must consume the paid setup budget");
        chain.player.setPos(chain.table.getBlockPos().getCenter());
        long start = helper.getLevel().getGameTime();
        boolean[] ironQueued = {false};
        helper.startSequence().thenWaitUntil(() -> {
            var last = furnace(helper.getLevel(), base, 3);
            if (!ironQueued[0] && last.getItem(2).is(Items.STONE) && last.getItem(2).getCount() == 2) {
                check(last.getItem(0).isEmpty(), "two cobblestone batch not consumed");
                chain.give(last.removeItemNoUpdate(2));
                last.setItem(0, chain.take(Items.RAW_IRON, 25));
                last.setChanged();
                ironQueued[0] = true;
            }
            check(ironQueued[0], "waiting ordinary furnace ticks for the first two stones");
            for (int lane = 0; lane < 4; lane++) {
                var furnace = furnace(helper.getLevel(), base, lane);
                check(furnace.getItem(0).isEmpty() && furnace.getItem(2).is(lane == 3 ? Items.IRON_INGOT : Items.STONE)
                    && furnace.getItem(2).getCount() == (lane == 3 ? 25 : 32), "waiting real parallel furnace outputs");
                check(furnace.getItem(1).isEmpty(), "exact four-coal lane was not consumed");
            }
        }).thenExecute(() -> {
            check(helper.getLevel().getGameTime() - start >= 6399, "smelting bypassed ordinary server ticks");
            for (int lane = 0; lane < 4; lane++) chain.give(furnace(helper.getLevel(), base, lane).removeItemNoUpdate(2));
            check(chain.count(Items.STONE) == 98 && chain.count(Items.IRON_INGOT) == 25 && chain.count(Items.RAW_IRON) == 0, "raw smelting conservation");
            tools(chain);
            done.accept(chain);
        });
    }

    static void tools(Chain chain) {
        chain.scrapStorage(); // Ten additional placed log fixtures -> three paid chests; not worldgen.
        chain.stoneHammer(); // Six placed surface-rock fixtures -> actual collected items.
        chain.ironHammer();
        for (int i = 0; i < 7; i++) chain.plate();
        chain.knife(); acquireFile(chain);
        for (int i = 0; i < 5; i++) chain.rod();

        var grid = grid();
        grid.set(0, chain.take(item("gt6modern:standalone_tool_hardhammer"), 1));
        grid.set(1, chain.take(item("gt6modern:form_stick"), 1));
        grid.set(3, chain.take(item("gt6modern:form_stick"), 1));
        grid.set(4, chain.take(item("gt6modern:standalone_tool_file"), 1));
        rejectWrongHeadInputs(chain, grid);
        paid(chain, "iron_screwdriver_head", grid);
        assemble(chain, "screwdriver");
        grid = grid();
        grid.set(0, chain.take(item("gt6modern:form_plate"), 1));
        grid.set(1, chain.take(item("gt6modern:form_plate"), 1));
        grid.set(3, chain.take(item("gt6modern:standalone_tool_file"), 1));
        grid.set(4, chain.take(item("gt6modern:standalone_tool_hardhammer"), 1));
        paid(chain, "iron_saw_head", grid); assemble(chain, "saw");
        grid = grid();
        grid.set(0, chain.take(item("gt6modern:standalone_tool_saw"), 1));
        grid.set(4, chain.take(item("gt6modern:form_stick"), 1));
        paid(chain, "iron_bolt", grid);
        check(chain.materialCount("bolt", "iron") == 2, "one rod must produce exactly two bolts");
        grid = grid();
        grid.set(0, chain.take(item("gt6modern:standalone_tool_file"), 1));
        grid.set(1, chain.take(item("gt6modern:form_bolt"), 1));
        grid.set(3, chain.take(item("gt6modern:form_bolt"), 1));
        paid(chain, "iron_screw", grid);
        grid = grid();
        for (int slot : new int[]{0, 2, 4}) grid.set(slot, chain.take(item("gt6modern:form_plate"), 1));
        grid.set(1, chain.take(item("gt6modern:standalone_tool_file"), 1));
        grid.set(3, chain.take(item("gt6modern:standalone_tool_hardhammer"), 1));
        grid.set(5, chain.take(item("gt6modern:standalone_tool_screwdriver"), 1));
        grid.set(6, chain.take(item("gt6modern:form_stick"), 1));
        grid.set(7, chain.take(item("gt6modern:form_screw"), 1));
        grid.set(8, chain.take(item("gt6modern:form_stick"), 1));
        paid(chain, "iron_wirecutter", grid);
        check(chain.operations == 14 && chain.anvils == 14 && chain.count(Items.STONE) == 0
            && chain.count(Items.IRON_INGOT) == 0, "paid anvil/iron budget changed");
        check(chain.scrapTotal("stone") == chain.stoneDebris && chain.stoneDebris >= 672 && chain.stoneDebris <= 882,
            "spent anvils lost actual scraps");
        check(chain.scrapTotal("iron") == chain.ironDebris && chain.ironDebris >= 0 && chain.ironDebris <= 63, "plate scrap conservation");
        check(chain.count(Items.OAK_PLANKS) == 4 && chain.count(Items.STICK) == 10, "wood/handle budget changed");
        chain.assertTool("hardhammer", "iron", "wood", 25600, 8200);
        chain.assertTool("file", "iron", "wood", 25600, 3600);
        chain.assertTool("knife", "flint", "wood", 4800, 100);
        chain.assertTool("saw", "iron", "wood", 25600, 100);
        chain.assertTool("screwdriver", "iron", "wood", 25600, 400);
        chain.assertTool("wirecutter", "iron", "iron", 25600, 0);
    }

    private static void acquireFile(Chain chain) {
        var actual = grid();
        actual.set(1, chain.take(item("gt6modern:form_plate"), 1));
        actual.set(4, chain.take(item("gt6modern:form_plate"), 1));
        actual.set(5, chain.take(item("gt6modern:standalone_tool_knife"), 1));
        CraftingRecipe recipe = (CraftingRecipe) chain.helper.getLevel().getRecipeManager()
            .byKey(ResourceLocation.parse("gt6modern:b02/iron_file_head")).orElseThrow().value();
        // Loader_Tools304 includes the leading blank column; do not move the paid source layout.
        var shifted = grid(); shifted.set(0, actual.get(1)); shifted.set(3, actual.get(4)); shifted.set(4, actual.get(5));
        check(!recipe.matches(CraftingInput.of(3, 3, shifted), chain.helper.getLevel()), "file head accepted horizontal translation");
        var mirrored = grid(); mirrored.set(1, actual.get(1)); mirrored.set(4, actual.get(4)); mirrored.set(3, actual.get(5));
        check(!recipe.matches(CraftingInput.of(3, 3, mirrored), chain.helper.getLevel()), "file head accepted source-forbidden mirror");
        paid(chain, "iron_file_head", actual);
        check(chain.damage("knife") == 100, "file head did not pay exactly 100 knife wear");
        assemble(chain, "file");
        chain.assertTool("file", "iron", "wood", 25600, 0);
    }

    private static void assemble(Chain chain, String form) {
        var grid = grid(); grid.set(0, chain.take(item("gt6modern:form_tool_head_" + form), 1));
        grid.set(8, chain.take(Items.STICK, 1)); paid(chain, "iron_" + form, grid);
    }
    private static void paid(Chain chain, String path, List<ItemStack> grid) {
        chain.give(transaction(chain, "gt6modern:b02/" + path, grid));
    }
    private static ItemStack transaction(Chain chain, String id, List<ItemStack> grid) {
        var recipe = (CraftingRecipe) chain.helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(id)).orElseThrow().value();
        var input = CraftingInput.of(3, 3, grid);
        check(recipe.matches(input, chain.helper.getLevel()), "source recipe rejected " + id);
        var expected = recipe.assemble(input, chain.helper.getLevel().registryAccess());
        chain.menu = B02CraftingResultSelectionGameTests.open(chain.helper, chain.player, chain.table);
        for (int slot = 0; slot < 9; slot++) {
            check(chain.table.inventory().getStackInSlot(21 + slot).isEmpty(), "unspent input overwritten");
            chain.table.inventory().setStackInSlot(21 + slot, grid.get(slot));
        }
        chain.menu.broadcastChanges();
        if (id.equals("gt6modern:b02/iron_file_head"))
            check(ItemStack.matches(ToolCraftingTransaction.preview(chain.table), expected), "padded file-head preview lost physical layout");
        int stale = chain.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
        int changedSlot = 0;
        while (changedSlot < 9 && grid.get(changedSlot).isEmpty()) changedSlot++;
        check(changedSlot < 9, "stale-request fixture requires an occupied input");
        var retained = chain.table.inventory().extractItem(21 + changedSlot, 64, false);
        chain.menu.broadcastChanges();
        chain.table.inventory().setStackInSlot(21 + changedSlot, retained);
        chain.menu.broadcastChanges();
        check(!chain.menu.clickMenuButton(chain.player, stale) && chain.menu.getCarried().isEmpty(), "stale TAKE produced output");
        for (int attempt = 0; attempt < chain.menu.matchingResultCount() && !ItemStack.matches(chain.menu.getSlot(33).getItem(), expected); attempt++)
            check(chain.menu.clickMenuButton(chain.player, chain.menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "result selection failed");
        check(ItemStack.matches(chain.menu.getSlot(33).getItem(), expected), "wrong selected result");
        chain.menu.setCarried(chain.take(Items.STICK, 1));
        check(!chain.menu.clickMenuButton(chain.player, chain.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT)), "blocked cursor accepted TAKE");
        check(chain.menu.getCarried().is(Items.STICK) && chain.menu.getCarried().getCount() == 1, "blocked TAKE changed cursor");
        chain.give(chain.menu.getCarried()); chain.menu.setCarried(ItemStack.EMPTY);
        for (int slot = 0; slot < 9; slot++) check(ItemStack.matches(chain.table.inventory().getStackInSlot(21 + slot), grid.get(slot)), "rejected TAKE changed input");
        int request = chain.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT);
        check(chain.menu.clickMenuButton(chain.player, request), "paid TAKE failed");
        ItemStack result = chain.menu.getCarried().copy(); chain.menu.setCarried(ItemStack.EMPTY);
        check(ItemStack.matches(result, expected), "paid TAKE output mismatch");
        check(!chain.menu.clickMenuButton(chain.player, request) && chain.menu.getCarried().isEmpty(), "replayed TAKE duplicated output");
        for (int slot = 0; slot < 9; slot++) chain.give(chain.table.inventory().extractItem(21 + slot, 64, false));
        chain.menu.broadcastChanges();
        check(!chain.menu.clickMenuButton(chain.player, chain.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT)), "empty grid produced output");
        return result;
    }

    private static void rejectWrongHeadInputs(Chain chain, List<ItemStack> actual) {
        CraftingRecipe recipe = (CraftingRecipe) chain.helper.getLevel().getRecipeManager()
            .byKey(ResourceLocation.parse("gt6modern:b02/iron_screwdriver_head")).orElseThrow().value();
        var wrong = new java.util.ArrayList<>(actual);
        wrong.set(1, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "stick", 1));
        check(!recipe.matches(CraftingInput.of(3, 3, wrong), chain.helper.getLevel()), "mixed-material head accepted");
        wrong.set(1, new ItemStack(item("gt6modern:form_stick")));
        check(!recipe.matches(CraftingInput.of(3, 3, wrong), chain.helper.getLevel()), "componentless head input accepted");
        wrong = new java.util.ArrayList<>(actual); wrong.set(0, ItemStack.EMPTY);
        check(!recipe.matches(CraftingInput.of(3, 3, wrong), chain.helper.getLevel()), "unpaid head accepted");
        var broken = actual.get(0).copy();
        var state = ToolItemStateAdapter.read(broken).orElseThrow();
        ToolItemStateAdapter.write(broken, state.use(state.maximumDurability() - state.damage(), true).orElseThrow());
        wrong = new java.util.ArrayList<>(actual); wrong.set(0, broken);
        check(!recipe.matches(CraftingInput.of(3, 3, wrong), chain.helper.getLevel()), "broken hammer matched a paid head");
        var mirror = grid(); mirror.set(0, actual.get(1)); mirror.set(1, actual.get(0));
        mirror.set(3, actual.get(4)); mirror.set(4, actual.get(3));
        check(!recipe.matches(CraftingInput.of(3, 3, mirror), chain.helper.getLevel()), "nonmirror source head accepted mirror");
    }

    static void emitter(Chain chain) {
        // The remaining advanced-material interface is explicit; only x/d are acquired in this stage.
        var grid = grid();
        grid.set(0, new ItemStack(item("gt6modern:standalone_multi_item_technological_30306")));
        for (int slot : new int[]{1, 3}) grid.set(slot, B02AdvancedManufacturingGameTests.conductor(28366));
        for (int slot : new int[]{2, 6}) grid.set(slot, MaterialFormStacks.create(MaterialId.gt6Modern("silver"), "plate", 1));
        grid.set(4, new ItemStack(Items.GLASS));
        grid.set(5, chain.take(item("gt6modern:standalone_tool_wirecutter"), 1));
        grid.set(7, MaterialFormStacks.create(MaterialId.gt6Modern("stainless_steel"), "screw", 1));
        grid.set(8, chain.take(item("gt6modern:standalone_tool_screwdriver"), 1));
        var output = transaction(chain, "gt6modern:b02/advanced/empty_gas_laser", grid);
        check(output.is(item("gt6modern:standalone_multi_item_technological_11000")) && output.getCount() == 1, "acquired tools failed emitter TAKE");
        chain.give(output);
        check(chain.damage("screwdriver") == 800 && chain.damage("wirecutter") == 400, "emitter tool wear was lost");
    }
    static FurnaceBlockEntity furnace(ServerLevel level, BlockPos base, int lane) {
        check(level.getBlockEntity(base.offset(lane * 2, 0, 0)) instanceof FurnaceBlockEntity, "paid furnace missing");
        return (FurnaceBlockEntity) level.getBlockEntity(base.offset(lane * 2, 0, 0));
    }
    static void force(ServerLevel level, BlockPos base, boolean active) {
        var chunk = new ChunkPos(base); level.setChunkForced(chunk.x, chunk.z, active);
    }
    private static void supply(Chain chain, Item item, int amount) {
        while (amount > 0) { int count = Math.min(64, amount); chain.give(new ItemStack(item, count)); amount -= count; }
    }
}
