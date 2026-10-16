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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolGrindstoneSharpeningGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void tenthRealGrindstoneClickConsumesActualSourceCopperSharpeningRecipe(GameTestHelper helper) {
        sharpen(helper, false);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualSharpeningRollsEachOfTwoResidualDustItemsIndependently(GameTestHelper helper) {
        sharpen(helper, true);
    }
    private static void sharpen(GameTestHelper helper, boolean partialDust) {
        ItemStack copper = org.gt6modern.neoforge.item.MaterialFormStacks.create(
            org.gt6modern.core.material.MaterialId.gt6Modern("copper"), "ingot", 2);
        var snapshot = new ItemStackRecipeAdapter().toRecipeInput(copper, helper.getLevel().registryAccess()).orElseThrow();
        var recipe = UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess()).findManual(
            RecipeMapId.parse("gt6modern:sharpening"), java.util.List.of(snapshot), java.util.List.of(), 32);
        if (recipe.isEmpty()) throw new GameTestAssertException("formal automatic forming bootstrap did not make actual source material copper ingot sharpening reachable");
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/32703")));
        BlockPos pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        var hit = new BlockHitResult(new Vec3(pos.getX() + .9, pos.getY() + 1, pos.getZ() + .9), Direction.UP, pos, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SANDSTONE));
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        player.setItemInHand(InteractionHand.MAIN_HAND, copper);
        for (int click = 0; click < 9; click++) player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        if (copper.getCount() != 2) throw new GameTestAssertException("sharpening consumed input before source tenth click");
        if (partialDust) {
            // Recipe749–766 samples each item, not each stack: choose one success
            // and one failure for the source two small dusts at 7500/10000.
            // Java-compatible seed7 yields 4236 then9164 for nextInt(10000).
            helper.getLevel().random.setSeed(7);
        }
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        int rods = player.getInventory().items.stream().filter(stack ->
            BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("gt6modern:form_stick")
                && "gt6modern:copper".equals(stack.get(Gt6DataComponents.MATERIAL_ID.get())))
            .mapToInt(ItemStack::getCount).sum();
        int abrasive = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_grindstone").getInt("abrasive");
        if (player.getMainHandItem().getCount() != 1 || rods != 1 || abrasive != 7) {
            throw new GameTestAssertException("actual tenth click did not consume one copper and abrasive use for source one copper rod");
        }
        if (partialDust) {
            int dust = player.getInventory().items.stream().filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())
                .toString().equals("gt6modern:form_dust_small") && "gt6modern:copper".equals(stack.get(Gt6DataComponents.MATERIAL_ID.get())))
                .mapToInt(ItemStack::getCount).sum();
            if (dust != 1) throw new GameTestAssertException("source residual two-item chance was rolled as an indivisible stack instead of yielding one small dust");
        }
        helper.succeed();
    }
}
