// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.rule.FormingRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class AnvilFormingConsumptionTest {
    @Test
    void twoRealCopperIngotSlotsFormExactlyOneDoubleIngot() {
        var index = new UniversalRecipeIndex(FormingRuleCatalog.all());
        var match = index.find(RecipeMapId.parse("gt6modern:anvil"),
            List.of(ingot(), ingot()), List.of(), StarterEnergyTypes.KINETIC_PUSH, 64);
        assertTrue(match.isPresent(), "Pinned Handlers175 two-ingot anvil conversion must exist");
        assertEquals(2, match.orElseThrow().itemAllocations().stream()
            .mapToLong(RecipeItemAllocation::consumedCount).sum());
        var output = match.orElseThrow().recipe().itemOutputs().getFirst();
        assertEquals(NamespacedId.parse("gt6modern:form_ingot_double"), output.itemId());
        assertEquals(1, output.itemCount());
        assertEquals("\"gt6modern:copper\"", output.componentPatch().added()
            .get(NamespacedId.parse("gt6modern:material_id")));
    }

    private static RecipeItemStack ingot() {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:copper\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_ingot"), 1, Set.of(),
            components, new RecipeComponentPatch(components, Set.of()), Optional.of(
                new MaterialFormVariant(StarterMaterials.COPPER, StarterMaterialForms.INGOT)));
    }
}
