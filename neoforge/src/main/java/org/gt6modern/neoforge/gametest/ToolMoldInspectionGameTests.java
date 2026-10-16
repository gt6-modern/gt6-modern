// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.ToolMoldBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldInspectionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void realMagnifyingGlassChargesOneSourceWorkWithoutChangingEmptyMold(GameTestHelper helper) {
        var mold = place(helper);
        var before = mold.thermalSnapshot();
        var magnifier = tool("magnifying_glass");
        use(helper, mold, magnifier, .5, .5);
        require(ToolItemStateAdapter.read(magnifier).orElseThrow().damage() == 1 && mold.thermalSnapshot().equals(before),
            "actual magnifier did not charge source1 work independently of mold state");
        var messages = mold.toolMessages(magnifier, hit(mold, .5, .5));
        require(!messages.isEmpty() && key(messages.getFirst()).equals("message.gt6modern.mold.select_shape"),
            "uncarved inspection omitted localized chisel instruction");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void actualInspectionPayloadUsesSelectedFormAndClickedSideConfiguration(GameTestHelper helper) {
        var mold = place(helper);
        use(helper, mold, tool("chisel"), .2, .2);
        use(helper, mold, tool("monkey_wrench"), .1, .5);
        use(helper, mold, tool("monkey_wrench"), .5, .5);
        var messages = mold.toolMessages(tool("magnifying_glass"), hit(mold, .1, .5));
        require(messages.size() == 3 && key(messages.get(0)).equals("message.gt6modern.mold.produces")
            && key(messages.get(1)).equals("message.gt6modern.mold.auto_on")
            && key(messages.get(2)).equals("message.gt6modern.mold.redstone_on"),
            "inspection payload did not reflect actual WEST and redstone configuration");
        var arguments = ((TranslatableContents) messages.get(0).getContents()).getArgs();
        require(arguments.length == 1 && arguments[0] instanceof Component form
            && key(form).equals("form.gt6modern.mold.nugget"), "mold inspection did not provide a material-independent localized selected form");
        helper.succeed();
    }
    private static ToolMoldBlockEntity place(GameTestHelper helper) {
        var pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/1055")).get().defaultBlockState());
        return (ToolMoldBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }
    private static String key(Component message) { return message.getContents() instanceof TranslatableContents text ? text.getKey() : ""; }
    private static ItemStack tool(String name) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + name)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("steel"),
            100000, 0, 0, 0, 0, "default"));
        return stack;
    }
    private static BlockHitResult hit(ToolMoldBlockEntity mold, double x, double z) {
        return new BlockHitResult(Vec3.atLowerCornerOf(mold.getBlockPos()).add(x, .1875, z), Direction.UP, mold.getBlockPos(), false);
    }
    private static void use(GameTestHelper helper, ToolMoldBlockEntity mold, ItemStack tool, double x, double z) {
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND, hit(mold, x, z));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
