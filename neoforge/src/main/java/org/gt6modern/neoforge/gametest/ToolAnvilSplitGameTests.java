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
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilSplitGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualSideClickReturnsOddRemainderThenSplitsTheRestAcrossTwoSlots(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 1, 3), BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")));
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        var copper = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, copper);
        player.gameMode.useItemOn(player, helper.getLevel(), copper, InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(pos.getX() + .25, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false));
        require(player.getMainHandItem().isEmpty(), "formal anvil input prerequisite did not accept copper3");
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(.5, 0, 0), Direction.EAST, pos, false));
        var expected = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1);
        require(player.getInventory().items.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
            .mapToInt(ItemStack::getCount).sum() == 1, "side split did not return exactly its source odd remainder1");
        var data = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_tool_anvil").getCompound("inventory");
        var slots = new ItemStackHandler(2);
        slots.deserializeNBT(helper.getLevel().registryAccess(), data);
        for (int slot = 0; slot < 2; slot++) require(slots.getStackInSlot(slot).getCount() == 1
            && ItemStack.isSameItemSameComponents(slots.getStackInSlot(slot), expected), "source side split lost balanced physical inputs");
        helper.succeed();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
