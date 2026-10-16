// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolColdCrucibleGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 40)
    public void coldIronMaterialReturnsNineScrapsAndCannotDuplicate(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 1, 3);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")).get().defaultBlockState());
        // Local solid roof two blocks up: keeps the mouth (above 1) open for capture
        // but blocks sky-visible rain leaking in from other tests.
        helper.setBlock(pos.above(2), Blocks.STONE);
        BlockPos absolute = helper.absolutePos(pos);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setPos(absolute.getX() + .5, absolute.getY() + 1, absolute.getZ() + .5);
        ItemEntity input = new ItemEntity(helper.getLevel(), absolute.getX() + .5,
            absolute.getY() + .5, absolute.getZ() + .5, new ItemStack(Items.IRON_INGOT));
        input.setNoGravity(true);
        input.setDeltaMovement(0, 0, 0);
        helper.getLevel().addFreshEntity(input);
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            // Source Smeltery 427-443: each cold top click extracts scrapGt=U9, ingot=U.
            for (int count = 1; count <= 10; count++) {
                player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(),
                    InteractionHand.MAIN_HAND, new BlockHitResult(
                        Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false));
                ItemStack held = player.getMainHandItem();
                if (!(held.getItem() instanceof MaterialFormItem form)
                    || !form.form().path().equals("scrap_gt")
                    || !"gt6modern:iron".equals(held.get(Gt6DataComponents.MATERIAL_ID.get()))
                    || held.getCount() != Math.min(count, 9)) {
                    throw new GameTestAssertException("cold crucible did not conserve one iron ingot as nine sequential iron scraps");
                }
            }
        }).thenSucceed();
    }
}
