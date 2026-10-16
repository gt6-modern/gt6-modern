// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldInventoryGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void pincersMergeWholeCastIntoAnExistingNonselectedStackBeforeEmptySlots(GameTestHelper helper) {
        var fixture = cast(helper);
        fixture.player().getInventory().setItem(1, nuggets(62));
        var pincers = tool("pincers");
        fixture.player().setItemInHand(InteractionHand.MAIN_HAND, pincers);
        use(helper, fixture.mold(), fixture.player(), pincers, .5, .5);
        require(fixture.player().getInventory().getItem(1).getCount() == 64
            && fixture.mold().thermalSnapshot().output().isEmpty()
            && ToolItemStateAdapter.read(pincers).orElseThrow().damage() == 10,
            "source full-stack inventory merge failed despite an existing nonselected slot fitting the entire cast");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void inventoryFallbackNeverSplitsOneCastAcrossTwoNearlyFullStacks(GameTestHelper helper) {
        var fixture = cast(helper);
        fixture.player().getInventory().setItem(1, nuggets(63));
        fixture.player().getInventory().setItem(2, nuggets(63));
        var before = fixture.mold().thermalSnapshot();
        var pincers = tool("pincers");
        fixture.player().setItemInHand(InteractionHand.MAIN_HAND, pincers);
        use(helper, fixture.mold(), fixture.player(), pincers, .5, .5);
        require(fixture.mold().thermalSnapshot().equals(before)
            && fixture.player().getInventory().getItem(1).getCount() == 63
            && fixture.player().getInventory().getItem(2).getCount() == 63
            && ToolItemStateAdapter.read(pincers).orElseThrow().damage() == 0,
            "blocked inventory pickup split output or consumed pincers without receiving the cast");
        helper.succeed();
    }
    private record Fixture(ToolMoldBlockEntity mold, ServerPlayer player) {}
    private static Fixture cast(GameTestHelper helper) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1055")).get().defaultBlockState());
        var mold = (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        use(helper, mold, player, tool("chisel"), .2, .2);
        use(helper, mold, player, tool("chisel"), .8, .8);
        require(mold.fillMold(new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(2, 9)),
            1360, Direction.UP, false) == 144144000L, "two-nugget cast prerequisite failed");
        ToolMoldBlockEntity.serverTick(helper.getLevel(), mold.getBlockPos(), mold.getBlockState(), mold);
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        return new Fixture(mold, player);
    }
    private static ItemStack nuggets(int count) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:form_nugget")), count);
        stack.set(Gt6DataComponents.MATERIAL_ID.get(), "gt6modern:bronze");
        return stack;
    }
    private static ItemStack tool(String name) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + name)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        return stack;
    }
    private static void use(GameTestHelper helper, ToolMoldBlockEntity mold, ServerPlayer player, ItemStack held, double x, double z) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(x, .1875, z), Direction.UP, mold.getBlockPos(), false));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
