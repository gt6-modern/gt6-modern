// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.content.MaterialFormKeys;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.registry.NamespacedId;

public sealed interface RecipeItemSelector {
    record EmptySlot() implements RecipeItemSelector {}
    record CatalogMaterial(org.gt6modern.core.material.MaterialId materialId, String formPath)
            implements RecipeItemSelector {
        public CatalogMaterial {
            java.util.Objects.requireNonNull(materialId, "materialId");
            java.util.Objects.requireNonNull(formPath, "formPath");
            org.gt6modern.core.material.MaterialId catalogMaterial =
                org.gt6modern.core.content.CatalogMaterialBindings.catalogId(materialId);
            String catalogForm =
                org.gt6modern.core.content.CatalogFormVocabulary.catalogPath(formPath);
            if (!org.gt6modern.core.content.CompleteContentCatalog.loadDefault()
                    .supports(catalogMaterial, catalogForm)) {
                throw new IllegalArgumentException("Unavailable material form: " + materialId + "/" + formPath);
            }
            materialId = catalogMaterial;
            formPath = catalogForm;
        }
    }
    record Material(MaterialFormVariant variant) implements RecipeItemSelector {
        public Material { java.util.Objects.requireNonNull(variant, "variant"); }
    }
    record Item(NamespacedId itemId, Map<NamespacedId, String> components, Optional<String> legacyNbt)
        implements RecipeItemSelector {
        public Item(NamespacedId itemId, Map<NamespacedId, String> components) {
            this(itemId, components, Optional.empty());
        }
        public Item {
            java.util.Objects.requireNonNull(itemId, "itemId");
            components = Map.copyOf(components);
            java.util.Objects.requireNonNull(legacyNbt, "legacyNbt");
        }
    }
    record Tag(NamespacedId tagId, Map<NamespacedId, String> components, Optional<String> legacyNbt)
        implements RecipeItemSelector {
        public Tag(NamespacedId tagId, Map<NamespacedId, String> components) {
            this(tagId, components, Optional.empty());
        }
        public Tag {
            java.util.Objects.requireNonNull(tagId, "tagId");
            components = Map.copyOf(components);
            java.util.Objects.requireNonNull(legacyNbt, "legacyNbt");
        }
    }

    /** Explicit complete legacy compound, separate from permanently required modern identity components. */
    default boolean matches(RecipeItemStack stack, boolean noNBTChecks) {
        java.util.Objects.requireNonNull(stack, "stack");
        return switch (this) {
            case EmptySlot empty -> stack.itemCount() == 0;
            case CatalogMaterial material -> stack.itemId().equals(MaterialFormKeys.formItemId(material.formPath()))
                && matchesCatalogMaterialId(material.materialId(),
                    stack.components().get(MaterialFormKeys.materialIdComponent()));
            case Material material -> stack.materialForm()
                .filter(stackVariant -> materialMatches(material.variant(), stackVariant)).isPresent();
            case Item item -> item.itemId().equals(stack.itemId())
                && stack.components().entrySet().containsAll(item.components().entrySet())
                && legacyMatches(item.legacyNbt(), stack, noNBTChecks);
            case Tag tag -> stack.tags().contains(tag.tagId())
                && stack.components().entrySet().containsAll(tag.components().entrySet())
                && legacyMatches(tag.legacyNbt(), stack, noNBTChecks);
        };
    }
    default boolean matches(RecipeItemStack stack) { return matches(stack, false); }
    private static boolean materialMatches(
            MaterialFormVariant expected, MaterialFormVariant actual) {
        if (expected.equals(actual)) return true;
        if (expected.materialId().equals(actual.materialId())) return false;
        if (!expected.form().equals(actual.form())) return false;
        return org.gt6modern.core.content.CatalogMaterialBindings
            .catalogId(expected.materialId())
            .equals(org.gt6modern.core.content.CatalogMaterialBindings
                .catalogId(actual.materialId()));
    }
    private static boolean matchesCatalogMaterialId(
            org.gt6modern.core.material.MaterialId materialId, String componentValue) {
        if (componentValue == null) return false;
        if (MaterialFormKeys.quotedMaterialId(materialId).equals(componentValue)) return true;
        org.gt6modern.core.material.MaterialId registryMaterial =
            org.gt6modern.core.content.CatalogMaterialBindings.registryId(
                org.gt6modern.core.content.CatalogMaterialBindings.catalogId(materialId));
        return !registryMaterial.equals(materialId)
            && MaterialFormKeys.quotedMaterialId(registryMaterial).equals(componentValue);
    }
    private static boolean legacyMatches(Optional<String> expected, RecipeItemStack stack, boolean ignored) {
        return ignored || expected.isEmpty()
            || expected.orElseThrow().equals(stack.components().get(NamespacedId.parse("minecraft:custom_data")));
    }
}
