// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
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
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.tool.ToolItemStateAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAnvilHammerGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualHammerCombinesTwoSourceCopperIngotsAndChargesBothToolAndAnvil(GameTestHelper helper) {
        var copper = MaterialId.gt6Modern("copper");
        var ingot = MaterialFormStacks.create(copper, "ingot", 1);
        var adapter = new ItemStackRecipeAdapter();
        var semantic = adapter.toRecipeInput(ingot, helper.getLevel().registryAccess()).orElseThrow();
        require(UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess())
            .findManual(RecipeMapId.gt6Modern("anvil"), List.of(semantic, semantic), List.of(), Long.MAX_VALUE)
            .isPresent(), "formal Handlers175 two-ingot combination prerequisite missing");
        helper.setBlock(new BlockPos(3, 1, 3), BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32028")));
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        for (double x : new double[] {.25, .75}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ingot.copy());
            var hit = new BlockHitResult(new Vec3(pos.getX() + x, pos.getY() + 1, pos.getZ() + .5), Direction.UP, pos, false);
            player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            require(player.getMainHandItem().isEmpty(), "anvil source input prerequisite did not fill both physical slots");
        }
        var hammer = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("gt6modern:standalone_tool_hardhammer")));
        ToolItemStateAdapter.write(hammer, new ToolItemState(1, MaterialId.gt6Modern("steel"),
            MaterialId.gt6Modern("spruce"), 100000, 5000, 0, 0, 0, "default"));
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false));
        var expected = MaterialFormStacks.create(copper, "ingot_double", 1);
        require(player.getInventory().items.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, expected))
            .mapToInt(ItemStack::getCount).sum() == 1, "actual anvil hammer did not produce source double copper ingot");
        require(ToolItemStateAdapter.read(hammer).orElseThrow().damage() == 5100,
            "anvil callback did not consume source10000 work through actual tool wear");
        var saved = helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess());
        require(saved.getCompound("gt6modern_tool_anvil").getLong("durability") == 990000,
            "bronze anvil did not persist source1000000 minus10000 durability");
        helper.succeed();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
