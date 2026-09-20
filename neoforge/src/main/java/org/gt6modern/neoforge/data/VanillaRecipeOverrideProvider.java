// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Explicit pinned vanilla recipe replacements; never deletes an entire namespace. */
public final class VanillaRecipeOverrideProvider implements DataProvider {
    private final PackOutput output;

    public VanillaRecipeOverrideProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        // Loader_Recipes_Vanilla52: CR.shaped(paper1, DEF, "XXX", 'X', Items.reeds).
        // Replace the exact vanilla identity so the old three-paper candidate cannot win.
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:crafting_shaped");
        recipe.addProperty("category", "misc");
        JsonArray pattern = new JsonArray();
        pattern.add("XXX");
        recipe.add("pattern", pattern);
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", "minecraft:sugar_cane");
        JsonObject key = new JsonObject();
        key.add("X", ingredient);
        recipe.add("key", key);
        JsonObject result = new JsonObject();
        result.addProperty("id", "minecraft:paper");
        result.addProperty("count", 1);
        recipe.add("result", result);
        var paperWrite = DataProvider.saveStable(cache, recipe,
            output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("minecraft/recipe/paper.json"));

        // L48/51 replaces only the bone recipe with one White dust, not three native bone meal.
        JsonObject bone = new JsonObject();
        bone.addProperty("type", "minecraft:crafting_shapeless");
        bone.addProperty("category", "misc");
        JsonArray boneInputs = new JsonArray();
        JsonObject boneInput = new JsonObject();
        boneInput.addProperty("item", "minecraft:bone");
        boneInputs.add(boneInput);
        bone.add("ingredients", boneInputs);
        JsonObject whiteDust = new JsonObject();
        whiteDust.addProperty("id", "gt6modern:form_dust");
        whiteDust.addProperty("count", 1);
        JsonObject whiteComponent = new JsonObject();
        whiteComponent.addProperty("gt6modern:material_id", "gt6modern:white");
        whiteDust.add("components", whiteComponent);
        bone.add("result", whiteDust);
        var boneWrite = DataProvider.saveStable(cache, bone,
            output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("minecraft/recipe/bone_meal.json"));
        return CompletableFuture.allOf(paperWrite, boneWrite);
    }

    @Override
    public String getName() {
        return "Pinned GT6 vanilla recipe replacements";
    }
}

