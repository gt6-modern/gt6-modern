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
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.tool.ToolItemState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMixingBowlRecipeGameTests {
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualMixerToolConsumesThePublishedCopperTinRecipeAndChargesItsWork(GameTestHelper helper) {
        Fixture fixture = placeAndFill(helper);
        ItemStack mixer = new ItemStack(BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_tool_mixer_lv")));
        ToolItemStateAdapter.write(mixer, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 1000, 1000, 32, "default"));
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, mixer);
        use(fixture, Direction.UP);
        require(ItemStack.isSameItemSameComponents(fixture.player.getMainHandItem(), mixer),
            "mixing bowl consumed the mixer tool instead of invoking its actual callback");
        require(ToolItemStateAdapter.read(mixer).orElseThrow().storedEnergy() == 997,
            "mixer callback did not charge ceil((64 ticks * 16 KU) / 4) through ratio100 tool work");
        collectOutput(fixture);
        require(compoundCount(fixture) == 36,
            "mixer callback did not produce the source36 copper-tin compound output");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void emptyHandTopPerformsTheSameRecipeAndChargesPlayerExhaustion(GameTestHelper helper) {
        Fixture fixture = placeAndFill(helper);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(fixture, Direction.UP);
        require(fixture.player.getFoodData().getExhaustionLevel() >= 4.0F,
            "manual mixing did not apply source work/250 player exhaustion");
        collectOutput(fixture);
        require(compoundCount(fixture) == 36,
            "manual top mixing did not produce the same source36 compound output");
        helper.succeed();
    }

    private static Fixture placeAndFill(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32706")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        Fixture fixture = new Fixture(helper, pos, player);
        for (ItemStack input : new ItemStack[] {
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 3),
            MaterialFormStacks.create(MaterialId.gt6Modern("tin"), "dust", 1)
        }) {
            player.setItemInHand(InteractionHand.MAIN_HAND, input);
            use(fixture, Direction.UP);
            require(player.getMainHandItem().isEmpty(), "mixing recipe fixture did not admit a source input");
        }
        return fixture;
    }

    private static void collectOutput(Fixture fixture) {
        fixture.player.getInventory().selected = 8;
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(fixture, Direction.EAST);
    }

    private static long compoundCount(Fixture fixture) {
        var expected = BuiltInRegistries.ITEM.get(
            ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_0"));
        return fixture.player.getInventory().items.stream().filter(stack -> stack.is(expected))
            .mapToLong(ItemStack::getCount).sum();
    }

    private static void use(Fixture fixture, Direction side) {
        Vec3 hit = Vec3.atCenterOf(fixture.pos).add(
            side.getStepX() * .5, side == Direction.UP ? .5 : 0, side.getStepZ() * .5);
        fixture.player.gameMode.useItemOn(fixture.player, fixture.helper.getLevel(), fixture.player.getMainHandItem(),
            InteractionHand.MAIN_HAND, new BlockHitResult(hit, side, fixture.pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(GameTestHelper helper, BlockPos pos, net.minecraft.server.level.ServerPlayer player) { }
}
