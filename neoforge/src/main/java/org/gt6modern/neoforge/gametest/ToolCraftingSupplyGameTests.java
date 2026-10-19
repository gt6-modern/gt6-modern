// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import org.gt6modern.neoforge.machine.ToolCraftingTableMenu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolCraftingTableBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCraftingSupplyGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void storageSuppliesCraftingBeforeTheLastGridTemplateIsConsumed(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/5000181")).get().defaultBlockState());
        BlockPos absolute = helper.absolutePos(pos);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setPos(absolute.getX() + .5, absolute.getY() + 1, absolute.getZ() + .5);
        var table = (ToolCraftingTableBlockEntity) helper.getLevel().getBlockEntity(absolute);
        table.inventory().setStackInSlot(21, new ItemStack(Items.OAK_LOG));
        table.inventory().setStackInSlot(35, new ItemStack(Items.OAK_LOG));
        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
        var menu = (ToolCraftingTableMenu) player.containerMenu;
        int output = java.util.stream.IntStream.range(0, menu.slots.size())
            .filter(index -> menu.slots.get(index).x == 135 && menu.slots.get(index).y == 64)
            .findFirst().orElseThrow(() -> new GameTestAssertException("real crafting output slot missing"));
        menu.broadcastChanges();
        menu.clickMenuButton(player, menu.resultRequest(ToolCraftingTableMenu.TAKE_RESULT));
        // AdvancedCraftingTable 407-413: excess grid, consumption storage, last grid.
        if (!menu.getCarried().is(Items.OAK_PLANKS)
            || !table.inventory().getStackInSlot(35).isEmpty()
            || !table.inventory().getStackInSlot(21).is(Items.OAK_LOG)
            || table.inventory().getStackInSlot(21).getCount() != 1) {
            throw new GameTestAssertException("real table consumed its last grid template before matching storage supply");
        }
        player.closeContainer();
        helper.succeed();
    }
}
