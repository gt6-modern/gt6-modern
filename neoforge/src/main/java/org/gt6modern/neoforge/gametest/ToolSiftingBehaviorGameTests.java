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
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSiftingBehaviorGameTests {
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void presentPlayerCompletesTheSourceEightWorkStepsAndSideCollectsAllOutputs(GameTestHelper helper) {
        Fixture fixture = placeAndActivate(helper);
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            fixture.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(fixture, Direction.EAST, new Vec3(fixture.pos.getX() + 1, fixture.pos.getY() + .5, fixture.pos.getZ() + .5));
            ItemStack expected = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "dust", 1);
            int dust = fixture.player.getInventory().items.stream()
                .filter(stack -> ItemStack.isSameItemSameComponents(stack, expected)).mapToInt(ItemStack::getCount).sum();
            require(dust == 3, "source sifting did not turn one copper pebbles into exactly three dust after eight player work steps");
        }).thenSucceed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 60)
    public void departedTargetCannotAdvanceContinuousSiftingWork(GameTestHelper helper) {
        Fixture fixture = placeAndActivate(helper);
        fixture.player.setPos(fixture.pos.getX() + 8, fixture.pos.getY(), fixture.pos.getZ());
        helper.startSequence().thenIdle(45).thenExecute(() -> {
            var saved = helper.getLevel().getBlockEntity(fixture.pos)
                .saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_sifting");
            ItemStack retained = ItemStack.parse(helper.getLevel().registryAccess(), saved.getCompound("input"))
                .orElse(ItemStack.EMPTY);
            require(retained.getCount() == 1, "sifting advanced after its last real target left the source six-block range");
        }).thenSucceed();
    }

    private static Fixture placeAndActivate(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32702")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND,
            MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", 1));
        Fixture fixture = new Fixture(helper, pos, player);
        use(fixture, Direction.UP, Vec3.atCenterOf(pos).add(0, .5, 0));
        require(player.getMainHandItem().isEmpty(), "source sifting input was not admitted");
        use(fixture, Direction.UP, Vec3.atCenterOf(pos).add(0, .5, 0));
        return fixture;
    }

    private static void use(Fixture fixture, Direction side, Vec3 hit) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.helper.getLevel(),
            fixture.player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(hit, side, fixture.pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(GameTestHelper helper, BlockPos pos, net.minecraft.server.level.ServerPlayer player) { }
}
