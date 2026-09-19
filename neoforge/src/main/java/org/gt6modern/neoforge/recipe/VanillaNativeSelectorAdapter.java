// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.crafting.CompoundIngredient;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.AnySelectorConfiguration;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftForm;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftAlternatives;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftGroupForm;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftItem;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftTag;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.CraftTool;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.EmptySlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.FormSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.ItemSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.RemovalSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.StateItemSlot;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions.SelectorResult;
import org.gt6modern.core.recipe.rule.RuleMaterialProfile;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Exact finite bridge from the F04 core selectors to real NeoForge stack identities. */
final class VanillaNativeSelectorAdapter {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private VanillaNativeSelectorAdapter() {
    }

    static Optional<SourceCraftingIngredient> ingredient(
        VanillaNativeRecipeDefinitions.CraftingSelector selector
    ) {
        return ingredient(selector, null);
    }

    static Optional<SourceCraftingIngredient> ingredient(
        VanillaNativeRecipeDefinitions.CraftingSelector selector, MaterialId boundMaterial
    ) {
        if (selector instanceof CraftTool tool) {
            return Optional.of(new SourceCraftingIngredient(Optional.empty(), Optional.of(tool.role())));
        }
        if (selector instanceof CraftItem item) return itemIngredient(stack(item.id(), 1));
        if (selector instanceof CraftForm form) {
            if (!CONTENT.supports(form.material(), form.form())) return Optional.empty();
            return itemIngredient(MaterialFormStacks.create(form.material(), form.form(), 1));
        }
        if (selector instanceof CraftGroupForm group) {
            if (boundMaterial != null) {
                if (!CONTENT.supports(boundMaterial, group.form())) return Optional.empty();
                return itemIngredient(MaterialFormStacks.create(boundMaterial, group.form(), 1));
            }
            var ingredients = materialProfiles(group.materialGroup()).stream()
                .filter(profile -> CONTENT.supports(profile.materialId(), group.form()))
                .map(profile -> MaterialFormStacks.create(profile.materialId(), group.form(), 1))
                .filter(stack -> !stack.isEmpty())
                .map(VanillaNativeSelectorAdapter::itemIngredient)
                .flatMap(Optional::stream)
                .map(SourceCraftingIngredient::ingredient)
                .flatMap(Optional::stream)
                .toList();
            return compound(ingredients);
        }
        if (selector instanceof CraftTag tag) {
            Ingredient ingredient = Ingredient.of(
                TagKey.create(Registries.ITEM, ResourceLocation.parse(tag.tag())));
            if (ingredient.getItems().length == 0) return Optional.empty();
            return Optional.of(new SourceCraftingIngredient(Optional.of(ingredient), Optional.empty()));
        }
        if (selector instanceof AnySelectorConfiguration any) {
            return itemIngredient(stack(any.itemId(), 1));
        }
        if (selector instanceof CraftAlternatives alternatives) {
            var ingredients = alternatives.choices().stream()
                .flatMap(choice -> alternativeIngredients(choice).stream()).toList();
            return compound(ingredients);
        }
        return Optional.empty();
    }

    static Optional<ItemStack> output(RemovalSlot slot, long count) {
        return output(slot, count, null);
    }

    static Optional<ItemStack> output(RemovalSlot slot, long count, MaterialId boundMaterial) {
        if (count < 1 || count > Integer.MAX_VALUE) return Optional.empty();
        if (slot instanceof ItemSlot item) return nonempty(stack(item.itemId(), (int) count));
        if (slot instanceof FormSlot form) {
            if (!CONTENT.supports(form.material(), form.form())) return Optional.empty();
            return nonempty(MaterialFormStacks.create(form.material(), form.form(), (int) count));
        }
        if (slot instanceof VanillaNativeRecipeDefinitions.GroupFormSlot form && boundMaterial != null) {
            if (!CONTENT.supports(boundMaterial, form.form())) return Optional.empty();
            return nonempty(MaterialFormStacks.create(boundMaterial, form.form(), (int) count));
        }
        if (slot instanceof StateItemSlot state) {
            ItemStack result = stack(state.itemId(), (int) count);
            if (result.isEmpty()) return Optional.empty();
            result.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(state.blockState()));
            return Optional.of(result);
        }
        return Optional.empty();
    }

    static Optional<ItemStack> removalStack(RemovalSlot slot) {
        if (slot instanceof EmptySlot) return Optional.of(ItemStack.EMPTY);
        return output(slot, 1);
    }

    static java.util.List<MaterialId> outputMaterials(RemovalSlot slot) {
        if (!(slot instanceof VanillaNativeRecipeDefinitions.GroupFormSlot group)) return java.util.List.of();
        return materialProfiles(group.materialGroup()).stream()
            .filter(profile -> CONTENT.supports(profile.materialId(), group.form()))
            .map(profile -> profile.materialId()).toList();
    }

    @SuppressWarnings("unchecked")
    static Optional<ItemStack> selectorOutput(SelectorResult result) {
        ItemStack stack = stack(result.itemId(), 1);
        if (stack.isEmpty()) return Optional.empty();
        DataComponentType<?> raw = BuiltInRegistries.DATA_COMPONENT_TYPE.get(
            ResourceLocation.parse(result.componentKey().toString())
        );
        if (raw == null) return Optional.empty();
        stack.set((DataComponentType<Integer>) raw, result.configuration());
        return Optional.of(stack);
    }

    private static Optional<SourceCraftingIngredient> itemIngredient(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        Ingredient ingredient;
        if (stack.has(Gt6DataComponents.MATERIAL_ID.get())) {
            ingredient = DataComponentIngredient.of(false, Gt6DataComponents.MATERIAL_ID,
                stack.get(Gt6DataComponents.MATERIAL_ID.get()), stack.getItem());
        } else if (stack.has(DataComponents.BLOCK_STATE)) {
            ingredient = DataComponentIngredient.of(false, DataComponents.BLOCK_STATE,
                stack.get(DataComponents.BLOCK_STATE), stack.getItem());
        } else {
            ingredient = Ingredient.of(stack.getItem());
        }
        return Optional.of(new SourceCraftingIngredient(Optional.of(ingredient), Optional.empty()));
    }

    static Optional<Ingredient> ingredientForStack(ItemStack stack) {
        return itemIngredient(stack).flatMap(SourceCraftingIngredient::ingredient);
    }

    private static java.util.List<Ingredient> alternativeIngredients(
        VanillaNativeRecipeDefinitions.CraftingSelector selector
    ) {
        if (selector instanceof CraftItem item) {
            ItemStack stack = stack(item.id(), 1);
            return ingredientList(stack);
        }
        if (selector instanceof CraftForm form) {
            if (!CONTENT.supports(form.material(), form.form())) return java.util.List.of();
            ItemStack stack = MaterialFormStacks.create(form.material(), form.form(), 1);
            return ingredientList(stack);
        }
        if (selector instanceof CraftGroupForm group) {
            return materialProfiles(group.materialGroup()).stream()
                .filter(profile -> CONTENT.supports(profile.materialId(), group.form()))
                .map(profile -> MaterialFormStacks.create(profile.materialId(), group.form(), 1))
                .flatMap(stack -> ingredientList(stack).stream()).toList();
        }
        return java.util.List.of();
    }

    private static java.util.List<Ingredient> ingredientList(ItemStack stack) {
        return itemIngredient(stack).flatMap(SourceCraftingIngredient::ingredient)
            .map(java.util.List::of).orElseGet(java.util.List::of);
    }

    /** Resolves either a named legacy ANY group or Loader_Recipes_Other L416's two finite predicates. */
    static List<RuleMaterialProfile> materialProfiles(String selector) {
        boolean stone;
        if (selector.equals("valid,!coated,!wood,self-target,stone")) {
            stone = true;
        } else if (selector.equals("valid,!coated,!wood,self-target,!stone")) {
            stone = false;
        } else {
            return RuleMaterialProfiles.members(selector);
        }
        // Concrete catalog profiles correspond to MT material identities. Legacy aliases created
        // by setRegistration are not catalog profiles, so the INVALID_MATERIAL gate also preserves
        // L416's mTargetRegistration == tMat restriction for this finite projection.
        return RuleMaterialProfiles.all().values().stream()
            .filter(profile -> !profile.hasProperty("INVALID_MATERIAL"))
            .filter(profile -> !profile.hasProperty("COATED"))
            .filter(profile -> !profile.hasProperty("WOOD"))
            .filter(profile -> profile.hasProperty("STONE") == stone)
            .toList();
    }

    private static Optional<SourceCraftingIngredient> compound(java.util.List<Ingredient> ingredients) {
        if (ingredients.isEmpty()) return Optional.empty();
        Ingredient ingredient = ingredients.size() == 1 ? ingredients.getFirst()
            : CompoundIngredient.of(ingredients.toArray(Ingredient[]::new));
        return Optional.of(new SourceCraftingIngredient(Optional.of(ingredient), Optional.empty()));
    }

    private static ItemStack stack(org.gt6modern.core.registry.NamespacedId id, int count) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.toString()));
        if (item == net.minecraft.world.item.Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(item, count);
    }

    private static Optional<ItemStack> nonempty(ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : Optional.of(stack);
    }
}

