// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;

/** Native item matching or one precise legacy tool role, never both. */
public record SourceCraftingIngredient(Optional<Ingredient> ingredient, Optional<String> tool) {
    public static final Codec<SourceCraftingIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Ingredient.CODEC_NONEMPTY.optionalFieldOf("ingredient").forGetter(SourceCraftingIngredient::ingredient),
        Codec.STRING.optionalFieldOf("tool").forGetter(SourceCraftingIngredient::tool)
    ).apply(instance, SourceCraftingIngredient::new));

    public SourceCraftingIngredient {
        if (ingredient.isPresent() == tool.isPresent() || tool.filter(String::isBlank).isPresent()) {
            throw new IllegalArgumentException("A source key must specify exactly one ingredient or tool role");
        }
    }

    public boolean test(ItemStack stack) {
        return !stack.isEmpty() && (ingredient.isPresent() ? ingredient.get().test(stack)
            : ToolCraftingStateAdapter.matchesCraftingTool(stack, tool.orElseThrow()));
    }
}

