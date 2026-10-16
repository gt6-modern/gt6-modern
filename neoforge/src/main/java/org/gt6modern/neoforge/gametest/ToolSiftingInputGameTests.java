// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolSiftingInputGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualTopSiftingClickAdmitsFormalCopperPebblesAndRetainsThemOnSave(GameTestHelper helper) {
        var input = MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "pebbles", 2);
        var semantic = new ItemStackRecipeAdapter().toRecipeInput(input, helper.getLevel().registryAccess()).orElseThrow();
        require(UniversalProcessingRecipeManager.instance().index(helper.getLevel().registryAccess())
            .containsInput(RecipeMapId.parse("gt6modern:sifting"), semantic),
            "formal Handlers62 copper pebbles recipe admission prerequisite missing");
        helper.setBlock(new BlockPos(3, 1, 3), BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32702")));
        var pos = helper.absolutePos(new BlockPos(3, 1, 3));
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY(), pos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, input);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), input, InteractionHand.MAIN_HAND, hit);
        require(player.getMainHandItem().isEmpty(), "actual sifting top action did not move its formal input into slot0");
        var be = helper.getLevel().getBlockEntity(pos);
        var saved = be.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_sifting");
        var restored = net.minecraft.world.item.ItemStack.parse(helper.getLevel().registryAccess(), saved.getCompound("input"))
            .orElseThrow();
        require(restored.getCount() == 2 && new ItemStackRecipeAdapter()
            .toRecipeInput(restored, helper.getLevel().registryAccess()).orElseThrow().equals(semantic),
            "source sifting slot did not save actual full input and material components");
        helper.succeed();
    }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
