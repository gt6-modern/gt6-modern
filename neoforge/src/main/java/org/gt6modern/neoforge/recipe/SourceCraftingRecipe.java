// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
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
import org.gt6modern.core.recipe.crafting.SourceCraftingPattern;
import org.gt6modern.neoforge.machine.tool.ToolCraftingStateAdapter;

/** Source-shaped carrier. Original row whitespace and explicit mirror policy are retained. */
public record SourceCraftingRecipe(List<String> pattern, Map<String, SourceCraftingIngredient> key,
        boolean mirrored, ItemStack result, Map<String, String> source) implements CraftingRecipe {
    public SourceCraftingRecipe {
        pattern = List.copyOf(pattern);
        key = Map.copyOf(key);
        result = result.copy();
        source = Map.copyOf(source);
        new SourceCraftingPattern(pattern, mirrored);
        for (String symbol : key.keySet()) {
            if (symbol.length() != 1 || symbol.equals(" ")) throw new IllegalArgumentException("Invalid source crafting key");
        }
        for (String row : pattern) for (char symbol : row.toCharArray()) {
            if (symbol != ' ' && !key.containsKey(String.valueOf(symbol))) throw new IllegalArgumentException("Unbound source crafting symbol " + symbol);
        }
        for (String field : List.of("sourceEntryKey", "legacyPath", "legacyLines", "legacySymbol")) {
            if (!source.containsKey(field) || source.get(field).isBlank()) throw new IllegalArgumentException("Missing source provenance " + field);
        }
    }

    private Optional<SourceCraftingPattern.Placement> placement(CraftingInput input) {
        var layout = SourceCraftingLayout.of(input);
        return new SourceCraftingPattern(pattern, mirrored).findMatch(layout.width(), layout.height(), (symbol, slot) -> {
            int trimmedSlot = layout.trimmedSlot(slot, input);
            var stack = trimmedSlot < 0 ? ItemStack.EMPTY : input.getItem(trimmedSlot);
            return symbol == ' ' ? stack.isEmpty() : trimmedSlot >= 0 && key.get(String.valueOf(symbol)).test(stack);
        });
    }

    @Override public boolean matches(CraftingInput input, Level level) { return placement(input).isPresent(); }
    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return placement(input).isPresent() ? result.copy() : ItemStack.EMPTY;
    }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int width, int height) {
        return width > 0 && height > 0 && width <= 3 && height <= 3
            && width >= pattern.getFirst().length() && height >= pattern.size();
    }
    @Override public CraftingBookCategory category() { return CraftingBookCategory.MISC; }
    @Override public RecipeSerializer<?> getSerializer() { return Gt6RecipeSerializers.SOURCE_CRAFTING.get(); }

    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        var remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        var placement = placement(input).orElse(null);
        if (placement == null) return remaining;
        var shape = new SourceCraftingPattern(pattern, mirrored);
        var layout = SourceCraftingLayout.of(input);
        for (int slot = 0; slot < input.size(); slot++) {
            var stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            var binding = key.get(String.valueOf(shape.symbolAt(slot % input.width() + layout.left(),
                slot / input.width() + layout.top(), placement)));
            if (binding.tool().isPresent()) {
                remaining.set(slot, ToolCraftingStateAdapter.prepareCraftingRemainder(stack, RandomSource.create()).orElseThrow(
                    () -> new IllegalStateException("Matched crafting tool became unusable")));
            } else {
                remaining.set(slot, stack.getCraftingRemainingItem());
            }
        }
        return remaining;
    }

    public static final class Serializer implements RecipeSerializer<SourceCraftingRecipe> {
        private static final MapCodec<SourceCraftingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("pattern").forGetter(SourceCraftingRecipe::pattern),
            Codec.unboundedMap(Codec.STRING, SourceCraftingIngredient.CODEC).fieldOf("key").forGetter(SourceCraftingRecipe::key),
            Codec.BOOL.optionalFieldOf("mirrored", false).forGetter(SourceCraftingRecipe::mirrored),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SourceCraftingRecipe::result),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("source").forGetter(SourceCraftingRecipe::source)
        ).apply(instance, SourceCraftingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, SourceCraftingRecipe> STREAM = StreamCodec.of(
            (buffer, recipe) -> {
                buffer.writeVarInt(recipe.pattern.size());
                for (String row : recipe.pattern) buffer.writeUtf(row);
                buffer.writeVarInt(recipe.key.size());
                for (var entry : recipe.key.entrySet()) {
                    buffer.writeUtf(entry.getKey());
                    buffer.writeBoolean(entry.getValue().tool().isPresent());
                    if (entry.getValue().tool().isPresent()) buffer.writeUtf(entry.getValue().tool().get());
                    else Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, entry.getValue().ingredient().orElseThrow());
                }
                buffer.writeBoolean(recipe.mirrored);
                ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
                buffer.writeVarInt(recipe.source.size());
                recipe.source.forEach((field, value) -> { buffer.writeUtf(field); buffer.writeUtf(value); });
            }, buffer -> {
                int rows = buffer.readVarInt();
                if (rows < 1 || rows > 3) throw new IllegalArgumentException("Invalid source crafting rows");
                var pattern = new java.util.ArrayList<String>();
                for (int i = 0; i < rows; i++) pattern.add(buffer.readUtf(3));
                int keys = buffer.readVarInt();
                if (keys < 1 || keys > 9) throw new IllegalArgumentException("Invalid source crafting keys");
                var bindings = new LinkedHashMap<String, SourceCraftingIngredient>();
                for (int i = 0; i < keys; i++) {
                    String key = buffer.readUtf(1);
                    bindings.put(key, buffer.readBoolean()
                        ? new SourceCraftingIngredient(Optional.empty(), Optional.of(buffer.readUtf()))
                        : new SourceCraftingIngredient(Optional.of(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer)), Optional.empty()));
                }
                boolean mirrored = buffer.readBoolean();
                var result = ItemStack.STREAM_CODEC.decode(buffer);
                int fields = buffer.readVarInt();
                if (fields != 4) throw new IllegalArgumentException("Invalid source provenance fields");
                var source = new LinkedHashMap<String, String>();
                for (int i = 0; i < fields; i++) source.put(buffer.readUtf(), buffer.readUtf());
                return new SourceCraftingRecipe(pattern, bindings, mirrored, result, source);
            });
        @Override public MapCodec<SourceCraftingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, SourceCraftingRecipe> streamCodec() { return STREAM; }
    }
}

