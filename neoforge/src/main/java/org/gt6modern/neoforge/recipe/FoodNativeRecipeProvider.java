// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodRecipeSource;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** F05 source-domain native edits; publication belongs to the shared native lifecycle. */
public final class FoodNativeRecipeProvider {
    public record Expansion(List<NativeRecipeEdits.Operation> operations, Map<RecipeId, FoodRecipeSource> sources) {
        public Expansion {
            operations = List.copyOf(operations);
            sources = Collections.unmodifiableMap(new LinkedHashMap<>(sources));
        }
    }
    private static final List<String> COLORS = List.of("cropGrapeRed", "cropGrapePurple", "cropGrapeWhite", "cropGrapeGreen");
    private static boolean registered;

    private FoodNativeRecipeProvider() {}

    public static synchronized void register() {
        if (registered) return;
        // GT6_Main192/194: leave room for the separately owned Potions193 domain.
        NativeRecipeEdits.registerDomain("f05_native_crops", 192, () -> fromRegistry("Crops").operations());
        NativeRecipeEdits.registerDomain("f05_native_food", 194, () -> fromRegistry("Food").operations());
        registered = true;
    }

    private static Expansion fromRegistry(String loader) {
        var registries = java.util.Objects.requireNonNull(ServerLifecycleHooks.getCurrentServer(), "Native source server").registryAccess();
        return expandLoader(FoodProcessingDomain.sourceRegistrations(registries), registries, loader);
    }

    public static Expansion expand(List<RecipeItemStack> registrations, HolderLookup.Provider registries) {
        var crops = expandLoader(registrations, registries, "Crops");
        var food = expandLoader(registrations, registries, "Food");
        var operations = new ArrayList<>(crops.operations());
        operations.addAll(food.operations());
        var sources = new LinkedHashMap<>(crops.sources());
        sources.putAll(food.sources());
        return new Expansion(operations, sources);
    }

    private static Expansion expandLoader(List<RecipeItemStack> registrations, HolderLookup.Provider registries, String loader) {
        var snapshot = List.copyOf(registrations);
        var operations = new ArrayList<NativeRecipeEdits.Operation>();
        var sources = new LinkedHashMap<RecipeId, FoodRecipeSource>();
        var adapter = new ItemStackRecipeAdapter();
        if (loader.equals("Crops")) {
            int pomegranateOrdinal = 0;
            for (var registration : snapshot) {
                if (!named(registration, "cropPomegranate")) continue;
                var input = adapter.toMinecraftOutput(registration, registries);
                var outputItem = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(
                    "gt6modern:standalone_multi_item_food_101")).orElseThrow();
                addSmeltingReplacement(operations, sources, loader, 717, pomegranateOrdinal++,
                    input, new ItemStack(outputItem), false);
            }
            // Source OM.is tests the query result against real source registrations, not an expected fallback list.
            var raisins = snapshot.stream().filter(stack -> named(stack, "foodRaisins"))
                .map(stack -> identity(adapter.toMinecraftOutput(stack, registries))).toList();
            var names = List.of("cropGrapeRed", "cropGrapePurple", "cropGrapeWhite", "cropGrapeGreen", "cropGrape");
            var lines = List.of(747, 752, 757, 762, 767);
            var outputs = List.of(67, 71, 64, 61, 61);
            for (int branch = 0; branch < names.size(); branch++) {
                int ordinal = 0;
                for (var registration : snapshot) {
                    if (!named(registration, names.get(branch))) continue;
                    if (branch == 4 && COLORS.stream().anyMatch(color -> named(registration, color))) continue;
                    var input = adapter.toMinecraftOutput(registration, registries);
                    var exact = identity(input);
                    var outputItem = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(
                        "gt6modern:standalone_multi_item_food_" + outputs.get(branch))).orElseThrow();
                    var output = new ItemStack(outputItem);
                    var id = eventId(loader, lines.get(branch), ordinal++);
                    operations.add(editor -> {
                        if (editor.smeltingResult(input).filter(result -> raisins.stream().anyMatch(tagged -> tagged.test(result))).isPresent()) return;
                        // FurnaceRecipes.map.put replaces this input without rem_smelting's Pyrotheum side effect.
                        editor.removeCooking(RecipeType.SMELTING, exact);
                        editor.put(new RecipeHolder<>(ResourceLocation.parse(id.toString()), new SmeltingRecipe(
                            "f05_food", CookingBookCategory.FOOD, exact, output.copy(), 0, 200)));
                    });
                    source(sources, id, loader, lines.get(branch), "RM.add_smelting");
                }
            }
        } else {
            var names = List.of("dustWheat", "dustSmallWheat", "dustTinyWheat");
            var lines = List.of(93, 94, 95);
            for (int branch = 0; branch < names.size(); branch++) {
                int ordinal = 0;
                for (var registration : snapshot) {
                    if (!named(registration, names.get(branch))) continue;
                    var input = adapter.toMinecraftOutput(registration, registries);
                    var exact = identity(input);
                    var id = eventId(loader, lines.get(branch), ordinal++);
                    operations.add(editor -> editor.removeSmelting(input, exact));
                    source(sources, id, loader, lines.get(branch), "RM.rem_smelting");
                }
            }
            var forms = List.of("ingot", "billet", "chunk_gt", "nugget", "dust", "dust_small", "dust_tiny");
            var prefixes = List.of("ingot", "billet", "chunkGt", "nugget", "dust", "dustSmall", "dustTiny");
            for (var family : List.of("meat", "fish")) {
                for (int branch = 0; branch < forms.size(); branch++) {
                    int ordinal = 0;
                    String sourceName = prefixes.get(branch) + (family.equals("meat") ? "MeatRaw" : "FishRaw");
                    int line = (family.equals("meat") ? 97 : 105) + branch;
                    for (var registration : snapshot) {
                        if (!named(registration, sourceName)) continue;
                        var input = adapter.toMinecraftOutput(registration, registries);
                        var output = MaterialFormStacks.create(
                            MaterialId.gt6Modern(family + "_cooked"), forms.get(branch), 1);
                        addSmeltingReplacement(operations, sources, loader, line, ordinal++, input, output, false);
                    }
                }
            }
            int validWaxOrdinal = 0;
            int fallbackWaxOrdinal = 0;
            for (var registration : snapshot) {
                if (!named(registration, "dustWaxBee") && !named(registration, "dustWaxPlant")) continue;
                var input = adapter.toMinecraftOutput(registration, registries);
                String materialComponent = input.get(Gt6DataComponents.MATERIAL_ID.get());
                int line = materialComponent != null ? 117 : 119;
                int ordinal = materialComponent != null ? validWaxOrdinal++ : fallbackWaxOrdinal++;
                var output = MaterialFormStacks.create(materialComponent == null
                    ? MaterialId.gt6Modern("wax_bee") : MaterialId.parse(materialComponent), "ingot", 1);
                addSmeltingReplacement(operations, sources, loader, line, ordinal, input, output, true);
            }
            int doughOrdinal = 0;
            for (var registration : snapshot) {
                if (!named(registration, "foodDough")) continue;
                var input = adapter.toMinecraftOutput(registration, registries);
                var exact = identity(input);
                var id = eventId(loader, 138, doughOrdinal++);
                operations.add(editor -> editor.removeSmelting(input, exact));
                source(sources, id, loader, 138, "RM.rem_smelting");
            }
            int eggOrdinal = 0;
            for (var registration : snapshot) {
                if (!named(registration, "itemEgg") || named(registration, "listAllmeatsubstitute")) continue;
                var input = adapter.toMinecraftOutput(registration, registries);
                var outputItem = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(
                    "gt6modern:standalone_multi_item_food_1070")).orElseThrow();
                var output = new ItemStack(outputItem, named(registration, "itemEggBig") ? 4 : 1);
                addSmeltingReplacement(operations, sources, loader, 317, eggOrdinal++, input, output, true);
            }
            var hardPartNames = List.of("itemTusk", "itemIvory", "itemHoof", "itemHorn", "itemAntler");
            var hardPartLines = List.of(326, 326, 332, 338, 344);
            var hardPartOrdinals = new java.util.HashMap<Integer, Integer>();
            for (int branch = 0; branch < hardPartNames.size(); branch++) {
                for (var registration : snapshot) {
                    if (!named(registration, hardPartNames.get(branch))
                            || named(registration, "listAllmeatsubstitute")) continue;
                    var input = adapter.toMinecraftOutput(registration, registries);
                    var outputItem = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(
                        "gt6modern:standalone_multi_item_food_12098")).orElseThrow();
                    int line = hardPartLines.get(branch);
                    int ordinal = hardPartOrdinals.getOrDefault(line, 0);
                    hardPartOrdinals.put(line, ordinal + 1);
                    addSmeltingReplacement(operations, sources, loader, line, ordinal,
                        input, new ItemStack(outputItem), false);
                }
            }
            for (int index = 0; index < 2; index++) {
                var grid = new ArrayList<ItemStack>(Collections.nCopies(9, ItemStack.EMPTY));
                grid.set(0, new ItemStack(index == 0 ? Items.WATER_BUCKET : Items.MILK_BUCKET));
                var completeGrid = CraftingInput.of(3, 3, grid);
                operations.add(editor -> editor.removeCrafting(completeGrid));
                source(sources, eventId(loader, 651 + index, 0), loader, 651 + index, "CR.remove");
            }
        }
        return new Expansion(operations, sources);
    }

    private static void addSmeltingReplacement(
            List<NativeRecipeEdits.Operation> operations, Map<RecipeId, FoodRecipeSource> sources,
            String loader, int line, int ordinal, ItemStack input, ItemStack output, boolean removeOthers) {
        var exact = identity(input);
        var id = eventId(loader, line, ordinal);
        operations.add(editor -> {
            if (removeOthers) editor.removeSmelting(input, exact);
            else editor.removeCooking(RecipeType.SMELTING, exact);
            editor.put(new RecipeHolder<>(ResourceLocation.parse(id.toString()), new SmeltingRecipe(
                "f05_food", CookingBookCategory.FOOD, exact, output.copy(), 0, 200)));
        });
        source(sources, id, loader, line, "RM.add_smelting");
    }

    private static boolean named(RecipeItemStack stack, String name) {
        return stack.tags().contains(FoodCropRuleCatalog.tag(name));
    }

    private static Ingredient identity(ItemStack prototype) {
        var components = DataComponentMap.builder();
        var material = prototype.get(Gt6DataComponents.MATERIAL_ID.get());
        if (material != null) components.set(Gt6DataComponents.MATERIAL_ID.get(), material);
        var state = prototype.get(DataComponents.BLOCK_STATE);
        if (state != null) components.set(DataComponents.BLOCK_STATE, state);
        // These eleven source inputs use item/material identity, not player-added display names or food data.
        var required = components.build();
        return required.isEmpty() ? Ingredient.of(prototype.getItem())
            : DataComponentIngredient.of(false, required, prototype.getItem());
    }

    private static RecipeId eventId(String loader, int line, int ordinal) {
        return RecipeId.gt6Modern("native/f05_" + loader.toLowerCase(java.util.Locale.ROOT) + "_l" + line + "_event_" + ordinal);
    }

    private static void source(Map<RecipeId, FoodRecipeSource> sources, RecipeId id, String loader, int line, String symbol) {
        String path = "src/main/java/gregtech/loaders/c/Loader_Recipes_" + loader + ".java";
        sources.put(id, new FoodRecipeSource("source/" + path + "#L" + line + "#" + symbol + "@" + FoodRecipeSource.PINNED_COMMIT,
            "legacy-reference/" + path, Integer.toString(line), symbol, FoodRecipeSource.PINNED_COMMIT));
    }
}
