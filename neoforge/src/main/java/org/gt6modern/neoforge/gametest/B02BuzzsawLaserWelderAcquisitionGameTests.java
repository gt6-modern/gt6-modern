// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B02BuzzsawLaserWelderAcquisitionGameTests {
    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 100)
    public void b02BuzzsawSourceWorkbenchProbe(GameTestHelper helper) {
        var menu = workbench(helper);
        var wrench = tool(helper, "iron_wrench");
        var gear = form("bronze", "gear_gt_small");
        fill(menu, List.of(form("diamond", "dust"), form("steel", "tool_head_buzz_saw"), gear,
            wrench, form("bronze", "casing_machine_double"), gear.copy(),
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
        require(ItemStack.matches(item("machine/basic_processing/20061"), menu.getSlot(0).getItem()),
            "legacy DGS/wMS returned no registered Bronze Buzzsaw 20061");
        helper.succeed();
    }

    @GameTest(template = B02ToolManufacturingGameTests.TEMPLATE, timeoutTicks = 100)
    public void b02LaserWelderSourceWorkbenchProbe(GameTestHelper helper) {
        var menu = workbench(helper);
        var screw = form("steel_galvanized", "screw");
        var gear = form("steel_galvanized", "gear_gt_small");
        var circuit = item("standalone_multi_item_technological_30301");
        fill(menu, List.of(screw, form("yellow_sapphire", "lens"), screw.copy(), gear,
            new ItemStack(Items.TERRACOTTA), gear.copy(), circuit, form("steel_galvanized", "casing_machine"),
            circuit.copy()));
        require(ItemStack.matches(item("machine/basic_processing/20331"), menu.getSlot(0).getItem()),
            "legacy TLT/GPG/CMC returned no registered LV Laser Welder 20331");
        helper.succeed();
    }

    private static CraftingMenu workbench(GameTestHelper helper) {
        var player = B02CraftingResultSelectionGameTests.realPlayer(helper);
        player.setGameMode(GameType.SURVIVAL);
        var table = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
        player.setPos(table.getCenter().add(1, 0, 0));
        player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(table.getCenter().add(0, .5, 0), Direction.UP, table, false));
        require(player.containerMenu instanceof CraftingMenu, "survival workbench did not open");
        return (CraftingMenu) player.containerMenu;
    }

    private static void fill(CraftingMenu menu, List<ItemStack> stacks) {
        for (int i = 0; i < stacks.size(); i++) menu.getSlot(i + 1).set(stacks.get(i));
    }

    private static ItemStack form(String material, String path) {
        var stack = MaterialFormStacks.create(MaterialId.gt6Modern(material), path, 1);
        require(!stack.isEmpty(), "source form missing: " + material + "/" + path);
        return stack;
    }

    private static ItemStack item(String path) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:" + path)));
        require(!stack.isEmpty(), "source item missing: " + path);
        return stack;
    }

    private static ItemStack tool(GameTestHelper helper, String path) {
        var level = helper.getLevel();
        return level.getRecipeManager().byKey(ResourceLocation.parse("gt6modern:b02/" + path))
            .orElseThrow().value().getResultItem(level.registryAccess()).copy();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
