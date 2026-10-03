// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class UniversalCatalogMaterialTest {
    @Test
    void completeFormComponentMatchesWithoutInventingAStarterMaterial() {
        var selector = new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("sugar"), "gem_chipped");
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:sugar\"");
        var item = new RecipeItemStack(NamespacedId.parse("gt6modern:form_gem_chipped"), 1,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
        assertTrue(selector.matches(item));
        assertFalse(selector.matches(new RecipeItemStack(item.itemId(), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty())));
        assertThrows(IllegalArgumentException.class,
            () -> new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("sugar"), "dust"),
            "Vanilla sugar override must not bypass a blacklisted form_dust variant");
    }

    private static final NamespacedId MATERIAL_ID_COMPONENT = NamespacedId.parse("gt6modern:material_id");
    private static final NamespacedId FORM_DUST = NamespacedId.parse("gt6modern:form_dust");

    private static RecipeItemStack dustStack(String quotedMaterialId) {
        var components = Map.of(MATERIAL_ID_COMPONENT, quotedMaterialId);
        return new RecipeItemStack(FORM_DUST, 3, Set.of(), components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }

    @Test
    void canonicalAndRawAliasMaterialSelectorsMatchTheirDustStack() {
        record Pair(String canonical, String alias) {}
        var pairs = java.util.List.of(
            new Pair("calcite", "calcium_carbonate"),
            new Pair("pyrolusite", "manganese_dioxide"),
            new Pair("osmium_elemental", "osmium"));

        for (Pair pair : pairs) {
            RecipeItemSelector.CatalogMaterial canonical =
                new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern(pair.canonical()), "dust");
            RecipeItemSelector.CatalogMaterial alias =
                new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern(pair.alias()), "dust");
            RecipeItemStack stack =
                dustStack("\"gt6modern:" + pair.canonical() + "\"");
            assertTrue(canonical.matches(stack), pair.canonical());
            assertTrue(alias.matches(stack), pair.alias());
            RecipeItemStack aliasStack =
                dustStack("\"gt6modern:" + pair.alias() + "\"");
            assertTrue(canonical.matches(aliasStack), pair.canonical());
            assertTrue(alias.matches(aliasStack), pair.alias());
        }
    }

    @Test
    void malformedForeignAndCrossMaterialIdentitiesFailEvenWhenNbtChecksDisabled() {
        RecipeItemSelector.CatalogMaterial pyrolusite =
            new RecipeItemSelector.CatalogMaterial(MaterialId.gt6Modern("pyrolusite"), "dust");

        assertFalse(pyrolusite.matches(dustStack("\"gt6modern:manganese\""), true));
        assertFalse(pyrolusite.matches(dustStack("\"gt6modern:calcium_carbonate\""), true));
        assertFalse(pyrolusite.matches(dustStack("\"othermod:manganese_dioxide\""), true));
        assertFalse(pyrolusite.matches(dustStack("gt6modern:pyrolusite"), true));
        assertFalse(pyrolusite.matches(dustStack("\"gt6modern:pyrolusite\" "), true));

        RecipeItemStack missingIdentity = new RecipeItemStack(FORM_DUST, 3, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        assertFalse(pyrolusite.matches(missingIdentity, true));

        RecipeItemStack wrongFormStack = new RecipeItemStack(
            NamespacedId.parse("gt6modern:form_gem"), 3, Set.of(),
            Map.of(MATERIAL_ID_COMPONENT, "\"gt6modern:pyrolusite\""),
            RecipeComponentPatch.EMPTY, Optional.empty());
        assertFalse(pyrolusite.matches(wrongFormStack, true));
    }

    @Test
    void exactItemAndTagSelectorsDoNotNormalizeRequiredComponents() {
        RecipeItemSelector.Item item = new RecipeItemSelector.Item(FORM_DUST,
            Map.of(MATERIAL_ID_COMPONENT, "\"gt6modern:calcium_carbonate\""));
        assertTrue(item.matches(dustStack("\"gt6modern:calcium_carbonate\""), true));
        assertFalse(item.matches(dustStack("\"gt6modern:calcite\""), true));

        NamespacedId tagId = NamespacedId.parse("gt6modern:test_tag");
        RecipeItemSelector.Tag tag = new RecipeItemSelector.Tag(tagId,
            Map.of(MATERIAL_ID_COMPONENT, "\"gt6modern:manganese_dioxide\""));
        var aliasComponents = Map.of(MATERIAL_ID_COMPONENT, "\"gt6modern:manganese_dioxide\"");
        RecipeItemStack aliasTagged = new RecipeItemStack(FORM_DUST, 3, Set.of(tagId), aliasComponents,
            new RecipeComponentPatch(aliasComponents, Set.of()), Optional.empty());
        var canonicalComponents = Map.of(MATERIAL_ID_COMPONENT, "\"gt6modern:pyrolusite\"");
        RecipeItemStack canonicalTagged = new RecipeItemStack(FORM_DUST, 3, Set.of(tagId), canonicalComponents,
            new RecipeComponentPatch(canonicalComponents, Set.of()), Optional.empty());
        assertTrue(tag.matches(aliasTagged, true));
        assertFalse(tag.matches(canonicalTagged, true));
    }
}
