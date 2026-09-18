// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;

/** Source-shapeless carrier with the same component-aware tool semantics as SourceCraftingRecipe. */
public record SourceShapelessRecipe(List<SourceCraftingIngredient> ingredients, ItemStack result,
        Map<String, String> source) implements CraftingRecipe {
    public SourceShapelessRecipe {
        ingredients = List.copyOf(ingredients);
        result = result.copy();
        source = Map.copyOf(source);
        if (ingredients.isEmpty() || ingredients.size() > 9) throw new IllegalArgumentException("Invalid shapeless ingredient count");
        for (String field : List.of("sourceEntryKey", "legacyPath", "legacyLines", "legacySymbol")) {
            if (!source.containsKey(field) || source.get(field).isBlank()) throw new IllegalArgumentException("Missing source provenance " + field);
        }
    }

    private int[] assignment(CraftingInput input) {
        List<Integer> occupied = new ArrayList<>();
        for (int slot = 0; slot < input.size(); slot++) if (!input.getItem(slot).isEmpty()) occupied.add(slot);
        if (occupied.size() != ingredients.size()) return null;
        int[] assigned = new int[input.size()];
        java.util.Arrays.fill(assigned, -1);
        return assign(input, occupied, 0, new boolean[ingredients.size()], assigned) ? assigned : null;
    }

    private boolean assign(CraftingInput input, List<Integer> occupied, int index, boolean[] used, int[] assigned) {
        if (index == occupied.size()) return true;
        int slot = occupied.get(index);
        for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
            if (!used[ingredient] && ingredients.get(ingredient).test(input.getItem(slot))) {
                used[ingredient] = true;
                assigned[slot] = ingredient;
                if (assign(input, occupied, index + 1, used, assigned)) return true;
                assigned[slot] = -1;
                used[ingredient] = false;
            }
        }
        return false;
    }

    @Override public boolean matches(CraftingInput input, Level level) { return assignment(input) != null; }
    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return assignment(input) == null ? ItemStack.EMPTY : result.copy();
    }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= ingredients.size(); }
    @Override public CraftingBookCategory category() { return CraftingBookCategory.MISC; }
    @Override public RecipeSerializer<?> getSerializer() { return Gt6RecipeSerializers.SOURCE_SHAPELESS.get(); }

    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        int[] assigned = assignment(input);
        if (assigned == null) return remaining;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            SourceCraftingIngredient binding = ingredients.get(assigned[slot]);
            if (binding.tool().isPresent()) {
                remaining.set(slot, ToolCraftingStateAdapter.prepareCraftingRemainder(stack, RandomSource.create())
                    .orElseThrow(() -> new IllegalStateException("Matched crafting tool became unusable")));
            } else {
                remaining.set(slot, stack.getCraftingRemainingItem());
            }
        }
        return remaining;
    }

    public static final class Serializer implements RecipeSerializer<SourceShapelessRecipe> {
        private static final MapCodec<SourceShapelessRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SourceCraftingIngredient.CODEC.listOf().fieldOf("ingredients").forGetter(SourceShapelessRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SourceShapelessRecipe::result),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("source").forGetter(SourceShapelessRecipe::source)
        ).apply(instance, SourceShapelessRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, SourceShapelessRecipe> STREAM = StreamCodec.of(
            (buffer, recipe) -> {
                buffer.writeVarInt(recipe.ingredients.size());
                for (var ingredient : recipe.ingredients) {
                    buffer.writeBoolean(ingredient.tool().isPresent());
                    if (ingredient.tool().isPresent()) buffer.writeUtf(ingredient.tool().orElseThrow());
                    else Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient.ingredient().orElseThrow());
                }
                ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
                buffer.writeVarInt(recipe.source.size());
                recipe.source.forEach((field, value) -> { buffer.writeUtf(field); buffer.writeUtf(value); });
            }, buffer -> {
                int size = buffer.readVarInt();
                if (size < 1 || size > 9) throw new IllegalArgumentException("Invalid shapeless ingredient count");
                var ingredients = new ArrayList<SourceCraftingIngredient>();
                for (int i = 0; i < size; i++) ingredients.add(buffer.readBoolean()
                    ? new SourceCraftingIngredient(Optional.empty(), Optional.of(buffer.readUtf()))
                    : new SourceCraftingIngredient(Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer)), Optional.empty()));
                ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                int fields = buffer.readVarInt();
                if (fields != 4) throw new IllegalArgumentException("Invalid source provenance fields");
                var source = new java.util.LinkedHashMap<String, String>();
                for (int i = 0; i < fields; i++) source.put(buffer.readUtf(), buffer.readUtf());
                return new SourceShapelessRecipe(ingredients, result, source);
            });
        @Override public MapCodec<SourceShapelessRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, SourceShapelessRecipe> streamCodec() { return STREAM; }
    }
}

