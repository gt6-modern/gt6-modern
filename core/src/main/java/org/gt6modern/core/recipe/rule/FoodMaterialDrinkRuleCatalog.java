// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Food L746-777 material/form drinks, chili chips and cooking-oil/vinegar families. */
public final class FoodMaterialDrinkRuleCatalog {
    private static final String FILE = "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java";
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = new LinkedHashMap<>();
    private static final List<UniversalProcessingRecipe> RECIPES = build();

    private FoodMaterialDrinkRuleCatalog() {}

    public static List<UniversalProcessingRecipe> all() { return RECIPES; }

    public static Map<RecipeId, FoodRecipeSource> sources() { return Collections.unmodifiableMap(SOURCES); }

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        addFamily(recipes, "milk", List.of(
            new Drink(747, "1e4e8f78dd0ef9cc", "potion_darkcoffee", 750, "potion_coffee", 48)));
        addFamily(recipes, "peanut", List.of(
            new Drink(750, "f2b6e09f083a23bb", "grcmilk_cream", 250, "peanutbutter", 64)));
        addFamily(recipes, "hazelnut", List.of(
            new Drink(753, "0765487ca7204912", "chocolatecream", 250, "nutella", 64)));
        addFamily(recipes, "chocolate", List.of(
            new Drink(756, "f13e3c29c96dc00c", "milk", 750, "potion_darkchocolatemilk", 48),
            new Drink(757, "d797947d6838d564", "grcmilk_milk", 750, "potion_darkchocolatemilk", 48),
            new Drink(758, "3d323e5f21b55d32", "soymilk", 750, "potion_darkchocolatemilk", 48),
            new Drink(759, "f715021a1951149d", "grcmilk_cream", 250, "chocolatecream", 64)));
        addFamily(recipes, "sugar", List.of(
            new Drink(762, "884bdf583dc6e0dc", "potion_coffee", 750, "potion_cafeaulait", 48),
            new Drink(763, "2ce7fade9f70e06c", "potion_cafeaulait", 750, "potion_laitaucafe", 48),
            new Drink(764, "d0025d8689311f9c", "potion_darkcoffee", 750, "potion_darkcafeaulait", 48),
            new Drink(765, "3d692c91f203dbbb", "potion_darkchocolatemilk", 750, "chocolatemilk", 48),
            new Drink(766, "a677c465a821a986", "binnie_juicelemon", 750, "potion_lemonade", 48),
            new Drink(767, "ccbf77ebe6b43b2f", "binnie_juicetomato", 750, "ketchup", 48),
            new Drink(768, "ce7a0a16a7a40670", "tea", 750, "sweettea", 48)));
        addFamily(recipes, "chili", List.of(
            new Drink(772, "080a7312023c28c1", "chillysauce", 750, "potion_hotsauce", 48)));

        var salt = FoodMaterialItems.resolve(MaterialId.gt6Modern("salt"), "dust", 1).orElseThrow();
        var pepper = FoodMaterialItems.resolve(MaterialId.gt6Modern("pepper_black"), "dust", 1).orElseThrow();
        var oils = family("cooking_oil");
        var vinegars = family("vinegar");
        // Source sets have no defined iteration order. Use registered catalog order, oil outer/vinegar inner.
        for (var oil : oils) {
            for (var vinegar : vinegars) {
                String suffix = oil.toString().replace(':', '_') + "_" + vinegar.toString().replace(':', '_');
                add(recipes, 775, "cc46c6abab4e7f09", "addRecipe1", suffix, List.of(salt), List.of(),
                    List.of(new FluidVolume(oil, 100), new FluidVolume(vinegar, 100)),
                    List.of(volume("potion_dressing", 250)), 16);
                // L776 is inside both loops even though its ingredients do not contain the oil.
                add(recipes, 776, "d5257f360abf18b9", "addRecipe2", suffix, List.of(salt, pepper), List.of(),
                    List.of(volume("ketchup", 250), new FluidVolume(vinegar, 125)),
                    List.of(volume("bbqsauce", 500)), 32);
            }
        }
        return List.copyOf(recipes);
    }

    private static void addFamily(List<UniversalProcessingRecipe> recipes, String material, List<Drink> drinks) {
        var forms = new ArrayList<Form>();
        if (material.equals("sugar")) forms.add(new Form("gem_chipped", 4));
        forms.addAll(List.of(new Form("dust", 1), new Form("dust_small", 4), new Form("dust_tiny", 9)));
        for (var form : forms) {
            var resolved = FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form.name(), form.count());
            if (resolved.isEmpty()) continue;
            var payment = resolved.orElseThrow();
            String suffix = material + "_" + form.name();
            if (material.equals("chili")) {
                add(recipes, 771, "843229f3d7011bab", "addRecipe2", suffix,
                    List.of(payment, item("standalone_multi_item_food_9010")),
                    List.of(item("standalone_multi_item_food_9020")), List.of(), List.of(), 16);
            }
            for (var drink : drinks) {
                add(recipes, drink.line(), drink.hash(), "addRecipe1", suffix, List.of(payment), List.of(),
                    List.of(volume(drink.input(), drink.amount())), List.of(volume(drink.output(), drink.amount())),
                    drink.ticks());
            }
        }
    }

    private static void add(List<UniversalProcessingRecipe> recipes, int line, String hash, String method,
            String suffix, List<RecipeItemStack> inputs, List<RecipeItemStack> outputs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, long ticks) {
        RecipeId id = RecipeId.gt6Modern("mixer/f05_food_l" + line + "_" + suffix);
        recipes.add(new UniversalProcessingRecipe(id, StarterRecipeMaps.MIXER,
            inputs.stream().map(input -> new RecipeIngredient(FoodMaterialItems.selector(input), input.itemCount())).toList(),
            outputs, Collections.nCopies(outputs.size(), 10000), fluidInputs, fluidOutputs, ticks,
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, new RecipeFlags(false, true, true)));
        SOURCES.put(id, new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-"
            + line + "-c23-" + method.toLowerCase(java.util.Locale.ROOT) + "-" + hash,
            FILE, Integer.toString(line), "RM.Mixer." + method, FoodRecipeSource.PINNED_COMMIT));
    }

    private static FluidVolume volume(String path, long amount) {
        FluidId id = FluidId.gt6Modern(path);
        CompleteFluidCatalog.loadDefault().get(id).orElseThrow();
        return new FluidVolume(id, amount);
    }

    private static List<FluidId> family(String path) {
        return CompleteFluidCatalog.loadDefault().entries().stream()
            .filter(entry -> entry.definition().tags().contains(FluidTag.gt6Modern("legacy/" + path)))
            .map(entry -> entry.id()).toList();
    }

    private static RecipeItemStack item(String path) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + path), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private record Form(String name, long count) {}
    private record Drink(int line, String hash, String input, long amount, String output, long ticks) {}
}
