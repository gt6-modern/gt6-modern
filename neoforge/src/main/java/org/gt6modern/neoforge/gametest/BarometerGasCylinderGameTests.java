// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Items;

/** Runtime proof for dedicated registration, six physical ports and a real gas bucket round trip. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BarometerGasCylinderGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation STEEL =
        ResourceLocation.parse("gt6modern:machine/fluid_tank/32055");
    private static final ResourceLocation NITROGEN_BUCKET =
        ResourceLocation.parse("gt6modern:nitrogen_bucket");

    @GameTest(template = EMPTY_TEMPLATE)
    public void steelCylinderConservesARealNitrogenBucketAcrossEveryFace(GameTestHelper helper) {
        BlockPos cylinderPos = new BlockPos(3, 1, 3);
        helper.setBlock(
            cylinderPos, Gt6Blocks.machineBlocks().get(STEEL).get().defaultBlockState()
        );
        BlockPos absolute = helper.absolutePos(cylinderPos);
        IFluidHandler tank = null;
        for (Direction direction : Direction.values()) {
            IFluidHandler candidate = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, absolute, direction
            );
            if (candidate == null) {
                throw new GameTestAssertException(
                    "Missing gas-cylinder capability on " + direction
                );
            }
            if (tank == null) tank = candidate;
        }

        Item nitrogenBucket = Gt6Items.fluidBuckets().get(NITROGEN_BUCKET).get();
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(
            net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(nitrogenBucket)
        );
        helper.useBlock(cylinderPos, player);
        assertStack(player.getMainHandItem(), Items.BUCKET,
            "nitrogen bucket should empty into the cylinder");
        if (tank == null || tank.getFluidInTank(0).getAmount() != 1_000) {
            throw new GameTestAssertException("cylinder did not store exactly 1000 mB nitrogen");
        }

        helper.useBlock(cylinderPos, player);
        assertStack(player.getMainHandItem(), nitrogenBucket,
            "bucket should refill from the cylinder");
        if (!tank.getFluidInTank(0).isEmpty()) {
            throw new GameTestAssertException("cylinder should be empty after the round trip");
        }
        helper.succeed();
    }

    private static void assertStack(ItemStack stack, Item item, String message) {
        if (!stack.is(item) || stack.getCount() != 1) {
            throw new GameTestAssertException(message + ": " + stack);
        }
    }
}
