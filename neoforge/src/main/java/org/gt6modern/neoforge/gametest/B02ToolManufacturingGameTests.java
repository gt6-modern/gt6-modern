// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.block.SurfaceRockVariant;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ToolManufacturingGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE)
    public void collectedRocksManufactureRealHammersThroughPaidHeadCraft(GameTestHelper helper) {
        manufacture(helper);
        helper.succeed();
    }

    static ItemStack manufacture(GameTestHelper helper) {
        var player = GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var support = new BlockPos(1, 1, 1);
        var rockPos = support.above();
        helper.setBlock(support, Blocks.STONE);
        ItemStack rocks = ItemStack.EMPTY;
        for (int i = 0; i < 6; i++) {
            helper.setBlock(rockPos, Gt6Blocks.SURFACE_ROCK.get().stateForVariant(SurfaceRockVariant.STONE_ROCK));
            helper.useBlock(rockPos, player);
            helper.assertBlockNotPresent(Gt6Blocks.SURFACE_ROCK.get(), rockPos);
            boolean collected = false;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                var stack = player.getInventory().getItem(slot);
                if ("gt6modern:stone".equals(stack.get(Gt6DataComponents.MATERIAL_ID.get()))) {
                    require(stack.getCount() == 1, "one surface rock must yield exactly one payload");
                    if (rocks.isEmpty()) rocks = stack.copy();
                    else rocks.grow(1);
                    player.getInventory().setItem(slot, ItemStack.EMPTY);
                    collected = true;
                    break;
                }
            }
            require(collected, "surface collection did not provide a crafting rock");
        }
        require(rocks.getCount() == 6, "collection must supply all six rocks");
        var fixture = table(helper, player);
        var grid = emptyGrid();
        for (int slot : new int[] {0, 1, 3, 4, 6, 7}) grid.set(slot, rocks.split(1));
        grid.set(5, new ItemStack(Items.STICK));
        var stoneRecipe = recipe(helper, "stone_hardhammer");
        require(stoneRecipe.matches(input(grid), helper.getLevel()), "Stone source pattern rejected");
        var mirrored = emptyGrid();
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) mirrored.set(row * 3 + col, grid.get(row * 3 + 2 - col));
        require(stoneRecipe.matches(input(mirrored), helper.getLevel()), "Stone mirror rejected");
        var extra = new ArrayList<>(grid);
        extra.set(2, new ItemStack(Items.DIRT));
        require(!stoneRecipe.matches(input(extra), helper.getLevel()), "extra ingredient accepted");
        ItemStack stone = craft(fixture, grid);
        require(ToolCraftingStateAdapter.matchesCraftingTool(stone, "craftingToolHardHammer"), "crafted Stone hammer unusable");
        require(ToolItemStateAdapter.read(stone).orElseThrow().maximumDurability() == 1600, "Stone durability");
        grid = emptyGrid();
        for (int slot : new int[] {0, 1, 3, 4, 6, 7}) grid.set(slot, new ItemStack(Items.IRON_INGOT));
        grid.set(5, stone);
        var headRecipe = recipe(helper, "iron_hammer_head");
        require(headRecipe.matches(input(grid), helper.getLevel()), "real crafted hammer cannot form head");
        var wrong = new ArrayList<>(grid);
        wrong.set(0, new ItemStack(Items.COPPER_INGOT));
        require(!headRecipe.matches(input(wrong), helper.getLevel()), "mixed metal head accepted");
        ItemStack head = craft(fixture, grid);
        require("gt6modern:iron".equals(head.get(Gt6DataComponents.MATERIAL_ID.get())), "head lost Iron material");
        var worn = fixture.table.inventory().getStackInSlot(26);
        require(ToolItemStateAdapter.read(worn).orElseThrow().damage() == 400, "head craft did not pay400 wear");
        for (int slot : new int[] {0, 1, 3, 4, 6, 7})
            require(fixture.table.inventory().getStackInSlot(21 + slot).isEmpty(), "head craft did not consume all six ingots");
        fixture.table.inventory().setStackInSlot(26, ItemStack.EMPTY);
        grid = emptyGrid();
        grid.set(0, head);
        grid.set(8, new ItemStack(Items.STICK));
        ItemStack prospector = craft(fixture, grid, "gt6modern:prospector");
        require(prospector.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:prospector"))), "real head did not craft Prospector");
        require(prospector.getDamageValue() == 0 && prospector.getMaxDamage() == 256,
            "manufactured Prospector must start with D148 durability");
        player.setItemInHand(InteractionHand.MAIN_HAND, prospector);
        var stonePos = new BlockPos(4, 1, 3);
        helper.setBlock(stonePos, Blocks.STONE);
        var absoluteStone = helper.absolutePos(stonePos);
        var useResult = prospector.useOn(new net.minecraft.world.item.context.UseOnContext(player,
            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absoluteStone),
                Direction.UP, absoluteStone, false)));
        require(useResult == net.minecraft.world.InteractionResult.CONSUME,
            "actually manufactured Prospector did not perform its stone probe");
        require(player.getMainHandItem().getCount() == 1 && player.getMainHandItem().is(prospector.getItem())
            && player.getMainHandItem().getDamageValue() == 10 && prospector.getMaxDamage() == 256,
            "actually manufactured Prospector did not preserve D148 durability and10 paid wear");
        return worn.copy();
    }

    static Fixture table(GameTestHelper helper, ServerPlayer player) {
        var relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
        var pos = helper.absolutePos(relative);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        return new Fixture(player, (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(pos),
            (ToolCraftingTableMenu) player.containerMenu);
    }
    static ItemStack craft(Fixture fixture, List<ItemStack> grid) {
        return craft(fixture, grid, null);
    }
    private static ItemStack craft(Fixture fixture, List<ItemStack> grid, String selectedItem) {
        for (int i = 0; i < 9; i++) fixture.table.inventory().setStackInSlot(21 + i, grid.get(i));
        fixture.menu.broadcastChanges();
        if (selectedItem != null) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(selectedItem));
            for (int i = 0; i < fixture.menu.matchingResultCount() && !fixture.menu.getSlot(33).getItem().is(item); i++)
                require(fixture.menu.clickMenuButton(fixture.player,
                    fixture.menu.resultRequest(ToolCraftingTableMenu.NEXT_RESULT)), "explicit result selection rejected");
            require(fixture.menu.getSlot(33).getItem().is(item), "preserved Prospector is not selectable");
        }
        fixture.menu.clicked(33, 0, ClickType.QUICK_MOVE, fixture.player);
        require(fixture.menu.getCarried().isEmpty(), "unsupported shift-click must not take output");
        for (int i = 0; i < 9; i++) require(ItemStack.matches(grid.get(i), fixture.table.inventory().getStackInSlot(21 + i)),
            "unsupported shift-click changed crafting inputs");
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        ItemStack result = fixture.menu.getCarried().copy();
        require(!result.isEmpty() && result.getCount() == 1, "native crafting transaction did not yield exactly one output");
        fixture.menu.setCarried(ItemStack.EMPTY);
        fixture.menu.clickMenuButton(fixture.player, fixture.menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        require(fixture.menu.getCarried().isEmpty(), "repeated result click duplicated an output");
        return result;
    }
    static CraftingRecipe recipe(GameTestHelper helper, String name) {
        return (CraftingRecipe) helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + name)).orElseThrow().value();
    }
    static List<ItemStack> emptyGrid() { return new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY)); }
    static CraftingInput input(List<ItemStack> grid) { return CraftingInput.of(3, 3, grid); }
    static void require(boolean value, String message) { if (!value) throw new GameTestAssertException(message); }
    record Fixture(ServerPlayer player, ToolCraftingTableBlockEntity table, ToolCraftingTableMenu menu) { }
}
