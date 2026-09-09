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
}
