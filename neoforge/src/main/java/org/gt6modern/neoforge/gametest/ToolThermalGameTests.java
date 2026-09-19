// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolThermalGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void realCrucibleCollectsTheDroppedMaterialInItsOpening(GameTestHelper helper) {
        // Smeltery.onServerTickPost first sucks actual item entities into its input slot.
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")).get().defaultBlockState());
        BlockPos absolute = helper.absolutePos(pos);
        ItemEntity input = new ItemEntity(helper.getLevel(), absolute.getX() + .5,
            absolute.getY() + .5, absolute.getZ() + .5, new ItemStack(Items.IRON_INGOT));
        input.setNoGravity(true);
        input.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(input);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (!input.isRemoved()) {
                throw new GameTestAssertException("actual crucible did not collect the dropped iron material");
            }
        }).thenSucceed();
    }
}
