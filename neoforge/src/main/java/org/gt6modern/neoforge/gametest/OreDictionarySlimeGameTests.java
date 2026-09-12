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
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual published consumer for the vanilla slimeball source callback. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionarySlimeGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceVanillaSlimeballPublishesItsSqueezerCallback(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var input = new ItemStackRecipeAdapter().toRecipeInput(
            new ItemStack(Items.SLIME_BALL), registries).orElseThrow();
        var match = UniversalProcessingRecipeManager.instance().index(registries).findManual(
            RecipeMapId.gt6Modern("squeezer"), List.of(input), List.of(), 16);
        if (match.isEmpty()) {
            throw new GameTestAssertException(
                "source slimeball registration did not publish its squeezer callback");
        }
        var recipe = match.orElseThrow().recipe();
        if (recipe.durationTicks() != 64
                || recipe.fluidOutputs().size() != 1
                || !recipe.fluidOutputs().getFirst().fluidId()
                    .equals(FluidId.gt6Modern("slime"))
                || recipe.fluidOutputs().getFirst().amountMb() != 250) {
            throw new GameTestAssertException("source slimeball squeezer quantities changed");
        }
        helper.succeed();
    }
}
