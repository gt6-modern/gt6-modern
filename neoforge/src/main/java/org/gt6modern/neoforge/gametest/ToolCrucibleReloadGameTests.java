// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleReloadGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 40)
    public void partiallyExtractedColdMaterialSurvivesActualBlockEntityReload(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")).get().defaultBlockState());
        BlockPos absolute = helper.absolutePos(pos);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setPos(absolute.getX() + .5, absolute.getY() + 1, absolute.getZ() + .5);
        ItemEntity input = new ItemEntity(helper.getLevel(), absolute.getX() + .5,
            absolute.getY() + .5, absolute.getZ() + .5, new ItemStack(Items.IRON_INGOT));
        input.setNoGravity(true);
        input.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(input);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false);
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            ItemStack first = player.getMainHandItem().copy();
            if (first.isEmpty() || first.is(Items.IRON_INGOT)) {
                throw new GameTestAssertException("cold extraction prerequisite did not produce the first scrap");
            }
            var original = (ToolSmelteryBlockEntity) helper.getLevel().getBlockEntity(absolute);
            var saved = original.saveWithoutMetadata(helper.getLevel().registryAccess());
            var blockState = original.getBlockState();
            helper.getLevel().removeBlockEntity(absolute);
            var restored = new ToolSmelteryBlockEntity(absolute, blockState);
            restored.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.getLevel().setBlockEntity(restored);
            for (int click = 0; click < 9; click++) {
                player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            }
            if (!ItemStack.isSameItemSameComponents(first, player.getMainHandItem())
                || player.getMainHandItem().getCount() != 9) {
                throw new GameTestAssertException("actual crucible reload lost or duplicated the remaining eight ninths of iron");
            }
        }).thenSucceed();
    }
}
