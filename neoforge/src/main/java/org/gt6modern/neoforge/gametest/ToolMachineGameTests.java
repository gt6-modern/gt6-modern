// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** E04: exercises registered blocks through the normal player interaction entry. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMachineGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void mortarPlayerClickConsumesOneGravelAndGivesOneFlint(GameTestHelper helper) {
        // Pinned Loader_Recipes_Vanilla.java:681: one gravel -> one flint, 16 EU/t * 32 ticks.
        // Removing held-item dispatch or skipping its inventory transaction must fail this test.
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32735")
        ).get().defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GRAVEL, 2));
        helper.useBlock(pos, player);
        if (!player.getMainHandItem().is(Items.GRAVEL)
            || player.getMainHandItem().getCount() != 1) {
            throw new GameTestAssertException("mortar player action did not consume exactly one gravel");
        }
        if (player.getInventory().countItem(Items.FLINT) != 1) {
            throw new GameTestAssertException("mortar player action did not return exactly one flint");
        }
        helper.succeed();
    }
}
