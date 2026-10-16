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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void actualChiselSelectsOneNuggetCellAndDoesNotChargeTwice(GameTestHelper helper) {
        var mold = place(helper);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        var tool = chisel();
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(.2, .1875, .2), Direction.UP, mold.getBlockPos(), false);
        player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND, hit);
        if (mold.shapeMask() != 1 || mold.requiredMaterialUnits() != 72072000L)
            throw new GameTestAssertException("real chisel did not carve first 5x5 cell as one nugget");
        long damage = ToolItemStateAdapter.read(tool).orElseThrow().damage();
        player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND, hit);
        if (damage != 25 || ToolItemStateAdapter.read(tool).orElseThrow().damage() != damage)
            throw new GameTestAssertException("chisel source10000 work was not charged once for a new cell");
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void moldAllowsTopAndHorizontalMaterialEntryButNeverBottom(GameTestHelper helper) {
        var mold = place(helper);
        if (!mold.isMoldInputSide(Direction.UP) || !mold.isMoldInputSide(Direction.NORTH)
            || !mold.isMoldInputSide(Direction.SOUTH) || !mold.isMoldInputSide(Direction.WEST)
            || !mold.isMoldInputSide(Direction.EAST) || mold.isMoldInputSide(Direction.DOWN))
            throw new GameTestAssertException("mold material side policy did not retain source top plus horizontal");
        if (mold.fillMold(new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ONE_WHOLE),
            1360, Direction.UP, false) != 0)
            throw new GameTestAssertException("uncarved mold accepted material without a recipe");
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void moldSelectionAndCollisionUseDifferentLegacySlabBounds(GameTestHelper helper) {
        var mold = place(helper);
        var state = mold.getBlockState();
        var collision = state.getCollisionShape(helper.getLevel(), mold.getBlockPos()).bounds();
        var selected = state.getShape(helper.getLevel(), mold.getBlockPos()).bounds();
        if (collision.minX != .125 || collision.maxX != .875 || collision.maxY != .125
            || selected.minX != 0 || selected.maxX != 1 || selected.maxY != .1875)
            throw new GameTestAssertException("mold geometry is not inner2/16 collision and outer3/16 selection slab");
        helper.succeed();
    }
    private static ToolMoldBlockEntity place(GameTestHelper helper) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1055")).get().defaultBlockState());
        return (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static ItemStack chisel() {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_chisel")));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        return stack;
    }
}
