// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Native wood hand recipes projected from the source WoodDictionary entries. */
public final class WoodNativeRecipeProvider implements DataProvider {
    private static final List<String> LEGACY_VANILLA_SPECIES =
        List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak");
    private final PackOutput output;

    public WoodNativeRecipeProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (String species : LEGACY_VANILLA_SPECIES) {
            // LoaderWoodDictionary51-56; WoodEntry default hand2, Woods185.
            JsonObject originalLog = new JsonObject();
            originalLog.addProperty("item", "minecraft:" + species + "_log");
            writes.add(save(cache, "minecraft", species + "_planks",
                shapeless(originalLog, "minecraft:" + species + "_planks", 2)));

            // The modern vanilla tag also contains newer stripped/all-sided wood.
            // Preserve their existing behavior rather than treating them as GT beams.
            JsonObject originalTag = new JsonObject();
            originalTag.addProperty("tag", "minecraft:" + species + "_logs");
            JsonObject remainingModernLogs = new JsonObject();
            remainingModernLogs.addProperty("type", "neoforge:difference");
            remainingModernLogs.add("base", originalTag);
            remainingModernLogs.add("subtracted", originalLog.deepCopy());
            writes.add(save(cache, "gt6modern", "wood/modern_remaining_" + species + "_planks",
                shapeless(remainingModernLogs, "minecraft:" + species + "_planks", 4)));
        }
        // LoaderWoodDictionary51-62: vanilla species beams, including fireproof
        // beams, point to their original vanilla plank entry. BeamEntry hand yield3.
        for (int index = 0; index < LEGACY_VANILLA_SPECIES.size(); index++) {
            String species = LEGACY_VANILLA_SPECIES.get(index);
            String family = index < 4 ? "beam_1" : "beam_2";
            int variant = index < 4 ? index : index - 4;
            for (boolean fireproof : List.of(false, true)) {
                String beam = family + (fireproof ? "_fireproof" : "");
                JsonObject ingredient = new JsonObject();
                ingredient.addProperty("type", "neoforge:components");
                ingredient.addProperty("items", "gt6modern:" + beam);
                JsonObject properties = new JsonObject();
                properties.addProperty("variant", Integer.toString(variant));
                JsonObject components = new JsonObject();
                components.add("minecraft:block_state", properties);
                ingredient.add("components", components);
                ingredient.addProperty("strict", false);
                writes.add(save(cache, "gt6modern", "wood/" + beam + "_" + variant + "_hand",
                    shapeless(ingredient, "minecraft:" + species + "_planks", 3)));
            }
        }
        // Woods270: each actual plank entry is cut with the source SawAxe union.
        for (String family : List.of("planks", "planks_fireproof", "planks2", "planks2_fireproof")) {
            int variants = family.startsWith("planks2") ? 1 : 16;
            for (int variant = 0; variant < variants; variant++) {
                writes.add(save(cache, "gt6modern", "wood/" + family + "_" + variant + "_saw_slab",
                    sawSlab(family, variant)));
            }
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private static JsonObject sawSlab(String family, int variant) {
        var recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        var pattern = new JsonArray();
        pattern.add("vP");
        recipe.add("pattern", pattern);
        recipe.addProperty("mirrored", true); // CR.DEF_NCC_MIR.
        var keys = new JsonObject();
        var tool = new JsonObject();
        tool.addProperty("tool", "craftingToolSawAxe");
        keys.add("v", tool);
        var input = new JsonObject();
        var components = new JsonObject();
        if (!family.startsWith("planks2")) {
            var properties = new JsonObject();
            properties.addProperty("variant", Integer.toString(variant));
            components.add("minecraft:block_state", properties);
            input.addProperty("type", "neoforge:components");
            input.addProperty("items", "gt6modern:" + family);
            input.add("components", components);
        } else {
            input.addProperty("item", "gt6modern:" + family);
        }
        var binding = new JsonObject();
        binding.add("ingredient", input);
        keys.add("P", binding);
        recipe.add("key", keys);
        var result = new JsonObject();
        result.addProperty("id", "gt6modern:" + family + "_slab");
        result.addProperty("count", 2);
        if (!components.isEmpty()) result.add("components", components.deepCopy());
        recipe.add("result", result);
        var source = new JsonObject();
        String path = "src/main/java/gregtech/loaders/c/Loader_Recipes_Woods.java";
        source.addProperty("sourceEntryKey", "source/" + path
            + "#L270#CR.shaped@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path);
        source.addProperty("legacyLines", "270");
        source.addProperty("legacySymbol", "CR.shaped");
        recipe.add("source", source);
        return recipe;
    }

    private CompletableFuture<?> save(CachedOutput cache, String namespace, String path, JsonObject recipe) {
        return DataProvider.saveStable(cache, recipe,
            output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve(namespace)
                .resolve("recipe").resolve(path + ".json"));
    }

    private static JsonObject shapeless(JsonObject ingredient, String outputItem, int count) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shapeless");
        recipe.addProperty("category", "building");
        JsonArray ingredients = new JsonArray();
        ingredients.add(ingredient);
        recipe.add("ingredients", ingredients);
        JsonObject result = new JsonObject();
        result.addProperty("id", outputItem);
        result.addProperty("count", count);
        recipe.add("result", result);
        return recipe;
    }

    @Override
    public String getName() {
        return "Pinned GT6 native wood hand recipes";
    }
}

