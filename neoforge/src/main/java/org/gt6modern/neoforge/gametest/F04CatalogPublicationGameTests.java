// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.rule.VanillaFixedMachineRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/**
 * Regression for the F04 executable-catalog publication claim: the real production
 * bootstrap must expose executable catalog recipes through the live
 * {@link UniversalProcessingRecipeManager#index} built by the running server, not only
 * through a separately constructed core index.
 *
 * <p>This test performs no test-only domain registration: the expected definitions come
 * from the core catalog and are looked up in the live index by their own real inputs,
 * because the index has no by-id accessor.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class F04CatalogPublicationGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void productionIndexExposesVanillaFixedMachineExecutableRecipes(GameTestHelper helper) {
        var level = helper.getLevel();
        var index = UniversalProcessingRecipeManager.instance().index(level.registryAccess());
        var expected = VanillaFixedMachineRuleDefinitions.all();
        require(!expected.isEmpty(), "core VanillaFixedMachineRuleDefinitions.all() is unexpectedly empty");

        int probed = 0;
        var matched = new ArrayList<String>();
        String firstExpectedId = null;
        for (var recipe : expected) {
            List<RecipeItemStack> items = lookupItems(recipe);
            if (items == null) continue;
            probed++;
            if (firstExpectedId == null) firstExpectedId = recipe.id().toString();
            var found = index.findMachineDriven(recipe.recipeMapId(), recipe.selector(), items,
                recipe.fluidInputs(), Long.MAX_VALUE);
            if (found.isPresent() && identifies(found.get().recipe(), recipe)) matched.add(recipe.id().toString());
        }
        require(probed > 0, "no executable VanillaFixedMachineRuleDefinitions recipe could be probed");
        require(!matched.isEmpty(),
            "live F04 index (UniversalProcessingRecipeManager.instance().index) exposes zero executable "
                + "VanillaFixedMachineRuleDefinitions recipes: probed=" + probed + ", matched=0, first expected="
                + firstExpectedId + ". FormingRecipeBootstrap must publish the F04 catalogs; a separately built "
                + "core index is not production publication.");
        helper.succeed();
    }

    /**
     * True only when the live index entry is the expected definition itself. The static
     * F04 domain publishes the original source IDs, so identity is exact and no unrelated
     * same-shape recipe can satisfy this check.
     */
    private static boolean identifies(UniversalProcessingRecipe live, UniversalProcessingRecipe expected) {
        return live.id().equals(expected.id());
    }

    /** Build the actual item inputs an expected recipe matches, or null when selectors are not constructible. */
    private static List<RecipeItemStack> lookupItems(UniversalProcessingRecipe recipe) {
        var items = new ArrayList<RecipeItemStack>();
        for (RecipeIngredient ingredient : recipe.itemInputs()) {
            if (!(ingredient.selector() instanceof RecipeItemSelector.Item item)) return null;
            var components = new TreeMap<NamespacedId, String>(item.components());
            item.legacyNbt().ifPresent(nbt -> components.put(
                NamespacedId.parse("minecraft:custom_data"), nbt));
            items.add(new RecipeItemStack(item.itemId(), Math.max(1, ingredient.itemCount()), Set.of(),
                components, RecipeComponentPatch.EMPTY, Optional.empty()));
        }
        return items;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
