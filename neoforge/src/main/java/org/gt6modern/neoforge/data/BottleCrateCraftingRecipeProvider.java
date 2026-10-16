// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.machine.BottleCrateState;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;

/** Source Loader_MultiTileEntities:184, preserving ordinary container and tool remainders. */
public final class BottleCrateCraftingRecipeProvider implements DataProvider {
    private static final String SOURCE = "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String HASH = "3703e40308c8c030763fd6297dea8b210d2a77b1";
    // LoaderOreDictReRegistrations:963-974 and 653: colored slime and tar also register as itemGlue.
    private static final Set<String> GLUE_FLUIDS = Set.of("glue", "slime", "slimeblue", "slimegreen", "slimepink",
        "slime_blue", "slime_green", "slime_pink", "tar");
    private final PackOutput output;
    public BottleCrateCraftingRecipeProvider(PackOutput output) { this.output = output; }

    static Map<String, JsonObject> recipes() {
        Map<String, JsonObject> result = new LinkedHashMap<>();
        for (BottleCrateState.Wood wood : BottleCrateState.WOODS) {
            result.put(wood.name(), recipe(item(wood.plankId()), wood.machineId()));
        }
        return Collections.unmodifiableMap(result);
    }

    static Map<String, JsonObject> nativeRecipes() {
        Map<String, JsonObject> result = new LinkedHashMap<>();
        for (var wood : org.gt6modern.core.machine.NativeWoodStorageVariant.values()) {
            JsonObject plank = new JsonObject();
            plank.add("ingredient", BookshelfCraftingRecipeProvider.nativePlankIngredient(wood));
            result.put(wood.woodName(), recipe(plank, wood.bottleCrateId().toString()));
        }
        return Collections.unmodifiableMap(result);
    }

    private static JsonObject recipe(JsonObject plank, String id) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "gt6modern:source_crafting");
        recipe.addProperty("mirrored", false);
        JsonArray pattern = new JsonArray();
        List.of("sfr", "PGP", "BPB").forEach(pattern::add);
        recipe.add("pattern", pattern);
        JsonObject key = new JsonObject();
        key.add("s", tool("craftingToolSaw"));
        key.add("f", tool("craftingToolFile"));
        key.add("r", tool("craftingToolSoftHammer"));
        key.add("P", plank);
        key.add("B", woodBolts());
        key.add("G", glueContainers());
        recipe.add("key", key);
        JsonObject stack = new JsonObject();
        stack.addProperty("id", id);
        stack.addProperty("count", 1);
        recipe.add("result", stack);
        JsonObject source = new JsonObject();
        source.addProperty("sourceEntryKey", "source/" + SOURCE + "#L184#aRegistry.add@" + HASH);
        source.addProperty("legacyPath", SOURCE);
        source.addProperty("legacyLines", "184");
        source.addProperty("legacySymbol", "aRegistry.add");
        recipe.add("source", source);
        return recipe;
    }

    private static JsonObject woodBolts() {
        JsonArray choices = new JsonArray();
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        RuleMaterialProfiles.members("Wood").stream().map(profile -> profile.materialId())
            .filter(material -> content.supports(material, "bolt")).sorted().forEach(material -> {
                JsonObject ingredient = new JsonObject();
                ingredient.addProperty("type", "neoforge:components");
                ingredient.addProperty("items", MaterialFormKeys.formItemId("bolt").toString());
                JsonObject components = new JsonObject();
                components.addProperty("gt6modern:material_id", material.toString());
                ingredient.add("components", components);
                choices.add(ingredient);
            });
        if (choices.isEmpty()) throw new IllegalStateException("Missing source ANY.Wood bolt provider");
        JsonObject binding = new JsonObject();
        binding.add("ingredient", choices);
        return binding;
    }

    private static JsonObject glueContainers() {
        JsonArray choices = new JsonArray();
        CompleteFluidCatalog fluids = CompleteFluidCatalog.loadDefault();
        fluids.fixedContainers().stream().filter(container -> GLUE_FLUIDS.contains(container.contents().fluidId().value().path())
            && (container.contents().amountMb() == 250 || container.contents().amountMb() == 1000))
            .forEach(container -> choices.add(itemIngredient(container.fullItemId().toString())));
        // Every catalog fluid has an existing 1000 mB BucketItem with vanilla bucket remainder.
        fluids.entries().stream().filter(fluid -> GLUE_FLUIDS.contains(fluid.id().value().path()))
            .forEach(fluid -> choices.add(itemIngredient("gt6modern:" + fluid.id().value().path() + "_bucket")));
        if (choices.isEmpty()) throw new IllegalStateException("Missing source itemGlue container provider");
        JsonObject binding = new JsonObject();
        binding.add("ingredient", choices);
        return binding;
    }

    private static JsonObject item(String id) {
        JsonObject binding = new JsonObject();
        binding.add("ingredient", itemIngredient(id));
        return binding;
    }
    private static JsonObject itemIngredient(String id) {
        JsonObject ingredient = new JsonObject();
        ingredient.addProperty("item", id);
        return ingredient;
    }
    private static JsonObject tool(String role) {
        JsonObject binding = new JsonObject();
        binding.addProperty("tool", role);
        return binding;
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        java.util.stream.Stream.concat(recipes().entrySet().stream(), nativeRecipes().entrySet().stream())
            .forEach(entry -> writes.add(DataProvider.saveStable(cache, entry.getValue(),
            output.getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve("gt6modern/recipe/b04/bottle_crate/" + entry.getKey() + ".json"))));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }
    @Override public String getName() { return "Pinned vanilla and native wood Bottle Crate recipes"; }
}
