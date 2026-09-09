// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class RecipeMaterialOutputsTest {
    private static final MaterialId COPPER = MaterialId.gt6Modern("copper");
    @Test
    void dustUsesAllFiveSourceDenominationsAndClampsTheChosenStack() {
        assertOutput("block_dust", 8, MaterialAmount.ONE_WHOLE.times(72));
        assertOutput("dust", 16, MaterialAmount.ONE_WHOLE.times(16));
        assertOutput("dust_small", 1, MaterialAmount.ofWholeFraction(1, 4));
        assertOutput("dust_tiny", 1, MaterialAmount.ofWholeFraction(1, 9));
        assertOutput("dust_div72", 1, MaterialAmount.ofWholeFraction(1, 72));
        assertOutput("block_dust", 64, MaterialAmount.ONE_WHOLE.times(1000));
        assertTrue(RecipeMaterialOutputs.dust(COPPER, MaterialAmount.ZERO, RecipeMaterialOutputsTest::form).isEmpty());
    }
    @Test
    void unavailableLargeFormFallsThroughAndVanillaOverrideRemainsActualItem() {
        var fallback = RecipeMaterialOutputs.dust(COPPER, MaterialAmount.ONE_WHOLE.times(72),
            (material, path, count) -> path.equals("block_dust") ? Optional.empty() : form(material, path, count)).orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:form_dust"), fallback.itemId());
        assertEquals(64, fallback.itemCount());
        var sugar = RecipeMaterialOutputs.dust(MaterialId.gt6Modern("sugar"), MaterialAmount.ONE_WHOLE,
            (material, path, count) -> path.equals("dust") ? Optional.of(new RecipeItemStack(
                NamespacedId.parse("minecraft:sugar"), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty()))
                : Optional.empty()).orElseThrow();
        assertEquals(NamespacedId.parse("minecraft:sugar"), sugar.itemId());
    }
    private static void assertOutput(String path, long count, MaterialAmount amount) {
        var output = RecipeMaterialOutputs.dust(COPPER, amount, RecipeMaterialOutputsTest::form).orElseThrow();
        assertEquals(NamespacedId.parse("gt6modern:form_" + path), output.itemId());
        assertEquals(count, output.itemCount());
    }
    private static Optional<RecipeItemStack> form(MaterialId material, String path, long count) {
        var patch = new RecipeComponentPatch(Map.of(NamespacedId.parse("gt6modern:material_id"), "\"" + material + "\""), Set.of());
        return Optional.of(new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + path), count,
            Set.of(), Map.of(), patch, Optional.empty()));
    }
}
