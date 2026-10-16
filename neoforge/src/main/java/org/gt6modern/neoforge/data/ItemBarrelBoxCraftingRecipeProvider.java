// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.machine.ItemBarrelBoxVariant;
import org.gt6modern.core.machine.NativeWoodStorageVariant;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Fifteen actual component recipes and four destructive fresh-stack resets; two plank providers absent. */
public final class ItemBarrelBoxCraftingRecipeProvider implements DataProvider {
    private final PackOutput output;
    public ItemBarrelBoxCraftingRecipeProvider(PackOutput output) { this.output = output; }
    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> recipes = new LinkedHashMap<>();
        for (var variant : ItemBarrelBoxVariant.values()) {
            if (!variant.nativeRecipe()) continue; // Skyroot/Weedwood require true planks, never their plates.
            JsonObject recipe = new JsonObject(); recipe.addProperty("type", "gt6modern:source_crafting");
            recipe.addProperty("mirrored", false);
            JsonArray rows = new JsonArray(); variant.pattern().forEach(rows::add); recipe.add("pattern", rows);
            JsonObject keys = new JsonObject();
            JsonArray chests = new JsonArray(); chests.add(item("minecraft:chest")); chests.add(item("minecraft:trapped_chest"));
            keys.add("C", binding(chests));
            keys.add("P", binding(variant.plankInput().equals("plankAnyWood") ? anyWoodPlanks()
                : material("plate", variant.materialId())));
            if (variant.box()) {
                keys.add("T", binding(material("screw", variant.materialId())));
                keys.add("d", tool("craftingToolScrewdriver"));
            } else {
                String fastening = variant.fasteningMaterial();
                keys.add("S", binding(fastening.startsWith("ANY.") ? family("stick_long", fastening.substring(4))
                    : material("stick_long", MaterialId.gt6Modern(fastening))));
                // CR.shaped L355: r is softhammer. File is f, not r.
                keys.add("r", tool("craftingToolSoftHammer")); keys.add("s", tool("craftingToolSaw"));
            }
            recipe.add("key", keys); recipe.add("result", result(variant));
            recipe.add("source", source(variant.sourceLine(), "aRegistry.add"));
            recipes.put(Integer.toString(variant.legacyId()), recipe);
            if (variant.box()) {
                JsonObject reset = new JsonObject(); reset.addProperty("type", "gt6modern:source_shapeless");
                JsonArray inputs = new JsonArray(); inputs.add(binding(item(variant.id().toString())));
                reset.add("ingredients", inputs); reset.add("result", result(variant.resetTarget()));
                reset.add("source", source(variant.resetSourceLine(), "CR.shapeless"));
                recipes.put("convert_" + variant.legacyId() + "_to_" + variant.resetTarget().legacyId(), reset);
            }
        }
        if (recipes.size() != 19) throw new IllegalStateException("Expected15 acquisition and4 reset recipes");
        return Map.copyOf(recipes);
    }
    private static JsonArray anyWoodPlanks() {
        JsonArray choices = new JsonArray();
        for (String species : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak")) choices.add(item("minecraft:" + species + "_planks"));
        for (var wood : NativeWoodStorageVariant.values()) {
            JsonObject normal = BookshelfCraftingRecipeProvider.nativePlankIngredient(wood); choices.add(normal);
            JsonObject fireproof = normal.deepCopy(); String carrier = wood.planksId() + "_fireproof";
            fireproof.addProperty(wood == NativeWoodStorageVariant.BLUE_SPRUCE ? "item" : "items", carrier);
            choices.add(fireproof);
        }
        // Source LoaderOreDictReRegistrations L636–637: plateAnyWood -> plankAnyWood.
        family("plate", "Wood").forEach(choices::add);
        return choices;
    }
    private static JsonArray family(String form, String name) {
        JsonArray choices = new JsonArray();
        for (var profile : RuleMaterialProfiles.members(name)) {
            if (CompleteContentCatalog.loadDefault().supports(profile.materialId(), form)) choices.add(material(form, profile.materialId()));
        }
        if (choices.isEmpty()) throw new IllegalStateException("Missing actual " + name + "/" + form + " providers");
        return choices;
    }
    private static JsonObject material(String form, MaterialId material) {
        if (!CompleteContentCatalog.loadDefault().supports(material, form)) throw new IllegalStateException("Missing " + material + "/" + form);
        JsonObject ingredient = new JsonObject(); ingredient.addProperty("type", "neoforge:components");
        ingredient.addProperty("items", MaterialFormKeys.formItemId(form).toString());
        JsonObject components = new JsonObject(); components.addProperty("gt6modern:material_id", material.toString());
        ingredient.add("components", components); return ingredient;
    }
    private static JsonObject item(String id) { JsonObject result = new JsonObject(); result.addProperty("item", id); return result; }
    private static JsonObject binding(JsonElement ingredient) { JsonObject result = new JsonObject(); result.add("ingredient", ingredient); return result; }
    private static JsonObject tool(String name) { JsonObject result = new JsonObject(); result.addProperty("tool", name); return result; }
    private static JsonObject result(ItemBarrelBoxVariant variant) { JsonObject result = new JsonObject(); result.addProperty("id", variant.id().toString()); result.addProperty("count", 1); return result; }
    private static JsonObject source(int line, String symbol) {
        JsonObject source = new JsonObject(); String path = ItemBarrelBoxVariant.SOURCE_PATH;
        source.addProperty("sourceEntryKey", "source/" + path + "#L" + line + "#" + symbol + "@3703e40308c8c030763fd6297dea8b210d2a77b1");
        source.addProperty("legacyPath", path); source.addProperty("legacyLines", Integer.toString(line)); source.addProperty("legacySymbol", symbol); return source;
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.allOf(recipes().entrySet().stream().map(entry -> DataProvider.saveStable(cache,
            entry.getValue(), output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/item_barrel_box/" + entry.getKey() + ".json"))).toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned Item Barrel / Plastic Box acquisition and fresh reset conversions"; }
}
