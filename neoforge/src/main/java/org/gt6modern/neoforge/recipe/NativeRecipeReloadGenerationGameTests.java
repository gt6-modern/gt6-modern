// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class NativeRecipeReloadGenerationGameTests {
    private static final ResourceLocation HANDLER =
        ResourceLocation.parse("gt6modern:handler_material_conversion");
    private static final ResourceLocation EARLY =
        ResourceLocation.parse("gt6modern:test/early_aluminium_crafting");

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void generationReplayPreservesOnlyTheSourceHandler(GameTestHelper helper) {
        var level = helper.getLevel();
        var manager = new RecipeManager(level.registryAccess());
        var aluminium = MaterialFormStacks.create(MaterialId.gt6Modern("aluminium"), "ingot", 1);
        var grid = CraftingInput.of(2, 1, List.of(aluminium.copy(), aluminium.copy()));
        var first = sourceHandler();
        require(first.value().matches(grid, level)
                && !first.value().assemble(grid, level.registryAccess()).isEmpty(),
            "legacy two-ingot removal must collide with the real handler");

        var ingredient = Ingredient.of(aluminium.getItem());
        var early = new RecipeHolder<>(EARLY, new ShapelessRecipe("", CraftingBookCategory.MISC,
            new ItemStack(Items.STICK), NonNullList.of(Ingredient.EMPTY, ingredient, ingredient)));
        var removals = new ArrayList<Integer>();
        List<NativeRecipeEdits.Operation> operations =
            List.of(editor -> removals.add(editor.removeCrafting(grid)));

        manager.replaceRecipes(List.of(early, first));
        NativeRecipeEdits.applyReloadingOperations(manager, level, operations);
        require(manager.byKey(HANDLER).orElse(null) == first, "first source handler was lost");
        require(manager.byKey(EARLY).isEmpty(), "the ordinary recipe was not removed");

        NativeRecipeEdits.applyReloadingOperations(manager, level, operations);
        require(manager.byKey(HANDLER).orElse(null) == first, "replay lost the source handler");
        require(manager.byKey(EARLY).isEmpty(), "the ordinary recipe reappeared on replay");

        var fresh = sourceHandler();
        manager.replaceRecipes(List.of(early, fresh));
        NativeRecipeEdits.applyReloadingOperations(manager, level, operations);
        require(manager.byKey(HANDLER).orElse(null) == fresh, "fresh source reused an old handler");
        require(manager.byKey(EARLY).isEmpty(), "the ordinary recipe survived the fresh generation");

        manager.replaceRecipes(List.of(early));
        NativeRecipeEdits.applyReloadingOperations(manager, level, operations);
        require(manager.byKey(HANDLER).isEmpty(), "the previous handler leaked into an absent generation");
        require(manager.byKey(EARLY).isEmpty(), "the ordinary recipe survived the absent generation");
        require(removals.equals(List.of(1, 1, 1, 1)), "the operation did not replay the original sources");
        helper.succeed();
    }

    private static RecipeHolder<HandlerMaterialConversionRecipe> sourceHandler() {
        return new RecipeHolder<>(HANDLER, new HandlerMaterialConversionRecipe(CraftingBookCategory.MISC));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
