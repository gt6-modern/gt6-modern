// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSiftingLastInteractionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void leftClickingAnotherBlockInvalidatesThePreviousSiftingTarget(GameTestHelper helper) {
        Fixture fixture = placeAndStart(helper);
        BlockPos otherRelative = new BlockPos(5, 1, 3);
        BlockPos other = helper.absolutePos(otherRelative);
        helper.setBlock(otherRelative, net.minecraft.world.level.block.Blocks.STONE);
        fixture.player.gameMode.handleBlockBreakAction(other,
            ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP,
            helper.getLevel().getMaxBuildHeight(), 0);
        assertStillLoadedAfterTargetChange(helper, fixture,
            "sifting continued after the player actually left-clicked another block");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void usingAnItemInAirInvalidatesThePreviousSiftingTarget(GameTestHelper helper) {
        Fixture fixture = placeAndStart(helper);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        fixture.player.gameMode.useItem(fixture.player, helper.getLevel(), fixture.player.getMainHandItem(),
            InteractionHand.MAIN_HAND);
        assertStillLoadedAfterTargetChange(helper, fixture,
            "sifting continued after the player actually used an item in air");
    }

    private static Fixture placeAndStart(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32702")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND,
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", 1));
        use(helper, player, pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(helper, player, pos);
        return new Fixture(pos, player);
    }

    private static void assertStillLoadedAfterTargetChange(GameTestHelper helper, Fixture fixture, String message) {
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            var data = helper.getLevel().getBlockEntity(fixture.pos).saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_sifting");
            require(ItemStack.parse(helper.getLevel().registryAccess(), data.getCompound("input"))
                .orElse(ItemStack.EMPTY).getCount() == 1, message);
        }).thenSucceed();
    }

    private static void use(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(BlockPos pos, net.minecraft.server.level.ServerPlayer player) { }
}
