// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.mixin;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.gt6modern.neoforge.recipe.SourceCraftingLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CraftingInput.class)
public abstract class CraftingInputSourceLayoutMixin implements SourceCraftingLayout {
    @Unique private Layout gt6modern$layout;
    @Override public Layout gt6modern$sourceLayout() { return gt6modern$layout; }
    @Override public void gt6modern$sourceLayout(Layout layout) { gt6modern$layout = layout; }

    @Inject(method = "ofPositioned", at = @At("RETURN"))
    private static void gt6modern$retainRawBounds(int width, int height, List<ItemStack> items,
            CallbackInfoReturnable<CraftingInput.Positioned> callback) {
        var positioned = callback.getReturnValue();
        // EMPTY is globally shared between dimensions and must never acquire physical metadata.
        if (!positioned.input().isEmpty()) {
            ((SourceCraftingLayout) positioned.input()).gt6modern$sourceLayout(
                new Layout(width, height, positioned.left(), positioned.top()));
        }
    }
}

