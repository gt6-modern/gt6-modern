// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.form.MaterialFormId;
import org.gt6modern.core.form.MaterialFormRegistry;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.material.MaterialRegistry;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.neoforge.item.MaterialFormItem;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.registration.Gt6Items;
import org.gt6modern.neoforge.registration.RegistryNames;
import org.gt6modern.neoforge.tag.MaterialFormTagResolver;

/** Translates live Minecraft item/tag state to and from pure-core recipe stacks. */
public final class ItemStackRecipeAdapter {
    private static final CompleteContentCatalog CONTENT = CompleteContentCatalog.loadDefault();
    private static final MaterialRegistry STARTER_MATERIALS = StarterMaterials.createRegistry();
    private static final MaterialFormRegistry STARTER_FORMS = StarterMaterialForms.createRegistry();

    public Optional<org.gt6modern.core.recipe.RecipeItemStack> toRecipeInput(
            ItemStack stack, net.minecraft.core.HolderLookup.Provider registries) {
        Objects.requireNonNull(registries, "registries");
        return toRecipeInput(stack, registries.createSerializationContext(
            com.mojang.serialization.JsonOps.INSTANCE));
    }

    Optional<org.gt6modern.core.recipe.RecipeItemStack> toRecipeInput(
            ItemStack stack, com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(ops, "ops");
        if (stack.isEmpty()) return Optional.empty();
        var itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        var tags = new java.util.TreeSet<org.gt6modern.core.registry.NamespacedId>();
        stack.getTags().forEach(tag -> tags.add(org.gt6modern.core.registry.NamespacedId.parse(
            tag.location().toString())));
        var effective = new java.util.TreeMap<org.gt6modern.core.registry.NamespacedId, String>();
        for (var component : stack.getComponents()) {
            var type = component.type();
            if (type.codec() != null) {
                var id = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
                effective.put(org.gt6modern.core.registry.NamespacedId.parse(id.toString()),
                    encodeComponent(component, ops));
            }
        }
        var added = new java.util.TreeMap<org.gt6modern.core.registry.NamespacedId, String>();
        var removed = new java.util.TreeSet<org.gt6modern.core.registry.NamespacedId>();
        var encoded = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow().getAsJsonObject();
        if (encoded.has("components")) {
            encoded.getAsJsonObject("components").entrySet().forEach(entry -> {
                if (entry.getKey().startsWith("!")) {
                    removed.add(org.gt6modern.core.registry.NamespacedId.parse(entry.getKey().substring(1)));
                } else {
                    added.put(org.gt6modern.core.registry.NamespacedId.parse(entry.getKey()),
                        canonicalComponent(entry.getValue()).toString());
                }
            });
        }
        return Optional.of(new org.gt6modern.core.recipe.RecipeItemStack(
            org.gt6modern.core.registry.NamespacedId.parse(itemId.toString()), stack.getCount(),
            tags, effective, new org.gt6modern.core.recipe.RecipeComponentPatch(added, removed),
            inputResolver.apply(stack)));
    }

    public ItemStack toMinecraftOutput(org.gt6modern.core.recipe.RecipeItemStack output,
            net.minecraft.core.HolderLookup.Provider registries) {
        Objects.requireNonNull(registries, "registries");
        return toMinecraftOutput(output, registries.createSerializationContext(
            com.mojang.serialization.JsonOps.INSTANCE));
    }

    ItemStack toMinecraftOutput(org.gt6modern.core.recipe.RecipeItemStack output,
            com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops) {
        var json = new com.google.gson.JsonObject();
        json.addProperty("id", output.itemId().toString());
        json.addProperty("count", output.itemCount());
        var components = new com.google.gson.JsonObject();
        new java.util.TreeMap<>(output.componentPatch().added()).forEach((id, value) ->
            components.add(id.toString(), com.google.gson.JsonParser.parseString(value)));
        new java.util.TreeSet<>(output.componentPatch().removed()).forEach(id ->
            components.add("!" + id, new com.google.gson.JsonObject()));
        if (!components.isEmpty()) json.add("components", components);
        ItemStack result = ItemStack.CODEC.parse(ops, json).getOrThrow();
        if (result.getCount() > result.getMaxStackSize()) {
            throw new IllegalArgumentException("Recipe output exceeds actual item stack limit");
        }
        return result;
    }

    private static <T> String encodeComponent(net.minecraft.core.component.TypedDataComponent<T> value,
            com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops) {
        return canonicalComponent(value.type().codec().encodeStart(
            ops, value.value()).getOrThrow()).toString();
    }

    static com.google.gson.JsonElement canonicalComponent(com.google.gson.JsonElement json) {
        if (json.isJsonObject()) {
            var result = new com.google.gson.JsonObject();
            new java.util.TreeMap<>(json.getAsJsonObject().asMap()).forEach((key, value) ->
                result.add(key, canonicalComponent(value)));
            return result;
        }
        if (json.isJsonArray()) {
            var result = new com.google.gson.JsonArray();
            json.getAsJsonArray().forEach(value -> result.add(canonicalComponent(value)));
            return result;
        }
        return json.deepCopy();
    }

    private final Function<ItemStack, Optional<MaterialFormVariant>> inputResolver;
    private final Function<MaterialFormVariant, Optional<? extends Item>> outputResolver;

    public ItemStackRecipeAdapter() {
        this(ItemStackRecipeAdapter::resolveMaterialIdentity, ItemStackRecipeAdapter::findStarterItem);
    }

    private static Optional<MaterialFormVariant> resolveMaterialIdentity(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        if (stack.getItem() instanceof MaterialFormItem genericForm) {
            return resolveGenericMaterialIdentity(stack, genericForm);
        }
        var tagged = MaterialFormTagResolver.resolve(stack);
        if (tagged.isPresent()) return tagged;
        var itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        var vanilla = org.gt6modern.core.content.CatalogMaterialBindings.vanillaForms().stream()
            .filter(provider -> provider.itemId().toString().equals(itemId.toString()))
            .findFirst();
        if (vanilla.isPresent()) {
            var provider = vanilla.orElseThrow();
            MaterialId registryMaterial =
                org.gt6modern.core.content.CatalogMaterialBindings.registryId(provider.materialId());
            String registryForm =
                org.gt6modern.core.content.CatalogFormVocabulary.registryPath(provider.formPath());
            var variant = STARTER_MATERIALS.get(registryMaterial).flatMap(material ->
                STARTER_FORMS.get(MaterialFormId.gt6Modern(registryForm))
                    .filter(form -> form.supports(material))
                    .map(form -> new MaterialFormVariant(material, form))
            );
            if (variant.isPresent()) return variant;
        }
        return org.gt6modern.neoforge.tag.StarterMaterialFormTags.entries().stream()
            .map(org.gt6modern.neoforge.tag.MaterialFormItemTag::registration)
            .filter(registration -> registration.itemId().equals(itemId))
            .map(org.gt6modern.neoforge.registration.MaterialFormRegistration::variant).findFirst();
    }

    private static Optional<MaterialFormVariant> resolveGenericMaterialIdentity(
            ItemStack stack, MaterialFormItem genericForm) {
        String encodedMaterial = stack.get(Gt6DataComponents.MATERIAL_ID.get());
        if (encodedMaterial == null) return Optional.empty();
        final MaterialId materialId;
        try {
            materialId = MaterialId.parse(encodedMaterial);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
        String formPath = genericForm.form().path();
        MaterialId catalogMaterial =
            org.gt6modern.core.content.CatalogMaterialBindings.catalogId(materialId);
        if (!CONTENT.supports(catalogMaterial, formPath)) return Optional.empty();
        MaterialId registryMaterial = org.gt6modern.core.content.CatalogMaterialBindings.registryId(catalogMaterial);
        String registryForm = org.gt6modern.core.content.CatalogFormVocabulary.registryPath(formPath);
        return STARTER_MATERIALS.get(registryMaterial).flatMap(material ->
            STARTER_FORMS.get(MaterialFormId.gt6Modern(registryForm))
                .filter(form -> form.supports(material))
                .map(form -> new MaterialFormVariant(material, form))
        );
    }

    ItemStackRecipeAdapter(
        Function<ItemStack, Optional<MaterialFormVariant>> inputResolver,
        Function<MaterialFormVariant, Optional<? extends Item>> outputResolver
    ) {
        this.inputResolver = Objects.requireNonNull(inputResolver, "inputResolver");
        this.outputResolver = Objects.requireNonNull(outputResolver, "outputResolver");
    }

    public Optional<MaterialFormStack> toCoreInput(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        int count = stack.getCount();
        // A non-empty ItemStack always has count > 0, so no extra count check here.
        return inputResolver.apply(stack).map(variant -> new MaterialFormStack(variant, count));
    }

    public ItemStack toMinecraftOutput(MaterialFormStack output) {
        Objects.requireNonNull(output, "output");
        Item item = outputResolver.apply(output.variant()).orElseThrow(
            () -> new IllegalArgumentException(
                "No starter Minecraft Item for recipe output "
                    + output.variant().materialId() + '/' + output.variant().formId()
            )
        );
        long count = output.itemCount();
        if (count > Integer.MAX_VALUE || count > item.getDefaultMaxStackSize()) {
            throw new IllegalArgumentException(
                "Recipe output count " + count + " exceeds Item stack limit "
                    + item.getDefaultMaxStackSize()
            );
        }
        return new ItemStack(item, Math.toIntExact(count));
    }

    private static Optional<? extends Item> findStarterItem(MaterialFormVariant variant) {
        ResourceLocation itemId = RegistryNames.materialFormItem(variant);
        Supplier<? extends Item> supplier = Gt6Items.materialFormItems().get(itemId);
        return supplier == null ? Optional.empty() : Optional.of(supplier.get());
    }
}
