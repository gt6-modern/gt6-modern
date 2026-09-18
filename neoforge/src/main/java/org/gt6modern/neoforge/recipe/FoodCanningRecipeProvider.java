// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.recipe.rule.*;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.data.FoodCannedNameTranslations;

/** Source food_can registrations, with native FOOD nutrition and crafting-container returns. */
public final class FoodCanningRecipeProvider {
    public record Expansion(List<UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources) {}
    private static final Map<String, Integer> CAN_BASES = Map.of(
        "IL.CANS_UNDEFINED", 1, "IL.CANS_ROTTEN", 11, "IL.CANS_VEGGIE", 21,
        "IL.CANS_FRUIT", 31, "IL.CANS_MEAT", 51, "IL.CANS_FISH", 61, "IL.CANS_CHUM", 71);
    private record Listener(String loader, int line, List<String> names, String name, String family,
            int fixedNutrition, boolean meat, boolean rottenFamily, boolean rawFishGuard) {}
    private static final List<Listener> LISTENERS = List.of(
        listener("Crops", 454, "cropCorn", "Canned Corn", "IL.CANS_VEGGIE", 0, false, false, false),
        listener("Crops", 461, "cropDevilishMaize", "Canned Devilish Maize", "IL.CANS_VEGGIE", 0, false, false, false),
        listener("Food", 244, "foodChum", "SPAM", "IL.CANS_CHUM", 4, true, false, false),
        listener("Food", 404, "listAllfishraw", "Canned Fish", "IL.CANS_FISH", 0, true, true, true),
        listener("Food", 417, "listAllfishcooked", "Canned Fish", "IL.CANS_FISH", 0, true, true, false),
        meat(423, "listAllribraw", "Ribs"),
        meat(428, "listAllribcooked", "Ribs"),
        meat(434, "listAllbeefraw|listAllbeefcooked", "Beef"),
        meat(439, "listAllchickenraw|listAllchickencooked", "Chicken"),
        meat(444, "listAllmuttonraw|listAllmuttoncooked", "Mutton"),
        meat(449, "listAllporkraw|listAllporkcooked", "Pork"),
        meat(454, "listAllrabbitraw|listAllrabbitcooked", "Rabbit"),
        meat(459, "listAllturkeyraw|listAllturkeycooked", "Turkey"),
        meat(464, "listAllcrabyraw|listAllcrabcooked", "Crab"),
        meat(469, "listAllratraw|listAllratcooked", "Rat"),
        meat(474, "listAllturtleraw|listAllturtlecooked", "Turtle"),
        meat(479, "listAllostrichraw|listAllostrichcooked", "Ostrich"),
        meat(484, "listAllvenisonraw|listAllvenisoncooked", "Venison"),
        meat(489, "listAlltitanraw|listAlltitancooked", "Titan Meat"),
        meat(494, "listAllhamraw|listAllhamcooked", "Ham"),
        meat(499, "listAllhorseraw|listAllhorsecooked", "Horse"),
        meat(504, "listAlldograw|listAlldogcooked", "Dog"),
        meat(509, "foodBaconraw|foodBaconcooked", "Bacon"),
        meat(514, "listAllhydraraw|listAllhydracooked", "Hydra"));

    private FoodCanningRecipeProvider() {}

    public static Expansion fixed() {
        var recipes = new java.util.LinkedHashMap<RecipeId, UniversalProcessingRecipe>();
        var sources = new java.util.LinkedHashMap<RecipeId, FoodRecipeSource>();
        add("Food", 41, "RM.food_can", "literal", item("minecraft:rotten_flesh", 1), 4,
            "Canned Meat", "IL.CANS_ROTTEN", recipes, sources);
        add("Food", 42, "RM.food_can", "literal", item("minecraft:spider_eye", 1), 2,
            "Canned Meat", "IL.CANS_ROTTEN", recipes, sources);
        String[] materials = {"fish_cooked", "meat_cooked", "tofu", "soylent_green"};
        String[] names = {"Canned Fish", "Canned Meat", "Canned Tofu", "Canned Emerald Green"};
        String[] families = {"IL.CANS_FISH", "IL.CANS_MEAT", "IL.CANS_VEGGIE", "IL.CANS_VEGGIE"};
        String[] forms = {"dust_tiny", "dust_small", "dust", "nugget", "chunk_gt", "billet", "ingot"};
        int[] counts = {9, 4, 1, 9, 4, 2, 1};
        for (int material = 0; material < materials.length; material++) {
            for (int form = 0; form < forms.length; form++) {
                var input = FoodMaterialItems.resolve(MaterialId.gt6Modern(materials[material]), forms[form], counts[form]);
                // The source helper rejects an unavailable source form, rather than inventing an item.
                if (input.isEmpty()) continue;
                add("Food", 45 + material * 2, "RM.food_can", forms[form], input.orElseThrow(), 2,
                    names[material], families[material], recipes, sources);
            }
        }
        return new Expansion(List.copyOf(recipes.values()), Map.copyOf(sources));
    }

    public static Expansion crops(List<RecipeItemStack> registrations, HolderLookup.Provider registries) {
        var recipes = new java.util.LinkedHashMap<RecipeId, UniversalProcessingRecipe>();
        var sources = new java.util.LinkedHashMap<RecipeId, FoodRecipeSource>();
        var registry = new OreDictionaryRuleRegistry();
        var names = new java.util.LinkedHashSet<String>();
        FoodCropRuleCatalog.definitions().forEach(definition -> names.addAll(definition.legacyNames()));
        LISTENERS.forEach(listener -> names.addAll(listener.names()));
        int ordinal = 0;
        for (var stack : registrations) for (String name : names) {
            if (stack.tags().contains(FoodCropRuleCatalog.tag(name))) registry.register(
                String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name, name, stack);
        }
        var adapter = new ItemStackRecipeAdapter();
        for (var definition : FoodCropRuleCatalog.definitions()) {
            if (definition.cannedName() == null || definition.cannedName().isEmpty()) continue;
            registry.listen("f05_canning_crop_l" + definition.sourceLine(), definition.legacyNames(), event -> {
                var input = event.stack();
                if (definition.excludedTags().stream().anyMatch(input.tags()::contains)) return;
                var food = adapter.toMinecraftOutput(input, registries).get(DataComponents.FOOD);
                int nutrition = Math.max(1, food == null ? 0 : food.nutrition());
                add("Crops", definition.sourceLine(), definition.helper(),
                    FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_'), input, nutrition,
                    definition.cannedName(), definition.canFamily(), recipes, sources);
            });
        }
        for (var listener : LISTENERS) {
            registry.listen("f05_canning_" + listener.loader() + "_l" + listener.line(), listener.names(), event -> {
                var input = event.stack();
                if (listener.meat() && input.tags().contains(FoodCropRuleCatalog.tag("listAllmeatsubstitute"))) return;
                if (listener.rawFishGuard() && (containsMaterial(input, "tofu") || containsMaterial(input, "soylent_green"))) return;
                var food = adapter.toMinecraftOutput(input, registries).get(DataComponents.FOOD);
                int nutrition = listener.fixedNutrition() > 0 ? listener.fixedNutrition()
                    : Math.max(1, food == null ? 0 : food.nutrition());
                String family = listener.rottenFamily() && rotten(input) ? "IL.CANS_ROTTEN" : listener.family();
                add(listener.loader(), listener.line(), "RM.food_can",
                    FoodCropRuleCatalog.tag(event.name()).path().replace('/', '_'), input, nutrition,
                    listener.name(), family, recipes, sources);
            });
        }
        return new Expansion(List.copyOf(recipes.values()), Map.copyOf(sources));
    }

    private static Listener listener(String loader, int line, String names, String name, String family,
            int fixedNutrition, boolean meat, boolean rottenFamily, boolean rawFishGuard) {
        return new Listener(loader, line, List.of(names.split("\\|")), name, family,
            fixedNutrition, meat, rottenFamily, rawFishGuard);
    }

    private static Listener meat(int line, String names, String meat) {
        return listener("Food", line, names, "Canned " + meat, "IL.CANS_MEAT", 0, true, true, false);
    }

    private static boolean rotten(RecipeItemStack input) {
        // ST883: source MetaFood/MetaCans FoodStat takes precedence over item-material data.
        var definition = org.gt6modern.core.food.FoodItemDefinitions.find(input.itemId());
        if (definition.isPresent()) return definition.orElseThrow().rotten();
        if (input.itemId().namespace().equals("gt6modern") &&
                (input.itemId().path().startsWith("standalone_multi_item_food_")
                || input.itemId().path().startsWith("standalone_multi_item_cans_"))) return false;
        return input.itemId().equals(NamespacedId.parse("minecraft:rotten_flesh"))
            || containsMaterial(input, "meat_rotten") || containsMaterial(input, "fish_rotten");
    }

    private static boolean containsMaterial(RecipeItemStack input, String path) {
        var material = MaterialId.gt6Modern(path);
        if (input.materialForm().map(form -> form.materialId().equals(material)).orElse(false)) return true;
        String identity = input.components().get(NamespacedId.parse("gt6modern:material_id"));
        if (identity != null && com.google.gson.JsonParser.parseString(identity).getAsString().equals(material.toString())) return true;
        // Source-projected real fish item composition is not a fabricated material-form identity.
        return FoodFishComposition.vanilla().getOrDefault(input.itemId(), List.of()).stream()
            .anyMatch(component -> component.material().equals(material));
    }

    private static void add(String loader, int line, String helper, String callback, RecipeItemStack input,
            int nutrition, String name, String family, Map<RecipeId, UniversalProcessingRecipe> recipes,
            Map<RecipeId, FoodRecipeSource> sources) {
        if (input.itemId().namespace().equals("gt6modern")
                && input.itemId().path().startsWith("standalone_multi_item_cans_")) return;
        var portion = FoodCanningRule.evaluate(nutrition);
        if (portion.isEmpty()) return;
        int base = java.util.Objects.requireNonNull(CAN_BASES.get(family), "Unknown source can family " + family);
        var serving = portion.orElseThrow();
        var customName = NamespacedId.parse("minecraft:custom_name");
        // CUSTOM_NAME's native codec is a JSON string containing the text-component JSON.
        String text = "{\"translate\":\"" + FoodCannedNameTranslations.key(name) + "\"}";
        var patch = new RecipeComponentPatch(Map.of(customName, new com.google.gson.JsonPrimitive(text).toString()), Set.of());
        var output = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_cans_"
            + (base + serving.familyIndex())), serving.canCount(), Set.of(), patch.added(), patch, Optional.empty());
        String identity = input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
            + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        var id = RecipeId.gt6Modern("canner/f05_" + loader.toLowerCase(java.util.Locale.ROOT) + "_l" + line
            + "_" + callback + "_" + identity);
        var recipe = new UniversalProcessingRecipe(id, StarterRecipeMaps.CANNER,
            List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), input.itemCount(), true),
                new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(
                    "gt6modern:standalone_multi_item_random_tools_998"), Map.of()), serving.canCount())),
            List.of(output), List.of(10000), List.of(), List.of(), 16,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, new RecipeFlags(false, true, true));
        var previous = recipes.putIfAbsent(id, recipe);
        if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting canning recipe " + id);
        String path = "src/main/java/gregtech/loaders/c/Loader_Recipes_" + loader + ".java";
        sources.put(id, new FoodRecipeSource("source/" + path + "#L" + line + "#" + helper + "@"
            + FoodRecipeSource.PINNED_COMMIT, "legacy-reference/" + path, Integer.toString(line), helper,
            FoodRecipeSource.PINNED_COMMIT));
    }

    private static RecipeItemStack item(String id, int count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
