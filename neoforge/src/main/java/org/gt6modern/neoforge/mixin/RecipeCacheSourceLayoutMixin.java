// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.mixin;

import java.util.Optional;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeCache;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.gt6modern.neoforge.recipe.SourceCraftingLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeCache.class)
public abstract class RecipeCacheSourceLayoutMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void gt6modern$lookupCroppedGrid(Level level, CraftingInput input,
            CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> callback) {
        // Both positive and negative native cache entries ignore physical padding. Do not reuse
        // them for a cropped input; canonical inputs still use the original cache unchanged.
        if (!input.isEmpty() && SourceCraftingLayout.of(input).cropped(input)) {
            callback.setReturnValue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level));
        }
    }
}

