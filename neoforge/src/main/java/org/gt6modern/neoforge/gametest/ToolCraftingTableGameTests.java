// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingTableGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void advancedTablePlayerClickOpensItsPersistentInventory(GameTestHelper helper) {
        // AdvancedCraftingTable.onBlockActivated3 opens the real GUI on its upper face.
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")
        ).get().defaultBlockState());
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        BlockPos absolute = helper.absolutePos(pos);
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 1, absolute.getZ() + 0.5);
        var previous = player.containerMenu;
        helper.useBlock(pos, player);
        if (player.containerMenu == previous) {
            throw new GameTestAssertException("advanced crafting table did not open its real server inventory menu");
        }
        player.closeContainer();
        helper.succeed();
    }
}
