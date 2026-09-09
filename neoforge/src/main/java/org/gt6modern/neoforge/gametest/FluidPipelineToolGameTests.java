// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.UUID;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.machine.LongDistanceFluidPipelineBlockEntity;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidPipelineToolGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void softHammerRescansActualEndpointAndPaysOneHundredWear(GameTestHelper helper) {
        line(helper);
        var endpoint = (LongDistanceFluidPipelineBlockEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        endpoint.setStopped(true);
        var messages = new ArrayList<Component>();
        var player = player(helper, messages);
        var held = tool("softhammer");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        require(use(helper, player, held, new BlockPos(1, 2, 1)), "Actual soft hammer did not rescan pipeline endpoint");
        require(ToolItemStateAdapter.read(held).orElseThrow().damage() == 100, "Reset did not pay source10000 scaled work");
        require(endpoint.stopped(), "Soft hammer incorrectly toggled stopped state");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void magnifierReportsRealTargetAndSenderWithoutDownstreamTank(GameTestHelper helper) {
        line(helper); // Deliberately no output tank: source checkTarget is endpoint-only.
        var messages = new ArrayList<Component>();
        var player = player(helper, messages);
        var held = tool("magnifying_glass");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        require(use(helper, player, held, new BlockPos(1, 2, 1)), "Actual magnifier did not inspect pipeline endpoint");
        require(has(messages, "message.gt6modern.pipeline.has_target"), "Endpoint target report incorrectly requires downstream tank");
        require(has(messages, "message.gt6modern.pipeline.target_hint"), "Target coordinate report missing");
        messages.clear();
        require(use(helper, player, held, new BlockPos(4, 2, 1)), "Actual receiver inspection failed");
        require(has(messages, "message.gt6modern.pipeline.is_target") && has(messages, "message.gt6modern.pipeline.sender"),
            "Receiver did not report its actual sender");
        require(ToolItemStateAdapter.read(held).orElseThrow().damage() == 2, "Two source1 inspections did not pay exact two wear");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void stoppedReloadRetainsSourceTargetCoordinateHintWithoutActivatingRoute(GameTestHelper helper) {
        line(helper);
        var pos = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(pos);
        var messages = new ArrayList<Component>();
        var player = player(helper, messages);
        var held = tool("magnifying_glass");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        require(use(helper, player, held, pos) && has(messages, "message.gt6modern.pipeline.has_target"), "Initial inspection fixture has no target");
        var original = (LongDistanceFluidPipelineBlockEntity) helper.getBlockEntity(pos);
        original.setStopped(true);
        var saved = original.saveWithFullMetadata(helper.getLevel().registryAccess());
        var block = original.getBlockState();
        helper.getLevel().removeBlock(absolute, false);
        helper.setBlock(pos, block);
        var restored = (LongDistanceFluidPipelineBlockEntity) helper.getBlockEntity(pos);
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        require(restored != original && original.isRemoved() && restored.stopped(), "Stopped fresh-BE reload fixture failed");
        restored.fluidHandler(Direction.NORTH).getTanks();
        messages.clear();
        require(use(helper, player, held, pos), "Restored endpoint inspection failed");
        require(has(messages, "message.gt6modern.pipeline.no_target") && !has(messages, "message.gt6modern.pipeline.has_target"),
            "Inspection incorrectly activated a stopped route");
        var hint = messages.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance)
            .map(TranslatableContents.class::cast).filter(text -> text.getKey().equals("message.gt6modern.pipeline.target_hint"))
            .findFirst().orElseThrow(() -> new GameTestAssertException("Source target hint was lost across stopped reload"));
        var expected = helper.absolutePos(new BlockPos(4, 2, 1));
        require(hint.getArgs().length == 3 && ((Number) hint.getArgs()[0]).intValue() == expected.getX()
            && ((Number) hint.getArgs()[1]).intValue() == expected.getY() && ((Number) hint.getArgs()[2]).intValue() == expected.getZ(),
            "Restored hint is not the original source target coordinate");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void actualWrenchUsesSourceFaceCentersEdgesAndCornersWithExactWear(GameTestHelper helper) {
        line(helper);
        var pos = new BlockPos(1, 2, 1);
        var absolute = helper.absolutePos(pos);
        var messages = new ArrayList<Component>();
        var player = player(helper, messages);
        var held = tool("wrench");
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Direction[] clicked = {Direction.NORTH, Direction.NORTH, Direction.NORTH, Direction.UP, Direction.DOWN, Direction.EAST, Direction.EAST};
        Direction[] expected = {Direction.NORTH, Direction.WEST, Direction.SOUTH, Direction.UP, Direction.DOWN, Direction.EAST, Direction.EAST};
        double[][] offsets = {{0.5,0.5,0},{0.1,0.5,0},{0.1,0.1,0},{0.5,1,0.5},{0.5,0,0.5},{1,0.5,0.5},{1,0.5,0.5}};
        for (int index = 0; index < clicked.length; index++) {
            var point = Vec3.atLowerCornerOf(absolute).add(offsets[index][0], offsets[index][1], offsets[index][2]);
            var result = helper.getBlockState(pos).useItemOn(held, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(point, clicked[index], absolute, false));
            require(result.consumesAction(), "Actual endpoint wrench did not handle source facing selection " + index);
            require(helper.getBlockState(pos).getValue(BlockStateProperties.FACING) == expected[index], "Source wrench hit mapping differs at " + index);
            require(ToolItemStateAdapter.read(held).orElseThrow().damage() == (index + 1) * 100L, "Wrench did not pay exact source10000 work per use");
        }
        helper.succeed();
    }
    private static void line(GameTestHelper helper) {
        var endpoint = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get();
        helper.setBlock(new BlockPos(1, 2, 1), endpoint.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(4, 2, 1), endpoint.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        var segment = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/stainless_steel"));
        helper.setBlock(new BlockPos(2, 2, 1), segment);
        helper.setBlock(new BlockPos(3, 2, 1), segment);
    }
    private static ItemStack tool(String name) {
        var item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + name)));
        ToolItemStateAdapter.write(item, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("wood"),
            100000, 0, 0, 0, 0, "default"));
        return item;
    }
    private static Player player(GameTestHelper helper, ArrayList<Component> messages) {
        return new Player(helper.getLevel(), BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "pipeline-tools")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
            @Override public boolean isLocalPlayer() { return true; }
            @Override public void displayClientMessage(Component text, boolean actionBar) { messages.add(text); }
        };
    }
    private static boolean use(GameTestHelper helper, Player player, ItemStack held, BlockPos pos) {
        var absolute = helper.absolutePos(pos);
        return helper.getBlockState(pos).useItemOn(held, helper.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false)).consumesAction();
    }
    private static boolean has(ArrayList<Component> messages, String key) {
        return messages.stream().anyMatch(message -> message.getContents() instanceof TranslatableContents text && text.getKey().equals(key));
    }
    private static void require(boolean valid, String message) { if (!valid) throw new GameTestAssertException(message); }
}
