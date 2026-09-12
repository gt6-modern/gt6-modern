// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual source registration consumer for the pinned Obsidian callback. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryObsidianGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceObsidianPublishesItsHammerRecipe(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var input = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.OBSIDIAN), registries).orElseThrow();
        var match = UniversalProcessingRecipeManager.instance().index(registries).findManual(
            RecipeMapId.gt6Modern("hammer"), List.of(input), List.of(), 16);
        if (match.isEmpty()) {
            throw new GameTestAssertException(
                "source blockSolidObsidian registration did not publish its hammer callback");
        }
        var recipe = match.orElseThrow().recipe();
        if (recipe.durationTicks() != 64
                || recipe.itemOutputs().size() != 1
                || recipe.itemOutputs().getFirst().itemCount() != 8) {
            throw new GameTestAssertException("source Obsidian hammer quantities changed");
        }
        helper.succeed();
    }
}
