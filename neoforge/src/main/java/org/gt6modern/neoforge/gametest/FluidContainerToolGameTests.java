// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.FluidTapFillableHost;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidContainerToolGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void actualPlungerDiscardsAtMostOneBucketFromEverySmallContainerFamily(GameTestHelper helper) {
        int[] ids = {32611,32740,32739,32737,32738,32743,32744,32077,32055,32056,32057,32078};
        int[] offered = {1000,2000,250,2000,1000,1000,1000,1000,2000,2000,2000,2000};
        var pos = new BlockPos(2,2,2);
        var player = player(helper, new ArrayList<>());
        var hydrogen = Gt6Fluids.source(Gt6Fluids.catalog().resolveLegacyName("hydrogen").orElseThrow().id()).get();
        for (int index = 0; index < ids.length; index++) {
            helper.setBlock(pos, Blocks.AIR);
            place(helper, pos, ids[index]);
            var tank = tank(helper, pos);
            require(tank.fill(new FluidStack(index >= 8 ? hydrogen : Fluids.WATER, offered[index]), IFluidHandler.FluidAction.EXECUTE) == offered[index],
                "Small container plunger fixture failed " + ids[index]);
            var tool = tool("plunger", "plunger");
            use(helper, pos, player, tool);
            int removed = Math.min(1000, offered[index]);
            require(tank(helper, pos).getFluidInTank(0).getAmount() == offered[index] - removed,
                "Actual plunger did not discard source quantity for " + ids[index]);
            require(ToolItemStateAdapter.read(tool).orElseThrow().damage() == (removed + 99) / 100,
                "Small container plunger did not pay scaled actual discard work");
        }
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void barrelModeChangesSendTranslatablePlayerFeedback(GameTestHelper helper) {
        var pos = new BlockPos(2,2,2);
        place(helper, pos, 32715);
        require(tank(helper, pos).fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "Mode message fixture fill failed");
        var messages = new ArrayList<Component>();
        var player = player(helper, messages);
        use(helper, pos, player, tool("softhammer", "softhammer"));
        require(hasKey(messages, "message.gt6modern.barrel.sealed"), "Sealing produced no localized player feedback");
        use(helper, pos, player, tool("wrench", "wrench"));
        require(hasKey(messages, "message.gt6modern.barrel.auto_output_enabled"), "Automatic mode produced no localized player feedback");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void actualMagnifyingGlassReportsTankContentsAndPaysOneSourceWork(GameTestHelper helper) {
        var pos = new BlockPos(2,2,2);
        place(helper, pos, 32715);
        tank(helper, pos).fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        var messages = new ArrayList<Component>();
        var tool = tool("magnifying_glass", "magnifyingglass");
        use(helper, pos, player(helper, messages), tool);
        var contents = messages.stream().map(Component::getContents).filter(TranslatableContents.class::isInstance)
            .map(TranslatableContents.class::cast).filter(value -> value.getKey().equals("message.gt6modern.fluid_container.contents"))
            .findFirst().orElseThrow(() -> new GameTestAssertException("Magnifying glass did not report actual tank contents"));
        require(contents.getArgs().length == 3 && ((Number) contents.getArgs()[1]).longValue() == 1000
            && ((Number) contents.getArgs()[2]).longValue() == 32000, "Tank report lost actual amount/capacity");
        require(ToolItemStateAdapter.read(tool).orElseThrow().damage() == 1, "Magnifying glass work was not ceil-scaled from source1");
        require(tank(helper, pos).getFluidInTank(0).getAmount() == 1000, "Inspection changed tank contents");
        helper.succeed();
    }
    private static boolean hasKey(List<Component> messages, String key) {
        return messages.stream().anyMatch(message -> message.getContents() instanceof TranslatableContents text && text.getKey().equals(key));
    }
    private static Player player(GameTestHelper helper, List<Component> messages) {
        return new Player(helper.getLevel(), BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "container-tool-test")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
            @Override public boolean isLocalPlayer() { return true; }
            @Override public void displayClientMessage(Component message, boolean actionBar) { messages.add(message); }
        };
    }
    private static void place(GameTestHelper helper, BlockPos pos, int id) {
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get());
    }
    private static IFluidHandler tank(GameTestHelper helper, BlockPos pos) {
        var entity = helper.getBlockEntity(pos);
        var cap = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        return cap != null ? cap : ((FluidTapFillableHost) entity).fluidTapTarget(Direction.UP);
    }
    private static ItemStack tool(String path, String action) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_" + path)));
        ToolItemStateAdapter.write(stack, new ToolItemState(1, MaterialId.gt6Modern("steel"), MaterialId.gt6Modern("wood"),
            100000, 0, 0, 0, 0, "default"));
        require(ToolItemStateAdapter.supportsAction(stack, action), "Actual tool fixture has no action " + action);
        return stack;
    }
    private static void use(GameTestHelper helper, BlockPos pos, Player player, ItemStack tool) {
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var absolute = helper.absolutePos(pos);
        helper.getBlockState(pos).useItemOn(tool, helper.getLevel(), player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
