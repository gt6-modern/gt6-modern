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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMixingBowlGameTests {
    private static final BlockPos RELATIVE = new BlockPos(3, 1, 3);

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 25)
    public void centralTopStoresAStackAndEmptySideReturnsItWithoutLoss(GameTestHelper helper) {
        Fixture fixture = place(helper);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 7));
        use(fixture, Direction.UP, Vec3.atCenterOf(fixture.pos).add(0, .5, 0));
        require(fixture.player.getMainHandItem().isEmpty(), "mixing bowl did not route central-top item input into its six source slots");
        fixture.player.getInventory().selected = 8;
        use(fixture, Direction.EAST, Vec3.atCenterOf(fixture.pos).add(.5, 0, 0));
        int returned = fixture.player.getInventory().items.stream().filter(stack -> stack.is(Items.COBBLESTONE))
            .mapToInt(ItemStack::getCount).sum();
        require(returned == 7, "mixing bowl side interaction lost or duplicated its stored input stack");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void recipeCornerDoesNotConsumePlayerInput(GameTestHelper helper) {
        Fixture fixture = place(helper);
        fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 2));
        use(fixture, Direction.UP, new Vec3(fixture.pos.getX() + .05, fixture.pos.getY() + 1,
            fixture.pos.getZ() + .05));
        require(fixture.player.getMainHandItem().getCount() == 2,
            "mixing bowl recipe corner consumed an item instead of remaining a read-only recipe affordance");
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualFluidCapabilityAdmitsWaterOnlyToAnInputTank(GameTestHelper helper) {
        Fixture fixture = place(helper);
        var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, fixture.pos, Direction.UP);
        require(handler != null, "mixing bowl exposed no actual fluid boundary");
        var water = new FluidStack(Fluids.WATER, 1000);
        require(handler.fill(water, IFluidHandler.FluidAction.SIMULATE) == 1000,
            "mixing bowl simulation rejected one bucket of source-compatible water");
        require(handler.fill(water, IFluidHandler.FluidAction.EXECUTE) == 1000,
            "mixing bowl execution did not admit the simulated water amount");
        require(handler.drain(1000, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
            "mixing bowl exposed its input tank through the output-only drain boundary");
        helper.succeed();
    }

    private static Fixture place(GameTestHelper helper) {
        helper.setBlock(RELATIVE, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32706")));
        BlockPos pos = helper.absolutePos(RELATIVE);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        return new Fixture(helper, pos, player);
    }

    private static void use(Fixture fixture, Direction side, Vec3 hit) {
        fixture.player.gameMode.useItemOn(fixture.player, fixture.helper.getLevel(), fixture.player.getMainHandItem(),
            InteractionHand.MAIN_HAND, new BlockHitResult(hit, side, fixture.pos, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private record Fixture(GameTestHelper helper, BlockPos pos, net.minecraft.server.level.ServerPlayer player) { }
}
