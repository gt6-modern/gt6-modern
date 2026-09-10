// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Crops L318-342 and L886-924 extraction routes that are not part of RM.crop helpers. */
final class FoodCropExtractionFallbackRuleCatalog {
    private static final Set<NamespacedId> AUTOMATIC_CROP_DATA = Set.of(
        "cropCinnamon", "cropHazelnut", "cropPistachio", "cropAlmond", "cropPeanut",
        "cropCurryleaf", "cropNutmeg", "cropCoffee", "cropChilipepper", "cropCocoa", "cropWheat",
        "cropPotato", "cropRye", "cropBarley", "cropOats", "cropAbyssalOats",
        "cropRice", "cropCorn", "cropTea", "cropIndigo", "cropPeppercorn")
        .stream().map(FoodCropRuleCatalog::tag).collect(java.util.stream.Collectors.toUnmodifiableSet());
    private record Extraction(String name, String fluid, long squeezed, long juiced,
            RecipeItemStack remains, int squeezeChance, int juiceChance,
            int squeezeLine, String squeezeKey, int juiceLine, String juiceKey) {}
    private record Fallback(String name, int remains, int shredChance, int mortarChance,
            boolean suppressMaterialData, int shredLine, String shredKey, int mortarLine, String mortarKey) {}
    private record Distillation(String name, String fluidIn, long inAmount, String fluidOut,
            long outAmount, int durationTicks, int line, String sourceKey) {}

    private static final List<Extraction> EXTRACTIONS = List.of(
        extraction("cropFlax", "lubricant", 30, 20, item(12100, 1), 3000, 4000,
            318, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-318-c20-addrecipe1-a4f5562a66e85c93",
            319, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-319-c20-addrecipe1-c2dbd35f01acb83f"),
        extraction("cropCanola", "lubricant", 70, 60, item(12100, 1), 3000, 4000,
            326, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-326-c20-addrecipe1-bf6d88d8c5c2da03",
            327, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-327-c20-addrecipe1-23ef6eebd3fe7dfb"),
        extraction("cropIvy", "potion_poison", 500, 250, item(12100, 1), 7000, 8000,
            336, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-336-c20-addrecipe1-7b429b5a7be38667",
            337, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-337-c20-addrecipe1-3dc0193e064e39a1"),
        extraction("cropCandle", "juice", 25, 20, material("wax_plant", "dust_small", 1), 10000, 10000,
            341, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-341-c20-addrecipe1-f2e0b64e10ec8eee",
            342, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-342-c20-addrecipe1-f75addd9c0546ba6"));
    private static final List<Fallback> FALLBACKS = List.of(
        fallback("crop", 1, 9000, 4500, true, 886,
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-886-c20-addrecipe1-fe19879c405e116f",
            887, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-887-c20-addrecipe1-b6104be68cd24249"),
        fallback("flower", 1, 4000, 2000, true, 900,
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-900-c20-addrecipe1-f5320272ede7a499",
            901, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-901-c20-addrecipe1-031ab0f47982cc46"),
        fallback("treeLeaves", 1, 6000, 3000, false, 912,
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-912-c20-addrecipe1-48a77a7ae8a323cc",
            913, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-913-c20-addrecipe1-323229a92d0f4bbb"),
        fallback("treeSapling", 2, 6000, 3000, false, 923,
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-923-c20-addrecipe1-96899498898beee3",
            924, "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-924-c20-addrecipe1-a5be6bb31f6b7502"));
    // Crops L338: unconditional cropIvy Distillery route.
    private static final List<Distillation> DISTILLATIONS = List.of(
        distillation("cropIvy", "potion_awkward", 750, "potion_poison", 750, 48, 338,
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-338-c20-addrecipe1-4ac17f2275a1fc8b"));

    private FoodCropExtractionFallbackRuleCatalog() {}

    static void append(List<RecipeItemStack> registrations, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        var registry = new OreDictionaryRuleRegistry();
        int ordinal = 0;
        for (var stack : registrations) {
            for (var row : EXTRACTIONS) if (stack.tags().contains(FoodCropRuleCatalog.tag(row.name()))) {
                registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + row.name(),
                    row.name(), stack);
            }
            for (var row : FALLBACKS) if (stack.tags().contains(FoodCropRuleCatalog.tag(row.name()))) {
                registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + row.name(),
                    row.name(), stack);
            }
            for (var row : DISTILLATIONS) if (stack.tags().contains(FoodCropRuleCatalog.tag(row.name()))) {
                registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + row.name(),
                    row.name(), stack);
            }
        }
        for (var row : EXTRACTIONS) registry.listen("f05_crop_extract_l" + row.squeezeLine(),
            List.of(row.name()), event -> {
                addExtraction(recipes, sources, event.stack(), event.name(), row, false);
                addExtraction(recipes, sources, event.stack(), event.name(), row, true);
            });
        for (var row : FALLBACKS) registry.listen("f05_crop_fallback_l" + row.shredLine(),
            List.of(row.name()), event -> {
                if (row.suppressMaterialData() && hasReviewedMaterialData(event.stack())) return;
                addFallback(recipes, sources, event.stack(), event.name(), row, false);
                addFallback(recipes, sources, event.stack(), event.name(), row, true);
            });
        for (var row : DISTILLATIONS) registry.listen("f05_crop_distill_l" + row.line(),
            List.of(row.name()), event -> addDistillation(recipes, sources, event.stack(), event.name(), row));
    }

    private static boolean hasReviewedMaterialData(RecipeItemStack input) {
        return input.materialForm().isPresent()
            || input.components().containsKey(NamespacedId.parse("gt6modern:material_id"))
            || input.tags().stream().anyMatch(AUTOMATIC_CROP_DATA::contains);
    }

    private static void addExtraction(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String name,
            Extraction row, boolean juicer) {
        var map = juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER;
        int line = juicer ? row.juiceLine() : row.squeezeLine();
        add(recipes, sources, input, name, map, StarterEnergyTypes.KINETIC_PUSH, line,
            juicer ? row.juiceKey() : row.squeezeKey(), List.of(row.remains()),
            juicer ? row.juiceChance() : row.squeezeChance(),
            List.of(new FluidVolume(FluidId.gt6Modern(row.fluid()), juicer ? row.juiced() : row.squeezed())));
    }

    private static void addFallback(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String name,
            Fallback row, boolean mortar) {
        var map = mortar ? StarterRecipeMaps.MORTAR : StarterRecipeMaps.SHREDDER;
        add(recipes, sources, input, name, map,
            mortar ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.KINETIC_ROTATION,
            mortar ? row.mortarLine() : row.shredLine(), mortar ? row.mortarKey() : row.shredKey(),
            List.of(item(12100, row.remains())), mortar ? row.mortarChance() : row.shredChance(), List.of());
    }

    private static void addDistillation(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String name, Distillation row) {
        String identity = input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? ""
            : "_" + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        RecipeId id = RecipeId.gt6Modern(StarterRecipeMaps.DISTILLERY.value().path() + "/f05_crop_l" + row.line()
            + "_" + FoodCropRuleCatalog.tag(name).path().replace('/', '_') + "_" + identity);
        var recipe = new UniversalProcessingRecipe(id, StarterRecipeMaps.DISTILLERY,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1)),
            List.of(), List.of(),
            List.of(new FluidVolume(FluidId.gt6Modern(row.fluidIn()), row.inAmount())),
            List.of(new FluidVolume(FluidId.gt6Modern(row.fluidOut()), row.outAmount())),
            row.durationTicks(), new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0,
            new RecipeFlags(false, true, true));
        var previous = recipes.putIfAbsent(id, recipe);
        if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting crop distillation " + id);
        sources.put(id, new FoodRecipeSource(row.sourceKey(),
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
            Integer.toString(row.line()), "RM.Distillery.addRecipe1", FoodRecipeSource.PINNED_COMMIT));
    }

    private static void add(Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources, RecipeItemStack input, String name,
            RecipeMapId map, EnergyTypeId energy, int line, String sourceKey,
            List<RecipeItemStack> outputs, int chance, List<FluidVolume> fluids) {
        String identity = input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
            + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        RecipeId id = RecipeId.gt6Modern(map.value().path() + "/f05_crop_l" + line + "_"
            + FoodCropRuleCatalog.tag(name).path().replace('/', '_') + "_" + identity);
        var recipe = new UniversalProcessingRecipe(id, map,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1)),
            outputs, List.of(chance), List.of(), fluids, 16, new EnergyRequirement(energy, 16), 0,
            new RecipeFlags(false, true, true));
        var previous = recipes.putIfAbsent(id, recipe);
        if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting crop extraction " + id);
        String owner = map.value().path();
        owner = owner.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + owner.substring(1);
        sources.put(id, new FoodRecipeSource(sourceKey,
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
            Integer.toString(line), "RM." + owner + ".addRecipe1", FoodRecipeSource.PINNED_COMMIT));
    }

    private static Extraction extraction(String name, String fluid, long squeezed, long juiced,
            RecipeItemStack remains, int squeezeChance, int juiceChance, int squeezeLine,
            String squeezeKey, int juiceLine, String juiceKey) {
        return new Extraction(name, fluid, squeezed, juiced, remains, squeezeChance, juiceChance,
            squeezeLine, squeezeKey, juiceLine, juiceKey);
    }
    private static Fallback fallback(String name, int remains, int shredChance, int mortarChance,
            boolean suppress, int shredLine, String shredKey, int mortarLine, String mortarKey) {
        return new Fallback(name, remains, shredChance, mortarChance, suppress,
            shredLine, shredKey, mortarLine, mortarKey);
    }
    private static Distillation distillation(String name, String fluidIn, long inAmount, String fluidOut,
            long outAmount, int durationTicks, int line, String sourceKey) {
        return new Distillation(name, fluidIn, inAmount, fluidOut, outAmount, durationTicks, line, sourceKey);
    }
    private static RecipeItemStack item(int metadata, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata),
            count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
}
