// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual tag-backed registrations omitted by the old fixed six-species projection. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class OreDictionaryDynamicSourceGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void sourceTagsPublishCherryLogAndPlankCallbacks(GameTestHelper helper) {
        if (!Items.CHERRY_LOG.builtInRegistryHolder().is(ItemTags.LOGS)
                || !Items.CHERRY_PLANKS.builtInRegistryHolder().is(ItemTags.PLANKS)) {
            throw new GameTestAssertException(
                "cherry source fixtures are not members of the live vanilla wood tags");
        }
        var registries = helper.getLevel().registryAccess();
        var adapter = new ItemStackRecipeAdapter();
        var log = adapter.toRecipeInput(new ItemStack(Items.CHERRY_LOG), registries).orElseThrow();
        var coke = UniversalProcessingRecipeManager.instance().index(registries).findManual(
            RecipeMapId.gt6Modern("coke_oven"), List.of(log), List.of(), 16);
        if (coke.isEmpty()) {
            throw new GameTestAssertException(
                "live minecraft:logs snapshot did not publish the cherry log callback");
        }

        var plank = adapter.toRecipeInput(new ItemStack(Items.CHERRY_PLANKS, 8), registries)
            .orElseThrow();
        var redstone = adapter.toRecipeInput(new ItemStack(Items.REDSTONE), registries)
            .orElseThrow();
        var assembler = UniversalProcessingRecipeManager.instance().index(registries).findManual(
            RecipeMapId.gt6Modern("assembler"), List.of(plank, redstone), List.of(), 16);
        if (assembler.isEmpty()) {
            throw new GameTestAssertException(
                "live minecraft:planks snapshot did not publish the cherry plank callback");
        }
        helper.succeed();
    }
}
