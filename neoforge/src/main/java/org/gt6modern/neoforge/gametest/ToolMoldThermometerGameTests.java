// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldThermometerGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void actualQuicksilverThermometerReadsLiveKelvinWithoutStateOrWear(GameTestHelper helper) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1755")).get().defaultBlockState());
        var mold = (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var tool = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_10000")));
        if (tool.isEmpty() || tool.has(Gt6DataComponents.TOOL_STATE.get())) throw new GameTestAssertException("fixture must be actual stateless RandomTools10000");
        mold.fillMold(new MoltenMaterialState(MaterialId.gt6Modern("bronze"), MaterialAmount.ofWholeFraction(9, 1)), 1360, Direction.UP, false);
        var message = mold.toolInformation(tool);
        if (message.isEmpty() || !(message.get().getContents() instanceof TranslatableContents text)
            || !text.getKey().equals("message.gt6modern.thermal.temperature")
            || text.getArgs().length != 1 || !Long.valueOf(1360).equals(text.getArgs()[0]))
            throw new GameTestAssertException("actual stateless thermometer did not return live1360K as one translated semantic argument");
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        var before = tool.copy();
        var state = mold.thermalSnapshot();
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(mold.getBlockPos()), Direction.DOWN, mold.getBlockPos(), false));
        if (!ItemStack.matches(before, player.getMainHandItem()) || !mold.thermalSnapshot().equals(state)
            || mold.toolInformation(new ItemStack(Items.CLOCK)).isPresent())
            throw new GameTestAssertException("temperature inspection mutated held item/thermal state or gave unrelated clock a role");
        helper.succeed();
    }
}
