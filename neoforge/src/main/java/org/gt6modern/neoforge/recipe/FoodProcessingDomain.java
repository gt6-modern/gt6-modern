// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import org.gt6modern.core.recipe.rule.FoodFishRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodMaterialRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodPotionRuleCatalog;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import java.util.List;

/** Production registration shared by mod bootstrap and registry-backed domain tests. */
public final class FoodProcessingDomain {
    private static boolean registered;

    private FoodProcessingDomain() {}

    private static final class BaseRecipes {
        private static final List<UniversalProcessingRecipe> ALL = java.util.stream.Stream.of(
            FoodFishRuleCatalog.all().stream(), FoodMaterialRuleCatalog.all().stream(),
            FoodPotionRuleCatalog.all().stream(), FoodCanningRecipeProvider.fixed().recipes().stream())
            .flatMap(java.util.function.Function.identity()).toList();
    }

    public static synchronized void register() {
        if (registered) return;
        UniversalProcessingRecipeManager.registerDomain("f05_food", () -> BaseRecipes.ALL);
        UniversalProcessingRecipeManager.registerReloadingDomain("f05_crops", FoodProcessingDomain::prepareFromRegistry);
        registered = true;
    }

    /** Replace the crop registration snapshot after a successful server tag reload. */
    public static void refreshCropRegistrations(
            List<org.gt6modern.core.recipe.RecipeItemStack> registrations,
            net.minecraft.core.HolderLookup.Provider registries) {
        register();
        UniversalProcessingRecipeManager.instance().replaceReloadingDomains(
            java.util.Map.of("f05_crops", prepareRegistrations(registrations, registries)), registries);
    }

    /** Prepare only: the shared tags-ready transaction validates and publishes every domain together. */
    public static List<UniversalProcessingRecipe> prepareFromRegistry(net.minecraft.core.HolderLookup.Provider registries) {
        return prepareRegistrations(sourceRegistrations(registries), registries);
    }

    /** One actual source registration scan shared by processing, native edits and food overlays. */
    public static List<org.gt6modern.core.recipe.RecipeItemStack> sourceRegistrations(
            net.minecraft.core.HolderLookup.Provider registries) {
        var adapter = new ItemStackRecipeAdapter();
        var registrations = new java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack>();
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (item == net.minecraft.world.item.Items.AIR) continue;
            var itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if (org.gt6modern.neoforge.block.CatalogBaleBlock.handles(itemId.getPath())) continue;
            var sourceStack = new net.minecraft.world.item.ItemStack(item);
            adapter.toRecipeInput(sourceStack, registries)
                .filter(stack -> stack.tags().stream().anyMatch(tag ->
                    tag.namespace().equals("gt6modern") && tag.path().startsWith("legacy_oredict/")))
                .map(stack -> markIngredableEligibility(sourceStack, stack))
                .ifPresent(registrations::add);
        }
        addBaleRegistrations(registrations, adapter, registries, "bale_grass",
            List.of("baleGrass", "baleGrassDry", "baleGrassMoldy", "baleGrassRotten"));
        addBaleRegistrations(registrations, adapter, registries, "bale_crop",
            List.of("baleRye", "baleOats", "baleBarley", "baleRice"));
        // Component-backed catalog forms share one registered Item per form, so a default-stack
        // registry scan cannot represent these actual source registration events.
        addMaterialRegistration(registrations, adapter, registries, "wheat", "dust", "dustWheat");
        addMaterialRegistration(registrations, adapter, registries, "wheat", "dust_small", "dustSmallWheat");
        addMaterialRegistration(registrations, adapter, registries, "wheat", "dust_tiny", "dustTinyWheat");
        var forms = List.of("ingot", "billet", "chunk_gt", "nugget", "dust", "dust_small", "dust_tiny");
        var prefixes = List.of("ingot", "billet", "chunkGt", "nugget", "dust", "dustSmall", "dustTiny");
        for (int index = 0; index < forms.size(); index++) {
            addMaterialRegistration(registrations, adapter, registries, "meat_raw", forms.get(index),
                prefixes.get(index) + "MeatRaw");
        }
        for (int index = 0; index < forms.size(); index++) {
            addMaterialRegistration(registrations, adapter, registries, "fish_raw", forms.get(index),
                prefixes.get(index) + "FishRaw");
        }
        addMaterialRegistration(registrations, adapter, registries, "wax_bee", "dust", "dustWaxBee");
        addMaterialRegistration(registrations, adapter, registries, "wax_plant", "dust", "dustWaxPlant");
        return List.copyOf(registrations);
    }

    static boolean ingredable(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().hasCraftingRemainingItem(stack)) return false;
        var handler = net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(stack.copyWithCount(1));
        if (handler.isPresent()) {
            for (int tank = 0; tank < handler.orElseThrow().getTanks(); tank++) {
                if (handler.orElseThrow().getTankCapacity(tank) > 0) return false;
            }
        }
        return true;
    }

    static org.gt6modern.core.recipe.RecipeItemStack markIngredableEligibility(
            net.minecraft.world.item.ItemStack source,
            org.gt6modern.core.recipe.RecipeItemStack resolved) {
        if (ingredable(source)) return resolved;
        var tags = new java.util.HashSet<>(resolved.tags());
        tags.add(org.gt6modern.core.recipe.rule.FoodItemRuleCatalog.nonIngredableTag());
        return new org.gt6modern.core.recipe.RecipeItemStack(resolved.itemId(), resolved.itemCount(),
            java.util.Set.copyOf(tags), resolved.components(), resolved.componentPatch(), resolved.materialForm());
    }

    private static void addBaleRegistrations(
            java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack> registrations,
            ItemStackRecipeAdapter adapter, net.minecraft.core.HolderLookup.Provider registries,
            String path, List<String> sourceNames) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("gt6modern", path));
        if (item == net.minecraft.world.item.Items.AIR) return;
        for (int variant = 0; variant < sourceNames.size(); variant++) {
            var stack = new net.minecraft.world.item.ItemStack(item);
            stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                org.gt6modern.neoforge.block.CatalogBaleBlock.itemState(variant));
            var resolved = adapter.toRecipeInput(stack, registries).orElseThrow();
            registrations.add(new org.gt6modern.core.recipe.RecipeItemStack(
                resolved.itemId(), resolved.itemCount(),
                java.util.Set.of(org.gt6modern.core.recipe.rule.FoodCropRuleCatalog.tag(sourceNames.get(variant))),
                resolved.components(), resolved.componentPatch(), resolved.materialForm()));
        }
    }

    private static void addMaterialRegistration(
            java.util.ArrayList<org.gt6modern.core.recipe.RecipeItemStack> registrations,
            ItemStackRecipeAdapter adapter, net.minecraft.core.HolderLookup.Provider registries,
            String material, String form, String sourceName) {
        var resolved = adapter.toRecipeInput(
            MaterialFormStacks.create(MaterialId.gt6Modern(material), form, 1), registries).orElseThrow();
        var tags = new java.util.HashSet<>(resolved.tags());
        tags.add(org.gt6modern.core.recipe.rule.FoodCropRuleCatalog.tag(sourceName));
        registrations.add(new org.gt6modern.core.recipe.RecipeItemStack(
            resolved.itemId(), resolved.itemCount(), java.util.Set.copyOf(tags), resolved.components(),
            resolved.componentPatch(), resolved.materialForm()));
    }

    private static List<UniversalProcessingRecipe> prepareRegistrations(
            List<org.gt6modern.core.recipe.RecipeItemStack> registrations,
            net.minecraft.core.HolderLookup.Provider registries) {
        var expanded = new java.util.ArrayList<>(org.gt6modern.core.recipe.rule.FoodCropRuleCatalog.expand(registrations));
        expanded.addAll(org.gt6modern.core.recipe.rule.FoodItemRuleCatalog.expand(registrations));
        expanded.addAll(FoodCanningRecipeProvider.crops(registrations, registries).recipes());
        return List.copyOf(expanded);
    }
}
