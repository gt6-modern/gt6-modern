// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingConfigurationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void topAndSideToolsPersistIndependentAutomationAndDiversityFlags(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        useTool(helper, player, pos, "standalone_tool_monkey_wrench", Direction.UP);
        useTool(helper, player, pos, "standalone_tool_monkey_wrench", Direction.NORTH);
        useTool(helper, player, pos, "standalone_tool_screwdriver", Direction.UP);
        useTool(helper, player, pos, "standalone_tool_screwdriver", Direction.NORTH);
        var data = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_crafting_table");
        require(data.getBoolean("blocked_16") && data.getBoolean("blocked_36")
            && data.getBoolean("filter_16") && data.getBoolean("filter_36"),
            "advanced table did not persist the four independent source automation flags");
        helper.succeed();
    }

    private static void useTool(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player,
        BlockPos pos, String itemId, Direction side) {
        ItemStack tool = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("gt6modern", itemId)));
        ToolItemStateAdapter.write(tool, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        Vec3 hit = side == Direction.UP ? Vec3.atCenterOf(pos).add(0, .5, 0)
            : Vec3.atCenterOf(pos).add(0, 0, -.5);
        player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, side, pos, false));
        require(ToolItemStateAdapter.read(tool).orElseThrow().damage() == 5100,
            itemId + " did not charge source10000 work through its Behavior_Tool ratio100");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
