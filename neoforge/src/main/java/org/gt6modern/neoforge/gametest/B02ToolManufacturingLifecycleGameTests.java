// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02ToolManufacturingLifecycleGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE)
    public void restoredInventoryCraftsSecondHeadAndOperatesRealAnvil(GameTestHelper helper) {
        ItemStack crafted = B02ToolManufacturingGameTests.manufacture(helper);
        var player = GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(0, crafted);
        var saved = player.getInventory().save(new ListTag());
        player.getInventory().clearContent();
        player.getInventory().load(saved);
        ItemStack restored = player.getInventory().removeItemNoUpdate(0);
        check(ItemStack.isSameItemSameComponents(crafted, restored), "crafted hammer changed across inventory save/load");
        var grid = B02ToolManufacturingGameTests.emptyGrid();
        for (int slot : new int[] {0, 1, 3, 4, 6, 7}) grid.set(slot, new ItemStack(Items.IRON_INGOT));
        grid.set(5, restored);
        var fixture = B02ToolManufacturingGameTests.table(helper, player);
        ItemStack secondHead = B02ToolManufacturingGameTests.craft(fixture, grid);
        check(!secondHead.isEmpty(), "restored inventory did not produce a second paid head");
        ItemStack worn = fixture.table().inventory().getStackInSlot(26).copy();
        fixture.table().inventory().setStackInSlot(26, ItemStack.EMPTY);
        check(ToolItemStateAdapter.read(worn).orElseThrow().damage() == 800, "second head craft must bring wear to800");

        // Real anvil interaction: two copper ingots -> one double ingot, charging100 tool wear.
        var relative = new BlockPos(5, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32028")));
        var pos = helper.absolutePos(relative);
        player.setPos(pos.getX(), pos.getY(), pos.getZ() + 2);
        var copper = MaterialId.gt6Modern("copper");
        for (double x : new double[] {.25, .75}) {
            var ingot = MaterialFormStacks.create(copper, "ingot", 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, ingot);
            player.gameMode.useItemOn(player, helper.getLevel(), ingot, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(pos.getX() + x, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
            check(player.getMainHandItem().isEmpty(), "anvil did not consume its physical input");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, worn);
        player.gameMode.useItemOn(player, helper.getLevel(), worn, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        var expected = MaterialFormStacks.create(copper, "ingot_double", 1);
        check(player.getInventory().items.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
            .mapToInt(ItemStack::getCount).sum() == 1, "crafted hammer failed the actual anvil operation");
        check(ToolItemStateAdapter.read(worn).orElseThrow().damage() == 900, "actual anvil operation did not pay100 wear");

        var broken = worn.copy();
        ToolItemStateAdapter.write(broken, ToolItemStateAdapter.read(broken).orElseThrow().use(700, true).orElseThrow());
        grid = B02ToolManufacturingGameTests.emptyGrid();
        for (int slot : new int[] {0, 1, 3, 4, 6, 7}) grid.set(slot, new ItemStack(Items.IRON_INGOT));
        grid.set(5, broken);
        check(!B02ToolManufacturingGameTests.recipe(helper, "iron_hammer_head")
            .matches(B02ToolManufacturingGameTests.input(grid), helper.getLevel()), "broken tool accepted for head manufacture");
        for (int i = 0; i < 9; i++) fixture.table().inventory().setStackInSlot(21 + i, grid.get(i));
        fixture.menu().broadcastChanges();
        fixture.menu().clickMenuButton(player, fixture.menu().resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        check(fixture.menu().getCarried().isEmpty(), "broken tool produced native crafting output");
        check(fixture.table().inventory().getStackInSlot(21).getCount() == 1, "failed broken-tool craft consumed ingots");
        helper.succeed();
    }
    private static void check(boolean value, String message) { B02ToolManufacturingGameTests.require(value, message); }
}
