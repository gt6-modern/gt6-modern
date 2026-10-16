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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCoinageInputGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualCoinageMoldAcceptsOneTinyPlateAndReturnsItOnce(GameTestHelper helper) {
        roundTrip(helper, false);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualCoinageMoldReloadRetainsItsSingleMaterialPlate(GameTestHelper helper) {
        roundTrip(helper, true);
    }
    private static void roundTrip(GameTestHelper helper, boolean reload) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32701")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY() + .5, pos.getZ() + .5);
        ItemStack plates = MaterialFormStacks.create(MaterialId.gt6Modern("iron"), "plate_tiny", 2);
        ItemStack expected = plates.copyWithCount(1);
        player.setItemInHand(InteractionHand.MAIN_HAND, plates);
        var hit = new BlockHitResult(new Vec3(pos.getX() + 1, pos.getY() + .5, pos.getZ() + .5), Direction.EAST, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        if (player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException("actual coinage mold did not admit exactly one source tiny plate from its horizontal face");
        }
        if (reload) {
            var original = helper.getLevel().getBlockEntity(pos);
            var saved = original.saveWithoutMetadata(helper.getLevel().registryAccess());
            helper.getLevel().removeBlockEntity(pos);
            var restored = new org.gt6modern.neoforge.machine.ToolCoinageBlockEntity(pos, original.getBlockState());
            restored.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.getLevel().setBlockEntity(restored);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        // Use a different empty hotbar slot; holding the returned plate would
        // legitimately insert it again rather than test duplicate extraction.
        player.getInventory().selected = 8;
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        int count = player.getInventory().items.stream()
            .filter(stack -> ItemStack.isSameItemSameComponents(stack, expected)).mapToInt(ItemStack::getCount).sum();
        if (count != 1) throw new GameTestAssertException("coinage plate extraction lost its material or returned the input twice");
        helper.succeed();
    }
}
