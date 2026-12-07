// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.OreDictionaryFurnaceRules;
import org.gt6modern.core.recipe.rule.OreDictionaryRuleRegistry;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Native furnace projection of Loader_Recipes_OreDict.java lines 44–72. */
public final class OreDictionaryFurnaceNativeDomain {
    private static final String DOMAIN_ID = "f08_ore_dictionary_furnace";
    private static boolean registered;

    private OreDictionaryFurnaceNativeDomain() {}

    public static synchronized void register() {
        if (registered) return;
        NativeRecipeEdits.registerDomain(DOMAIN_ID, 80,
            OreDictionaryFurnaceNativeDomain::operations);
        registered = true;
    }

    static List<NativeRecipeEdits.Operation> operations() {
        var result = new ArrayList<NativeRecipeEdits.Operation>();
        for (OreDictionaryFurnaceRules.Emission emission : emissions()) {
            ItemStack input = toMinecraft(emission.input());
            Ingredient identity = exactIngredient(input);
            var holder = recipeFor(emission);
            result.add(editor -> {
                if (emission.removeExisting()) editor.removeSmelting(input, identity);
                editor.put(holder);
            });
        }
        return List.copyOf(result);
    }

    /** The exact recipe this domain publishes for one emission; package-private so tests can
     * execute the published ingredient and result instead of only counting emissions. */
    static RecipeHolder<SmeltingRecipe> recipeFor(OreDictionaryFurnaceRules.Emission emission) {
        ItemStack input = toMinecraft(emission.input());
        ItemStack output = toMinecraft(emission.output());
        var recipe = new SmeltingRecipe("gt6modern_oredict", CookingBookCategory.MISC,
            exactIngredient(input), output, emission.experience(), 200);
        var id = ResourceLocation.fromNamespaceAndPath("gt6modern",
            "oredict/furnace/" + emission.sourceLine() + "/" + eventPath(emission.eventId()));
        return new RecipeHolder<>(id, recipe);
    }

    static List<OreDictionaryFurnaceRules.Emission> emissions() {
        var registry = new OreDictionaryRuleRegistry();
        var result = new ArrayList<OreDictionaryFurnaceRules.Emission>();
        OreDictionaryFurnaceRules.install(registry, CatalogRecipeFormResolver::resolve,
            OreDictionaryFurnaceNativeDomain::resolveItem, result::add);
        registerForms(registry, "dustGlass", "glass", "dust");
        registerForms(registry, "dustSand", "sand", "dust");
        registerForms(registry, "dustRedSand", "red_sand", "dust");
        registerForms(registry, "dustEndSandWhite", "white_end_sand", "dust");
        registerForms(registry, "dustEndSandBlack", "black_end_sand", "dust");
        registerForms(registry, "blockDustGlass", "glass", "block_dust");
        registerForms(registry, "blockDustSand", "sand", "block_dust");
        registerForms(registry, "blockDustRedSand", "red_sand", "block_dust");
        registerForms(registry, "blockDustEndSandWhite", "white_end_sand", "block_dust");
        registerForms(registry, "blockDustEndSandBlack", "black_end_sand", "block_dust");
        registerForms(registry, "dustStone", "stone", "dust");
        registerForms(registry, "blockDustStone", "stone", "block_dust");
        registerForms(registry, "blockDustConcrete", "concrete", "block_dust");
        registerForms(registry, "dustDiv72ArcaneCompound", "arcane_compound", "dust_div72");
        registerForms(registry, "dustTinyArcaneCompound", "arcane_compound", "dust_tiny");
        registerForms(registry, "dustSmallArcaneCompound", "arcane_compound", "dust_small");
        registerForms(registry, "dustArcaneCompound", "arcane_compound", "dust");
        registerForms(registry, "blockDustArcaneCompound", "arcane_compound", "block_dust");
        return List.copyOf(result);
    }

    private static void registerForms(OreDictionaryRuleRegistry registry,
            String oreName, String materialPath, String form) {
        CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(materialPath), form, 1)
            .ifPresent(stack -> registry.register("catalog:" + materialPath + '/' + form,
                oreName, stack));
    }

    private static Optional<RecipeItemStack> resolveItem(String key) {
        Item item = switch (key) {
            case "minecraft:glass_pane" -> Items.GLASS_PANE;
            case "minecraft:glass" -> Items.GLASS;
            case "minecraft:stone" -> Items.STONE;
            default -> null;
        };
        return item == null ? Optional.empty() : Optional.of(new RecipeItemStack(
            NamespacedId.parse(BuiltInRegistries.ITEM.getKey(item).toString()), 1,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()));
    }

    private static ItemStack toMinecraft(RecipeItemStack stack) {
        String path = stack.itemId().path();
        String encodedMaterial = stack.components().get(
            NamespacedId.parse("gt6modern:material_id"));
        if (stack.itemId().namespace().equals("gt6modern")
                && org.gt6modern.core.content.MaterialFormKeys.isFormPath(path) && encodedMaterial != null) {
            String material = JsonParser.parseString(encodedMaterial).getAsString();
            return MaterialFormStacks.create(MaterialId.parse(material),
                org.gt6modern.core.content.MaterialFormKeys.formPathOf(path), Math.toIntExact(stack.itemCount()));
        }
        ResourceLocation id = ResourceLocation.parse(stack.itemId().toString());
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            throw new IllegalStateException("Missing native furnace item " + id);
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(id), Math.toIntExact(stack.itemCount()));
    }

    private static Ingredient exactIngredient(ItemStack stack) {
        String material = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        return material == null ? Ingredient.of(stack.getItem())
            : DataComponentIngredient.of(false, Gt6DataComponents.MATERIAL_ID,
                material, stack.getItem());
    }

    private static String eventPath(String eventId) {
        return java.util.HexFormat.of().formatHex(
            eventId.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
