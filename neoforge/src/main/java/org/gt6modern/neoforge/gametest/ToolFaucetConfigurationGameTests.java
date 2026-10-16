// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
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
import org.gt6modern.neoforge.machine.ToolFaucetBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetConfigurationGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualMonkeyWrenchTogglesSavedModeAndSoftHammerRestoresRedstoneWithSourceWear(GameTestHelper helper) {
        var relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/1700")));
        var pos = helper.absolutePos(relative);
        var faucet = (ToolFaucetBlockEntity) helper.getLevel().getBlockEntity(pos);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false);
        var wrench = tool("monkey_wrench");
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        player.gameMode.useItemOn(player, helper.getLevel(), wrench, InteractionHand.MAIN_HAND, hit);
        var saved = faucet.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(saved.getCompound("gt6modern_faucet").getBoolean("auto_pull")
            && ToolItemStateAdapter.read(wrench).orElseThrow().damage() == 5100,
            "actual monkey wrench did not toggle source faucet mode with work10000 cost");
        var restored = new ToolFaucetBlockEntity(pos, faucet.getBlockState());
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(pos);
        helper.getLevel().setBlockEntity(restored);
        require(restored.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_faucet")
            .getBoolean("auto_pull"), "real reconstructed faucet lost automatic mode");
        var hammer = tool("softhammer");
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND, hit);
        require(!restored.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_faucet")
            .getBoolean("auto_pull") && ToolItemStateAdapter.read(hammer).orElseThrow().damage() == 5100,
            "soft hammer did not restore redstone mode with source wear");
        helper.succeed();
    }
    private static ItemStack tool(String form) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + form)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
        return stack;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
